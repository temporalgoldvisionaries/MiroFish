package com.mirofish.app.network

import com.google.gson.annotations.SerializedName

// ── Shared ──────────────────────────────────────────────────────────────────

data class TaskStatus(
    @SerializedName("task_id") val taskId: String,
    val status: String,          // pending | processing | completed | failed
    val progress: Int = 0,
    val message: String = "",
    val result: Map<String, Any>? = null,
    val error: String? = null,
)

// ── Graph / Step 1 ──────────────────────────────────────────────────────────

data class OntologyRequest(
    @SerializedName("project_name") val projectName: String,
    @SerializedName("simulation_requirement") val simulationRequirement: String,
    // files sent as multipart
)

data class OntologyResponse(
    @SerializedName("project_id") val projectId: String,
    val ontology: Ontology,
    val message: String = "",
)

data class Ontology(
    @SerializedName("entity_types") val entityTypes: List<EntityType>,
    @SerializedName("edge_types") val edgeTypes: List<EdgeType>,
    @SerializedName("analysis_summary") val analysisSummary: String = "",
)

data class EntityType(
    val name: String,
    val description: String,
    val attributes: List<String> = emptyList(),
    val examples: List<String> = emptyList(),
)

data class EdgeType(
    val name: String,
    val description: String,
)

data class BuildGraphRequest(
    @SerializedName("project_id") val projectId: String,
    @SerializedName("chunk_size") val chunkSize: Int = 500,
    @SerializedName("chunk_overlap") val chunkOverlap: Int = 50,
    @SerializedName("graph_name") val graphName: String = "",
)

data class BuildGraphResponse(
    @SerializedName("task_id") val taskId: String,
    @SerializedName("graph_id") val graphId: String = "",
    val message: String = "",
)

data class GraphNode(
    val uuid: String,
    val name: String,
    @SerializedName("entity_type") val entityType: String,
    val summary: String = "",
)

data class GraphEdge(
    val uuid: String,
    @SerializedName("source_node_uuid") val sourceNodeUuid: String,
    @SerializedName("target_node_uuid") val targetNodeUuid: String,
    val name: String,
    val fact: String = "",
)

data class GraphData(
    val nodes: List<GraphNode>,
    val edges: List<GraphEdge>,
    @SerializedName("node_count") val nodeCount: Int,
    @SerializedName("edge_count") val edgeCount: Int,
)

// ── Simulation / Step 2 & 3 ─────────────────────────────────────────────────

data class PrepareSimulationRequest(
    @SerializedName("project_id") val projectId: String,
    @SerializedName("graph_id") val graphId: String,
    @SerializedName("enable_twitter") val enableTwitter: Boolean = true,
    @SerializedName("enable_reddit") val enableReddit: Boolean = true,
    @SerializedName("simulation_requirement") val simulationRequirement: String = "",
    @SerializedName("use_llm_enhancement") val useLlmEnhancement: Boolean = false,
)

data class PrepareSimulationResponse(
    @SerializedName("simulation_id") val simulationId: String,
    @SerializedName("task_id") val taskId: String,
    val message: String = "",
)

data class RunSimulationRequest(
    @SerializedName("simulation_id") val simulationId: String,
    @SerializedName("max_rounds") val maxRounds: Int = 10,
    @SerializedName("enable_twitter") val enableTwitter: Boolean = true,
    @SerializedName("enable_reddit") val enableReddit: Boolean = true,
)

data class RunSimulationResponse(
    @SerializedName("run_id") val runId: String,
    val message: String = "",
)

data class SimulationRunStatus(
    @SerializedName("run_id") val runId: String,
    val status: String,
    @SerializedName("current_round") val currentRound: Int,
    @SerializedName("twitter_action_count") val twitterActionCount: Int,
    @SerializedName("reddit_action_count") val redditActionCount: Int,
    @SerializedName("elapsed_seconds") val elapsedSeconds: Double = 0.0,
)

data class InterviewRequest(
    @SerializedName("simulation_id") val simulationId: String,
    @SerializedName("agent_name") val agentName: String,
    val question: String,
)

data class InterviewResponse(
    val response: String,
)

// ── Report / Step 4 & 5 ─────────────────────────────────────────────────────

data class GenerateReportRequest(
    @SerializedName("simulation_id") val simulationId: String,
    @SerializedName("graph_id") val graphId: String,
    @SerializedName("simulation_requirement") val simulationRequirement: String = "",
)

data class GenerateReportResponse(
    @SerializedName("report_id") val reportId: String,
    @SerializedName("task_id") val taskId: String,
    val message: String = "",
)

data class ReportSection(
    val index: Int,
    val title: String,
    val content: String,
)

data class Report(
    @SerializedName("report_id") val reportId: String,
    @SerializedName("simulation_id") val simulationId: String,
    val content: String,
    val sections: List<ReportSection> = emptyList(),
    @SerializedName("created_at") val createdAt: String = "",
)

data class ReportProgress(
    @SerializedName("total_sections") val totalSections: Int,
    @SerializedName("completed_sections") val completedSections: Int,
    @SerializedName("current_section_title") val currentSectionTitle: String = "",
    val progress: Int,
)
