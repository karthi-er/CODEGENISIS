package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AgentRole
import com.example.data.model.AgentStatus
import com.example.data.model.AgentTask
import com.example.data.model.ProjectRecord
import com.example.data.model.ProjectStatus
import com.example.ui.components.NeuralAgentPipeline3D
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CoralError
import com.example.ui.theme.DeepSlateNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class BlueprintPreset(
    val title: String,
    val stack: String,
    val prompt: String
)

private val PRESETS = listOf(
    BlueprintPreset(
        title = "Student Management",
        stack = "FastAPI, PostgreSQL, React, TypeScript",
        prompt = "Build a student management system with JWT authentication, student registration, attendance tracking, marks management, and an admin analytics dashboard."
    ),
    BlueprintPreset(
        title = "FinTech Ledger API",
        stack = "FastAPI, SQLAlchemy, React, Tailwind",
        prompt = "Build a multi-currency expense and invoice ledger system with role-based access, budget alerts, CSV export, and audit trails."
    ),
    BlueprintPreset(
        title = "Clinic Portal",
        stack = "FastAPI, PostgreSQL, TypeScript, Docker",
        prompt = "Build a healthcare clinic appointment and prescription management portal with doctor schedules, patient records, and notification endpoints."
    )
)

private val STACK_OPTIONS = listOf(
    "FastAPI, PostgreSQL, React, TypeScript",
    "Python, FastAPI, SQLAlchemy, Docker",
    "TypeScript, Express, React, PostgreSQL",
    "FastAPI, LangGraph, React, Tailwind"
)

@Composable
fun EngineerStudioScreen(
    activeProject: ProjectRecord?,
    agentTasks: List<AgentTask>,
    liveAgentStream: Pair<AgentRole, String>?,
    isActionRunning: Boolean,
    onStartBuild: (name: String, prompt: String, stack: String) -> Unit,
    onApproveGate: () -> Unit,
    onCancelGate: () -> Unit,
    onOpenWorkspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    var projectName by remember { mutableStateOf("") }
    var promptText by remember { mutableStateOf("") }
    var selectedStack by remember { mutableStateOf(STACK_OPTIONS.first()) }
    var selectedRole by remember { mutableStateOf<AgentRole?>(null) }

    val completedCount = agentTasks.count { it.status == AgentStatus.COMPLETED.name }
    val progress = if (agentTasks.isEmpty()) 0f else completedCount / 8f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "AI SOFTWARE ENGINEER STUDIO",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan
            )
            Text(
                text = "Describe your software in natural language",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        }

        // Blueprint Presets
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PRESETS.forEach { preset ->
                    FilterChip(
                        selected = promptText == preset.prompt,
                        onClick = {
                            projectName = preset.title
                            promptText = preset.prompt
                            selectedStack = preset.stack
                        },
                        label = { Text(preset.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                            selectedLabelColor = ElectricCyan,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = promptText == preset.prompt,
                            borderColor = BorderNavy,
                            selectedBorderColor = ElectricCyan
                        )
                    )
                }
            }
        }

        // Composer Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = DeepSlateNavy,
                border = BorderStroke(1.dp, BorderNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = projectName,
                        onValueChange = { projectName = it },
                        label = { Text("Project Name (Optional)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = BorderNavy,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = ElectricCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("engineer_project_name_input")
                    )

                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        label = { Text("Application Requirements Prompt") },
                        placeholder = { Text("Describe features, roles, APIs, database entities, and UI...") },
                        minLines = 3,
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = BorderNavy,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = ElectricCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("engineer_prompt_input")
                    )

                    Text(
                        text = "Target Architecture Stack",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        STACK_OPTIONS.forEach { stack ->
                            FilterChip(
                                selected = selectedStack == stack,
                                onClick = { selectedStack = stack },
                                label = { Text(stack, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CobaltBlue.copy(alpha = 0.25f),
                                    selectedLabelColor = ElectricCyan,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Button(
                        onClick = { onStartBuild(projectName, promptText, selectedStack) },
                        enabled = !isActionRunning && promptText.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("start_autonomous_build_button")
                    ) {
                        if (isActionRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MidnightNavy,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Agents Orchestrating...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Launch 8-Agent Build", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Human-in-the-loop Approval Gate Banner
        if (activeProject?.status == ProjectStatus.AWAITING_APPROVAL.name) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AmberWarning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberWarning),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "APPROVAL GATE: ARCHITECTURE READY",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberWarning
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = activeProject.architectureSummary.take(360),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onApproveGate,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldSuccess,
                                    contentColor = MidnightNavy
                                ),
                                modifier = Modifier.testTag("approve_gate_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Approve & Generate Code")
                            }
                            OutlinedButton(onClick = onCancelGate) {
                                Text("Cancel", color = CoralError)
                            }
                        }
                    }
                }
            }
        }

        // Live 3D Topology + Progress Bar
        if (activeProject != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceNavy,
                    border = BorderStroke(1.dp, BorderNavy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeProject.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Stage: ${activeProject.currentStage}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ElectricCyan
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenWorkspace,
                                border = BorderStroke(1.dp, ElectricCyan),
                                modifier = Modifier.testTag("open_ide_from_studio_button")
                            ) {
                                Icon(Icons.Filled.Code, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open IDE", color = ElectricCyan)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = ElectricCyan,
                            trackColor = BorderNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                        )
                    }
                }
            }

            item {
                NeuralAgentPipeline3D(
                    tasks = agentTasks,
                    selectedAgentId = selectedRole?.id,
                    onSelectAgent = { selectedRole = it }
                )
            }

            // Live Gemini Stream Window
            item {
                AnimatedVisibility(visible = liveAgentStream != null) {
                    val stream = liveAgentStream
                    if (stream != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MidnightNavy,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "LIVE STREAM • ${stream.first.displayName.uppercase()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stream.second.takeLast(550),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 8 Agent Task Cards
            items(agentTasks, key = { it.id }) { task ->
                val status = AgentStatus.fromRaw(task.status)
                val (icon, tint) = when (status) {
                    AgentStatus.COMPLETED -> Icons.Filled.CheckCircle to EmeraldSuccess
                    AgentStatus.RUNNING -> Icons.Filled.HourglassTop to ElectricCyan
                    AgentStatus.AWAITING_APPROVAL -> Icons.Filled.HourglassTop to AmberWarning
                    AgentStatus.FAILED -> Icons.Filled.Error to CoralError
                    AgentStatus.PENDING -> Icons.Filled.HourglassTop to TextSecondary
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DeepSlateNavy,
                    border = BorderStroke(1.dp, if (status == AgentStatus.RUNNING) ElectricCyan else BorderNavy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(icon, contentDescription = status.label, tint = tint, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${task.stageOrder}. ${task.agentName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = task.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (task.durationMs > 0L) {
                                Text(
                                    text = "${task.durationMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tint
                                )
                            }
                        }
                        if (task.outputPreview.isNotBlank() && selectedRole?.id == task.agentId) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = task.outputPreview.take(450),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }
        }
    }
}
