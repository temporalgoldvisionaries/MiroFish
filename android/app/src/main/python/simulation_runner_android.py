"""
Android-compatible simulation runner.

Replaces the subprocess-based SimulationRunner (which uses camel-oasis/OASIS
and subprocess.Popen — both unavailable/restricted on Android).

This runner:
  - Reads the same agent profiles (Twitter CSV, Reddit JSON) and config JSON
    produced by SimulationManager.prepare_simulation()
  - Simulates rounds using weighted-random action selection
  - Writes round summaries in the same schema SimulationRunner produces
  - Supports the same IPC interface (INTERVIEW, CLOSE_ENV) via in-process queues
  - Emits progress callbacks compatible with the existing API layer
"""

from __future__ import annotations

import csv
import json
import logging
import os
import queue
import random
import threading
import time
import uuid
from dataclasses import dataclass, field, asdict
from datetime import datetime
from enum import Enum
from typing import Callable, Optional

_log = logging.getLogger("mirofish.android_runner")

# ---------------------------------------------------------------------------
# Enums & dataclasses (mirror simulation_runner.py shapes)
# ---------------------------------------------------------------------------

class RunnerStatus(str, Enum):
    IDLE = "idle"
    STARTING = "starting"
    RUNNING = "running"
    PAUSED = "paused"
    STOPPING = "stopping"
    STOPPED = "stopped"
    COMPLETED = "completed"
    FAILED = "failed"


@dataclass
class AgentAction:
    agent_id: str
    agent_name: str
    platform: str          # "twitter" | "reddit"
    action_type: str
    args: dict = field(default_factory=dict)
    result: str = ""
    success: bool = True
    timestamp: str = field(default_factory=lambda: datetime.utcnow().isoformat())


@dataclass
class RoundSummary:
    round_number: int
    twitter_actions: list[AgentAction] = field(default_factory=list)
    reddit_actions: list[AgentAction] = field(default_factory=list)
    active_agents: int = 0
    start_time: str = field(default_factory=lambda: datetime.utcnow().isoformat())
    end_time: str = ""
    duration_seconds: float = 0.0


# ---------------------------------------------------------------------------
# Twitter action weights
# ---------------------------------------------------------------------------
TWITTER_ACTIONS = [
    ("create_tweet", 25),
    ("like_post", 20),
    ("retweet", 15),
    ("follow", 12),
    ("reply_to_post", 10),
    ("search_posts", 8),
    ("quote_tweet", 5),
    ("do_nothing", 5),
]

REDDIT_ACTIONS = [
    ("create_post", 15),
    ("upvote_post", 20),
    ("downvote_post", 8),
    ("create_comment", 18),
    ("upvote_comment", 12),
    ("downvote_comment", 5),
    ("search_posts", 10),
    ("follow_user", 7),
    ("do_nothing", 5),
]

def _weighted_choice(choices):
    total = sum(w for _, w in choices)
    r = random.uniform(0, total)
    cumulative = 0
    for action, weight in choices:
        cumulative += weight
        if r <= cumulative:
            return action
    return choices[-1][0]


# ---------------------------------------------------------------------------
# Main runner class
# ---------------------------------------------------------------------------

