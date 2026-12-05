package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ProjectStatus(val label: String) {
    QUEUED("Queued"),
    RUNNING("Running"),
    AWAITING_APPROVAL("Awaiting Approval"),
    COMPLETED("Completed"),
    FAILED("Failed");

    companion object {
        fun fromRaw(raw: String): ProjectStatus =
            entries.firstOrNull { it.name == raw } ?: QUEUED
    }
}

enum class AgentStatus(val label: String) {
    PENDING("Pending"),
    RUNNING("Running"),
    AWAITING_APPROVAL("Awaiting Approval"),
    COMPLETED("Completed"),
    FAILED("Failed");

    companion object {
        fun fromRaw(raw: String): AgentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AgentRole(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val stageOrder: Long,
    val description: String
) {
    REQUIREMENT_ANALYST(
        id = "req_analyst",
        displayName = "Requirement Analyst",
        shortLabel = "Analyst",
        stageOrder = 1L,
        description = "Extracts functional, non-functional & security specifications"
    ),
    SOFTWARE_ARCHITECT(
        id = "architect",
        displayName = "Software Architect",
        shortLabel = "Architect",
        stageOrder = 2L,
        description = "Designs system topology, schemas, APIs & folder structure"
    ),
    CODE_GENERATOR(
        id = "code_gen",
        displayName = "Code Generation Agent",
        shortLabel = "CodeGen",
        stageOrder = 3L,
        description = "Synthesizes FastAPI backend, React/TS frontend & DB models"
    ),
    CODE_EXECUTOR(
        id = "code_exec",
        displayName = "Code Execution Agent",
        shortLabel = "Sandbox",
        stageOrder = 4L,
        description = "Validates syntax, dependencies & isolated runtime trace"
    ),
    DEBUGGER(
        id = "debugger",
        displayName = "AI Debugging Agent",
        shortLabel = "Debugger",
        stageOrder = 5L,
        description = "Analyzes stack traces, root causes & applies patches"
    ),
    TESTING_AGENT(
        id = "tester",
        displayName = "Testing Agent",
        shortLabel = "Tester",
        stageOrder = 6L,
        description = "Generates Pytest/unit suites & verifies assertions"
    ),
    CODE_REVIEWER(
        id = "reviewer",
        displayName = "Code Review Agent",
        shortLabel = "Reviewer",
        stageOrder = 7L,
        description = "Audits security, duplication & maintainability score"
    ),
    DOCUMENTATION_AGENT(
        id = "docs_agent",
        displayName = "Documentation Agent",
        shortLabel = "Docs",
        stageOrder = 8L,
        description = "Generates README, API reference & architecture manual"
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val preferredModel: String = "gemini-4-hydrogen",
    val sandboxTimeoutSec: Long = 30L,
    val sandboxMemoryMb: Long = 512L,
    val requireApprovalGate: Boolean = false,
    val autoDebugEnabled: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val prompt: String = "",
    val techStack: String = "FastAPI, PostgreSQL, React, TypeScript",
    val status: String = ProjectStatus.QUEUED.name,
    val currentStage: String = "Requirement Analyst",
    val qualityScore: Long = 0L,
    val testPassRate: Long = 0L,
    val filesCount: Long = 0L,
    val bugsFixedCount: Long = 0L,
    val architectureSummary: String = "",
    val requirementsSummary: String = "",
    val documentationMarkdown: String = "",
    val reviewSummary: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectFile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val path: String = "",
    val name: String = "",
    val language: String = "python",
    val content: String = "",
    val agentAuthor: String = "Code Generation Agent",
    val sizeBytes: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RequirementItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val category: String = "FUNCTIONAL",
    val title: String = "",
    val description: String = "",
    val priority: String = "HIGH",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgentTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val agentId: String = "",
    val agentName: String = "",
    val stageOrder: Long = 1L,
    val status: String = AgentStatus.PENDING.name,
    val summary: String = "",
    val outputPreview: String = "",
    val durationMs: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgentExecutionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val agentName: String = "",
    val level: String = "INFO",
    val message: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CodeExecutionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val command: String = "",
    val stdout: String = "",
    val stderr: String = "",
    val exitCode: Long = 0L,
    val durationMs: Long = 0L,
    val memoryMb: Long = 0L,
    val status: String = "PASSED",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DebuggingRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val filePath: String = "",
    val errorSummary: String = "",
    val rootCause: String = "",
    val fixDescription: String = "",
    val resolved: Boolean = true,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestResultRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val suiteName: String = "",
    val testName: String = "",
    val status: String = "PASSED",
    val durationMs: Long = 0L,
    val details: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectVersion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val versionLabel: String = "",
    val commitMessage: String = "",
    val fileCount: Long = 0L,
    val createdAt: Timestamp? = null
)
