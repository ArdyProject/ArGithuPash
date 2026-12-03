package com.argithupash.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.argithupash.app.ui.viewmodel.MainViewModel

@Composable
fun MainHomeScreen(viewModel: MainViewModel) {
    val authState by viewModel.authState.collectAsState()
    val repoListState by viewModel.repoListState.collectAsState()
    val repoDetailState by viewModel.repoDetailState.collectAsState()
    val context = LocalContext.current

    var selectedBottomTab by rememberSaveable { mutableIntStateOf(0) }

    val activeRepo = repoDetailState.selectedRepo
    if (activeRepo != null) {
        RepoDetailScreen(
            detailState = repoDetailState,
            isUpdatingRepo = repoListState.isUpdatingRepo,
            isDeletingRepo = repoListState.isDeletingRepo,
            onBack = { viewModel.closeRepository() },
            onSelectSubTab = { tab -> viewModel.selectDetailSubTab(tab) },
            onRefreshTree = { viewModel.loadDirectoryTree() },
            onToggleFolder = { path -> viewModel.toggleFolderExpansion(path) },
            onExpandAll = { viewModel.expandAllFolders() },
            onCollapseAll = { viewModel.collapseAllFolders() },
            onFileClick = { node -> viewModel.previewFile(node) },
            onDeleteItems = { paths -> viewModel.deleteRepositoryItems(paths) },
            onClosePreview = { viewModel.closeFilePreview() },
            onDownloadRepoZip = { viewModel.downloadRepoZip(context) },
            onRefreshCommits = { viewModel.loadCommitHistory() },
            onInspectCommitDetail = { sha -> viewModel.inspectCommitDetail(sha) },
            onCloseCommitDetail = { viewModel.closeCommitDetail() },
            onRefreshWorkflows = { viewModel.loadWorkflowRuns() },
            onFetchArtifacts = { runId -> viewModel.loadArtifactsForRun(runId) },
            onDownloadArtifact = { artifact, runNum ->
                viewModel.downloadArtifact(context, artifact, runNum)
            },
            onInspectErrorLog = { run -> viewModel.inspectWorkflowErrorLog(run) },
            onCloseErrorLog = { viewModel.closeErrorLogDialog() },
            onFolderPicked = { uri -> viewModel.onLocalFolderPicked(context, uri) },
            onToggleDiffItem = { path -> viewModel.toggleDiffItemSelection(path) },
            onToggleDeleteMissing = { enabled -> viewModel.toggleDeleteMissingFiles(enabled) },
            onCommitMessageChange = { msg -> viewModel.updateCommitMessage(msg) },
            onPushChanges = { viewModel.pushSelectedChanges(context) },
            onUpdateRepo = { newName, newDesc, isPrivate ->
                viewModel.updateRepositorySettings(
                    repo = activeRepo,
                    newName = newName,
                    newDescription = newDesc,
                    isPrivate = isPrivate
                )
            },
            onDeleteRepo = {
                viewModel.deleteRepositoryById(repo = activeRepo)
            },
            onSelectCopilotModel = { model -> viewModel.selectCopilotModel(model) },
            onAttachFileToCopilot = { path -> viewModel.attachFileToCopilot(path) },
            onClearCopilotAttachment = { viewModel.clearCopilotAttachment() },
            onUpdateCopilotDraftPrompt = { text -> viewModel.updateCopilotDraftPrompt(text) },
            onSendCopilotPrompt = { prompt -> viewModel.sendCopilotPrompt(prompt) },
            onClearCopilotChat = { viewModel.clearCopilotChat() },
            onSendErrorLogToCopilot = { logText, jobName ->
                viewModel.sendErrorLogToCopilot(logText, jobName)
            },
            onDismissBanner = { viewModel.clearDetailBanner() }
        )
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedBottomTab == 0,
                    onClick = { selectedBottomTab = 0 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.FolderSpecial,
                            contentDescription = "Repository"
                        )
                    },
                    label = { Text("Repository") }
                )
                NavigationBarItem(
                    selected = selectedBottomTab == 1,
                    onClick = { selectedBottomTab = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "About Akun"
                        )
                    },
                    label = { Text("About Akun") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedBottomTab) {
                0 -> RepoListScreen(
                    state = repoListState,
                    onSearchChange = { query -> viewModel.updateSearchQuery(query) },
                    onRefresh = { viewModel.loadRepositories() },
                    onRepoClick = { repo -> viewModel.openRepository(repo) },
                    onCreateRepo = { name, desc, isPrivate, autoInit, gitignore, onCreated ->
                        viewModel.createNewRepository(
                            name = name,
                            description = desc,
                            isPrivate = isPrivate,
                            autoInit = autoInit,
                            gitignoreTemplate = gitignore,
                            onCreated = onCreated
                        )
                    },
                    onUpdateRepo = { repo, newName, newDesc, isPrivate ->
                        viewModel.updateRepositorySettings(
                            repo = repo,
                            newName = newName,
                            newDescription = newDesc,
                            isPrivate = isPrivate
                        )
                    },
                    onDeleteRepo = { repo ->
                        viewModel.deleteRepositoryById(repo = repo)
                    },
                    onDismissBanner = { viewModel.clearRepoActionBanner() }
                )
                1 -> AboutScreen(
                    user = authState.currentUser,
                    totalRepoCount = repoListState.repositories.size,
                    onRefreshProfile = { viewModel.loadRepositories() },
                    onLogout = { viewModel.logout() }
                )
            }
        }
    }
}
