package com.argithupash.app.data.model

import com.google.gson.annotations.SerializedName

data class GitHubUser(
    val id: Long,
    val login: String,
    val name: String?,
    @SerializedName("avatar_url")
    val avatarUrl: String?,
    val bio: String?,
    @SerializedName("html_url")
    val htmlUrl: String,
    @SerializedName("public_repos")
    val publicRepos: Int = 0,
    @SerializedName("total_private_repos")
    val totalPrivateRepos: Int? = 0,
    val followers: Int = 0,
    val following: Int = 0,
    @SerializedName("created_at")
    val createdAt: String? = null
)

data class GitHubRepo(
    val id: Long,
    val name: String,
    @SerializedName("full_name")
    val fullName: String,
    val private: Boolean,
    val description: String?,
    @SerializedName("html_url")
    val htmlUrl: String,
    val language: String?,
    @SerializedName("default_branch")
    val defaultBranch: String,
    @SerializedName("updated_at")
    val updatedAt: String,
    @SerializedName("stargazers_count")
    val stargazersCount: Int = 0,
    @SerializedName("forks_count")
    val forksCount: Int = 0,
    val owner: RepoOwner
)

data class RepoOwner(
    val login: String,
    @SerializedName("avatar_url")
    val avatarUrl: String?
)

data class GitTreeResponse(
    val sha: String,
    val url: String,
    val tree: List<GitTreeItem>,
    val truncated: Boolean
)

data class GitTreeItem(
    val path: String,
    val mode: String,
    val type: String, // "tree" = folder, "blob" = file
    val sha: String,
    val size: Long? = null,
    val url: String? = null
)

data class FileContentResponse(
    val name: String,
    val path: String,
    val sha: String,
    val size: Long,
    val content: String?,
    val encoding: String?,
    @SerializedName("html_url")
    val htmlUrl: String?
)

data class WorkflowRunsResponse(
    @SerializedName("total_count")
    val totalCount: Int,
    @SerializedName("workflow_runs")
    val workflowRuns: List<WorkflowRun>
)

data class WorkflowRun(
    val id: Long,
    val name: String?,
    val status: String?,      // queued, in_progress, completed
    val conclusion: String?,  // success, failure, cancelled, skipped
    @SerializedName("head_branch")
    val headBranch: String?,
    @SerializedName("created_at")
    val createdAt: String?,
    @SerializedName("run_number")
    val runNumber: Int = 0
)

/**
 * UI representation for hierarchical Directory Tree rendering
 */
data class TreeNodeUi(
    val name: String,
    val fullPath: String,
    val parentPath: String,
    val depth: Int,
    val isFolder: Boolean,
    val size: Long?,
    val sha: String
)
