package com.argithupash.app.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.argithupash.app.data.local.LocalFolderScanner
import com.argithupash.app.data.local.TokenManager
import com.argithupash.app.data.model.CommitDetailResponse
import com.argithupash.app.data.model.CommitListItem
import com.argithupash.app.data.model.CopilotChatMessage
import com.argithupash.app.data.model.CopilotModelOption
import com.argithupash.app.data.model.DiffChangeItem
import com.argithupash.app.data.model.DiffStatus
import com.argithupash.app.data.model.GitHubRepo
import com.argithupash.app.data.model.GitHubUser
import com.argithupash.app.data.model.TreeNodeUi
import com.argithupash.app.data.model.WorkflowArtifact
import com.argithupash.app.data.model.WorkflowRun
import com.argithupash.app.data.remote.RetrofitClient
import com.argithupash.app.data.repository.GitHubRepository
import com.argithupash.app.data.repository.WorkflowErrorLogResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AuthUiState(
    val isLoggedIn: Boolean = false,
    val isCheckingSession: Boolean = true,
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,
    val currentUser: GitHubUser? = null
)

data class RepoListUiState(
    val isLoading: Boolean = false,
    val repositories: List<GitHubRepo> = emptyList(),
    val searchQuery: String = "",
    val errorMessage: String? = null,
    val isCreatingRepo: Boolean = false,
    val isUpdatingRepo: Boolean = false,
    val isDeletingRepo: Boolean = false,
    val repoActionBanner: String? = null
)

