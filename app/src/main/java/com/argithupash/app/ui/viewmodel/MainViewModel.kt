package com.argithupash.app.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.argithupash.app.data.local.LocalFolderScanner
import com.argithupash.app.data.local.TokenManager
import com.argithupash.app.data.model.DiffChangeItem
import com.argithupash.app.data.model.DiffStatus
import com.argithupash.app.data.model.GitHubRepo
import com.argithupash.app.data.model.GitHubUser
import com.argithupash.app.data.model.LocalScannedFile
import com.argithupash.app.data.model.TreeNodeUi
import com.argithupash.app.data.model.WorkflowArtifact
import com.argithupash.app.data.model.WorkflowRun
import com.argithupash.app.data.remote.RetrofitClient
import com.argithupash.app.data.repository.GitHubRepository
import com.argithupash.app.data.repository.WorkflowErrorLogResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class RepoVisibilityFilter {
    ALL, PUBLIC, PRIVATE
}

data class AppUiState(
    val isLoggedIn: Boolean = false,
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,
    val maskedToken: String = "",

    // User Profile (About Tab)
    val user: GitHubUser? = null,
    val isLoadingUser: Boolean = false,

    // Repositories List
    val repositories: List<GitHubRepo> = emptyList(),
    val isLoadingRepos: Boolean = false,
    val repoError: String? = null,
    val searchQuery: String = "",
    val visibilityFilter: RepoVisibilityFilter = RepoVisibilityFilter.ALL,

    // Create Repository Dialog
    val showCreateRepoDialog: Boolean = false,
    val isCreatingRepo: Boolean = false,
    val createRepoError: String? = null,

    // Selected Repository & Directory Tree
    val selectedRepo: GitHubRepo? = null,
    val treeNodes: List<TreeNodeUi> = emptyList(),
    val collapsedFolders: Set<String> = emptySet(),
    val isLoadingTree: Boolean = false,
    val treeError: String? = null,

    // Repository Settings & Delete Management
    val showRepoSettingsDialog: Boolean = false,
    val isUpdatingRepo: Boolean = false,
    val repoSettingsError: String? = null,
    val repoSettingsBanner: String? = null,
    val showDeleteRepoConfirmDialog: Boolean = false,
    val isDeletingRepo: Boolean = false,
    val deleteRepoError: String? = null,

    // File Preview Dialog
    val previewFileName: String? = null,
    val previewFileContent: String? = null,
    val isLoadingFilePreview: Boolean = false,

    // Workflow Runs, Artifact Downloads & Error Logs
    val workflowRuns: List<WorkflowRun> = emptyList(),
    val isLoadingWorkflows: Boolean = false,
    val workflowError: String? = null,
    val downloadingRunId: Long? = null,
    val workflowStatusBanner: String? = null,
    val availableArtifactsDialogRun: WorkflowRun? = null,
    val availableArtifactsList: List<WorkflowArtifact> = emptyList(),

    // Error Log Dialog
    val isLoadingErrorLog: Boolean = false,
    val errorLogDialogRun: WorkflowRun? = null,
    val errorLogResult: WorkflowErrorLogResult? = null,

    // Push Folder & Diff State
    val selectedFolderUri: Uri? = null,
    val selectedFolderName: String? = null,
    val isScanningLocalFolder: Boolean = false,
    val scanProgressText: String = "",
    val scannedLocalFiles: List<LocalScannedFile> = emptyList(),
    val diffChanges: List<DiffChangeItem> = emptyList(),
    val unchangedFileCount: Int = 0,
    val commitMessage: String = "Update via ArGithuPash",
    val isPushing: Boolean = false,
    val pushProgressText: String = "",
    val pushResultMessage: String? = null,
    val pushIsError: Boolean = false
) {
    val filteredRepositories: List<GitHubRepo>
        get() = repositories.filter { repo ->
            val matchesVisibility = when (visibilityFilter) {
                RepoVisibilityFilter.ALL -> true
                RepoVisibilityFilter.PUBLIC -> !repo.private
                RepoVisibilityFilter.PRIVATE -> repo.private
            }
            val matchesQuery = searchQuery.isBlank() ||
                repo.name.contains(searchQuery, ignoreCase = true) ||
                (repo.description?.contains(searchQuery, ignoreCase = true) == true) ||
                (repo.language?.contains(searchQuery, ignoreCase = true) == true)
            matchesVisibility && matchesQuery
        }

    val visibleTreeNodes: List<TreeNodeUi>
        get() = treeNodes.filter { node ->
            collapsedFolders.none { collapsedPath ->
                node.fullPath.startsWith("$collapsedPath/")
            }
        }

    val addedCount: Int get() = diffChanges.count { it.status == DiffStatus.ADDED }
    val modifiedCount: Int get() = diffChanges.count { it.status == DiffStatus.MODIFIED }
    val deletedCount: Int get() = diffChanges.count { it.status == DiffStatus.DELETED }
    val selectedChangesCount: Int get() = diffChanges.count { it.selected }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val tokenManager = TokenManager(appContext)
    private val apiService = RetrofitClient.createService(tokenManager)
    private val repository = GitHubRepository(apiService, tokenManager)

    private val _uiState = MutableStateFlow(
        AppUiState(
            isLoggedIn = tokenManager.hasToken(),
            maskedToken = tokenManager.getMaskedToken()
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        if (tokenManager.hasToken()) {
            loadInitialData()
        }
    }

    fun loginWithToken(token: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true, loginError = null) }
            val result = repository.loginAndSaveToken(token)
            result.fold(
                onSuccess = { user ->
                    _uiState.update {
                        it.copy(
                            isLoggedIn = true,
                            isLoggingIn = false,
                            loginError = null,
                            user = user,
                            maskedToken = tokenManager.getMaskedToken()
                        )
                    }
                    refreshRepositories()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoggingIn = false,
                            loginError = error.message ?: "Login gagal."
                        )
                    }
                }
            )
        }
    }

    fun loadInitialData() {
        refreshUserProfile()
        refreshRepositories()
    }

    fun refreshUserProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingUser = true) }
            repository.fetchCurrentUser().onSuccess { user ->
                _uiState.update { it.copy(user = user, isLoadingUser = false) }
            }.onFailure {
                _uiState.update { it.copy(isLoadingUser = false) }
            }
        }
    }

    fun refreshRepositories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRepos = true, repoError = null) }
            repository.fetchRepositories().fold(
                onSuccess = { repos ->
                    _uiState.update {
                        it.copy(
                            repositories = repos,
                            isLoadingRepos = false,
                            repoError = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingRepos = false,
                            repoError = error.message
                        )
                    }
                }
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateVisibilityFilter(filter: RepoVisibilityFilter) {
        _uiState.update { it.copy(visibilityFilter = filter) }
    }

    fun openCreateRepoDialog() {
        _uiState.update {
            it.copy(
                showCreateRepoDialog = true,
                createRepoError = null
            )
        }
    }

    fun dismissCreateRepoDialog() {
        if (_uiState.value.isCreatingRepo) return
        _uiState.update {
            it.copy(
                showCreateRepoDialog = false,
                createRepoError = null
            )
        }
    }

    fun createNewRepository(
        name: String,
        description: String,
        isPrivate: Boolean,
        autoInit: Boolean,
        gitignoreTemplate: String?,
        openAfterCreate: Boolean = true
    ) {
        if (_uiState.value.isCreatingRepo) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCreatingRepo = true,
                    createRepoError = null
                )
            }
            val result = repository.createRepository(
                name = name,
                description = description,
                isPrivate = isPrivate,
                autoInit = autoInit,
                gitignoreTemplate = gitignoreTemplate
            )
            result.fold(
                onSuccess = { newRepo ->
                    _uiState.update { state ->
                        val updatedList = listOf(newRepo) + state.repositories.filterNot { it.id == newRepo.id }
                        state.copy(
                            repositories = updatedList,
                            showCreateRepoDialog = false,
                            isCreatingRepo = false,
                            createRepoError = null
                        )
                    }
                    if (openAfterCreate) {
                        openRepository(newRepo)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isCreatingRepo = false,
                            createRepoError = error.message ?: "Gagal membuat repository."
                        )
                    }
                }
            )
        }
    }

    fun openRepository(repo: GitHubRepo) {
        _uiState.update {
            it.copy(
                selectedRepo = repo,
                treeNodes = emptyList(),
                collapsedFolders = emptySet(),
                treeError = null,
                workflowRuns = emptyList(),
                workflowError = null,
                workflowStatusBanner = null,
                showRepoSettingsDialog = false,
                repoSettingsError = null,
                repoSettingsBanner = null,
                showDeleteRepoConfirmDialog = false,
                deleteRepoError = null,
                selectedFolderUri = null,
                selectedFolderName = null,
                scannedLocalFiles = emptyList(),
                diffChanges = emptyList(),
                unchangedFileCount = 0,
                commitMessage = "Update ${repo.name} via ArGithuPash",
                pushResultMessage = null,
                pushIsError = false
            )
        }
        loadRepositoryTree(repo)
        loadRepositoryWorkflows(repo)
    }

    fun closeRepository() {
        _uiState.update {
            it.copy(
                selectedRepo = null,
                treeNodes = emptyList(),
                collapsedFolders = emptySet(),
                showRepoSettingsDialog = false,
                repoSettingsError = null,
                repoSettingsBanner = null,
                showDeleteRepoConfirmDialog = false,
                deleteRepoError = null,
                previewFileName = null,
                previewFileContent = null,
                selectedFolderUri = null,
                selectedFolderName = null,
                scannedLocalFiles = emptyList(),
                diffChanges = emptyList(),
                pushResultMessage = null
            )
        }
    }

    // --- Repository Settings (Rename, Visibility, Description, Delete) ---

    fun openRepoSettingsDialog() {
        _uiState.update {
            it.copy(
                showRepoSettingsDialog = true,
                repoSettingsError = null
            )
        }
    }

    fun dismissRepoSettingsDialog() {
        if (_uiState.value.isUpdatingRepo) return
        _uiState.update {
            it.copy(
                showRepoSettingsDialog = false,
                repoSettingsError = null
            )
        }
    }

    fun clearRepoSettingsBanner() {
        _uiState.update { it.copy(repoSettingsBanner = null) }
    }

    fun updateRepositorySettings(
        newName: String,
        description: String,
        isPrivate: Boolean
    ) {
        val currentRepo = _uiState.value.selectedRepo ?: return
        if (_uiState.value.isUpdatingRepo) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isUpdatingRepo = true,
                    repoSettingsError = null
                )
            }

            val result = repository.updateRepository(
                owner = currentRepo.owner.login,
                currentRepoName = currentRepo.name,
                newName = newName,
                description = description,
                isPrivate = isPrivate
            )

            result.fold(
                onSuccess = { updatedRepo ->
                    _uiState.update { state ->
                        val updatedRepos = state.repositories.map { item ->
                            if (item.id == updatedRepo.id) updatedRepo else item
                        }
                        state.copy(
                            repositories = updatedRepos,
                            selectedRepo = updatedRepo,
                            showRepoSettingsDialog = false,
                            isUpdatingRepo = false,
                            repoSettingsError = null,
                            repoSettingsBanner = "Pengaturan '${updatedRepo.name}' berhasil disimpan."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isUpdatingRepo = false,
                            repoSettingsError = error.message ?: "Gagal memperbarui pengaturan repository."
                        )
                    }
                }
            )
        }
    }

    fun openDeleteRepoConfirmDialog() {
        _uiState.update {
            it.copy(
                showRepoSettingsDialog = false,
                showDeleteRepoConfirmDialog = true,
                deleteRepoError = null
            )
        }
    }

    fun dismissDeleteRepoConfirmDialog() {
        if (_uiState.value.isDeletingRepo) return
        _uiState.update {
            it.copy(
                showDeleteRepoConfirmDialog = false,
                deleteRepoError = null
            )
        }
    }

    fun deleteCurrentRepository() {
        val currentRepo = _uiState.value.selectedRepo ?: return
        if (_uiState.value.isDeletingRepo) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDeletingRepo = true,
                    deleteRepoError = null
                )
            }

            val result = repository.deleteRepository(
                owner = currentRepo.owner.login,
                repoName = currentRepo.name
            )

            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            repositories = state.repositories.filterNot { it.id == currentRepo.id },
                            selectedRepo = null,
                            treeNodes = emptyList(),
                            collapsedFolders = emptySet(),
                            showRepoSettingsDialog = false,
                            showDeleteRepoConfirmDialog = false,
                            isDeletingRepo = false,
                            deleteRepoError = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isDeletingRepo = false,
                            deleteRepoError = error.message ?: "Gagal menghapus repository."
                        )
                    }
                }
            )
        }
    }

    fun loadRepositoryTree(repo: GitHubRepo) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTree = true, treeError = null) }
            repository.fetchDirectoryTree(repo.owner.login, repo.name, repo.defaultBranch).fold(
                onSuccess = { nodes ->
                    _uiState.update { state ->
                        val updatedDiff = if (state.scannedLocalFiles.isNotEmpty()) {
                            LocalFolderScanner.computeDiff(state.scannedLocalFiles, nodes)
                        } else {
                            state.diffChanges to state.unchangedFileCount
                        }
                        state.copy(
                            treeNodes = nodes,
                            isLoadingTree = false,
                            treeError = null,
                            diffChanges = updatedDiff.first,
                            unchangedFileCount = updatedDiff.second
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingTree = false,
                            treeError = error.message
                        )
                    }
                }
            )
        }
    }

    fun loadRepositoryWorkflows(repo: GitHubRepo) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWorkflows = true, workflowError = null) }
            repository.fetchWorkflowRuns(repo.owner.login, repo.name).fold(
                onSuccess = { runs ->
                    _uiState.update {
                        it.copy(
                            workflowRuns = runs,
                            isLoadingWorkflows = false,
                            workflowError = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingWorkflows = false,
                            workflowError = error.message
                        )
                    }
                }
            )
        }
    }

    // --- Workflow Artifact Download & Error Logs ---

    fun downloadWorkflowArtifact(run: WorkflowRun) {
        val repo = _uiState.value.selectedRepo ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadingRunId = run.id,
                    workflowStatusBanner = null
                )
            }
            val artifactsResult = repository.fetchRunArtifacts(repo.owner.login, repo.name, run.id)
            artifactsResult.fold(
                onSuccess = { artifacts ->
                    when {
                        artifacts.isEmpty() -> {
                            _uiState.update {
                                it.copy(
                                    downloadingRunId = null,
                                    workflowStatusBanner = "Tidak ada artifact APK tersedia (atau sudah kedaluwarsa) pada run #${run.runNumber}."
                                )
                            }
                        }
                        artifacts.size == 1 -> {
                            startSingleArtifactDownload(artifacts.first(), repo.name, run.runNumber)
                        }
                        else -> {
                            _uiState.update {
                                it.copy(
                                    downloadingRunId = null,
                                    availableArtifactsDialogRun = run,
                                    availableArtifactsList = artifacts
                                )
                            }
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            downloadingRunId = null,
                            workflowStatusBanner = err.message ?: "Gagal memeriksa artifact."
                        )
                    }
                }
            )
        }
    }

    fun selectArtifactToDownload(artifact: WorkflowArtifact) {
        val repo = _uiState.value.selectedRepo ?: return
        val run = _uiState.value.availableArtifactsDialogRun ?: return
        _uiState.update {
            it.copy(
                availableArtifactsDialogRun = null,
                availableArtifactsList = emptyList(),
                downloadingRunId = run.id
            )
        }
        viewModelScope.launch {
            startSingleArtifactDownload(artifact, repo.name, run.runNumber)
        }
    }

    fun dismissArtifactsDialog() {
        _uiState.update {
            it.copy(
                availableArtifactsDialogRun = null,
                availableArtifactsList = emptyList()
            )
        }
    }

    private suspend fun startSingleArtifactDownload(
        artifact: WorkflowArtifact,
        repoName: String,
        runNumber: Int
    ) {
        val dlResult = repository.enqueueArtifactDownload(appContext, artifact, repoName, runNumber)
        dlResult.fold(
            onSuccess = { savedFileName ->
                _uiState.update {
                    it.copy(
                        downloadingRunId = null,
                        workflowStatusBanner = "Mengunduh '$savedFileName' ke folder Download (cek bar notifikasi)."
                    )
                }
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(
                        downloadingRunId = null,
                        workflowStatusBanner = err.message ?: "Gagal mengunduh artifact."
                    )
                }
            }
        )
    }

    fun clearWorkflowBanner() {
        _uiState.update { it.copy(workflowStatusBanner = null) }
    }

    fun inspectWorkflowErrorLog(run: WorkflowRun) {
        val repo = _uiState.value.selectedRepo ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingErrorLog = true,
                    errorLogDialogRun = run,
                    errorLogResult = null
                )
            }
            val result = repository.fetchWorkflowErrorLogs(repo.owner.login, repo.name, run.id)
            result.fold(
                onSuccess = { logResult ->
                    _uiState.update {
                        it.copy(
                            isLoadingErrorLog = false,
                            errorLogResult = logResult
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingErrorLog = false,
                            errorLogResult = WorkflowErrorLogResult(
                                jobName = "Error",
                                failedSteps = emptyList(),
                                filteredErrorLines = err.message ?: "Gagal memuat log.",
                                fullTailLines = ""
                            )
                        )
                    }
                }
            )
        }
    }

    fun dismissErrorLogDialog() {
        _uiState.update {
            it.copy(
                isLoadingErrorLog = false,
                errorLogDialogRun = null,
                errorLogResult = null
            )
        }
    }

    // --- Select Local Folder, Diff & Push ---

    fun onLocalFolderSelected(treeUri: Uri) {
        val repo = _uiState.value.selectedRepo ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedFolderUri = treeUri,
                    isScanningLocalFolder = true,
                    scanProgressText = "Memulai pemindaian folder...",
                    pushResultMessage = null,
                    pushIsError = false
                )
            }

            try {
                // Ensure remote tree is up to date before computing diff
                var currentRemoteNodes = _uiState.value.treeNodes
                if (currentRemoteNodes.isEmpty()) {
                    repository.fetchDirectoryTree(repo.owner.login, repo.name, repo.defaultBranch)
                        .onSuccess { freshNodes ->
                            currentRemoteNodes = freshNodes
                            _uiState.update { it.copy(treeNodes = freshNodes) }
                        }
                }

                val (folderName, scannedFiles) = withContext(Dispatchers.IO) {
                    LocalFolderScanner.scanTreeUri(appContext, treeUri) { count, path ->
                        _uiState.update {
                            it.copy(scanProgressText = "Memindai ($count file): $path")
                        }
                    }
                }

                val (changes, unchanged) = withContext(Dispatchers.Default) {
                    LocalFolderScanner.computeDiff(scannedFiles, currentRemoteNodes)
                }

                _uiState.update {
                    it.copy(
                        selectedFolderName = folderName,
                        isScanningLocalFolder = false,
                        scanProgressText = "",
                        scannedLocalFiles = scannedFiles,
                        diffChanges = changes,
                        unchangedFileCount = unchanged
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isScanningLocalFolder = false,
                        scanProgressText = "",
                        pushResultMessage = "Gagal memindai folder: ${e.localizedMessage}",
                        pushIsError = true
                    )
                }
            }
        }
    }

    fun rescanSelectedFolder() {
        val uri = _uiState.value.selectedFolderUri ?: return
        onLocalFolderSelected(uri)
    }

    fun toggleDiffItemSelection(path: String) {
        _uiState.update { state ->
            val updated = state.diffChanges.map { item ->
                if (item.path == path) item.copy(selected = !item.selected) else item
            }
            state.copy(diffChanges = updated)
        }
    }

    fun setAllDeletedSelected(selected: Boolean) {
        _uiState.update { state ->
            val updated = state.diffChanges.map { item ->
                if (item.status == DiffStatus.DELETED) item.copy(selected = selected) else item
            }
            state.copy(diffChanges = updated)
        }
    }

    fun updateCommitMessage(message: String) {
        _uiState.update { it.copy(commitMessage = message) }
    }

    fun executePushToGitHub() {
        val repo = _uiState.value.selectedRepo ?: return
        val stateSnapshot = _uiState.value
        if (stateSnapshot.isPushing) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isPushing = true,
                    pushProgressText = "Menyiapkan proses push...",
                    pushResultMessage = null,
                    pushIsError = false
                )
            }

            val result = repository.pushChangesInSingleCommit(
                context = appContext,
                owner = repo.owner.login,
                repo = repo.name,
                branch = repo.defaultBranch,
                changes = stateSnapshot.diffChanges,
                commitMessage = stateSnapshot.commitMessage,
                onProgress = { step ->
                    _uiState.update { it.copy(pushProgressText = step) }
                }
            )

            result.fold(
                onSuccess = { shortSha ->
                    _uiState.update {
                        it.copy(
                            isPushing = false,
                            pushProgressText = "",
                            pushResultMessage = "Berhasil push ke branch '${repo.defaultBranch}' (commit $shortSha)!",
                            pushIsError = false
                        )
                    }
                    // Refresh remote tree and workflows after push
                    loadRepositoryTree(repo)
                    loadRepositoryWorkflows(repo)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isPushing = false,
                            pushProgressText = "",
                            pushResultMessage = error.message ?: "Push gagal.",
                            pushIsError = true
                        )
                    }
                }
            )
        }
    }

    // --- Directory Tree Controls ---

    fun toggleFolderCollapse(folderPath: String) {
        _uiState.update { state ->
            val updated = state.collapsedFolders.toMutableSet()
            if (updated.contains(folderPath)) {
                updated.remove(folderPath)
            } else {
                updated.add(folderPath)
            }
            state.copy(collapsedFolders = updated)
        }
    }

    fun expandAllFolders() {
        _uiState.update { it.copy(collapsedFolders = emptySet()) }
    }

    fun collapseAllFolders() {
        _uiState.update { state ->
            val allFolderPaths = state.treeNodes.filter { it.isFolder }.map { it.fullPath }.toSet()
            state.copy(collapsedFolders = allFolderPaths)
        }
    }

    fun openFilePreview(node: TreeNodeUi) {
        val repo = _uiState.value.selectedRepo ?: return
        if (node.isFolder) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    previewFileName = node.fullPath,
                    previewFileContent = null,
                    isLoadingFilePreview = true
                )
            }
            repository.fetchFilePreview(
                owner = repo.owner.login,
                repo = repo.name,
                path = node.fullPath,
                branch = repo.defaultBranch
            ).fold(
                onSuccess = { content ->
                    _uiState.update {
                        it.copy(
                            previewFileContent = content,
                            isLoadingFilePreview = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            previewFileContent = "Gagal memuat file: ${err.message}",
                            isLoadingFilePreview = false
                        )
                    }
                }
            )
        }
    }

    fun dismissFilePreview() {
        _uiState.update {
            it.copy(
                previewFileName = null,
                previewFileContent = null,
                isLoadingFilePreview = false
            )
        }
    }

    fun logout() {
        tokenManager.clearToken()
        _uiState.value = AppUiState(isLoggedIn = false)
    }
}
