package com.argithupash.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.argithupash.app.data.model.CommitDetailResponse
import com.argithupash.app.data.model.CommitListItem
import com.argithupash.app.data.model.CopilotChatMessage
import com.argithupash.app.data.model.CopilotModelOption
import com.argithupash.app.data.model.DiffChangeItem
import com.argithupash.app.data.model.DiffStatus
import com.argithupash.app.data.model.TreeNodeUi
import com.argithupash.app.data.model.WorkflowArtifact
import com.argithupash.app.data.model.WorkflowRun
import com.argithupash.app.data.repository.WorkflowErrorLogResult
import com.argithupash.app.ui.components.TreeItemRow
import com.argithupash.app.ui.theme.DiffAddedGreen
import com.argithupash.app.ui.theme.DiffDeletedRed
import com.argithupash.app.ui.theme.DiffModifiedAmber
import com.argithupash.app.ui.viewmodel.RepoDetailUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoDetailScreen(
    detailState: RepoDetailUiState,
    isUpdatingRepo: Boolean,
    isDeletingRepo: Boolean,
    onBack: () -> Unit,
    onSelectSubTab: (Int) -> Unit,
    onRefreshTree: () -> Unit,
    onToggleFolder: (String) -> Unit,
    onExpandAll: () -> Unit,
    onCollapseAll: () -> Unit,
    onFileClick: (TreeNodeUi) -> Unit,
    onDeleteItems: (List<String>) -> Unit,
    onClosePreview: () -> Unit,
    onDownloadRepoZip: () -> Unit,
    onRefreshCommits: () -> Unit,
    onInspectCommitDetail: (String) -> Unit,
    onCloseCommitDetail: () -> Unit,
    onRefreshWorkflows: () -> Unit,
    onFetchArtifacts: (Long) -> Unit,
    onDownloadArtifact: (WorkflowArtifact, Int) -> Unit,
    onInspectErrorLog: (WorkflowRun) -> Unit,
    onCloseErrorLog: () -> Unit,
    onFolderPicked: (Uri) -> Unit,
    onToggleDiffItem: (String) -> Unit,
    onToggleDeleteMissing: (Boolean) -> Unit,
    onCommitMessageChange: (String) -> Unit,
    onPushChanges: () -> Unit,
    onUpdateRepo: (newName: String, newDesc: String, isPrivate: Boolean) -> Unit,
    onDeleteRepo: () -> Unit,
    onSelectCopilotModel: (CopilotModelOption) -> Unit,
    onAttachFileToCopilot: (String) -> Unit,
    onClearCopilotAttachment: () -> Unit,
    onUpdateCopilotDraftPrompt: (String) -> Unit,
    onSendCopilotPrompt: (String) -> Unit,
    onClearCopilotChat: () -> Unit,
    onSendErrorLogToCopilot: (logText: String, jobName: String) -> Unit,
    onDismissBanner: () -> Unit
) {
    val repo = detailState.selectedRepo ?: return
    var showEditRepoDialog by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf(setOf<String>()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            onFolderPicked(uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = repo.name,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${repo.owner.login} • branch: ${repo.defaultBranch}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onDownloadRepoZip,
                        enabled = !detailState.isDownloadingZip
                    ) {
                        if (detailState.isDownloadingZip) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.FolderZip,
                                contentDescription = "Download Repo ZIP"
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            when (detailState.activeSubTab) {
                                0 -> onRefreshTree()
                                1 -> onRefreshCommits()
                                2 -> onRefreshWorkflows()
                                3 -> onRefreshTree()
                                else -> onRefreshTree()
                            }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = { showEditRepoDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Pengaturan Repository")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!detailState.statusBanner.isNullOrBlank()) {
                Surface(
                    color = if (detailState.isStatusError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = detailState.statusBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (detailState.isStatusError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissBanner,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            ScrollableTabRow(
                selectedTabIndex = detailState.activeSubTab,
                edgePadding = 12.dp
            ) {
                Tab(
                    selected = detailState.activeSubTab == 0,
                    onClick = { onSelectSubTab(0) },
                    text = { Text("Struktur File") }
                )
                Tab(
                    selected = detailState.activeSubTab == 1,
                    onClick = { onSelectSubTab(1) },
                    text = { Text("History Commit") }
                )
                Tab(
                    selected = detailState.activeSubTab == 2,
                    onClick = { onSelectSubTab(2) },
                    text = { Text("Workflow APK") }
                )
                Tab(
                    selected = detailState.activeSubTab == 3,
                    onClick = { onSelectSubTab(3) },
                    text = { Text("Push Folder") }
                )
                Tab(
                    selected = detailState.activeSubTab == 4,
                    onClick = { onSelectSubTab(4) },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Copilot AI")
                        }
                    }
                )
            }

            when (detailState.activeSubTab) {
                0 -> FileTreeTab(
                    detailState = detailState,
                    onToggleFolder = onToggleFolder,
                    onExpandAll = onExpandAll,
                    onCollapseAll = onCollapseAll,
                    onFileClick = onFileClick,
                    onDownloadRepoZip = onDownloadRepoZip,
                    selectionMode = selectionMode,
                    selectedPaths = selectedPaths,
                    onToggleSelectionMode = {
                        selectionMode = !selectionMode
                        selectedPaths = emptySet()
                    },
                    onToggleSelection = { path ->
                        selectedPaths = if (selectedPaths.contains(path)) selectedPaths - path else selectedPaths + path
                    },
                    onDeleteSelected = {
                        if (selectedPaths.size == 1) {
                            onDeleteItems(selectedPaths.toList())
                            selectedPaths = emptySet()
                            selectionMode = false
                        } else if (selectedPaths.size > 1) {
                            showBulkDeleteConfirm = true
                        }
                    }
                )
                1 -> CommitHistoryTab(
                    detailState = detailState,
                    onRefreshCommits = onRefreshCommits,
                    onInspectCommitDetail = onInspectCommitDetail
                )
                2 -> WorkflowsApkTab(
                    detailState = detailState,
                    onFetchArtifacts = onFetchArtifacts,
                    onDownloadArtifact = onDownloadArtifact,
                    onInspectErrorLog = onInspectErrorLog
                )
                3 -> PushFolderTab(
                    detailState = detailState,
                    onPickFolderClick = { folderPickerLauncher.launch(null) },
                    onToggleDiffItem = onToggleDiffItem,
                    onToggleDeleteMissing = onToggleDeleteMissing,
                    onCommitMessageChange = onCommitMessageChange,
                    onPushChanges = onPushChanges
                )
                4 -> CopilotChatTab(
                    detailState = detailState,
                    onSelectModel = onSelectCopilotModel,
                    onAttachFile = onAttachFileToCopilot,
                    onClearAttachment = onClearCopilotAttachment,
                    onDraftPromptChange = onUpdateCopilotDraftPrompt,
                    onSendPrompt = onSendCopilotPrompt,
                    onClearChat = onClearCopilotChat
                )
            }
        }
    }

    if (detailState.previewFileName != null) {
        FilePreviewDialog(
            fileName = detailState.previewFileName,
            content = detailState.previewFileContent,
            isLoading = detailState.isLoadingPreview,
            onDismiss = onClosePreview
        )
    }

    if (detailState.isLoadingCommitDetail || detailState.selectedCommitDetail != null) {
        CommitDetailDialog(
            isLoading = detailState.isLoadingCommitDetail,
            commitDetail = detailState.selectedCommitDetail,
            onDismiss = onCloseCommitDetail
        )
    }

    if (detailState.activeErrorLogRunNumber != null) {
        WorkflowErrorLogDialog(
            runNumber = detailState.activeErrorLogRunNumber,
            isLoading = detailState.isLoadingErrorLog,
            errorLogResult = detailState.activeErrorLogResult,
            onAskCopilot = onSendErrorLogToCopilot,
            onDismiss = onCloseErrorLog
        )
    }

    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text("Hapus ${selectedPaths.size} item?") },
            text = { Text("Semua file/folder yang dipilih beserta isi folder akan dihapus permanen dari branch repository ini.") },
            confirmButton = {
                TextButton(onClick = {
                    showBulkDeleteConfirm = false
                    onDeleteItems(selectedPaths.toList())
                    selectedPaths = emptySet()
                    selectionMode = false
                }) { Text("Hapus", color = DiffDeletedRed) }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }

    if (showEditRepoDialog) {
        EditRepoDialog(
            repo = repo,
            isUpdating = isUpdatingRepo,
            isDeleting = isDeletingRepo,
            onDismiss = { showEditRepoDialog = false },
            onSave = { newName, newDesc, isPrivate ->
                onUpdateRepo(newName, newDesc, isPrivate)
                showEditRepoDialog = false
            },
            onDelete = {
                showEditRepoDialog = false
                onDeleteRepo()
            }
        )
    }
}

@Composable
private fun FileTreeTab(
    detailState: RepoDetailUiState,
    onToggleFolder: (String) -> Unit,
    onExpandAll: () -> Unit,
    onCollapseAll: () -> Unit,
    onFileClick: (TreeNodeUi) -> Unit,
    onDownloadRepoZip: () -> Unit,
    selectionMode: Boolean,
    selectedPaths: Set<String>,
    onToggleSelectionMode: () -> Unit,
    onToggleSelection: (String) -> Unit,
    onDeleteSelected: () -> Unit
) {
    val visibleNodes = remember(detailState.treeNodes, detailState.expandedFolders) {
        detailState.treeNodes.filter { node ->
            if (node.parentPath.isEmpty()) {
                true
            } else {
                val segments = node.parentPath.split("/")
                var currentPrefix = ""
                var allAncestorsExpanded = true
                for (segment in segments) {
                    currentPrefix = if (currentPrefix.isEmpty()) segment else "$currentPrefix/$segment"
                    if (!detailState.expandedFolders.contains(currentPrefix)) {
                        allAncestorsExpanded = false
                        break
                    }
                }
                allAncestorsExpanded
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${detailState.treeNodes.size} item",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onDownloadRepoZip,
                    enabled = !detailState.isDownloadingZip,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderZip,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Download ZIP", fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(
                    onClick = onExpandAll,
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.UnfoldMore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Buka", fontSize = 12.sp)
                }
                TextButton(
                    onClick = onCollapseAll,
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.UnfoldLess, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Tutup", fontSize = 12.sp)
                }
                TextButton(
                    onClick = onToggleSelectionMode,
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(if (selectionMode) "Batal pilih" else "Pilih", fontSize = 12.sp)
                }
            }
        }

        // Dedicated full-width delete action: kept outside the crowded toolbar so it
        // remains visible on narrow phone screens after one or more items are selected.
        if (selectionMode && selectedPaths.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedPaths.size} item dipilih",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onDeleteSelected,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DiffDeletedRed,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hapus ${selectedPaths.size} item", fontSize = 13.sp)
                }
            }
        }

        HorizontalDivider()

        when {
            detailState.isLoadingTree -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            visibleNodes.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Repository ini masih kosong. Gunakan tab 'Push Folder' untuk mengunggah project.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(visibleNodes, key = { it.fullPath }) { node ->
                        TreeItemRow(
                            node = node,
                            isCollapsed = !detailState.expandedFolders.contains(node.fullPath),
                            onToggleFolder = { onToggleFolder(node.fullPath) },
                            onFileClick = { onFileClick(node) },
                            selectionMode = selectionMode,
                            isSelected = selectedPaths.contains(node.fullPath),
                            onToggleSelection = { onToggleSelection(node.fullPath) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommitHistoryTab(
    detailState: RepoDetailUiState,
    onRefreshCommits: () -> Unit,
    onInspectCommitDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Riwayat Commit (${detailState.commits.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onRefreshCommits) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Muat Ulang", fontSize = 12.sp)
            }
        }

        HorizontalDivider()

        when {
            detailState.isLoadingCommits && detailState.commits.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            detailState.commits.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Belum ada riwayat commit pada branch ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(detailState.commits, key = { it.sha }) { commitItem ->
                        CommitHistoryCard(
                            commitItem = commitItem,
                            onCopySha = {
                                clipboardManager.setText(AnnotatedString(commitItem.sha.take(7)))
                                Toast.makeText(
                                    context,
                                    "SHA ${commitItem.sha.take(7)} disalin!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onInspectClick = { onInspectCommitDetail(commitItem.sha) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommitHistoryCard(
    commitItem: CommitListItem,
    onCopySha: () -> Unit,
    onInspectClick: () -> Unit
) {
    val lines = commitItem.commit.message.trim().lines()
    val headline = lines.firstOrNull().orEmpty().ifBlank { "(Tanpa pesan commit)" }
    val bodyText = if (lines.size > 1) lines.drop(1).joinToString("\n").trim() else ""
    val authorName = commitItem.author?.login
        ?: commitItem.commit.author?.name
        ?: "Unknown"
    val rawDate = commitItem.commit.author?.date.orEmpty()
    val formattedDate = rawDate.replace("T", " ").replace("Z", "")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onInspectClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.clickable { onCopySha() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = commitItem.sha.take(7),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Salin SHA",
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (bodyText.isNotBlank()) {
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!commitItem.author?.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = commitItem.author?.avatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = authorName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (formattedDate.isNotBlank()) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CommitDetailDialog(
    isLoading: Boolean,
    commitDetail: CommitDetailResponse?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (commitDetail != null) {
                    "Commit ${commitDetail.sha.take(7)}"
                } else {
                    "Memuat Detail Commit..."
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (isLoading || commitDetail == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = commitDetail.commit.message,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    val stats = commitDetail.stats
                    if (stats != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "+${stats.additions} additions",
                                style = MaterialTheme.typography.labelMedium,
                                color = DiffAddedGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "-${stats.deletions} deletions",
                                style = MaterialTheme.typography.labelMedium,
                                color = DiffDeletedRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider()

                    val changedFiles = commitDetail.files.orEmpty()
                    Text(
                        text = "File yang Berubah (${changedFiles.size}):",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )

                    if (changedFiles.isEmpty()) {
                        Text(
                            text = "Tidak ada daftar perubahan file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        changedFiles.forEach { f ->
                            val badgeColor = when (f.status) {
                                "added" -> DiffAddedGreen
                                "removed" -> DiffDeletedRed
                                else -> DiffModifiedAmber
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = f.filename,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "+${f.additions}/-${f.deletions}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = badgeColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@Composable
private fun WorkflowsApkTab(
    detailState: RepoDetailUiState,
    onFetchArtifacts: (Long) -> Unit,
    onDownloadArtifact: (WorkflowArtifact, Int) -> Unit,
    onInspectErrorLog: (WorkflowRun) -> Unit
) {
    when {
        detailState.isLoadingWorkflows -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        detailState.workflowRuns.isEmpty() -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada riwayat GitHub Actions workflow pada repository ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(detailState.workflowRuns, key = { it.id }) { run ->
                    val artifacts = detailState.runArtifactsMap[run.id]
                    val isLoadingArtifacts = detailState.loadingArtifactsRunIds.contains(run.id)

                    WorkflowRunCard(
                        run = run,
                        artifacts = artifacts,
                        isLoadingArtifacts = isLoadingArtifacts,
                        onLoadArtifacts = { onFetchArtifacts(run.id) },
                        onDownloadArtifact = { artifact -> onDownloadArtifact(artifact, run.runNumber) },
                        onInspectErrorLog = { onInspectErrorLog(run) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkflowRunCard(
    run: WorkflowRun,
    artifacts: List<WorkflowArtifact>?,
    isLoadingArtifacts: Boolean,
    onLoadArtifacts: () -> Unit,
    onDownloadArtifact: (WorkflowArtifact) -> Unit,
    onInspectErrorLog: () -> Unit
) {
    val isSuccess = run.conclusion == "success"
    val isFailure = run.conclusion == "failure"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when {
                            isSuccess -> Icons.Default.CheckCircle
                            isFailure -> Icons.Default.Error
                            else -> Icons.Default.HourglassTop
                        },
                        contentDescription = null,
                        tint = when {
                            isSuccess -> DiffAddedGreen
                            isFailure -> DiffDeletedRed
                            else -> DiffModifiedAmber
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "#${run.runNumber} ${run.name ?: "Workflow"}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = (run.conclusion ?: run.status ?: "running").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isSuccess -> DiffAddedGreen
                        isFailure -> DiffDeletedRed
                        else -> DiffModifiedAmber
                    }
                )
            }

            if (!run.headCommit?.message.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = run.headCommit?.message ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                isFailure -> {
                    OutlinedButton(
                        onClick = onInspectErrorLog,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = DiffDeletedRed
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cek Log Error Build")
                    }
                }
                isLoadingArtifacts -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Memeriksa artifact APK...", style = MaterialTheme.typography.labelSmall)
                    }
                }
                artifacts == null -> {
                    OutlinedButton(
                        onClick = onLoadArtifacts,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Cek Artifact APK", fontSize = 12.sp)
                    }
                }
                artifacts.isEmpty() -> {
                    Text(
                        text = "Tidak ada artifact APK tersedia pada run ini.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    artifacts.forEach { artifact ->
                        val sizeMb = String.format("%.2f MB", artifact.sizeInBytes / (1024.0 * 1024.0))
                        Button(
                            onClick = { onDownloadArtifact(artifact) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Unduh ${artifact.name} ($sizeMb)",
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkflowErrorLogDialog(
    runNumber: Int,
    isLoading: Boolean,
    errorLogResult: WorkflowErrorLogResult?,
    onAskCopilot: (logText: String, jobName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var logTabIndex by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Log Error Workflow #$runNumber",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (errorLogResult != null) {
                    Text(
                        text = "Job: ${errorLogResult.jobName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Mengunduh & menganalisa log build...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else if (errorLogResult != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                ) {
                    if (errorLogResult.failedSteps.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Step yang Gagal:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                errorLogResult.failedSteps.forEach { step ->
                                    Text(
                                        text = "• $step",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    TabRow(selectedTabIndex = logTabIndex) {
                        Tab(
                            selected = logTabIndex == 0,
                            onClick = { logTabIndex = 0 },
                            text = { Text("Ringkasan Error", fontSize = 12.sp) }
                        )
                        Tab(
                            selected = logTabIndex == 1,
                            onClick = { logTabIndex = 1 },
                            text = { Text("120 Baris Terakhir", fontSize = 12.sp) }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val displayedText = if (logTabIndex == 0) {
                        errorLogResult.filteredErrorLines
                    } else {
                        errorLogResult.fullTailLines
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            SelectionContainer {
                                Text(
                                    text = displayedText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (errorLogResult != null) {
                    TextButton(
                        onClick = {
                            val combined = buildString {
                                if (errorLogResult.failedSteps.isNotEmpty()) {
                                    appendLine("Failed Steps: ${errorLogResult.failedSteps.joinToString()}")
                                }
                                appendLine(errorLogResult.filteredErrorLines)
                            }
                            onAskCopilot(combined, errorLogResult.jobName)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tanya Copilot")
                    }
                    TextButton(
                        onClick = {
                            val textToCopy = if (logTabIndex == 0) {
                                errorLogResult.filteredErrorLines
                            } else {
                                errorLogResult.fullTailLines
                            }
                            clipboardManager.setText(AnnotatedString(textToCopy))
                            Toast.makeText(context, "Log error disalin ke clipboard!", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Salin")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Tutup")
                }
            }
        }
    )
}

@Composable
private fun PushFolderTab(
    detailState: RepoDetailUiState,
    onPickFolderClick: () -> Unit,
    onToggleDiffItem: (String) -> Unit,
    onToggleDeleteMissing: (Boolean) -> Unit,
    onCommitMessageChange: (String) -> Unit,
    onPushChanges: () -> Unit
) {
    val selectedCount = detailState.diffItems.count { it.selected }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        OutlinedButton(
            onClick = onPickFolderClick,
            enabled = !detailState.isScanningLocal && !detailState.isPushing,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(imageVector = Icons.Default.CreateNewFolder, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = detailState.selectedFolderName?.let { "Folder Terpilih: $it" }
                    ?: "Pilih Folder Project dari Penyimpanan HP"
            )
        }

        if (detailState.isScanningLocal) {
            Spacer(modifier = Modifier.height(16.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(
                text = "Memindai file & menghitung Git SHA-1 diff...",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (detailState.selectedFolderName != null && !detailState.isScanningLocal) {
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Hapus file di GitHub yang tidak ada di folder lokal",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = detailState.deleteMissingRemoteFiles,
                    onCheckedChange = onToggleDeleteMissing,
                    enabled = !detailState.isPushing
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (detailState.diffItems.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = "Semua file sudah sinkron dengan repository GitHub (tidak ada perubahan).",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Text(
                    text = "Perubahan Terdeteksi (${detailState.diffItems.size} file):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(detailState.diffItems, key = { it.path }) { item ->
                        DiffItemRow(
                            item = item,
                            enabled = !detailState.isPushing,
                            onToggle = { onToggleDiffItem(item.path) }
                        )
                    }
                }

                OutlinedTextField(
                    value = detailState.commitMessage,
                    onValueChange = onCommitMessageChange,
                    enabled = !detailState.isPushing,
                    label = { Text("Pesan Commit") },
                    placeholder = { Text("Update project via ArGithuPash") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (detailState.isPushing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = detailState.pushProgressText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                    )
                }

                Button(
                    onClick = onPushChanges,
                    enabled = !detailState.isPushing && selectedCount > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (detailState.isPushing) "Sedang Mengunggah..." else "Push $selectedCount File dalam 1 Commit",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CopilotChatTab(
    detailState: RepoDetailUiState,
    onSelectModel: (CopilotModelOption) -> Unit,
    onAttachFile: (String) -> Unit,
    onClearAttachment: () -> Unit,
    onDraftPromptChange: (String) -> Unit,
    onSendPrompt: (String) -> Unit,
    onClearChat: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val listState = rememberLazyListState()
    var showFilePickerDialog by remember { mutableStateOf(false) }

    val repoFiles = remember(detailState.treeNodes) {
        detailState.treeNodes.filter { !it.isFolder }
    }

    LaunchedEffect(detailState.copilotMessages.size) {
        if (detailState.copilotMessages.isNotEmpty()) {
            listState.animateScrollToItem(detailState.copilotMessages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Copilot Header & Model Selector Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SmartToy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    CopilotModelOption.entries.forEach { option ->
                        FilterChip(
                            selected = detailState.selectedCopilotModel == option,
                            onClick = { onSelectModel(option) },
                            label = { Text(option.label, fontSize = 11.sp) }
                        )
                    }
                }

                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Bersihkan Chat",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Quick Prompt Suggestions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val quickPrompts = listOf(
                "Jelaskan struktur repository ini",
                "Buatkan README.md profesional",
                "Review potensi bug & saran perbaikan",
                "Buatkan GitHub Actions workflow build APK"
            )
            quickPrompts.forEach { suggestion ->
                AssistChip(
                    onClick = { onSendPrompt(suggestion) },
                    enabled = !detailState.isCopilotThinking,
                    label = { Text(suggestion, fontSize = 11.sp) }
                )
            }
        }

        HorizontalDivider()

        // Chat Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(detailState.copilotMessages, key = { it.id }) { message ->
                CopilotMessageBubble(
                    message = message,
                    onCopy = {
                        clipboardManager.setText(AnnotatedString(message.content))
                        Toast.makeText(context, "Jawaban Copilot disalin!", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            if (detailState.isCopilotThinking) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "GitHub Copilot sedang menganalisa...",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Attached File Indicator Pill
        if (detailState.copilotAttachedFilePath != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (detailState.isLoadingCopilotAttachment) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AttachFile,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Konteks file: ${detailState.copilotAttachedFilePath}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onClearAttachment,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hapus lampiran",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider()

        // Input Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = { showFilePickerDialog = true },
                enabled = repoFiles.isNotEmpty() && !detailState.isCopilotThinking
            ) {
                Icon(
                    imageVector = Icons.Default.AttachFile,
                    contentDescription = "Lampirkan file dari repository"
                )
            }

            OutlinedTextField(
                value = detailState.copilotDraftPrompt,
                onValueChange = onDraftPromptChange,
                placeholder = { Text("Tanya GitHub Copilot...") },
                modifier = Modifier.weight(1f),
                maxLines = 3,
                shape = RoundedCornerShape(16.dp)
            )

            IconButton(
                onClick = { onSendPrompt(detailState.copilotDraftPrompt) },
                enabled = detailState.copilotDraftPrompt.isNotBlank() &&
                    !detailState.isCopilotThinking &&
                    !detailState.isLoadingCopilotAttachment
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Kirim ke Copilot",
                    tint = if (detailState.copilotDraftPrompt.isNotBlank() && !detailState.isCopilotThinking) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }

    if (showFilePickerDialog) {
        AlertDialog(
            onDismissRequest = { showFilePickerDialog = false },
            title = { Text("Pilih File Konteks untuk Copilot") },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(repoFiles, key = { it.fullPath }) { fileNode ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showFilePickerDialog = false
                                    onAttachFile(fileNode.fullPath)
                                }
                        ) {
                            Text(
                                text = fileNode.fullPath,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilePickerDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun CopilotMessageBubble(
    message: CopilotChatMessage,
    onCopy: () -> Unit
) {
    val alignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    val containerColor = when {
        message.isError -> MaterialTheme.colorScheme.errorContainer
        message.isUser -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val contentColor = when {
        message.isError -> MaterialTheme.colorScheme.onErrorContainer
        message.isUser -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = containerColor,
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (message.isUser) "Kamu" else "GitHub Copilot",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor.copy(alpha = 0.8f)
                    )
                    if (!message.isUser) {
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Salin respons",
                                modifier = Modifier.size(14.dp),
                                tint = contentColor
                            )
                        }
                    }
                }

                if (!message.attachedFileName.isNullOrBlank()) {
                    Text(
                        text = "📎 ${message.attachedFileName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = contentColor.copy(alpha = 0.85f)
                    )
                }

                SelectionContainer {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DiffItemRow(
    item: DiffChangeItem,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val (badgeText, badgeColor) = when (item.status) {
        DiffStatus.ADDED -> "BARU" to DiffAddedGreen
        DiffStatus.MODIFIED -> "UBAH" to DiffModifiedAmber
        DiffStatus.DELETED -> "HAPUS" to DiffDeletedRed
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onToggle() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.selected,
                onCheckedChange = { onToggle() },
                enabled = enabled
            )
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = badgeColor.copy(alpha = 0.18f)
            ) {
                Text(
                    text = badgeText,
                    color = badgeColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = item.path,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FilePreviewDialog(
    fileName: String,
    content: String?,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = fileName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp)
                ) {
                    Text(
                        text = content ?: "",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@Composable
private fun EditRepoDialog(
    repo: com.argithupash.app.data.model.GitHubRepo,
    isUpdating: Boolean,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onSave: (newName: String, newDesc: String, isPrivate: Boolean) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(repo.name) }
    var description by remember { mutableStateOf(repo.description ?: "") }
    var isPrivate by remember { mutableStateOf(repo.private) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isUpdating && !isDeleting) onDismiss() },
        title = { Text("Pengaturan Repository", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Repository") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Repository Private")
                    Switch(
                        checked = isPrivate,
                        onCheckedChange = { isPrivate = it }
                    )
                }
                HorizontalDivider()
                if (!confirmDelete) {
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DiffDeletedRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Hapus Repository Ini")
                    }
                } else {
                    Button(
                        onClick = onDelete,
                        colors = ButtonDefaults.buttonColors(containerColor = DiffDeletedRed),
                        enabled = !isDeleting,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isDeleting) "Menghapus..." else "Konfirmasi Hapus Permanen")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), description.trim(), isPrivate) },
                enabled = name.isNotBlank() && !isUpdating && !isDeleting
            ) {
                Text(if (isUpdating) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isUpdating && !isDeleting
            ) {
                Text("Batal")
            }
        }
    )
}
