package com.mirofish.app.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // ── Graph ────────────────────────────────────────────────────────────────

    @Multipart
    @POST("api/graph/ontology/generate")
    suspend fun generateOntology(
        @Part files: List<MultipartBody.Part>,
        @Part("project_name") projectName: RequestBody,
        @Part("simulation_requirement") simulationRequirement: RequestBody,
    ): Response<OntologyResponse>

    @POST("api/graph/build")
    suspend fun buildGraph(@Body request: BuildGraphRequest): Response<BuildGraphResponse>

    @GET("api/graph/task/{taskId}")
    suspend fun getTaskStatus(@Path("taskId") taskId: String): Response<TaskStatus>

    @GET("api/graph/data/{graphId}")
    suspend fun getGraphData(@Path("graphId") graphId: String): Response<GraphData>

    // ── Simulation ───────────────────────────────────────────────────────────

    @POST("api/simulation/prepare")
    suspend fun prepareSimulation(@Body request: PrepareSimulationRequest): Response<PrepareSimulationResponse>

    @POST("api/simulation/run")
    suspend fun runSimulation(@Body request: RunSimulationRequest): Response<RunSimulationResponse>

    @GET("api/simulation/run/{runId}/status")
    suspend fun getRunStatus(@Path("runId") runId: String): Response<SimulationRunStatus>

    @POST("api/simulation/interview")
    suspend fun interview(@Body request: InterviewRequest): Response<InterviewResponse>

    // ── Report ───────────────────────────────────────────────────────────────

    @POST("api/report/generate")
    suspend fun generateReport(@Body request: GenerateReportRequest): Response<GenerateReportResponse>

    @GET("api/report/{reportId}")
    suspend fun getReport(@Path("reportId") reportId: String): Response<Report>

    @GET("api/report/{reportId}/progress")
    suspend fun getReportProgress(@Path("reportId") reportId: String): Response<ReportProgress>

    @GET("api/report/{reportId}/sections")
    suspend fun getReportSections(@Path("reportId") reportId: String): Response<List<ReportSection>>

    @GET("api/report/check/{simulationId}")
    suspend fun checkReportReady(@Path("simulationId") simulationId: String): Response<Map<String, Any>>
}
