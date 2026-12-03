package com.argithupash.app.data.model

import android.net.Uri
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

data class CreateRepoRequest(
    val name: String,
    val description: String? = null,
    val private: Boolean = false,
    @SerializedName("auto_init")
    val autoInit: Boolean = true,
    @SerializedName("gitignore_template")
    val gitignoreTemplate: String? = null
)

data class UpdateRepoRequest(
    val name: String? = null,
    val description: String? = null,
    val private: Boolean? = null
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

// --- Commit History Models ---

data class CommitListItem(
    val sha: String,
    @SerializedName("html_url")
    val htmlUrl: String?,
    val commit: CommitCoreInfo,
    val author: CommitUserBrief?
)

data class CommitCoreInfo(
    val message: String,
    val author: CommitAuthorInfo?
)

data class CommitAuthorInfo(
    val name: String?,
    val email: String?,
    val date: String?
)

data class CommitUserBrief(
    val login: String?,
    @SerializedName("avatar_url")
    val avatarUrl: String?
)

data class CommitDetailResponse(
    val sha: String,
    val commit: CommitCoreInfo,
    val author: CommitUserBrief?,
    val stats: CommitStats?,
    val files: List<CommitChangedFile>? = emptyList()
)

data class CommitStats(
    val total: Int = 0,
    val additions: Int = 0,
    val deletions: Int = 0
)

data class CommitChangedFile(
    val filename: String,
    val status: String?,
    val additions: Int = 0,
    val deletions: Int = 0,
    val changes: Int = 0
)

// --- GitHub Actions Workflows, Artifacts & Jobs ---

data class WorkflowRunsResponse(
    @SerializedName("total_count")
    val totalCount: Int,
    @SerializedName("workflow_runs")
    val workflowRuns: List<WorkflowRun>
)

data class WorkflowRun(
    val id: Long,
    val name: String?,
    val status: String?,
    val conclusion: String?,
    @SerializedName("head_branch")
    val headBranch: String?,
    @SerializedName("created_at")
    val createdAt: String?,
    @SerializedName("run_number")
    val runNumber: Int = 0,
    @SerializedName("head_commit")
    val headCommit: WorkflowHeadCommit? = null
)

data class WorkflowHeadCommit(
    val message: String?
)

data class WorkflowArtifactsResponse(
    @SerializedName("total_count")
    val totalCount: Int,
    val artifacts: List<WorkflowArtifact>
)

data class WorkflowArtifact(
    val id: Long,
    val name: String,
    @SerializedName("size_in_bytes")
    val sizeInBytes: Long,
    @SerializedName("archive_download_url")
    val archiveDownloadUrl: String,
    val expired: Boolean
)

data class WorkflowJobsResponse(
    @SerializedName("total_count")
    val totalCount: Int,
    val jobs: List<WorkflowJob>
)

data class WorkflowJob(
    val id: Long,
    val name: String,
    val status: String?,
    val conclusion: String?,
    val steps: List<WorkflowStep>? = emptyList()
)

data class WorkflowStep(
    val name: String,
    val status: String?,
    val conclusion: String?,
    val number: Int
)

// --- Git Low-Level Data API Models ---

data class GitRefResponse(
    val ref: String,
    @SerializedName("object")
    val refObject: GitRefObject
)

data class GitRefObject(
    val sha: String,
    val type: String
)

data class GitCommitResponse(
    val sha: String,
    val tree: GitCommitTreeRef
)

data class GitCommitTreeRef(
    val sha: String
)

data class CreateBlobRequest(
    val content: String,
    val encoding: String = "base64"
)

data class CreateBlobResponse(
    val sha: String,
    val url: String
)

data class CreateTreeRequest(
    @SerializedName("base_tree")
    val baseTree: String?,
    val tree: List<CreateTreeEntry>
)

data class CreateTreeEntry(
    val path: String,
    val mode: String = "100644",
    val type: String = "blob",
    val sha: String?
)

data class CreateTreeResponse(
    val sha: String
)

data class CreateCommitRequest(
    val message: String,
    val tree: String,
    val parents: List<String>
)

data class CreateCommitResponse(
    val sha: String
)

data class UpdateRefRequest(
    val sha: String,
    val force: Boolean = false
)

data class PutFileContentRequest(
    val message: String,
    val content: String,
    val branch: String
)

data class PutFileContentResponse(
    val commit: GitCommitResponse?
)

// --- UI & Local Diff Models ---

data class TreeNodeUi(
    val name: String,
    val fullPath: String,
    val parentPath: String,
    val depth: Int,
    val isFolder: Boolean,
    val size: Long?,
    val sha: String
)

data class LocalScannedFile(
    val relativePath: String,
    val uri: Uri,
    val sizeBytes: Long,
    val gitBlobSha: String
)

enum class DiffStatus {
    ADDED,
    MODIFIED,
    DELETED
}

data class DiffChangeItem(
    val path: String,
    val status: DiffStatus,
    val localFile: LocalScannedFile?,
    val remoteSha: String?,
    val selected: Boolean = true
)

// --- GitHub Copilot Chat Models ---

data class CopilotChatMessage(
    val id: String,
    val isUser: Boolean,
    val content: String,
    val attachedFileName: String? = null,
    val isError: Boolean = false
)

enum class CopilotModelOption(val modelId: String, val label: String) {
    GPT_4O_MINI("openai/gpt-4o-mini", "GPT-4o Mini"),
    GPT_4O("openai/gpt-4o", "GPT-4o"),
    O3_MINI("openai/o3-mini", "o3-mini")
}
