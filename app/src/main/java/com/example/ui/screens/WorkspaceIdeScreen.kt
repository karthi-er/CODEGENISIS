package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AgentExecutionLog
import com.example.data.model.CodeExecutionLog
import com.example.data.model.ProjectFile
import com.example.data.model.ProjectRecord
import com.example.data.model.TestResultRecord
import com.example.ui.components.CodeSyntaxEditor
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

@Composable
fun WorkspaceIdeScreen(
    activeProject: ProjectRecord?,
    files: List<ProjectFile>,
    selectedFileId: String?,
    agentLogs: List<AgentExecutionLog>,
    executionLogs: List<CodeExecutionLog>,
    testResults: List<TestResultRecord>,
    isActionRunning: Boolean,
    onSelectFile: (String) -> Unit,
    onSaveFile: (ProjectFile, String) -> Unit,
    onRunSandbox: () -> Unit,
    onDebugFile: (ProjectFile, String) -> Unit,
    onRunTests: () -> Unit,
    onExportZip: (android.content.Context, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeFile = files.firstOrNull { it.id == selectedFileId } ?: files.firstOrNull()
    var isEditing by remember { mutableStateOf(false) }
    var draftContent by remember(activeFile?.id, activeFile?.content) {
        mutableStateOf(activeFile?.content.orEmpty())
    }
    var compactTab by remember { mutableIntStateOf(1) } // 0=Explorer, 1=Editor, 2=Agent, 3=Console

    LaunchedEffect(activeFile?.id) {
        isEditing = false
    }

    if (activeProject == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text("No Active Workspace", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Create a project in Engineer Studio or select one from Dashboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize().padding(12.dp)) {
        // IDE Toolbar: Project Title + Real Action Buttons (Run, Debug, Test, Export ZIP)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DeepSlateNavy,
            border = BorderStroke(1.dp, BorderNavy),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeProject.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "${files.size} files • ${activeProject.techStack}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                    if (isActionRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = ElectricCyan,
                            strokeWidth = 2.dp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRunSandbox,
                        enabled = !isActionRunning && files.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSuccess,
                            contentColor = MidnightNavy
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ide_run_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Run", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = {
                            if (activeFile != null) {
                                val latestErr = executionLogs.firstOrNull()?.stderr.orEmpty()
                                onDebugFile(activeFile, latestErr)
                            }
                        },
                        enabled = !isActionRunning && activeFile != null,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AmberWarning),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ide_debug_button")
                    ) {
                        Icon(Icons.Filled.BugReport, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Debug", color = AmberWarning, style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onRunTests,
                        enabled = !isActionRunning && files.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ElectricCyan),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ide_test_button")
                    ) {
                        Icon(Icons.Filled.Science, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Test", color = ElectricCyan, style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = { onExportZip(context, activeProject.name) },
                        enabled = files.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CobaltBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ide_export_zip_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = CobaltBlue, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export ZIP", color = CobaltBlue, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Adaptive Workspace Panes
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isExpanded = maxWidth >= 820.dp
            if (isExpanded) {
                // Multi-panel IDE for tablets / foldables
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExplorerPanel(
                            files = files,
                            activeFileId = activeFile?.id,
                            onSelectFile = onSelectFile,
                            modifier = Modifier.weight(0.24f).fillMaxHeight()
                        )
                        EditorPanel(
                            activeFile = activeFile,
                            isEditing = isEditing,
                            draftContent = draftContent,
                            onToggleEdit = {
                                if (isEditing && activeFile != null) {
                                    onSaveFile(activeFile, draftContent)
                                }
                                isEditing = !isEditing
                            },
                            onDraftChange = { draftContent = it },
                            modifier = Modifier.weight(0.48f).fillMaxHeight()
                        )
                        AgentActivityPanel(
                            agentLogs = agentLogs,
                            modifier = Modifier.weight(0.28f).fillMaxHeight()
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ConsolePanel(
                        executionLogs = executionLogs,
                        testResults = testResults,
                        modifier = Modifier.height(190.dp).fillMaxWidth()
                    )
                }
            } else {
                // Compact tabbed IDE for mobile portrait
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Explorer (${files.size})", "Editor", "Agent Logs", "Console").forEachIndexed { idx, title ->
                            FilterChip(
                                selected = compactTab == idx,
                                onClick = { compactTab = idx },
                                label = { Text(title, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = ElectricCyan,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    when (compactTab) {
                        0 -> ExplorerPanel(
                            files = files,
                            activeFileId = activeFile?.id,
                            onSelectFile = {
                                onSelectFile(it)
                                compactTab = 1
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        1 -> EditorPanel(
                            activeFile = activeFile,
                            isEditing = isEditing,
                            draftContent = draftContent,
                            onToggleEdit = {
                                if (isEditing && activeFile != null) {
                                    onSaveFile(activeFile, draftContent)
                                }
                                isEditing = !isEditing
                            },
                            onDraftChange = { draftContent = it },
                            modifier = Modifier.fillMaxSize()
                        )
                        2 -> AgentActivityPanel(
                            agentLogs = agentLogs,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> ConsolePanel(
                            executionLogs = executionLogs,
                            testResults = testResults,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExplorerPanel(
    files: List<ProjectFile>,
    activeFileId: String?,
    onSelectFile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = DeepSlateNavy,
        border = BorderStroke(1.dp, BorderNavy)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("PROJECT EXPLORER", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(files, key = { it.id }) { file ->
                    val selected = file.id == activeFileId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ElectricCyan.copy(alpha = 0.14f) else SurfaceNavy,
                        border = BorderStroke(1.dp, if (selected) ElectricCyan.copy(alpha = 0.5f) else BorderNavy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectFile(file.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Description,
                                contentDescription = null,
                                tint = if (selected) ElectricCyan else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.path,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ElectricCyan else TextPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${file.language} • ${file.agentAuthor}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorPanel(
    activeFile: ProjectFile?,
    isEditing: Boolean,
    draftContent: String,
    onToggleEdit: () -> Unit,
    onDraftChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = DeepSlateNavy,
        border = BorderStroke(1.dp, BorderNavy)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeFile?.path ?: "Select a file",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        maxLines = 1
                    )
                    if (activeFile != null) {
                        Text(
                            text = "${activeFile.language.uppercase()} • ${activeFile.sizeBytes} bytes",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                if (activeFile != null) {
                    OutlinedButton(
                        onClick = onToggleEdit,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isEditing) EmeraldSuccess else BorderNavy),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("editor_toggle_save_button")
                    ) {
                        Icon(
                            imageVector = if (isEditing) Icons.Filled.Check else Icons.Filled.Edit,
                            contentDescription = null,
                            tint = if (isEditing) EmeraldSuccess else ElectricCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isEditing) "Save" else "Edit",
                            color = if (isEditing) EmeraldSuccess else ElectricCyan,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (activeFile != null) {
                CodeSyntaxEditor(
                    content = draftContent,
                    isEditable = isEditing,
                    onContentChange = onDraftChange,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No file selected", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun AgentActivityPanel(
    agentLogs: List<AgentExecutionLog>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = DeepSlateNavy,
        border = BorderStroke(1.dp, BorderNavy)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("AGENT ACTIVITY", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(agentLogs, key = { it.id }) { log ->
                    val lvlColor = when (log.level) {
                        "SUCCESS" -> EmeraldSuccess
                        "WARN" -> AmberWarning
                        "ERROR" -> CoralError
                        else -> ElectricCyan
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceNavy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "[${log.level}] ${log.agentName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = lvlColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = log.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsolePanel(
    executionLogs: List<CodeExecutionLog>,
    testResults: List<TestResultRecord>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MidnightNavy,
        border = BorderStroke(1.dp, BorderNavy)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Terminal, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                Text("SANDBOX TERMINAL & TEST OUTPUT", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(executionLogs, key = { it.id }) { exec ->
                    val ok = exec.exitCode == 0L
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DeepSlateNavy,
                        border = BorderStroke(1.dp, if (ok) EmeraldSuccess.copy(alpha = 0.3f) else CoralError.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "$ ${exec.command}  [exit=${exec.exitCode}, ${exec.durationMs}ms, ${exec.memoryMb}MB]",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ok) EmeraldSuccess else CoralError
                            )
                            if (exec.stdout.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = exec.stdout,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = TextPrimary
                                )
                            }
                            if (exec.stderr.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "ERR: ${exec.stderr}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = CoralError
                                )
                            }
                        }
                    }
                }
                items(testResults, key = { it.id }) { tr ->
                    val passed = tr.status == "PASSED"
                    Text(
                        text = "${if (passed) "PASS" else "FAIL"} ${tr.suiteName}::${tr.testName} (${tr.durationMs}ms) — ${tr.details}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (passed) EmeraldSuccess else CoralError
                    )
                }
            }
        }
    }
}
