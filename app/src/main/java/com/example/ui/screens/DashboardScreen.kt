package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AgentRole
import com.example.data.model.AgentTask
import com.example.data.model.ProjectRecord
import com.example.data.model.ProjectStatus
import com.example.data.model.UiState
import com.example.ui.components.HolographicMetricCard3D
import com.example.ui.components.IsometricMetricBar
import com.example.ui.components.IsometricMetricsChart3D
import com.example.ui.components.NeuralAgentPipeline3D
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepSlateNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DashboardScreen(
    projectsState: UiState<List<ProjectRecord>>,
    selectedProjectId: String?,
    agentTasks: List<AgentTask>,
    onQuickBuild: (name: String, prompt: String, stack: String) -> Unit,
    onSelectProject: (String) -> Unit,
    onOpenWorkspace: (String) -> Unit,
    onNavigateToEngineer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var quickPrompt by remember { mutableStateOf("") }
    var inspectedAgent by remember { mutableStateOf<AgentRole?>(null) }

    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val activeProject = projects.firstOrNull { it.id == selectedProjectId } ?: projects.firstOrNull()

    val avgQuality = if (projects.isNotEmpty()) {
        projects.map { it.qualityScore }.average().toInt()
    } else 0
    val avgTests = if (projects.isNotEmpty()) {
        projects.map { it.testPassRate }.average().toInt()
    } else 0
    val totalFiles = projects.sumOf { it.filesCount }
    val totalFixes = projects.sumOf { it.bugsFixedCount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero 3D Command Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_neural_hero),
                    contentDescription = "CodeGenesis command center banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(146.dp)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MidnightNavy.copy(alpha = 0.92f),
                                    MidnightNavy.copy(alpha = 0.55f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CODEGENESIS STUDIO",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                            Text(
                                text = "Autonomous AI Engineer",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = activeProject?.let { "Active: ${it.name} (${it.currentStage})" }
                                    ?: "Ready to synthesize full-stack software",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = onNavigateToEngineer,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = MidnightNavy
                            ),
                            modifier = Modifier.testTag("dashboard_new_project_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 3D Holographic KPI Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HolographicMetricCard3D(
                    title = "Projects",
                    value = "${projects.size}",
                    subtitle = "$totalFiles files synthesized",
                    accentColor = ElectricCyan,
                    tiltDirection = -1f,
                    modifier = Modifier.weight(1f)
                )
                HolographicMetricCard3D(
                    title = "Quality Index",
                    value = if (projects.isEmpty()) "--" else "$avgQuality%",
                    subtitle = "$totalFixes bugs auto-repaired",
                    accentColor = EmeraldSuccess,
                    tiltDirection = 1f,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Interactive 3D Multi-Agent Orbital Pipeline
        item {
            NeuralAgentPipeline3D(
                tasks = agentTasks,
                selectedAgentId = inspectedAgent?.id,
                onSelectAgent = { inspectedAgent = it }
            )
            if (inspectedAgent != null) {
                Spacer(modifier = Modifier.height(8.dp))
                val matchingTask = agentTasks.firstOrNull { it.agentId == inspectedAgent!!.id }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceNavy,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "AGENT ${inspectedAgent!!.stageOrder}: ${inspectedAgent!!.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = matchingTask?.summary?.ifBlank { inspectedAgent!!.description }
                                ?: inspectedAgent!!.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // 3D Isometric Metrics Chart
        item {
            val completedAgents = agentTasks.count { it.status == "COMPLETED" }
            val agentProgress = if (agentTasks.isEmpty()) 0.15f else (completedAgents / 8f).coerceAtLeast(0.1f)
            IsometricMetricsChart3D(
                metrics = listOf(
                    IsometricMetricBar(
                        label = "Quality",
                        valuePercent = (avgQuality / 100f).coerceAtLeast(0.12f),
                        displayValue = "${avgQuality}%",
                        color = ElectricCyan
                    ),
                    IsometricMetricBar(
                        label = "Tests",
                        valuePercent = (avgTests / 100f).coerceAtLeast(0.12f),
                        displayValue = "${avgTests}%",
                        color = EmeraldSuccess
                    ),
                    IsometricMetricBar(
                        label = "Agents",
                        valuePercent = agentProgress,
                        displayValue = "$completedAgents/8",
                        color = CobaltBlue
                    ),
                    IsometricMetricBar(
                        label = "Files",
                        valuePercent = (totalFiles / 25f).coerceIn(0.12f, 1f),
                        displayValue = "$totalFiles",
                        color = IndigoAccent
                    ),
                    IsometricMetricBar(
                        label = "Repairs",
                        valuePercent = ((totalFixes + 1) / 10f).coerceIn(0.15f, 1f),
                        displayValue = "$totalFixes",
                        color = AmberWarning
                    )
                )
            )
        }

        // Quick Natural Language Prompt Launcher
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = DeepSlateNavy,
                border = BorderStroke(1.dp, BorderNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricCyan)
                        Text(
                            text = "Quick Autonomous Prompt",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = quickPrompt,
                        onValueChange = { quickPrompt = it },
                        placeholder = {
                            Text(
                                "e.g. Build a student management system with auth, attendance & marks dashboard",
                                color = TextSecondary
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = BorderNavy,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_prompt_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (quickPrompt.isNotBlank()) {
                                onQuickBuild(
                                    quickPrompt.take(36),
                                    quickPrompt,
                                    "FastAPI, PostgreSQL, React, TypeScript"
                                )
                                quickPrompt = ""
                                onNavigateToEngineer()
                            }
                        },
                        enabled = quickPrompt.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_launch_button")
                    ) {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate Working Software", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Projects List
        item {
            Text(
                text = "RECENT PROJECTS",
                style = MaterialTheme.typography.labelMedium,
                color = CyanGlow
            )
        }

        when (projectsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CoralError.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = projectsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralError,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (projects.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SurfaceNavy,
                            border = BorderStroke(1.dp, BorderNavy),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Filled.Code,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No AI projects yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Describe an application above or open Engineer Studio to watch all 8 AI agents build it end-to-end.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(projects, key = { it.id }) { proj ->
                        val isSelected = proj.id == activeProject?.id
                        val statusColor = when (ProjectStatus.fromRaw(proj.status)) {
                            ProjectStatus.COMPLETED -> EmeraldSuccess
                            ProjectStatus.RUNNING -> ElectricCyan
                            ProjectStatus.AWAITING_APPROVAL -> AmberWarning
                            ProjectStatus.FAILED -> CoralError
                            ProjectStatus.QUEUED -> TextSecondary
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) SurfaceNavy else DeepSlateNavy,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) ElectricCyan.copy(alpha = 0.6f) else BorderNavy
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectProject(proj.id)
                                    onOpenWorkspace(proj.id)
                                }
                                .testTag("project_card_${proj.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = proj.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = statusColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = proj.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = proj.description.ifBlank { proj.prompt },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${proj.filesCount} files • Quality ${proj.qualityScore}% • Tests ${proj.testPassRate}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
