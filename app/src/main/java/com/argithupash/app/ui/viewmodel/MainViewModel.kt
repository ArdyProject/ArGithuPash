package com.argithupash.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.argithupash.app.data.local.TokenManager
import com.argithupash.app.data.model.GitHubRepo
import com.argithupash.app.data.model.GitHubUser
import com.argithupash.app.data.model.TreeNodeUi
import com.argithupash.app.data.model.WorkflowRun
import com.argithupash.app.data.remote.RetrofitClient
import com.argithupash.app.data.repository.GitHubRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

    // Selected Repository & Directory Tree
    val selectedRepo: GitHubRepo? = null,
    val treeNodes: List<TreeNodeUi> = emptyList(),
    val collapsedFolders: Set<String> = emptySet(),
    val isLoadingTree: Boolean = false,
    val treeError: String? = null,

    // File Preview Dialog
    val previewFileName: String? = null,
    val previewFileContent: String? = null,
    val isLoadingFilePreview: Boolean = false,

    // Workflow Runs inside Selected Repo
    val workflowRuns: List<WorkflowRun> = emptyList(),
    val isLoadingWorkflows: Boolean = false,
    val workflowError: String? = null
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
            // Hide node if any of its ancestor folders is in collapsedFolders
            collapsedFolders.none { collapsedPath ->
                node.fullPath.startsWith("$collapsedPath/")
            }
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager(application.applicationContext)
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

    fun openRepository(repo: GitHubRepo) {
        _uiState.update {
            it.copy(
                selectedRepo = repo,
                treeNodes = emptyList(),
                collapsedFolders = emptySet(),
                treeError = null,
                workflowRuns = emptyList(),
                workflowError = null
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
                previewFileName = null,
                previewFileContent = null
            )
        }
    }

    fun loadRepositoryTree(repo: GitHubRepo) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTree = true, treeError = null) }
            repository.fetchDirectoryTree(repo.owner.login, repo.name, repo.defaultBranch).fold(
                onSuccess = { nodes ->
                    _uiState.update {
                        it.copy(
                            treeNodes = nodes,
                            isLoadingTree = false,
                            treeError = null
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
