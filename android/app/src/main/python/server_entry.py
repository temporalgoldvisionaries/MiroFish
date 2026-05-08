"""
Chaquopy entry point. Called from PythonServerManager.kt via Python.getPackage().

Responsibilities:
  1. Set MIROFISH_UPLOAD_FOLDER so config.py writes to the app's files dir.
  2. Monkey-patch SimulationRunner to use the Android-compatible thread-based runner.
  3. Replace PyMuPDF (unavailable on Chaquopy) with pdfminer.six in file_parser.
  4. Start Flask on localhost:5001 in a daemon thread.
"""

import os
import sys
import threading
import logging

logging.basicConfig(level=logging.INFO, format="%(levelname)s %(name)s: %(message)s")
_log = logging.getLogger("mirofish.server_entry")

_server_thread = None
_ready = threading.Event()


def _patch_file_parser():
    """Replace fitz (PyMuPDF) with pdfminer.six for PDF extraction."""
    from pdfminer.high_level import extract_text as _pdf_extract

    class _PatchedFileParser:
        ALLOWED_EXTENSIONS = {"pdf", "md", "txt"}
        MAX_FILE_SIZE = 50 * 1024 * 1024

        def extract_text(self, file_path: str) -> str:
            ext = os.path.splitext(file_path)[1].lower().lstrip(".")
            if ext == "pdf":
                return _pdf_extract(file_path) or ""
            with open(file_path, "r", encoding="utf-8", errors="replace") as f:
                return f.read()

        def is_allowed_file(self, filename: str) -> bool:
            return "." in filename and filename.rsplit(".", 1)[1].lower() in self.ALLOWED_EXTENSIONS

    import app.utils.file_parser as _fp_module
    _fp_module.FileParser = _PatchedFileParser
    _log.info("file_parser patched: using pdfminer.six for PDF extraction")


def _patch_simulation_runner():
    """Replace the subprocess-based runner with the Android thread-based runner."""
    import simulation_runner_android as _android_runner
    import app.services.simulation_runner as _runner_module
    _runner_module.SimulationRunner = _android_runner.AndroidSimulationRunner
    _log.info("SimulationRunner patched: using AndroidSimulationRunner")


def start(files_dir: str):
    """
    Start the Flask server in a daemon thread.

    Args:
        files_dir: Path to the Android app's getFilesDir(), e.g.
                   /data/data/com.mirofish.app/files
    """
    global _server_thread

    upload_dir = os.path.join(files_dir, "uploads")
    os.makedirs(upload_dir, exist_ok=True)
    os.environ["MIROFISH_UPLOAD_FOLDER"] = upload_dir

    _log.info(f"Upload folder set to: {upload_dir}")

    _patch_file_parser()
    _patch_simulation_runner()

    from app import create_app
    flask_app = create_app()

    def _run():
        try:
            _ready.set()
            flask_app.run(host="127.0.0.1", port=5001, threaded=True, use_reloader=False)
        except Exception as e:
            _log.error(f"Flask server crashed: {e}")

    _server_thread = threading.Thread(target=_run, name="flask-server", daemon=True)
    _server_thread.start()
    _ready.wait(timeout=10)
    _log.info("Flask server started on http://127.0.0.1:5001")


def stop():
    """Signal Flask to shut down (best-effort; daemon thread exits with the process)."""
    import signal
    os.kill(os.getpid(), signal.SIGTERM)
