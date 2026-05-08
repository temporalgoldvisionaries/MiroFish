package com.mirofish.app.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mirofish.app.network.*
import com.mirofish.app.python.PythonServerManager
import com.mirofish.app.python.ServerState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream

// ── UI state ─────────────────────────────────────────────────────────────────

data class WorkflowState(
    val currentStep: Int = 0,             // 0–4 maps to Steps 1–5
    val serverReady: Boolean = false,
    val serverError: String? = null,

    // Step 1
    val projectId: String? = null,
    val ontology: Ontology? = null,
    val graphId: String? = null,
    val graphData: GraphData? = null,
    val buildProgress: Int = 0,
    val buildMessage: String = "",

    // Step 2
    val simulationId: String? = null,
    val prepareProgress: Int = 0,
    val prepareMessage: String = "",

    // Step 3
    val runId: String? = null,
    val runStatus: SimulationRunStatus? = null,
    val simulationComplete: Boolean = false,

    // Step 4
    val reportId: String? = null,
    val reportProgress: ReportProgress? = null,
    val report: Report? = null,
    val reportSections: List<ReportSection> = emptyList(),

    // Step 5
    val interviewResponse: String? = null,
    val interviewLoading: Boolean = false,

    // Shared error
    val error: String? = null,
    val loading: Boolean = false,
)

class MiroFishViewModel : ViewModel() {

    private val _state = MutableStateFlow(WorkflowState())
    val state: StateFlow<WorkflowState> = _state.asStateFlow()

    private val api = ApiClient.service
    private var pollJob: Job? = null

    // ── Server ────────────────────────────────────────────────────────────────

    fun startServer(context: Context) {
        viewModelScope.launch {
            val result = PythonServerManager.start(context)
            when (result) {
                is ServerState.Ready -> _state.value = _state.value.copy(serverReady = true)
                is ServerState.Failed -> _state.value = _state.value.copy(serverError = result.reason)
                else -> Unit
            }
        }
    }

    // ── Step 1: Ontology ──────────────────────────────────────────────────────

