package com.argithupash.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.argithupash.app.data.model.DiffChangeItem
import com.argithupash.app.data.model.DiffStatus
import com.argithupash.app.data.model.GitHubRepo
import com.argithupash.app.data.model.TreeNodeUi
import com.argithupash.app.data.model.WorkflowArtifact
import com.argithupash.app.data.model.WorkflowRun
import com.argithupash.app.ui.components.TreeItemRow
import com.argithupash.app.ui.theme.GhAccentBlue
import com.argithupash.app.ui.theme.GhAccentGreen
import com.argithupash.app.ui.theme.GhAccentOrange
import com.argithupash.app.ui.theme.GhAccentRed
import com.argithupash.app.ui.viewmodel.AppUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoDetailScreen(
    repo: GitHubRepo,
    uiState: AppUiState,
    onBackClick: () -> Unit,
    onRefreshTree: () -> Unit,
    onRefreshWorkflows: () -> Unit,
    onToggleFolder: (String) -> Unit,
    onExpandAll: () -> Unit,
    onCollapseAll: () -> Unit,
    onFileClick: (TreeNodeUi) -> Unit,
    onDismissPreview: () -> Unit,
    onDownloadArtifact: (WorkflowRun) -> Unit,
    onSelectArtifactFromDialog: (WorkflowArtifact) -> Unit,
    onDismissArtifactsDialog: () -> Unit,
    onClearWorkflowBanner: () -> Unit,
    onInspectErrorLog: (WorkflowRun) -> Unit,
    onDismissErrorLogDialog: () -> Unit,
    onFolderSelected: (Uri) -> Unit,
    onRescanFolder: () -> Unit,
    onToggleDiffItem: (String) -> Unit,
    onToggleAllDeleted: (Boolean) -> Unit,
    onCommitMessageChange: (String) -> Unit,
    onPushClick: () -> Unit,
    onOpenRepoSettings: () -> Unit,
    onDismissRepoSettings: () -> Unit,
    onSaveRepoSettings: (newName: String, description: String, isPrivate: Boolean) -> Unit,
    onClearRepoSettingsBanner: () -> Unit,
    onOpenDeleteRepoConfirm: () -> Unit,
    onDismissDeleteRepoConfirm: () -> Unit,
    onConfirmDeleteRepo: () -> Unit
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    val clipboardManager = LocalClipboardManager.current

    // 1. File Preview Dialog
    if (uiState.previewFileName != null) {
        AlertDialog(
            onDismissRequest = onDismissPreview,
            title = {
                Text(
                    text = uiState.previewFileName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                if (uiState.isLoadingFilePreview) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = uiState.previewFileContent ?: "",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissPreview) {
                    Text("Tutup")
                }
            }
        )
    }

    // 2. Multiple Artifacts Selection Dialog
    if (uiState.availableArtifactsDialogRun != null) {
        AlertDialog(
            onDismissRequest = onDismissArtifactsDialog,
            title = {
                Text("Pilih Artifact (${uiState.availableArtifactsList.size})")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.availableArtifactsList.forEach { artifact ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectArtifactFromDialog(artifact) },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    tint = GhAccentGreen
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artifact.name,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = String.format("%.2f MB", artifact.sizeInBytes / (1024.0 * 1024.0)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissArtifactsDialog) {
                    Text("Batal")
                }
            }
        )
    }

    // 3. Workflow Error Log Dialog
    if (uiState.errorLogDialogRun != null) {
        var logTabMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Filtered Errors, 1 = Full Tail

        AlertDialog(
            onDismissRequest = onDismissErrorLogDialog,
            title = {
                Column {
                    Text(
                        text = "Log Workflow #${uiState.errorLogDialogRun.runNumber}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (uiState.errorLogResult != null) {
                        Text(
                            text = "Job: ${uiState.errorLogResult.jobName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                if (uiState.isLoadingErrorLog) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Mengunduh & menyaring log error...")
                        }
                    }
                } else {
                    val res = uiState.errorLogResult
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (res != null && res.failedSteps.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = GhAccentRed.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    res.failedSteps.forEach { step ->
                                        Text(
                                            text = "Gagal pada: $step",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GhAccentRed
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = logTabMode == 0,
                                onClick = { logTabMode = 0 },
                                label = { Text("Ringkasan Error") }
                            )
                            FilterChip(
                                selected = logTabMode == 1,
                                onClick = { logTabMode = 1 },
                                label = { Text("Log Terakhir") }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val displayedLogText = if (logTabMode == 0) {
                            res?.filteredErrorLines ?: ""
                        } else {
                            res?.fullTailLines ?: ""
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState())
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = displayedLogText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    ),
                                    color = if (logTabMode == 0) GhAccentRed else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row {
                    if (!uiState.isLoadingErrorLog && uiState.errorLogResult != null) {
                        TextButton(
                            onClick = {
                                val textToCopy = if (logTabMode == 0) {
                                    uiState.errorLogResult.filteredErrorLines
                                } else {
                                    uiState.errorLogResult.fullTailLines
                                }
                                clipboardManager.setText(AnnotatedString(textToCopy))
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Salin")
                        }
                    }
                    TextButton(onClick = onDismissErrorLogDialog) {
                        Text("Tutup")
                    }
                }
            }
        )
    }

    // 4. Repository Settings Dialog (Rename, Visibility, Description, Delete)
    if (uiState.showRepoSettingsDialog) {
        RepoSettingsDialog(
            repo = repo,
            isUpdating = uiState.isUpdatingRepo,
            errorMessage = uiState.repoSettingsError,
            onDismiss = onDismissRepoSettings,
            onSave = onSaveRepoSettings,
            onRequestDelete = onOpenDeleteRepoConfirm
        )
    }

    // 5. Delete Repository Confirmation Dialog
    if (uiState.showDeleteRepoConfirmDialog) {
        DeleteRepositoryConfirmDialog(
            repo = repo,
            isDeleting = uiState.isDeletingRepo,
            errorMessage = uiState.deleteRepoError,
            onDismiss = onDismissDeleteRepoConfirm,
            onConfirmDelete = onConfirmDeleteRepo
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = repo.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AccountTree,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Branch: ${repo.defaultBranch}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            when (selectedSubTab) {
                                0 -> onRefreshTree()
                                1 -> onRefreshWorkflows()
                                2 -> if (uiState.selectedFolderUri != null) onRescanFolder() else onRefreshTree()
                            }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = onOpenRepoSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Pengaturan Repository"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!uiState.repoSettingsBanner.isNullOrBlank()) {
                Surface(
                    color = GhAccentGreen.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = GhAccentGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.repoSettingsBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = GhAccentGreen,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearRepoSettingsBanner, modifier = Modifier.size(22.dp)) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = GhAccentGreen,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedSubTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    text = { Text("Struktur File") },
                    icon = { Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    text = { Text("Workflow APK") },
                    icon = { Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedSubTab == 2,
                    onClick = { selectedSubTab = 2 },
                    text = { Text("Push Folder") },
                    icon = { Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            when (selectedSubTab) {
                0 -> DirectoryTreeTab(
                    uiState = uiState,
                    onRefreshTree = onRefreshTree,
                    onToggleFolder = onToggleFolder,
                    onExpandAll = onExpandAll,
                    onCollapseAll = onCollapseAll,
                    onFileClick = onFileClick
                )
                1 -> WorkflowListTab(
                    uiState = uiState,
                    onRefreshWorkflows = onRefreshWorkflows,
                    onDownloadArtifact = onDownloadArtifact,
                    onClearBanner = onClearWorkflowBanner,
                    onInspectErrorLog = onInspectErrorLog
                )
                2 -> PushFolderTab(
                    repo = repo,
                    uiState = uiState,
                    onFolderSelected = onFolderSelected,
                    onRescanFolder = onRescanFolder,
                    onToggleDiffItem = onToggleDiffItem,
                    onToggleAllDeleted = onToggleAllDeleted,
                    onCommitMessageChange = onCommitMessageChange,
                    onPushClick = onPushClick
                )
            }
        }
    }
}

@Composable
private fun DirectoryTreeTab(
    uiState: AppUiState,
    onRefreshTree: () -> Unit,
    onToggleFolder: (String) -> Unit,
    onExpandAll: () -> Unit,
    onCollapseAll: () -> Unit,
    onFileClick: (TreeNodeUi) -> Unit
) {
    when {
        uiState.isLoadingTree -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Memuat pohon direktori...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        !uiState.treeError.isNullOrBlank() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = uiState.treeError, color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = onRefreshTree) {
                        Text("Muat Ulang")
                    }
                }
            }
        }

        uiState.treeNodes.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Repository ini masih kosong (belum ada commit).",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        else -> {
            val folderCount = uiState.treeNodes.count { it.isFolder }
            val fileCount = uiState.treeNodes.count { !it.isFolder }

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$folderCount folder • $fileCount file",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = onExpandAll,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.UnfoldMore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Buka Semua", fontSize = 12.sp)
                        }
                        TextButton(
                            onClick = onCollapseAll,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.UnfoldLess, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tutup", fontSize = 12.sp)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    items(
                        items = uiState.visibleTreeNodes,
                        key = { it.fullPath }
                    ) { node ->
                        TreeItemRow(
                            node = node,
                            isCollapsed = uiState.collapsedFolders.contains(node.fullPath),
                            onToggleFolder = onToggleFolder,
                            onFileClick = onFileClick
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkflowListTab(
    uiState: AppUiState,
    onRefreshWorkflows: () -> Unit,
    onDownloadArtifact: (WorkflowRun) -> Unit,
    onClearBanner: () -> Unit,
    onInspectErrorLog: (WorkflowRun) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (!uiState.workflowStatusBanner.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.workflowStatusBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearBanner, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup info",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        when {
            uiState.isLoadingWorkflows -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            !uiState.workflowError.isNullOrBlank() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = uiState.workflowError, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(onClick = onRefreshWorkflows) {
                            Text("Coba Lagi")
                        }
                    }
                }
            }

            uiState.workflowRuns.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada riwayat GitHub Actions workflow di repository ini.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = uiState.workflowRuns, key = { it.id }) { run ->
                        WorkflowRunCard(
                            run = run,
                            isDownloading = uiState.downloadingRunId == run.id,
                            onDownloadClick = { onDownloadArtifact(run) },
                            onInspectErrorClick = { onInspectErrorLog(run) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkflowRunCard(
    run: WorkflowRun,
    isDownloading: Boolean,
    onDownloadClick: () -> Unit,
    onInspectErrorClick: () -> Unit
) {
    val (statusIcon, statusColor, statusLabel) = when {
        run.status != "completed" -> Triple(Icons.Default.HourglassTop, GhAccentOrange, "Berjalan (${run.status})")
        run.conclusion == "success" -> Triple(Icons.Default.CheckCircle, GhAccentGreen, "Sukses")
        run.conclusion == "failure" -> Triple(Icons.Default.Cancel, GhAccentRed, "Gagal")
        else -> Triple(Icons.Default.Cancel, GhAccentOrange, run.conclusion ?: "Selesai")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${run.name ?: "Workflow"} #${run.runNumber}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (!run.headCommit?.message.isNullOrBlank()) {
                        Text(
                            text = run.headCommit!!.message!!.lines().first(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "$statusLabel • Branch: ${run.headBranch ?: "-"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor
                    )
                }
            }

            if (run.status == "completed") {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (run.conclusion == "success") {
                        Button(
                            onClick = onDownloadClick,
                            enabled = !isDownloading,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            if (isDownloading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Memeriksa...")
                            } else {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Download APK", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (run.conclusion == "failure") {
                        OutlinedButton(
                            onClick = onInspectErrorClick,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GhAccentRed)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BugReport,
                                contentDescription = null,
                                tint = GhAccentRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Cek Log Error",
                                color = GhAccentRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PushFolderTab(
    repo: GitHubRepo,
    uiState: AppUiState,
    onFolderSelected: (Uri) -> Unit,
    onRescanFolder: () -> Unit,
    onToggleDiffItem: (String) -> Unit,
    onToggleAllDeleted: (Boolean) -> Unit,
    onCommitMessageChange: (String) -> Unit,
    onPushClick: () -> Unit,
    onOpenRepoSettings: () -> Unit,
    onDismissRepoSettings: () -> Unit,
    onSaveRepoSettings: (newName: String, description: String, isPrivate: Boolean) -> Unit,
    onClearRepoSettingsBanner: () -> Unit,
    onOpenDeleteRepoConfirm: () -> Unit,
    onDismissDeleteRepoConfirm: () -> Unit,
    onConfirmDeleteRepo: () -> Unit
) {
    val context = LocalContext.current

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Some providers don't support persistable permissions; immediate scan still works
            }
            onFolderSelected(uri)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Folder Picker Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Sinkronisasi Folder Lokal → ${repo.name}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Otomatis mengabaikan .git, build, .gradle, .idea, dan node_modules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (uiState.selectedFolderName != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = GhAccentBlue
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = uiState.selectedFolderName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "${uiState.scannedLocalFiles.size} file dipindai • ${uiState.unchangedFileCount} identik",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { folderPickerLauncher.launch(null) },
                            enabled = !uiState.isScanningLocalFolder && !uiState.isPushing,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.selectedFolderUri == null) "Pilih Folder HP" else "Ganti Folder"
                            )
                        }

                        if (uiState.selectedFolderUri != null) {
                            OutlinedButton(
                                onClick = onRescanFolder,
                                enabled = !uiState.isScanningLocalFolder && !uiState.isPushing,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Scan Ulang", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Scanning Progress
        if (uiState.isScanningLocalFolder) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = uiState.scanProgressText.ifBlank { "Memindai file lokal..." },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Push Status / Result Banner
        if (!uiState.pushResultMessage.isNullOrBlank()) {
            item {
                val bannerColor = if (uiState.pushIsError) GhAccentRed else GhAccentGreen
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bannerColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (uiState.pushIsError) Icons.Default.Cancel else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = bannerColor
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = uiState.pushResultMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = bannerColor
                        )
                    }
                }
            }
        }

        // Diff Summary & Commit Controls once folder is scanned
        if (uiState.selectedFolderUri != null && !uiState.isScanningLocalFolder) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Ringkasan Perubahan (Diff)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DiffStatPill(
                                label = "Added",
                                count = uiState.addedCount,
                                color = GhAccentGreen,
                                modifier = Modifier.weight(1f)
                            )
                            DiffStatPill(
                                label = "Modified",
                                count = uiState.modifiedCount,
                                color = GhAccentOrange,
                                modifier = Modifier.weight(1f)
                            )
                            DiffStatPill(
                                label = "Deleted",
                                count = uiState.deletedCount,
                                color = GhAccentRed,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (uiState.deletedCount > 0) {
                            val anyDeletedChecked = uiState.diffChanges.any { it.status == DiffStatus.DELETED && it.selected }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Hapus file remote yg hilang di HP:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = { onToggleAllDeleted(!anyDeletedChecked) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = if (anyDeletedChecked) "Abaikan Semua Deleted" else "Centang Semua Deleted",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = uiState.commitMessage,
                            onValueChange = onCommitMessageChange,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !uiState.isPushing,
                            label = { Text("Commit Message") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onPushClick,
                            enabled = !uiState.isPushing && uiState.selectedChangesCount > 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            if (uiState.isPushing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = uiState.pushProgressText.ifBlank { "Mengunggah..." },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Icon(Icons.Default.CloudUpload, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.selectedChangesCount > 0) {
                                        "Push ${uiState.selectedChangesCount} Perubahan ke ${repo.defaultBranch}"
                                    } else {
                                        "Tidak Ada Perubahan Dipilih"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.diffChanges.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Semua file lokal sudah 100% sinkron dengan repository GitHub!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GhAccentGreen,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(
                    items = uiState.diffChanges,
                    key = { "${it.status}_${it.path}" }
                ) { change ->
                    DiffChangeRow(
                        item = change,
                        enabled = !uiState.isPushing,
                        onToggle = { onToggleDiffItem(change.path) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DiffStatPill(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
private fun DiffChangeRow(
    item: DiffChangeItem,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val (badgeIcon, badgeColor, badgeTag) = when (item.status) {
        DiffStatus.ADDED -> Triple(Icons.Default.AddCircle, GhAccentGreen, "ADD")
        DiffStatus.MODIFIED -> Triple(Icons.Default.Edit, GhAccentOrange, "MOD")
        DiffStatus.DELETED -> Triple(Icons.Default.Delete, GhAccentRed, "DEL")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onToggle),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.selected,
                onCheckedChange = { if (enabled) onToggle() },
                enabled = enabled
            )
            Icon(
                imageVector = badgeIcon,
                contentDescription = badgeTag,
                tint = badgeColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = item.path,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = badgeColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = badgeTag,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}


@Composable
private fun RepoSettingsDialog(
    repo: GitHubRepo,
    isUpdating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (newName: String, description: String, isPrivate: Boolean) -> Unit,
    onRequestDelete: () -> Unit
) {
    var repoName by remember(repo.id, repo.name) { mutableStateOf(repo.name) }
    var description by remember(repo.id, repo.description) { mutableStateOf(repo.description ?: "") }
    var isPrivate by remember(repo.id, repo.private) { mutableStateOf(repo.private) }

    val sanitizedName = repoName.trim().replace(" ", "-")
    val hasChanges = sanitizedName != repo.name ||
        description.trim() != (repo.description ?: "").trim() ||
        isPrivate != repo.private

    AlertDialog(
        onDismissRequest = { if (!isUpdating) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pengaturan Repository",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = repoName,
                    onValueChange = { repoName = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isUpdating,
                    singleLine = true,
                    label = { Text("Nama Repository") },
                    shape = RoundedCornerShape(10.dp)
                )

                if (sanitizedName.isNotEmpty() && sanitizedName != repoName) {
                    Text(
                        text = "Nama di GitHub: $sanitizedName",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isUpdating,
                    maxLines = 3,
                    label = { Text("Deskripsi") },
                    placeholder = { Text("Tambahkan deskripsi repository...") },
                    shape = RoundedCornerShape(10.dp)
                )

                Column {
                    Text(
                        text = "Visibilitas Repository",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isPrivate,
                            onClick = { if (!isUpdating) isPrivate = false },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Public") }
                        )
                        FilterChip(
                            selected = isPrivate,
                            onClick = { if (!isUpdating) isPrivate = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Private") }
                        )
                    }
                    if (isPrivate != repo.private) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isPrivate) {
                                "Repository akan diubah menjadi Private (hanya kamu yang bisa melihat)."
                            } else {
                                "Perhatian: Repository akan menjadi Public dan dapat dilihat semua orang."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = GhAccentOrange
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Danger Zone
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GhAccentRed.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, GhAccentRed.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = GhAccentRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Zona Berbahaya",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = GhAccentRed
                            )
                        }
                        Text(
                            text = "Hapus repository ini secara permanen beserta seluruh riwayat commit dan workflow.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onRequestDelete,
                            enabled = !isUpdating,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GhAccentRed)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = GhAccentRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Hapus Repository",
                                color = GhAccentRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(repoName, description, isPrivate) },
                enabled = !isUpdating && sanitizedName.isNotEmpty() && hasChanges,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onSecondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Menyimpan...")
                } else {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isUpdating
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun DeleteRepositoryConfirmDialog(
    repo: GitHubRepo,
    isDeleting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    var confirmInput by remember { mutableStateOf("") }
    val isNameMatched = confirmInput.trim() == repo.name

    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = GhAccentRed
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Hapus Repository Permanen?",
                    style = MaterialTheme.typography.titleMedium,
                    color = GhAccentRed
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tindakan ini tidak dapat dibatalkan. Seluruh kode, branch, dan artifact pada ${repo.fullName} akan dihapus permanen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Ketik '${repo.name}' untuk konfirmasi:",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace
                    )
                )

                OutlinedTextField(
                    value = confirmInput,
                    onValueChange = { confirmInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isDeleting,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = repo.name,
                            fontFamily = FontFamily.Monospace
                        )
                    },
                    shape = RoundedCornerShape(10.dp)
                )

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isDeleting && isNameMatched,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GhAccentRed,
                    contentColor = Color.White
                )
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Menghapus...")
                } else {
                    Text("Hapus Permanen", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting
            ) {
                Text("Batal")
            }
        }
    )
}
