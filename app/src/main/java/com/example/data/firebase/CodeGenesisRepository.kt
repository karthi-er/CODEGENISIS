package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AgentExecutionLog
import com.example.data.model.AgentRole
import com.example.data.model.AgentStatus
import com.example.data.model.AgentTask
import com.example.data.model.CodeExecutionLog
import com.example.data.model.DebuggingRecord
import com.example.data.model.ProjectFile
import com.example.data.model.ProjectRecord
import com.example.data.model.ProjectStatus
import com.example.data.model.ProjectVersion
import com.example.data.model.RequirementItem
import com.example.data.model.TestResultRecord
import com.example.data.model.UserSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CodeGenesisRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(120).ifBlank { UUID.randomUUID().toString().replace("-", "_") }
    }

    // --- USER PROFILE & SETTINGS ---
    suspend fun syncUserProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val user = auth.currentUser!!
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "Engineer")
                .trim().take(100).ifBlank { "Engineer" }
            val email = (user.email ?: "").trim().take(200)
            val photoUrl = user.photoUrl?.toString()?.take(500)

            if (existing.exists()) {
                val updates = buildMap<String, Any> {
                    put("displayName", displayName)
                    put("email", email)
                    if (!photoUrl.isNullOrBlank()) put("photoUrl", photoUrl)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", displayName)
                    put("email", email)
                    if (!photoUrl.isNullOrBlank()) put("photoUrl", photoUrl)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }

            // Ensure default settings document exists
            val settingsRef = docRef.collection("settings").document("preferences")
            if (!settingsRef.get().await().exists()) {
                val settingsPayload = mapOf(
                    "userId" to uid,
                    "preferredModel" to "gemini-4-hydrogen",
                    "sandboxTimeoutSec" to 30L,
                    "sandboxMemoryMb" to 512L,
                    "requireApprovalGate" to false,
                    "autoDebugEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                settingsRef.set(settingsPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserSettings(userId: String): Flow<UserSettings> =
        db.collection("users").document(userId)
            .collection("settings").document("preferences")
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    UserSettings::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserSettings(userId = userId)
            }

    suspend fun updateUserSettings(
        preferredModel: String,
        sandboxTimeoutSec: Long,
        sandboxMemoryMb: Long,
        requireApprovalGate: Boolean,
        autoDebugEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/settings/preferences"
        return try {
            val safeModel = if (preferredModel in listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite")) {
                preferredModel
            } else {
                "gemini-4-hydrogen"
            }
            val safeTimeout = sandboxTimeoutSec.coerceIn(5L, 120L)
            val safeMemory = sandboxMemoryMb.coerceIn(128L, 4096L)
            val docRef = db.document(path)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "preferredModel" to safeModel,
                        "sandboxTimeoutSec" to safeTimeout,
                        "sandboxMemoryMb" to safeMemory,
                        "requireApprovalGate" to requireApprovalGate,
                        "autoDebugEnabled" to autoDebugEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "preferredModel" to safeModel,
                        "sandboxTimeoutSec" to safeTimeout,
                        "sandboxMemoryMb" to safeMemory,
                        "requireApprovalGate" to requireApprovalGate,
                        "autoDebugEnabled" to autoDebugEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PROJECTS ---
    fun observeProjects(userId: String): Flow<List<ProjectRecord>> =
        db.collection("users").document(userId).collection("projects")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ProjectRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun createProject(
        name: String,
        description: String,
        prompt: String,
        techStack: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val projectId = "proj_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/projects/$projectId"
        return try {
            require(prompt.isNotBlank()) { "Prompt must not be blank" }
            val safeName = name.trim().take(120).ifBlank { "Untitled AI Project" }
            val safeDesc = description.trim().take(1000)
            val safePrompt = prompt.trim().take(4000)
            val safeStack = techStack.trim().take(200).ifBlank { "FastAPI, PostgreSQL, React, TypeScript" }

            val payload = mapOf(
                "userId" to uid,
                "name" to safeName,
                "description" to safeDesc,
                "prompt" to safePrompt,
                "techStack" to safeStack,
                "status" to ProjectStatus.RUNNING.name,
                "currentStage" to AgentRole.REQUIREMENT_ANALYST.displayName,
                "qualityScore" to 0L,
                "testPassRate" to 0L,
                "filesCount" to 0L,
                "bugsFixedCount" to 0L,
                "architectureSummary" to "",
                "requirementsSummary" to "",
                "documentationMarkdown" to "",
                "reviewSummary" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()

            // Seed all 8 agent tasks as PENDING
            AgentRole.entries.forEach { role ->
                val taskId = sanitizeId(role.id)
                db.document("$path/agentTasks/$taskId").set(
                    mapOf(
                        "userId" to uid,
                        "projectId" to projectId,
                        "agentId" to role.id,
                        "agentName" to role.displayName,
                        "stageOrder" to role.stageOrder,
                        "status" to AgentStatus.PENDING.name,
                        "summary" to role.description,
                        "outputPreview" to "",
                        "durationMs" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(projectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProjectProgress(
        projectId: String,
        name: String? = null,
        description: String? = null,
        status: ProjectStatus? = null,
        currentStage: String? = null,
        qualityScore: Long? = null,
        testPassRate: Long? = null,
        filesCount: Long? = null,
        bugsFixedCount: Long? = null,
        architectureSummary: String? = null,
        requirementsSummary: String? = null,
        documentationMarkdown: String? = null,
        reviewSummary: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/projects/$projectId"
        return try {
            val updates = buildMap<String, Any> {
                name?.let { put("name", it.trim().take(120).ifBlank { "AI Project" }) }
                description?.let { put("description", it.trim().take(1000)) }
                status?.let { put("status", it.name) }
                currentStage?.let { put("currentStage", it.trim().take(80).ifBlank { "Orchestrator" }) }
                qualityScore?.let { put("qualityScore", it.coerceIn(0L, 100L)) }
                testPassRate?.let { put("testPassRate", it.coerceIn(0L, 100L)) }
                filesCount?.let { put("filesCount", it.coerceIn(0L, 500L)) }
                bugsFixedCount?.let { put("bugsFixedCount", it.coerceIn(0L, 500L)) }
                architectureSummary?.let { put("architectureSummary", it.take(8000)) }
                requirementsSummary?.let { put("requirementsSummary", it.take(8000)) }
                documentationMarkdown?.let { put("documentationMarkdown", it.take(16000)) }
                reviewSummary?.let { put("reviewSummary", it.take(8000)) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/projects/$projectId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SUBCOLLECTION STREAMS ---
    fun observeProjectFiles(userId: String, projectId: String): Flow<List<ProjectFile>> =
        db.collection("users").document(userId)
            .collection("projects").document(projectId)
            .collection("files")
            .orderBy("path", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ProjectFile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeRequirements(userId: String, projectId: String): Flow<List<RequirementItem>> =
        db.collection("users").document(userId)
            .collection("projects").document(projectId)
            .collection("requirements")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(RequirementItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeAgentTasks(userId: String, projectId: String): Flow<List<AgentTask>> =
        db.collection("users").document(userId)
            .collection("projects").document(projectId)
            .collection("agentTasks")
            .orderBy("stageOrder", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AgentTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeAgentLogs(userId: String, projectId: String): Flow<List<AgentExecutionLog>> =
        db.collection("users").document(userId)
            .collection("projects").document(projectId)
            .collection("agentLogs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AgentExecutionLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeExecutionLogs(userId: String, projectId: String): Flow<List<CodeExecutionLog>> =
        db.collection("users").document(userId)
            .collection("projects").document(projectId)
            .collection("executionLogs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CodeExecutionLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeDebugHistory(userId: String, projectId: String): Flow<List<DebuggingRecord>> =
        db.collection("users").document(userId)
            .collection("projects").document(projectId)
            .collection("debugHistory")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(DebuggingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeTestResults(userId: String, projectId: String): Flow<List<TestResultRecord>> =
        db.collection("users").document(userId)
            .collection("projects").document(projectId)
            .collection("testResults")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TestResultRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeProjectVersions(userId: String, projectId: String): Flow<List<ProjectVersion>> =
        db.collection("users").document(userId)
            .collection("projects").document(projectId)
            .collection("versions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ProjectVersion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    // --- SUBCOLLECTION MUTATIONS ---
    suspend fun upsertProjectFile(
        projectId: String,
        existingFileId: String? = null,
        path: String,
        name: String,
        language: String,
        content: String,
        agentAuthor: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val fileId = existingFileId?.takeIf { it.isNotBlank() } ?: sanitizeId("file_${path}")
        val docPath = "users/$uid/projects/$projectId/files/$fileId"
        return try {
            val safePath = path.trim().take(300).ifBlank { "src/main.py" }
            val safeName = name.trim().take(120).ifBlank { safePath.substringAfterLast('/') }
            val safeLang = language.trim().take(40).ifBlank { "text" }
            val safeContent = content.take(120000)
            val safeAuthor = agentAuthor.trim().take(80).ifBlank { "Code Generation Agent" }
            val sizeBytes = safeContent.toByteArray().size.toLong().coerceIn(0L, 500000L)

            val docRef = db.document(docPath)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "path" to safePath,
                        "name" to safeName,
                        "language" to safeLang,
                        "content" to safeContent,
                        "agentAuthor" to safeAuthor,
                        "sizeBytes" to sizeBytes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "projectId" to projectId,
                        "path" to safePath,
                        "name" to safeName,
                        "language" to safeLang,
                        "content" to safeContent,
                        "agentAuthor" to safeAuthor,
                        "sizeBytes" to sizeBytes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(fileId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addRequirement(
        projectId: String,
        category: String,
        title: String,
        description: String,
        priority: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val reqId = "req_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/$uid/projects/$projectId/requirements/$reqId"
        return try {
            val safeCat = if (category in listOf("FUNCTIONAL", "NON_FUNCTIONAL", "SECURITY", "API", "DATABASE")) {
                category
            } else "FUNCTIONAL"
            val safePriority = if (priority in listOf("HIGH", "MEDIUM", "LOW")) priority else "MEDIUM"
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "category" to safeCat,
                    "title" to title.trim().take(200).ifBlank { "Requirement" },
                    "description" to description.trim().take(2000).ifBlank { "System specification" },
                    "priority" to safePriority,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAgentTask(
        projectId: String,
        role: AgentRole,
        status: AgentStatus,
        summary: String,
        outputPreview: String,
        durationMs: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val taskId = sanitizeId(role.id)
        val path = "users/$uid/projects/$projectId/agentTasks/$taskId"
        return try {
            val docRef = db.document(path)
            val safeSummary = summary.take(2000)
            val safePreview = outputPreview.take(4000)
            val safeDuration = durationMs.coerceIn(0L, 600000L)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "status" to status.name,
                        "summary" to safeSummary,
                        "outputPreview" to safePreview,
                        "durationMs" to safeDuration,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "projectId" to projectId,
                        "agentId" to role.id,
                        "agentName" to role.displayName,
                        "stageOrder" to role.stageOrder,
                        "status" to status.name,
                        "summary" to safeSummary,
                        "outputPreview" to safePreview,
                        "durationMs" to safeDuration,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendAgentLog(
        projectId: String,
        agentName: String,
        level: String,
        message: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val logId = "log_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "users/$uid/projects/$projectId/agentLogs/$logId"
        return try {
            val safeLevel = if (level in listOf("INFO", "WARN", "ERROR", "SUCCESS")) level else "INFO"
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "agentName" to agentName.trim().take(80).ifBlank { "Orchestrator" },
                    "level" to safeLevel,
                    "message" to message.trim().take(2000).ifBlank { "Event recorded" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendCodeExecutionLog(
        projectId: String,
        command: String,
        stdout: String,
        stderr: String,
        exitCode: Long,
        durationMs: Long,
        memoryMb: Long,
        status: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val execId = "exec_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "users/$uid/projects/$projectId/executionLogs/$execId"
        return try {
            val safeStatus = if (status in listOf("PASSED", "FAILED")) status else "PASSED"
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "command" to command.trim().take(300).ifBlank { "sandbox run" },
                    "stdout" to stdout.take(20000),
                    "stderr" to stderr.take(20000),
                    "exitCode" to exitCode.coerceIn(-1000L, 1000L),
                    "durationMs" to durationMs.coerceIn(0L, 600000L),
                    "memoryMb" to memoryMb.coerceIn(0L, 16384L),
                    "status" to safeStatus,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendDebugRecord(
        projectId: String,
        filePath: String,
        errorSummary: String,
        rootCause: String,
        fixDescription: String,
        resolved: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val dbgId = "dbg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "users/$uid/projects/$projectId/debugHistory/$dbgId"
        return try {
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "filePath" to filePath.trim().take(300).ifBlank { "src/main.py" },
                    "errorSummary" to errorSummary.trim().take(2000).ifBlank { "Diagnostic warning" },
                    "rootCause" to rootCause.trim().take(4000).ifBlank { "Static validation issue" },
                    "fixDescription" to fixDescription.trim().take(4000).ifBlank { "Applied repair patch" },
                    "resolved" to resolved,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendTestResult(
        projectId: String,
        suiteName: String,
        testName: String,
        status: String,
        durationMs: Long,
        details: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val testId = "tst_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "users/$uid/projects/$projectId/testResults/$testId"
        return try {
            val safeStatus = if (status in listOf("PASSED", "FAILED", "SKIPPED")) status else "PASSED"
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "suiteName" to suiteName.trim().take(120).ifBlank { "tests/test_suite.py" },
                    "testName" to testName.trim().take(200).ifBlank { "test_case" },
                    "status" to safeStatus,
                    "durationMs" to durationMs.coerceIn(0L, 600000L),
                    "details" to details.take(2000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createProjectVersion(
        projectId: String,
        versionLabel: String,
        commitMessage: String,
        fileCount: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val verId = "ver_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "users/$uid/projects/$projectId/versions/$verId"
        return try {
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "versionLabel" to versionLabel.trim().take(40).ifBlank { "v1.0.0" },
                    "commitMessage" to commitMessage.trim().take(500).ifBlank { "Checkpoint snapshot" },
                    "fileCount" to fileCount.coerceIn(0L, 500L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