    fun generateOntology(
        context: Context,
        uris: List<Uri>,
        projectName: String,
        requirement: String,
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val parts = uris.map { uri -> uri.toMultipartPart(context, "files") }
                val nameBody = projectName.toRequestBody("text/plain".toMediaTypeOrNull())
                val reqBody = requirement.toRequestBody("text/plain".toMediaTypeOrNull())
                val response = api.generateOntology(parts, nameBody, reqBody)
                if (response.isSuccessful) {
                    val body = response.body()!!
                    _state.value = _state.value.copy(
                        projectId = body.projectId,
                        ontology = body.ontology,
                        currentStep = 0,
                        loading = false,
                    )
                } else {
                    _state.value = _state.value.copy(
                        error = "Ontology error ${response.code()}",
                        loading = false,
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message, loading = false)
            }
        }
    }

    fun buildGraph(chunkSize: Int = 500, chunkOverlap: Int = 50, graphName: String = "") {
        val projectId = _state.value.projectId ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, buildProgress = 0, error = null)
            try {
                val response = api.buildGraph(BuildGraphRequest(projectId, chunkSize, chunkOverlap, graphName))
                if (response.isSuccessful) {
                    val taskId = response.body()!!.taskId
                    pollTask(taskId, onProgress = { prog, msg ->
                        _state.value = _state.value.copy(buildProgress = prog, buildMessage = msg)
                    }, onComplete = { result ->
                        val gid = result["graph_id"]?.toString() ?: ""
                        _state.value = _state.value.copy(
                            graphId = gid, loading = false, buildProgress = 100,
                        )
                        loadGraphData(gid)
                    })
                } else {
                    _state.value = _state.value.copy(error = "Build error ${response.code()}", loading = false)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message, loading = false)
            }
        }
    }

    private fun loadGraphData(graphId: String) {
        viewModelScope.launch {
            try {
                val resp = api.getGraphData(graphId)
                if (resp.isSuccessful) {
                    _state.value = _state.value.copy(graphData = resp.body())
                }
            } catch (_: Exception) {}
        }
    }

    // ── Step 2: Prepare simulation ────────────────────────────────────────────

    fun prepareSimulation(
        enableTwitter: Boolean,
        enableReddit: Boolean,
        requirement: String,
        useLlmEnhancement: Boolean,
    ) {
        val projectId = _state.value.projectId ?: return
        val graphId = _state.value.graphId ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, prepareProgress = 0, error = null)
            try {
                val resp = api.prepareSimulation(
                    PrepareSimulationRequest(projectId, graphId, enableTwitter, enableReddit, requirement, useLlmEnhancement)
                )
                if (resp.isSuccessful) {
                    val body = resp.body()!!
                    _state.value = _state.value.copy(simulationId = body.simulationId)
                    pollTask(body.taskId, onProgress = { prog, msg ->
                        _state.value = _state.value.copy(prepareProgress = prog, prepareMessage = msg)
                    }, onComplete = {
                        _state.value = _state.value.copy(loading = false, prepareProgress = 100, currentStep = 2)
                    })
                } else {
                    _state.value = _state.value.copy(error = "Prepare error ${resp.code()}", loading = false)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message, loading = false)
            }
        }
    }

    // ── Step 3: Run simulation ────────────────────────────────────────────────

    fun runSimulation(maxRounds: Int, enableTwitter: Boolean, enableReddit: Boolean) {
        val simId = _state.value.simulationId ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val resp = api.runSimulation(RunSimulationRequest(simId, maxRounds, enableTwitter, enableReddit))
                if (resp.isSuccessful) {
                    val runId = resp.body()!!.runId
                    _state.value = _state.value.copy(runId = runId, loading = false)
                    pollRunStatus(runId)
                } else {
                    _state.value = _state.value.copy(error = "Run error ${resp.code()}", loading = false)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message, loading = false)
            }
        }
    }

    private fun pollRunStatus(runId: String) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                try {
                    val resp = api.getRunStatus(runId)
                    if (resp.isSuccessful) {
                        val status = resp.body()!!
                        val done = status.status in listOf("completed", "stopped", "failed")
                        _state.value = _state.value.copy(
                            runStatus = status,
                            simulationComplete = done,
                            currentStep = if (done) 3 else _state.value.currentStep,
                        )
                        if (done) break
                    }
                } catch (_: Exception) {}
                delay(2_000)
            }
        }
    }

    // ── Step 4: Report ────────────────────────────────────────────────────────

    fun generateReport(requirement: String) {
        val simId = _state.value.simulationId ?: return
        val graphId = _state.value.graphId ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val resp = api.generateReport(GenerateReportRequest(simId, graphId, requirement))
                if (resp.isSuccessful) {
                    val body = resp.body()!!
                    _state.value = _state.value.copy(reportId = body.reportId, loading = false)
                    pollReportProgress(body.reportId, body.taskId)
                } else {
                    _state.value = _state.value.copy(error = "Report error ${resp.code()}", loading = false)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message, loading = false)
            }
        }
    }

    private fun pollReportProgress(reportId: String, taskId: String) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                try {
                    val taskResp = api.getTaskStatus(taskId)
                    if (taskResp.isSuccessful) {
                        val task = taskResp.body()!!
                        val prog = ReportProgress(
                            totalSections = 0,
                            completedSections = 0,
                            progress = task.progress,
                            currentSectionTitle = task.message,
                        )
                        _state.value = _state.value.copy(reportProgress = prog)
                        if (task.status == "completed") {
                            loadReport(reportId)
                            break
                        }
                        if (task.status == "failed") {
                            _state.value = _state.value.copy(error = task.error ?: "Report failed")
                            break
                        }
                    }
                } catch (_: Exception) {}
                delay(2_000)
            }
        }
    }

    private fun loadReport(reportId: String) {
        viewModelScope.launch {
            try {
                val resp = api.getReport(reportId)
                if (resp.isSuccessful) {
                    val report = resp.body()!!
                    _state.value = _state.value.copy(
                        report = report,
                        reportSections = report.sections,
                        currentStep = 4,
                    )
                }
            } catch (_: Exception) {}
        }
    }

    // ── Step 5: Interview ─────────────────────────────────────────────────────

    fun interview(agentName: String, question: String) {
        val simId = _state.value.simulationId ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(interviewLoading = true, interviewResponse = null)
            try {
                val resp = api.interview(InterviewRequest(simId, agentName, question))
                if (resp.isSuccessful) {
                    _state.value = _state.value.copy(
                        interviewResponse = resp.body()?.response,
                        interviewLoading = false,
                    )
                } else {
                    _state.value = _state.value.copy(
                        interviewResponse = "Error ${resp.code()}",
                        interviewLoading = false,
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(interviewResponse = e.message, interviewLoading = false)
            }
        }
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    fun goToStep(step: Int) {
        _state.value = _state.value.copy(currentStep = step.coerceIn(0, 4))
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun pollTask(
        taskId: String,
        onProgress: (Int, String) -> Unit,
        onComplete: (Map<String, Any>) -> Unit,
    ) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                try {
                    val resp = api.getTaskStatus(taskId)
                    if (resp.isSuccessful) {
                        val task = resp.body()!!
                        onProgress(task.progress, task.message)
                        when (task.status) {
                            "completed" -> { onComplete(task.result ?: emptyMap()); break }
                            "failed" -> {
                                _state.value = _state.value.copy(
                                    error = task.error ?: "Task failed",
                                    loading = false,
                                )
                                break
                            }
                        }
                    }
                } catch (_: Exception) {}
                delay(1_500)
            }
        }
    }
}

// ── Extension helpers ─────────────────────────────────────────────────────────

private fun Uri.toMultipartPart(context: Context, fieldName: String): MultipartBody.Part {
    val contentResolver = context.contentResolver
    val displayName = contentResolver.query(this, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME)
        cursor.moveToFirst()
        cursor.getString(idx)
    } ?: "upload.pdf"

    val mimeType = contentResolver.getType(this) ?: "application/octet-stream"
    val tmpFile = File(context.cacheDir, displayName)
    contentResolver.openInputStream(this)?.use { input ->
        FileOutputStream(tmpFile).use { output -> input.copyTo(output) }
    }
    val requestBody = tmpFile.asRequestBody(mimeType.toMediaTypeOrNull())
    return MultipartBody.Part.createFormData(fieldName, displayName, requestBody)
}