data class RepoDetailUiState(
    val selectedRepo: GitHubRepo? = null,
    val activeSubTab: Int = 0, // 0 = Struktur File, 1 = History Commit, 2 = Workflow APK, 3 = Push Folder, 4 = GitHub Copilot
    val isLoadingTree: Boolean = false,
    val treeNodes: List<TreeNodeUi> = emptyList(),
    val expandedFolders: Set<String> = emptySet(),
    val previewFileName: String? = null,
    val previewFileContent: String? = null,
    val isLoadingPreview: Boolean = false,
    // Download Repo ZIP
    val isDownloadingZip: Boolean = false,
    // Commit History
    val isLoadingCommits: Boolean = false,
    val commits: List<CommitListItem> = emptyList(),
    val selectedCommitDetail: CommitDetailResponse? = null,
    val isLoadingCommitDetail: Boolean = false,
    // Workflows & Artifacts
    val isLoadingWorkflows: Boolean = false,
    val workflowRuns: List<WorkflowRun> = emptyList(),
    val runArtifactsMap: Map<Long, List<WorkflowArtifact>> = emptyMap(),
    val loadingArtifactsRunIds: Set<Long> = emptySet(),
    // Error Log Inspection
    val isLoadingErrorLog: Boolean = false,
    val activeErrorLogRunNumber: Int? = null,
    val activeErrorLogResult: WorkflowErrorLogResult? = null,
    // Local Folder Scan & Diff
    val selectedFolderName: String? = null,
    val isScanningLocal: Boolean = false,
    val diffItems: List<DiffChangeItem> = emptyList(),
    val deleteMissingRemoteFiles: Boolean = false,
    val commitMessage: String = "",
    val isPushing: Boolean = false,
    val pushProgressText: String = "",
    // GitHub Copilot Chat
    val copilotMessages: List<CopilotChatMessage> = emptyList(),
    val isCopilotThinking: Boolean = false,
    val selectedCopilotModel: CopilotModelOption = CopilotModelOption.GPT_4O_MINI,
    val copilotAttachedFilePath: String? = null,
    val copilotAttachedFileContent: String? = null,
    val isLoadingCopilotAttachment: Boolean = false,
    val copilotDraftPrompt: String = "",
    // Status banner
    val statusBanner: String? = null,
    val isStatusError: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager(application.applicationContext)
    private val apiService = RetrofitClient.createService(tokenManager)
    private val repository = GitHubRepository(apiService, tokenManager)

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _repoListState = MutableStateFlow(RepoListUiState())
    val repoListState: StateFlow<RepoListUiState> = _repoListState.asStateFlow()

    private val _repoDetailState = MutableStateFlow(RepoDetailUiState())
    val repoDetailState: StateFlow<RepoDetailUiState> = _repoDetailState.asStateFlow()

    init {
        checkExistingSession()
    }

    private fun checkExistingSession() {
        val savedToken = tokenManager.getToken()
        if (savedToken.isNullOrBlank()) {
            _authState.update { it.copy(isLoggedIn = false, isCheckingSession = false) }
            return
        }

        viewModelScope.launch {
            val userResult = repository.fetchCurrentUser()
            userResult.fold(
                onSuccess = { user ->
                    _authState.update {
                        it.copy(
                            isLoggedIn = true,
                            isCheckingSession = false,
                            currentUser = user,
                            loginError = null
                        )
                    }
                    loadRepositories()
                },
                onFailure = {
                    _authState.update {
                        it.copy(
                            isLoggedIn = true,
                            isCheckingSession = false
                        )
                    }
                    loadRepositories()
                }
            )
        }
    }

    fun loginWithToken(token: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoggingIn = true, loginError = null) }
            val result = repository.loginAndSaveToken(token)
            result.fold(
                onSuccess = { user ->
                    _authState.update {
                        it.copy(
                            isLoggedIn = true,
                            isLoggingIn = false,
                            currentUser = user,
                            loginError = null
                        )
                    }
                    loadRepositories()
                },
                onFailure = { err ->
                    _authState.update {
                        it.copy(
                            isLoggingIn = false,
                            loginError = err.message ?: "Autentikasi gagal."
                        )
                    }
                }
            )
        }
    }

    fun logout() {
        tokenManager.clearToken()
        _authState.value = AuthUiState(isLoggedIn = false, isCheckingSession = false)
        _repoListState.value = RepoListUiState()
        _repoDetailState.value = RepoDetailUiState()
    }

    fun updateSearchQuery(query: String) {
        _repoListState.update { it.copy(searchQuery = query) }
    }

    fun clearRepoActionBanner() {
        _repoListState.update { it.copy(repoActionBanner = null) }
    }

    fun loadRepositories() {
        viewModelScope.launch {
            _repoListState.update { it.copy(isLoading = true, errorMessage = null) }
            val userDeferred = repository.fetchCurrentUser()
            userDeferred.onSuccess { user ->
                _authState.update { it.copy(currentUser = user) }
            }

            val reposResult = repository.fetchRepositories()
            reposResult.fold(
                onSuccess = { repos ->
                    _repoListState.update {
                        it.copy(
                            isLoading = false,
                            repositories = repos,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _repoListState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Gagal memuat repository"
                        )
                    }
                }
            )
        }
    }

    fun createNewRepository(
        name: String,
        description: String,
        isPrivate: Boolean,
        autoInit: Boolean,
        gitignoreTemplate: String?,
        onCreated: (GitHubRepo) -> Unit
    ) {
        viewModelScope.launch {
            _repoListState.update { it.copy(isCreatingRepo = true, repoActionBanner = null) }
            val result = repository.createRepository(
                name = name,
                description = description,
                isPrivate = isPrivate,
                autoInit = autoInit,
                gitignoreTemplate = gitignoreTemplate
            )
            result.fold(
                onSuccess = { createdRepo ->
                    _repoListState.update {
                        it.copy(
                            isCreatingRepo = false,
                            repositories = listOf(createdRepo) + it.repositories,
                            repoActionBanner = "Repository '${createdRepo.name}' berhasil dibuat!"
                        )
                    }
                    onCreated(createdRepo)
                },
                onFailure = { err ->
                    _repoListState.update {
                        it.copy(
                            isCreatingRepo = false,
                            repoActionBanner = err.message ?: "Gagal membuat repository."
                        )
                    }
                }
            )
        }
    }

    fun updateRepositorySettings(
        repo: GitHubRepo,
        newName: String,
        newDescription: String,
        isPrivate: Boolean,
        onUpdated: (GitHubRepo) -> Unit = {}
    ) {
        viewModelScope.launch {
            _repoListState.update { it.copy(isUpdatingRepo = true, repoActionBanner = null) }
            val result = repository.updateRepository(
                owner = repo.owner.login,
                currentRepoName = repo.name,
                newName = newName,
                description = newDescription,
                isPrivate = isPrivate
            )
            result.fold(
                onSuccess = { updatedRepo ->
                    _repoListState.update { state ->
                        val updatedList = state.repositories.map { item ->
                            if (item.id == repo.id) updatedRepo else item
                        }
                        state.copy(
                            isUpdatingRepo = false,
                            repositories = updatedList,
                            repoActionBanner = "Repository '${updatedRepo.name}' berhasil diperbarui!"
                        )
                    }
                    if (_repoDetailState.value.selectedRepo?.id == repo.id) {
                        _repoDetailState.update {
                            it.copy(
                                selectedRepo = updatedRepo,
                                statusBanner = "Pengaturan repository diperbarui!",
                                isStatusError = false
                            )
                        }
                    }
                    onUpdated(updatedRepo)
                },
                onFailure = { err ->
                    _repoListState.update {
                        it.copy(
                            isUpdatingRepo = false,
                            repoActionBanner = err.message ?: "Gagal memperbarui repository."
                        )
                    }
                }
            )
        }
    }

    fun deleteRepositoryById(
        repo: GitHubRepo,
        onDeleted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _repoListState.update { it.copy(isDeletingRepo = true, repoActionBanner = null) }
            val result = repository.deleteRepository(
                owner = repo.owner.login,
                repoName = repo.name
            )
            result.fold(
                onSuccess = {
                    _repoListState.update { state ->
                        state.copy(
                            isDeletingRepo = false,
                            repositories = state.repositories.filterNot { it.id == repo.id },
                            repoActionBanner = "Repository '${repo.name}' telah dihapus permanen."
                        )
                    }
                    if (_repoDetailState.value.selectedRepo?.id == repo.id) {
                        _repoDetailState.value = RepoDetailUiState()
                    }
                    onDeleted()
                },
                onFailure = { err ->
                    _repoListState.update {
                        it.copy(
                            isDeletingRepo = false,
                            repoActionBanner = err.message ?: "Gagal menghapus repository."
                        )
                    }
                }
            )
        }
    }

    // --- Repository Detail Operations ---

    fun openRepository(repo: GitHubRepo) {
        val welcomeMsg = CopilotChatMessage(
            id = "welcome_${repo.id}",
            isUser = false,
            content = "Halo! Saya **GitHub Copilot** untuk repository **${repo.fullName}** (branch `${repo.defaultBranch}`).\n\nTanyakan apa saja seputar struktur kode, perbaikan bug, pembuatan `README.md`, atau analisa error build GitHub Actions!"
        )
        _repoDetailState.value = RepoDetailUiState(
            selectedRepo = repo,
            activeSubTab = 0,
            copilotMessages = listOf(welcomeMsg)
        )
        loadDirectoryTree(repo)
        loadCommitHistory(repo)
        loadWorkflowRuns(repo)
    }

    fun closeRepository() {
        _repoDetailState.value = RepoDetailUiState()
    }

    fun selectDetailSubTab(tabIndex: Int) {
        _repoDetailState.update { it.copy(activeSubTab = tabIndex) }
        val repo = _repoDetailState.value.selectedRepo ?: return
        if (tabIndex == 1 && _repoDetailState.value.commits.isEmpty()) {
            loadCommitHistory(repo)
        } else if (tabIndex == 2 && _repoDetailState.value.workflowRuns.isEmpty()) {
            loadWorkflowRuns(repo)
        }
    }

    fun clearDetailBanner() {
        _repoDetailState.update { it.copy(statusBanner = null, isStatusError = false) }
    }

    fun downloadRepoZip(context: Context) {
        val repo = _repoDetailState.value.selectedRepo ?: return
        if (_repoDetailState.value.isDownloadingZip) return

        viewModelScope.launch {
            _repoDetailState.update {
                it.copy(
                    isDownloadingZip = true,
                    statusBanner = "Menyiapkan unduhan ZIP '${repo.name}-${repo.defaultBranch}.zip'...",
                    isStatusError = false
                )
            }
            val result = repository.downloadRepositoryZip(
                context = context,
                owner = repo.owner.login,
                repoName = repo.name,
                branch = repo.defaultBranch
            )
            result.fold(
                onSuccess = { fileName ->
                    _repoDetailState.update {
                        it.copy(
                            isDownloadingZip = false,
                            statusBanner = "Mengunduh '$fileName' ke folder Download perangkat...",
                            isStatusError = false
                        )
                    }
                },
                onFailure = { err ->
                    _repoDetailState.update {
                        it.copy(
                            isDownloadingZip = false,
                            statusBanner = err.message ?: "Gagal mengunduh ZIP repository.",
                            isStatusError = true
                        )
                    }
                }
            )
        }
    }

    fun loadCommitHistory(repo: GitHubRepo? = _repoDetailState.value.selectedRepo) {
        val targetRepo = repo ?: return
        viewModelScope.launch {
            _repoDetailState.update { it.copy(isLoadingCommits = true) }
            val result = repository.fetchCommitHistory(
                owner = targetRepo.owner.login,
                repo = targetRepo.name,
                branch = targetRepo.defaultBranch
            )
            result.fold(
                onSuccess = { commitList ->
                    _repoDetailState.update {
                        it.copy(isLoadingCommits = false, commits = commitList)
                    }
                },
                onFailure = { err ->
                    _repoDetailState.update {
                        it.copy(
                            isLoadingCommits = false,
                            statusBanner = err.message,
                            isStatusError = true
                        )
                    }
                }
            )
        }
    }

    fun inspectCommitDetail(sha: String) {
        val repo = _repoDetailState.value.selectedRepo ?: return
        viewModelScope.launch {
            _repoDetailState.update {
                it.copy(isLoadingCommitDetail = true, selectedCommitDetail = null)
            }
            val result = repository.fetchCommitDetail(repo.owner.login, repo.name, sha)
            result.fold(
                onSuccess = { detail ->
                    _repoDetailState.update {
                        it.copy(isLoadingCommitDetail = false, selectedCommitDetail = detail)
                    }
                },
                onFailure = { err ->
                    _repoDetailState.update {
                        it.copy(
                            isLoadingCommitDetail = false,
                            statusBanner = err.message,
                            isStatusError = true
                        )
                    }
                }
            )
        }
    }

    fun closeCommitDetail() {
        _repoDetailState.update {
            it.copy(selectedCommitDetail = null, isLoadingCommitDetail = false)
        }
    }

    fun loadDirectoryTree(repo: GitHubRepo? = _repoDetailState.value.selectedRepo) {
        val targetRepo = repo ?: return
        viewModelScope.launch {
            _repoDetailState.update { it.copy(isLoadingTree = true) }
            val result = repository.fetchDirectoryTree(
                owner = targetRepo.owner.login,
                repo = targetRepo.name,
                branch = targetRepo.defaultBranch
            )
            result.fold(
                onSuccess = { nodes ->
                    _repoDetailState.update {
                        it.copy(isLoadingTree = false, treeNodes = nodes)
                    }
                },
                onFailure = { err ->
                    _repoDetailState.update {
                        it.copy(
                            isLoadingTree = false,
                            statusBanner = err.message,
                            isStatusError = true
                        )
                    }
                }
            )
        }
    }


    fun deleteRepositoryItems(paths: List<String>) {
        val repo = _repoDetailState.value.selectedRepo ?: return
        if (paths.isEmpty()) return
        viewModelScope.launch {
            _repoDetailState.update { it.copy(isLoadingTree = true, statusBanner = "Menghapus item...", isStatusError = false) }
            val result = repository.deleteRepositoryPaths(
                owner = repo.owner.login,
                repo = repo.name,
                branch = repo.defaultBranch,
                paths = paths,
                onProgress = { progress -> _repoDetailState.update { it.copy(statusBanner = progress) } }
            )
            result.onSuccess { message ->
                _repoDetailState.update { it.copy(statusBanner = message, isStatusError = false) }
                loadDirectoryTree(repo)
            }.onFailure { error ->
                _repoDetailState.update { it.copy(isLoadingTree = false, statusBanner = error.message ?: "Gagal menghapus item.", isStatusError = true) }
            }
        }
    }

    fun toggleFolderExpansion(folderPath: String) {
        _repoDetailState.update { state ->
            val current = state.expandedFolders.toMutableSet()
            if (current.contains(folderPath)) {
                current.remove(folderPath)
            } else {
                current.add(folderPath)
            }
            state.copy(expandedFolders = current)
        }
    }

    fun expandAllFolders() {
        _repoDetailState.update { state ->
            val allFolders = state.treeNodes.filter { it.isFolder }.map { it.fullPath }.toSet()
            state.copy(expandedFolders = allFolders)
        }
    }

    fun collapseAllFolders() {
        _repoDetailState.update { it.copy(expandedFolders = emptySet()) }
    }

    fun previewFile(node: TreeNodeUi) {
        val repo = _repoDetailState.value.selectedRepo ?: return
        if (node.isFolder) return

        viewModelScope.launch {
            _repoDetailState.update {
                it.copy(
                    previewFileName = node.fullPath,
                    previewFileContent = null,
                    isLoadingPreview = true
                )
            }
            val result = repository.fetchFilePreview(
                owner = repo.owner.login,
                repo = repo.name,
                path = node.fullPath,
                branch = repo.defaultBranch
            )
            result.fold(
                onSuccess = { content ->
                    _repoDetailState.update {
                        it.copy(previewFileContent = content, isLoadingPreview = false)
                    }
                },
                onFailure = { err ->
                    _repoDetailState.update {
                        it.copy(
                            previewFileContent = "Error: ${err.message}",
                            isLoadingPreview = false
                        )
                    }
                }
            )
        }
    }

    fun closeFilePreview() {
        _repoDetailState.update {
            it.copy(previewFileName = null, previewFileContent = null, isLoadingPreview = false)
        }
    }

    // --- GitHub Actions Workflows & APK Artifacts ---

    fun loadWorkflowRuns(repo: GitHubRepo? = _repoDetailState.value.selectedRepo) {
        val targetRepo = repo ?: return
        viewModelScope.launch {
            _repoDetailState.update { it.copy(isLoadingWorkflows = true) }
            val result = repository.fetchWorkflowRuns(targetRepo.owner.login, targetRepo.name)
            result.fold(
                onSuccess = { runs ->
                    _repoDetailState.update {
                        it.copy(isLoadingWorkflows = false, workflowRuns = runs)
                    }
                    runs.filter { it.conclusion == "success" }.take(6).forEach { successRun ->
                        loadArtifactsForRun(successRun.id)
                    }
                },
                onFailure = { err ->
                    _repoDetailState.update {
                        it.copy(
                            isLoadingWorkflows = false,
                            statusBanner = err.message,
                            isStatusError = true
                        )
                    }
                }
            )
        }
    }

    fun loadArtifactsForRun(runId: Long) {
        val repo = _repoDetailState.value.selectedRepo ?: return
        viewModelScope.launch {
            _repoDetailState.update {
                it.copy(loadingArtifactsRunIds = it.loadingArtifactsRunIds + runId)
            }
            val result = repository.fetchRunArtifacts(repo.owner.login, repo.name, runId)
            result.fold(
                onSuccess = { artifacts ->
                    _repoDetailState.update {
                        it.copy(
                            loadingArtifactsRunIds = it.loadingArtifactsRunIds - runId,
                            runArtifactsMap = it.runArtifactsMap + (runId to artifacts)
                        )
                    }
                },
                onFailure = {
                    _repoDetailState.update {
                        it.copy(loadingArtifactsRunIds = it.loadingArtifactsRunIds - runId)
                    }
                }
            )
        }
    }

    fun downloadArtifact(context: Context, artifact: WorkflowArtifact, runNumber: Int) {
        val repo = _repoDetailState.value.selectedRepo ?: return
        viewModelScope.launch {
            val result = repository.enqueueArtifactDownload(
                context = context,
                artifact = artifact,
                repoName = repo.name,
                runNumber = runNumber
            )
            result.fold(
                onSuccess = { fileName ->
                    _repoDetailState.update {
                        it.copy(
                            statusBanner = "Mengunduh '$fileName' ke folder Download...",
                            isStatusError = false
                        )
                    }
                },
                onFailure = { err ->
                    _repoDetailState.update {
                        it.copy(
                            statusBanner = err.message ?: "Gagal mengunduh artifact",
                            isStatusError = true
                        )
                    }
                }
            )
        }
    }

    fun inspectWorkflowErrorLog(run: WorkflowRun) {
        val repo = _repoDetailState.value.selectedRepo ?: return
        viewModelScope.launch {
            _repoDetailState.update {
                it.copy(
                    isLoadingErrorLog = true,
                    activeErrorLogRunNumber = run.runNumber,
                    activeErrorLogResult = null
                )
            }
            val result = repository.fetchWorkflowErrorLogs(
                owner = repo.owner.login,
                repo = repo.name,
                runId = run.id
            )
            result.fold(
                onSuccess = { errorLogResult ->
                    _repoDetailState.update {
                        it.copy(
                            isLoadingErrorLog = false,
                            activeErrorLogResult = errorLogResult
                        )
                    }
                },
                onFailure = { err ->
                    _repoDetailState.update {
                        it.copy(
                            isLoadingErrorLog = false,
                            activeErrorLogRunNumber = null,
                            statusBanner = err.message ?: "Gagal memuat log error.",
                            isStatusError = true
                        )
                    }
                }
            )
        }
    }

    fun closeErrorLogDialog() {
        _repoDetailState.update {
            it.copy(
                isLoadingErrorLog = false,
                activeErrorLogRunNumber = null,
                activeErrorLogResult = null
            )
        }
    }

    // --- GitHub Copilot AI Assistant ---

    fun selectCopilotModel(model: CopilotModelOption) {
        _repoDetailState.update { it.copy(selectedCopilotModel = model) }
    }

    fun updateCopilotDraftPrompt(text: String) {
        _repoDetailState.update { it.copy(copilotDraftPrompt = text) }
    }

    fun attachFileToCopilot(filePath: String) {
        val repo = _repoDetailState.value.selectedRepo ?: return
        viewModelScope.launch {
            _repoDetailState.update {
                it.copy(
                    isLoadingCopilotAttachment = true,
                    copilotAttachedFilePath = filePath,
                    copilotAttachedFileContent = null
                )
            }
            val result = repository.fetchFilePreview(
                owner = repo.owner.login,
                repo = repo.name,
                path = filePath,
                branch = repo.defaultBranch
            )
            result.fold(
                onSuccess = { content ->
                    _repoDetailState.update {
                        it.copy(
                            isLoadingCopilotAttachment = false,
                            copilotAttachedFileContent = content
                        )
                    }
                },
                onFailure = { err ->
                    _repoDetailState.update {
                        it.copy(
                            isLoadingCopilotAttachment = false,
                            copilotAttachedFilePath = null,
                            statusBanner = err.message ?: "Gagal melampirkan file.",
                            isStatusError = true
                        )
                    }
                }
            )
        }
    }

    fun clearCopilotAttachment() {
        _repoDetailState.update {
            it.copy(
                copilotAttachedFilePath = null,
                copilotAttachedFileContent = null,
                isLoadingCopilotAttachment = false
            )
        }
    }

    fun clearCopilotChat() {
        val repo = _repoDetailState.value.selectedRepo
        val welcomeMsg = CopilotChatMessage(
            id = "welcome_${UUID.randomUUID()}",
            isUser = false,
            content = "Riwayat percakapan dibersihkan. Ada yang bisa GitHub Copilot bantu untuk **${repo?.name ?: "repository ini"}**?"
        )
        _repoDetailState.update {
            it.copy(
                copilotMessages = listOf(welcomeMsg),
                copilotAttachedFilePath = null,
                copilotAttachedFileContent = null
            )
        }
    }

    fun sendErrorLogToCopilot(errorLogText: String, jobName: String) {
        closeErrorLogDialog()
        _repoDetailState.update {
            it.copy(
                activeSubTab = 4,
                copilotAttachedFilePath = "workflow-error-$jobName.log",
                copilotAttachedFileContent = errorLogText
            )
        }
        sendCopilotPrompt("Analisa log error build GitHub Actions ini, jelaskan akar masalahnya, dan berikan solusi perbaikannya:")
    }

    fun sendCopilotPrompt(rawPrompt: String) {
        val repo = _repoDetailState.value.selectedRepo ?: return
        val prompt = rawPrompt.trim()
        if (prompt.isBlank() || _repoDetailState.value.isCopilotThinking) return

        val attachedName = _repoDetailState.value.copilotAttachedFilePath
        val attachedContent = _repoDetailState.value.copilotAttachedFileContent
        val currentHistory = _repoDetailState.value.copilotMessages
        val selectedModel = _repoDetailState.value.selectedCopilotModel
        val treeNodes = _repoDetailState.value.treeNodes

        val userMessage = CopilotChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            content = prompt,
            attachedFileName = attachedName
        )

        _repoDetailState.update {
            it.copy(
                copilotMessages = it.copilotMessages + userMessage,
                copilotDraftPrompt = "",
                isCopilotThinking = true,
                copilotAttachedFilePath = null,
                copilotAttachedFileContent = null
            )
        }

        viewModelScope.launch {
            val result = repository.askGitHubCopilot(
                repo = repo,
                treeNodes = treeNodes,
                conversationHistory = currentHistory,
                userPrompt = prompt,
                attachedFileName = attachedName,
                attachedFileContent = attachedContent,
                modelOption = selectedModel
            )

            result.fold(
                onSuccess = { reply ->
                    val aiMessage = CopilotChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        content = reply
                    )
                    _repoDetailState.update {
                        it.copy(
                            copilotMessages = it.copilotMessages + aiMessage,
                            isCopilotThinking = false
                        )
                    }
                },
                onFailure = { err ->
                    val errMessage = CopilotChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        content = err.message ?: "Gagal mendapatkan respons dari GitHub Copilot.",
                        isError = true
                    )
                    _repoDetailState.update {
                        it.copy(
                            copilotMessages = it.copilotMessages + errMessage,
                            isCopilotThinking = false
                        )
                    }
                }
            )
        }
    }

    // --- Local Folder Scanner & Diff Computation ---

    fun onLocalFolderPicked(context: Context, treeUri: Uri) {
        viewModelScope.launch {
            _repoDetailState.update {
                it.copy(isScanningLocal = true, statusBanner = null)
            }
            try {
                val (folderName, localFiles) = LocalFolderScanner.scanTreeUri(context, treeUri)
                val remoteBlobs = _repoDetailState.value.treeNodes.filter { !it.isFolder }
                val remoteMap = remoteBlobs.associateBy { it.fullPath }
                val localMap = localFiles.associateBy { it.relativePath }

                val computedDiffs = mutableListOf<DiffChangeItem>()

                for (localFile in localFiles) {
                    val remoteItem = remoteMap[localFile.relativePath]
                    if (remoteItem == null) {
                        computedDiffs.add(
                            DiffChangeItem(
                                path = localFile.relativePath,
                                status = DiffStatus.ADDED,
                                localFile = localFile,
                                remoteSha = null,
                                selected = true
                            )
                        )
                    } else if (remoteItem.sha != localFile.gitBlobSha) {
                        computedDiffs.add(
                            DiffChangeItem(
                                path = localFile.relativePath,
                                status = DiffStatus.MODIFIED,
                                localFile = localFile,
                                remoteSha = remoteItem.sha,
                                selected = true
                            )
                        )
                    }
                }

                val allowDelete = _repoDetailState.value.deleteMissingRemoteFiles
                for (remoteItem in remoteBlobs) {
                    if (!localMap.containsKey(remoteItem.fullPath)) {
                        computedDiffs.add(
                            DiffChangeItem(
                                path = remoteItem.fullPath,
                                status = DiffStatus.DELETED,
                                localFile = null,
                                remoteSha = remoteItem.sha,
                                selected = allowDelete
                            )
                        )
                    }
                }

                val sortedDiffs = computedDiffs.sortedWith(
                    compareBy<DiffChangeItem> { it.status.ordinal }.thenBy { it.path.lowercase() }
                )

                _repoDetailState.update {
                    it.copy(
                        selectedFolderName = folderName,
                        isScanningLocal = false,
                        diffItems = sortedDiffs,
                        commitMessage = if (it.commitMessage.isBlank()) "Update project via ArGithuPash" else it.commitMessage
                    )
                }
            } catch (e: Exception) {
                _repoDetailState.update {
                    it.copy(
                        isScanningLocal = false,
                        statusBanner = "Gagal memindai folder lokal: ${e.localizedMessage}",
                        isStatusError = true
                    )
                }
            }
        }
    }

    fun toggleDiffItemSelection(path: String) {
        _repoDetailState.update { state ->
            val updated = state.diffItems.map { item ->
                if (item.path == path) item.copy(selected = !item.selected) else item
            }
            state.copy(diffItems = updated)
        }
    }

    fun toggleDeleteMissingFiles(enabled: Boolean) {
        _repoDetailState.update { state ->
            val updated = state.diffItems.map { item ->
                if (item.status == DiffStatus.DELETED) item.copy(selected = enabled) else item
            }
            state.copy(deleteMissingRemoteFiles = enabled, diffItems = updated)
        }
    }

    fun updateCommitMessage(msg: String) {
        _repoDetailState.update { it.copy(commitMessage = msg) }
    }

    fun pushSelectedChanges(context: Context) {
        val state = _repoDetailState.value
        val repo = state.selectedRepo ?: return
        if (state.isPushing) return

        viewModelScope.launch {
            _repoDetailState.update {
                it.copy(
                    isPushing = true,
                    pushProgressText = "Memulai proses commit...",
                    statusBanner = null
                )
            }

            val result = repository.pushChangesInSingleCommit(
                context = context,
                owner = repo.owner.login,
                repo = repo.name,
                branch = repo.defaultBranch,
                changes = state.diffItems,
                commitMessage = state.commitMessage,
                onProgress = { progress ->
                    _repoDetailState.update { it.copy(pushProgressText = progress) }
                }
            )

            result.fold(
                onSuccess = { shortSha ->
                    _repoDetailState.update {
                        it.copy(
                            isPushing = false,
                            pushProgressText = "",
                            diffItems = emptyList(),
                            selectedFolderName = null,
                            statusBanner = "Berhasil push 1 commit ($shortSha) ke branch '${repo.defaultBranch}'!",
                            isStatusError = false,
                            activeSubTab = 0
                        )
                    }
                    loadDirectoryTree(repo)
                    loadCommitHistory(repo)
                    loadWorkflowRuns(repo)
                },
                onFailure = { err ->
                    _repoDetailState.update {
                        it.copy(
                            isPushing = false,
                            pushProgressText = "",
                            statusBanner = err.message ?: "Gagal melakukan push ke GitHub.",
                            isStatusError = true
                        )
                    }
                }
            )
        }
    }
}