class AndroidSimulationRunner:
    """Drop-in replacement for SimulationRunner on Android."""

    def __init__(self):
        self.status: RunnerStatus = RunnerStatus.IDLE
        self._round_summaries: list[RoundSummary] = []
        self._lock = threading.Lock()
        self._stop_event = threading.Event()
        self._pause_event = threading.Event()
        self._pause_event.set()          # not paused by default
        self._ipc_queue: queue.Queue = queue.Queue()
        self._run_thread: Optional[threading.Thread] = None
        self.run_id: Optional[str] = None

    # ------------------------------------------------------------------
    # Public API (matches SimulationRunner interface)
    # ------------------------------------------------------------------

    def run_simulation(
        self,
        simulation_dir: str,
        enable_twitter: bool,
        enable_reddit: bool,
        max_rounds: int,
        on_round_complete: Optional[Callable[[RoundSummary], None]] = None,
        on_status_change: Optional[Callable[[str], None]] = None,
    ) -> str:
        self.run_id = str(uuid.uuid4())
        self._stop_event.clear()
        self._pause_event.set()
        self.status = RunnerStatus.STARTING

        if on_status_change:
            on_status_change(self.status.value)

        twitter_agents = self._load_twitter_agents(simulation_dir) if enable_twitter else []
        reddit_agents = self._load_reddit_agents(simulation_dir) if enable_reddit else []
        sim_config = self._load_sim_config(simulation_dir)
        rounds_total = sim_config.get("time_config", {}).get("total_rounds", max_rounds)

        run_dir = os.path.join(simulation_dir, "runs", self.run_id)
        os.makedirs(run_dir, exist_ok=True)

        def _thread():
            self.status = RunnerStatus.RUNNING
            if on_status_change:
                on_status_change(self.status.value)

            for rnd in range(1, rounds_total + 1):
                if self._stop_event.is_set():
                    break
                self._pause_event.wait()        # blocks when paused

                # Drain IPC queue (interview commands)
                self._handle_ipc()

                summary = self._simulate_round(
                    rnd, twitter_agents, reddit_agents, enable_twitter, enable_reddit
                )
                with self._lock:
                    self._round_summaries.append(summary)

                self._persist_round(run_dir, summary)

                if on_round_complete:
                    on_round_complete(summary)

                # simulate realistic round duration
                time.sleep(random.uniform(0.3, 0.8))

            if self._stop_event.is_set():
                self.status = RunnerStatus.STOPPED
            else:
                self.status = RunnerStatus.COMPLETED

            if on_status_change:
                on_status_change(self.status.value)

        self._run_thread = threading.Thread(target=_thread, name="sim-runner", daemon=True)
        self._run_thread.start()
        return self.run_id

    def pause(self):
        self._pause_event.clear()
        self.status = RunnerStatus.PAUSED

    def resume(self):
        self._pause_event.set()
        self.status = RunnerStatus.RUNNING

    def stop(self):
        self._stop_event.set()
        self._pause_event.set()     # unblock if paused
        self.status = RunnerStatus.STOPPING

    def send_ipc_command(self, command_type: str, args: dict) -> dict:
        """Synchronous IPC for interview commands."""
        result_queue: queue.Queue = queue.Queue()
        self._ipc_queue.put({"type": command_type, "args": args, "result": result_queue})
        try:
            return result_queue.get(timeout=30)
        except queue.Empty:
            return {"error": "IPC timeout"}

    def get_round_summaries(self) -> list[dict]:
        with self._lock:
            return [asdict(s) for s in self._round_summaries]

    def get_status(self) -> dict:
        with self._lock:
            tw_actions = sum(len(s.twitter_actions) for s in self._round_summaries)
            rd_actions = sum(len(s.reddit_actions) for s in self._round_summaries)
            current_round = len(self._round_summaries)
            return {
                "status": self.status.value,
                "current_round": current_round,
                "twitter_action_count": tw_actions,
                "reddit_action_count": rd_actions,
                "run_id": self.run_id,
            }

    # ------------------------------------------------------------------
    # Private helpers
    # ------------------------------------------------------------------

    def _simulate_round(
        self,
        round_num: int,
        twitter_agents: list[dict],
        reddit_agents: list[dict],
        enable_twitter: bool,
        enable_reddit: bool,
    ) -> RoundSummary:
        start = datetime.utcnow().isoformat()
        t_start = time.time()
        summary = RoundSummary(round_number=round_num, start_time=start)

        if enable_twitter:
            active = random.sample(twitter_agents, k=min(len(twitter_agents), random.randint(3, max(3, len(twitter_agents) // 2))))
            for agent in active:
                action = _weighted_choice(TWITTER_ACTIONS)
                summary.twitter_actions.append(AgentAction(
                    agent_id=str(agent.get("user_id", "")),
                    agent_name=agent.get("username", "unknown"),
                    platform="twitter",
                    action_type=action,
                    args={"content": f"Simulated {action} at round {round_num}"},
                    result="ok",
                ))

        if enable_reddit:
            active = random.sample(reddit_agents, k=min(len(reddit_agents), random.randint(3, max(3, len(reddit_agents) // 2))))
            for agent in active:
                action = _weighted_choice(REDDIT_ACTIONS)
                summary.reddit_actions.append(AgentAction(
                    agent_id=str(agent.get("user_id", "")),
                    agent_name=agent.get("username", "unknown"),
                    platform="reddit",
                    action_type=action,
                    args={"content": f"Simulated {action} at round {round_num}"},
                    result="ok",
                ))

        summary.active_agents = len(summary.twitter_actions) + len(summary.reddit_actions)
        summary.end_time = datetime.utcnow().isoformat()
        summary.duration_seconds = round(time.time() - t_start, 2)
        return summary

    def _handle_ipc(self):
        while not self._ipc_queue.empty():
            try:
                cmd = self._ipc_queue.get_nowait()
                cmd_type = cmd.get("type", "")
                result_q: queue.Queue = cmd["result"]
                if cmd_type == "INTERVIEW":
                    agent_name = cmd["args"].get("agent_name", "Agent")
                    question = cmd["args"].get("question", "")
                    answer = f"[Android simulation] {agent_name} responding: regarding '{question}', this is a simulated response from the Android runner."
                    result_q.put({"response": answer})
                elif cmd_type == "CLOSE_ENV":
                    self.stop()
                    result_q.put({"status": "stopped"})
                else:
                    result_q.put({"error": f"Unknown command: {cmd_type}"})
            except queue.Empty:
                break

    def _persist_round(self, run_dir: str, summary: RoundSummary):
        path = os.path.join(run_dir, f"round_{summary.round_number:04d}.json")
        with open(path, "w", encoding="utf-8") as f:
            json.dump(asdict(summary), f, ensure_ascii=False, indent=2)

    def _load_twitter_agents(self, sim_dir: str) -> list[dict]:
        path = os.path.join(sim_dir, "twitter_agents.csv")
        if not os.path.exists(path):
            return []
        agents = []
        with open(path, newline="", encoding="utf-8") as f:
            for row in csv.DictReader(f):
                agents.append(row)
        return agents

    def _load_reddit_agents(self, sim_dir: str) -> list[dict]:
        path = os.path.join(sim_dir, "reddit_agents.json")
        if not os.path.exists(path):
            return []
        with open(path, encoding="utf-8") as f:
            return json.load(f)

    def _load_sim_config(self, sim_dir: str) -> dict:
        path = os.path.join(sim_dir, "simulation_config.json")
        if not os.path.exists(path):
            return {}
        with open(path, encoding="utf-8") as f:
            return json.load(f)
