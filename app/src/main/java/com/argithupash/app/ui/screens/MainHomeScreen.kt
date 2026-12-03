package com.argithupash.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.argithupash.app.ui.viewmodel.AppUiState
import com.argithupash.app.ui.viewmodel.MainViewModel

@Composable
fun MainHomeScreen(
    uiState: AppUiState,
    viewModel: MainViewModel
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    if (uiState.selectedRepo != null) {
        BackHandler {
            viewModel.closeRepository()
        }
        RepoDetailScreen(
            repo = uiState.selectedRepo,
            uiState = uiState,
            onBackClick = { viewModel.closeRepository() },
            onRefreshTree = { viewModel.loadRepositoryTree(uiState.selectedRepo) },
            onRefreshWorkflows = { viewModel.loadRepositoryWorkflows(uiState.selectedRepo) },
            onToggleFolder = { path -> viewModel.toggleFolderCollapse(path) },
            onExpandAll = { viewModel.expandAllFolders() },
            onCollapseAll = { viewModel.collapseAllFolders() },
            onFileClick = { node -> viewModel.openFilePreview(node) },
            onDismissPreview = { viewModel.dismissFilePreview() },
            onDownloadArtifact = { run -> viewModel.downloadWorkflowArtifact(run) },
            onSelectArtifactFromDialog = { artifact -> viewModel.selectArtifactToDownload(artifact) },
            onDismissArtifactsDialog = { viewModel.dismissArtifactsDialog() },
            onClearWorkflowBanner = { viewModel.clearWorkflowBanner() },
            onInspectErrorLog = { run -> viewModel.inspectWorkflowErrorLog(run) },
            onDismissErrorLogDialog = { viewModel.dismissErrorLogDialog() },
            onFolderSelected = { uri -> viewModel.onLocalFolderSelected(uri) },
            onRescanFolder = { viewModel.rescanSelectedFolder() },
            onToggleDiffItem = { path -> viewModel.toggleDiffItemSelection(path) },
            onToggleAllDeleted = { selected -> viewModel.setAllDeletedSelected(selected) },
            onCommitMessageChange = { msg -> viewModel.updateCommitMessage(msg) },
            onPushClick = { viewModel.executePushToGitHub() },
            onOpenRepoSettings = { viewModel.openRepoSettingsDialog() },
            onDismissRepoSettings = { viewModel.dismissRepoSettingsDialog() },
            onSaveRepoSettings = { newName, desc, isPrivate ->
                viewModel.updateRepositorySettings(newName, desc, isPrivate)
            },
            onClearRepoSettingsBanner = { viewModel.clearRepoSettingsBanner() },
            onOpenDeleteRepoConfirm = { viewModel.openDeleteRepoConfirmDialog() },
            onDismissDeleteRepoConfirm = { viewModel.dismissDeleteRepoConfirmDialog() },
            onConfirmDeleteRepo = { viewModel.deleteCurrentRepository() }
        )
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (uiState.repositories.isNotEmpty()) {
                                    Badge {
                                        Text(text = uiState.repositories.size.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selectedTab == 0) Icons.Filled.FolderSpecial else Icons.Outlined.FolderSpecial,
                                contentDescription = "Repositories"
                            )
                        }
                    },
                    label = { Text("Repository") }
                )

                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle,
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
            when (selectedTab) {
                0 -> RepoListScreen(
                    uiState = uiState,
                    onSearchChange = { viewModel.updateSearchQuery(it) },
                    onFilterChange = { viewModel.updateVisibilityFilter(it) },
                    onRefresh = { viewModel.refreshRepositories() },
                    onRepoClick = { repo -> viewModel.openRepository(repo) },
                    onOpenCreateRepo = { viewModel.openCreateRepoDialog() },
                    onDismissCreateRepo = { viewModel.dismissCreateRepoDialog() },
                    onConfirmCreateRepo = { name, desc, isPrivate, autoInit, gitignore, openAfter ->
                        viewModel.createNewRepository(
                            name = name,
                            description = desc,
                            isPrivate = isPrivate,
                            autoInit = autoInit,
                            gitignoreTemplate = gitignore,
                            openAfterCreate = openAfter
                        )
                    }
                )
                1 -> AboutScreen(
                    uiState = uiState,
                    onRefreshProfile = { viewModel.refreshUserProfile() },
                    onLogoutClick = { viewModel.logout() }
                )
            }
        }
    }
}
