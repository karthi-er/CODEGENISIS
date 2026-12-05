package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AgentOrchestrator
import com.example.ai.ProjectZipExporter
import com.example.data.firebase.CodeGenesisRepository
import com.example.data.model.AgentExecutionLog
import com.example.data.model.AgentRole
import com.example.data.model.AgentTask
import com.example.data.model.CodeExecutionLog
import com.example.data.model.DebuggingRecord
import com.example.data.model.ProjectFile
import com.example.data.model.ProjectRecord
import com.example.data.model.ProjectVersion
import com.example.data.model.RequirementItem
import com.example.data.model.TestResultRecord
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CodeGenesisVM"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class CodeGenesisViewModel(
    private val repository: CodeGenesisRepository,
    private val currentUserId: String
) : ViewModel() {

    private val orchestrator = AgentOrchestrator(repository)
    private var pipelineJob: Job? = null

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _selectedFileId = MutableStateFlow<String?>(null)
    val selectedFileId: StateFlow<String?> = _selectedFileId.asStateFlow()

    private val _liveAgentStream = MutableStateFlow<Pair<AgentRole, String>?>(null)
    val liveAgentStream: StateFlow<Pair<AgentRole, String>?> = _liveAgentStream.asStateFlow()

    private val _actionStatusMessage = MutableStateFlow<String?>(null)
    val actionStatusMessage: StateFlow<String?> = _actionStatusMessage.asStateFlow()

    private val _isActionRunning = MutableStateFlow(false)
    val isActionRunning: StateFlow<Boolean> = _isActionRunning.asStateFlow()

    init {
        viewModelScope.launch {
            repository.syncUserProfile()
        }
    }

    private fun <T> Flow<T>.toSafeUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val userSettings: StateFlow<UserSettings> =
        repository.observeUserSettings(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing settings", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UserSettings(userId = currentUserId)
            )

    val projectsState: StateFlow<UiState<List<ProjectRecord>>> =
        repository.observeProjects(currentUserId)
            .map { projects ->
                if (_selectedProjectId.value == null && projects.isNotEmpty()) {
                    _selectedProjectId.value = projects.first().id
                }
                projects
            }
            .toSafeUiState("projects")

    private fun <T> projectScopedFlow(block: (String) -> Flow<List<T>>): StateFlow<List<T>> =
        _selectedProjectId.flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(emptyList()) else block(pid)
        }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing project subcollection", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val activeFiles: StateFlow<List<ProjectFile>> = projectScopedFlow { pid ->
        repository.observeProjectFiles(currentUserId, pid).map { files ->
            if (_selectedFileId.value == null || files.none { it.id == _selectedFileId.value }) {
                _selectedFileId.value = files.firstOrNull()?.id
            }
            files
        }
    }

    val activeAgentTasks: StateFlow<List<AgentTask>> = projectScopedFlow { pid ->
        repository.observeAgentTasks(currentUserId, pid)
    }

    val activeAgentLogs: StateFlow<List<AgentExecutionLog>> = projectScopedFlow { pid ->
        repository.observeAgentLogs(currentUserId, pid)
    }

    val activeExecutionLogs: StateFlow<List<CodeExecutionLog>> = projectScopedFlow { pid ->
        repository.observeExecutionLogs(currentUserId, pid)
    }

    val activeDebugHistory: StateFlow<List<DebuggingRecord>> = projectScopedFlow { pid ->
        repository.observeDebugHistory(currentUserId, pid)
    }

    val activeTestResults: StateFlow<List<TestResultRecord>> = projectScopedFlow { pid ->
        repository.observeTestResults(currentUserId, pid)
    }

    val activeRequirements: StateFlow<List<RequirementItem>> = projectScopedFlow { pid ->
        repository.observeRequirements(currentUserId, pid)
    }

    val activeVersions: StateFlow<List<ProjectVersion>> = projectScopedFlow { pid ->
        repository.observeProjectVersions(currentUserId, pid)
    }

    fun selectProject(projectId: String) {
        _selectedProjectId.value = projectId
        _selectedFileId.value = null
    }

    fun selectFile(fileId: String) {
        _selectedFileId.value = fileId
    }

    fun clearStatusMessage() {
        _actionStatusMessage.value = null
    }

    fun startAutonomousBuild(
        projectName: String,
        prompt: String,
        techStack: String
    ) {
        if (prompt.isBlank()) {
            _actionStatusMessage.value = "Please describe the software you want CodeGenesis to build."
            return
        }
        pipelineJob?.cancel()
        pipelineJob = viewModelScope.launch {
            _isActionRunning.value = true
            _actionStatusMessage.value = null
            val createdResult = repository.createProject(
                name = projectName.ifBlank { "Autonomous Project" },
                description = prompt.take(160),
                prompt = prompt,
                techStack = techStack
            )
            createdResult.onSuccess { newProjectId ->
                _selectedProjectId.value = newProjectId
                val result = orchestrator.runFullPipeline(
                    projectId = newProjectId,
                    prompt = prompt,
                    techStackPreference = techStack,
                    settings = userSettings.value,
                    onLiveOutput = { role, text ->
                        _liveAgentStream.value = role to text
                    }
                )
                result.onSuccess {
                    _actionStatusMessage.value = "Autonomous build completed successfully."
                }.onFailure { err ->
                    _actionStatusMessage.value = err.localizedMessage ?: "Build encountered an error."
                }
            }.onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Failed to create project."
            }
            _liveAgentStream.value = null
            _isActionRunning.value = false
        }
    }

    fun approveBuildGate() {
        orchestrator.approveGate()
    }

    fun cancelBuildGate() {
        orchestrator.cancelGate()
    }

    fun saveEditedFile(file: ProjectFile, newContent: String) {
        val pid = _selectedProjectId.value ?: return
        viewModelScope.launch {
            _isActionRunning.value = true
            val res = repository.upsertProjectFile(
                projectId = pid,
                existingFileId = file.id,
                path = file.path,
                name = file.name,
                language = file.language,
                content = newContent,
                agentAuthor = "Human Engineer"
            )
            res.onSuccess {
                repository.createProjectVersion(
                    projectId = pid,
                    versionLabel = "v1.${System.currentTimeMillis() % 100}",
                    commitMessage = "Manual edit saved in ${file.path}",
                    fileCount = activeFiles.value.size.toLong()
                )
                _actionStatusMessage.value = "Saved ${file.path}"
            }.onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Save failed"
            }
            _isActionRunning.value = false
        }
    }

    fun runSandboxValidation() {
        val pid = _selectedProjectId.value ?: return
        val files = activeFiles.value
        if (files.isEmpty()) {
            _actionStatusMessage.value = "No files in workspace to execute."
            return
        }
        viewModelScope.launch {
            _isActionRunning.value = true
            val res = orchestrator.runSandboxOnFiles(pid, files, userSettings.value)
            res.onSuccess {
                _actionStatusMessage.value = "Sandbox verification complete. Check Console."
            }.onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Sandbox execution failed"
            }
            _isActionRunning.value = false
        }
    }

    fun debugActiveFile(file: ProjectFile, errorContext: String) {
        val pid = _selectedProjectId.value ?: return
        viewModelScope.launch {
            _isActionRunning.value = true
            val res = orchestrator.debugAndPatchFile(pid, file, errorContext, userSettings.value)
            res.onSuccess { summary ->
                _actionStatusMessage.value = "AI Debugger patched ${file.name}: $summary"
            }.onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "AI Debugging failed"
            }
            _isActionRunning.value = false
        }
    }

    fun runAutomatedTests() {
        val pid = _selectedProjectId.value ?: return
        val files = activeFiles.value
        if (files.isEmpty()) {
            _actionStatusMessage.value = "Generate or open a project before running tests."
            return
        }
        viewModelScope.launch {
            _isActionRunning.value = true
            val res = orchestrator.generateAndRunTests(pid, files, userSettings.value)
            res.onSuccess { summary ->
                _actionStatusMessage.value = "Testing Agent: $summary"
            }.onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Test run failed"
            }
            _isActionRunning.value = false
        }
    }

    fun exportCurrentProjectZip(context: Context, projectName: String) {
        val files = activeFiles.value
        if (files.isEmpty()) {
            _actionStatusMessage.value = "No files available to export."
            return
        }
        val res = ProjectZipExporter.exportAndShareZip(context, projectName, files)
        res.onSuccess {
            _actionStatusMessage.value = "Prepared ${it.name} for sharing."
        }.onFailure { err ->
            _actionStatusMessage.value = err.localizedMessage ?: "ZIP export failed"
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId).onSuccess {
                if (_selectedProjectId.value == projectId) {
                    _selectedProjectId.value = null
                }
                _actionStatusMessage.value = "Project deleted."
            }.onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Delete failed"
            }
        }
    }

    fun saveSettings(
        preferredModel: String,
        timeoutSec: Long,
        memoryMb: Long,
        requireApprovalGate: Boolean,
        autoDebugEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateUserSettings(
                preferredModel = preferredModel,
                sandboxTimeoutSec = timeoutSec,
                sandboxMemoryMb = memoryMb,
                requireApprovalGate = requireApprovalGate,
                autoDebugEnabled = autoDebugEnabled
            ).onSuccess {
                _actionStatusMessage.value = "Settings saved to cloud."
            }.onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Failed to save settings"
            }
        }
    }
}
