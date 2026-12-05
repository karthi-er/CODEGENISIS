package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AgentExecutionLog
import com.example.data.model.AgentTask
import com.example.data.model.DebuggingRecord
import com.example.data.model.ProjectFile
import com.example.data.model.ProjectRecord
import com.example.data.model.ProjectVersion
import com.example.data.model.RequirementItem
import com.example.data.model.TestResultRecord
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.ui.components.NeuralAgentPipeline3D
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CoralError
import com.example.ui.theme.DeepSlateNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CentersHubScreen(
    activeProject: ProjectRecord?,
    projectsState: UiState<List<ProjectRecord>>,
    files: List<ProjectFile>,
    requirements: List<RequirementItem>,
    debugHistory: List<DebuggingRecord>,
    testResults: List<TestResultRecord>,
    agentTasks: List<AgentTask>,
    agentLogs: List<AgentExecutionLog>,
    versions: List<ProjectVersion>,
    onDebugPrimaryFile: (ProjectFile) -> Unit,
    onRunTests: () -> Unit,
    onSelectProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // 0=Debugging, 1=Testing, 2=Agent Monitor, 3=History & Specs
    var selectedCenter by remember { mutableIntStateOf(0) }
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text("ENGINEERING CENTERS", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        Text(
            text = activeProject?.name ?: "Select a project",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Debug Center", "Testing Center", "Agent Monitor", "History & Docs").forEachIndexed { i, title ->
                FilterChip(
                    selected = selectedCenter == i,
                    onClick = { selectedCenter = i },
                    label = { Text(title, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                        selectedLabelColor = ElectricCyan,
                        labelColor = TextSecondary
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedCenter) {
                0 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AI DEBUGGING HISTORY", style = MaterialTheme.typography.labelMedium, color = AmberWarning)
                            val targetFile = files.firstOrNull()
                            if (targetFile != null) {
                                OutlinedButton(
                                    onClick = { onDebugPrimaryFile(targetFile) },
                                    border = BorderStroke(1.dp, AmberWarning)
                                ) {
                                    Icon(Icons.Filled.BugReport, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Audit ${targetFile.name}", color = AmberWarning)
                                }
                            }
                        }
                    }
                    if (debugHistory.isEmpty()) {
                        item { EmptyCenterCard("No debugging patches recorded yet.") }
                    } else {
                        items(debugHistory, key = { it.id }) { dbg ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = DeepSlateNavy,
                                border = BorderStroke(1.dp, BorderNavy),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(dbg.filePath, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Issue: ${dbg.errorSummary}", style = MaterialTheme.typography.bodySmall, color = CoralError)
                                    Text("Root Cause: ${dbg.rootCause}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("Fix: ${dbg.fixDescription}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val passed = testResults.count { it.status == "PASSED" }
                            Text(
                                "AUTOMATED TEST SUITE ($passed/${testResults.size} PASSED)",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldSuccess
                            )
                            Button(
                                onClick = onRunTests,
                                enabled = files.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MidnightNavy)
                            ) {
                                Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Run Suite")
                            }
                        }
                    }
                    if (testResults.isEmpty()) {
                        item { EmptyCenterCard("No test executions yet. Run Testing Agent above.") }
                    } else {
                        items(testResults, key = { it.id }) { tr ->
                            val ok = tr.status == "PASSED"
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = DeepSlateNavy,
                                border = BorderStroke(1.dp, if (ok) EmeraldSuccess.copy(alpha = 0.4f) else CoralError),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = tr.status,
                                        tint = if (ok) EmeraldSuccess else CoralError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${tr.suiteName} :: ${tr.testName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(tr.details, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Text("${tr.durationMs}ms", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        NeuralAgentPipeline3D(tasks = agentTasks)
                    }
                    items(agentLogs, key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DeepSlateNavy,
                            border = BorderStroke(1.dp, BorderNavy),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${log.agentName} • ${log.level}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                Text(log.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }

                else -> {
                    if (activeProject != null && activeProject.reviewSummary.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceNavy,
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("CODE REVIEW & SECURITY AUDIT", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(activeProject.reviewSummary, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                    }
                    if (requirements.isNotEmpty()) {
                        item {
                            Text("REQUIREMENTS (${requirements.size})", style = MaterialTheme.typography.labelMedium, color = CobaltBlue)
                        }
                        items(requirements, key = { it.id }) { req ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DeepSlateNavy,
                                border = BorderStroke(1.dp, BorderNavy),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("[${req.priority}] ${req.category} — ${req.title}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                                    Text(req.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                    if (versions.isNotEmpty()) {
                        item {
                            Text("PROJECT VERSIONS", style = MaterialTheme.typography.labelMedium, color = EmeraldSuccess)
                        }
                        items(versions, key = { it.id }) { ver ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DeepSlateNavy,
                                border = BorderStroke(1.dp, BorderNavy),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${ver.versionLabel} (${ver.fileCount} files)", style = MaterialTheme.typography.labelMedium, color = EmeraldSuccess)
                                    Text(ver.commitMessage, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                    }
                    item {
                        Text("ALL PROJECTS (${projects.size})", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    }
                    items(projects, key = { it.id }) { proj ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DeepSlateNavy,
                            border = BorderStroke(1.dp, if (proj.id == activeProject?.id) ElectricCyan else BorderNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectProject(proj.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(proj.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${proj.status} • ${proj.filesCount} files", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                IconButton(onClick = { onDeleteProject(proj.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete project", tint = CoralError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCenterCard(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DeepSlateNavy,
        border = BorderStroke(1.dp, BorderNavy),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
fun SettingsScreen(
    userEmail: String,
    userName: String,
    settings: UserSettings,
    onSaveSettings: (
        preferredModel: String,
        timeoutSec: Long,
        memoryMb: Long,
        requireApprovalGate: Boolean,
        autoDebugEnabled: Boolean
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var model by remember(settings.preferredModel) { mutableStateOf(settings.preferredModel) }
    var timeoutSec by remember(settings.sandboxTimeoutSec) { mutableLongStateOf(settings.sandboxTimeoutSec) }
    var memoryMb by remember(settings.sandboxMemoryMb) { mutableLongStateOf(settings.sandboxMemoryMb) }
    var approvalGate by remember(settings.requireApprovalGate) { mutableStateOf(settings.requireApprovalGate) }
    var autoDebug by remember(settings.autoDebugEnabled) { mutableStateOf(settings.autoDebugEnabled) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("WORKSPACE SETTINGS", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
            Text("AI Engine & Sandbox Limits", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = DeepSlateNavy,
                border = BorderStroke(1.dp, BorderNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(userName.ifBlank { "Signed-In Engineer" }, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(userEmail.ifBlank { "Google Account" }, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, CoralError),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CoralError, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign out", color = CoralError)
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = DeepSlateNavy,
                border = BorderStroke(1.dp, BorderNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("PRIMARY AI MODEL", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = model == "gemini-4-hydrogen",
                            onClick = { model = "gemini-4-hydrogen" },
                            label = { Text("Gemini Hydrogen (Balanced)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                selectedLabelColor = ElectricCyan
                            )
                        )
                        FilterChip(
                            selected = model == "gemini-3.5-flash-lite",
                            onClick = { model = "gemini-3.5-flash-lite" },
                            label = { Text("Flash-Lite (Fast)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                selectedLabelColor = ElectricCyan
                            )
                        )
                    }

                    Text("Sandbox Execution Timeout: ${timeoutSec}s", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Slider(
                        value = timeoutSec.toFloat(),
                        onValueChange = { timeoutSec = it.toLong() },
                        valueRange = 10f..90f,
                        colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
                    )

                    Text("Sandbox Memory Limit: ${memoryMb} MB", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Slider(
                        value = memoryMb.toFloat(),
                        onValueChange = { memoryMb = it.toLong() },
                        valueRange = 128f..2048f,
                        colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Architecture Approval Gate", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Pause before code generation for manual approval", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = approvalGate,
                            onCheckedChange = { approvalGate = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = MidnightNavy, checkedTrackColor = ElectricCyan)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Autonomous AI Debugging", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Automatically repair detected syntax or runtime errors", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = autoDebug,
                            onCheckedChange = { autoDebug = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = MidnightNavy, checkedTrackColor = ElectricCyan)
                        )
                    }

                    Button(
                        onClick = { onSaveSettings(model, timeoutSec, memoryMb, approvalGate, autoDebug) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MidnightNavy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_settings_button")
                    ) {
                        Text("Save Preferences", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
