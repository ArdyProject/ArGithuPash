package com.argithupash.app.data.repository

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Base64
import com.argithupash.app.data.local.TokenManager
import com.argithupash.app.data.model.CommitDetailResponse
import com.argithupash.app.data.model.CommitListItem
import com.argithupash.app.data.model.CopilotChatMessage
import com.argithupash.app.data.model.CopilotModelOption
import com.argithupash.app.data.model.CreateBlobRequest
import com.argithupash.app.data.model.CreateCommitRequest
import com.argithupash.app.data.model.CreateRepoRequest
import com.argithupash.app.data.model.CreateTreeEntry
import com.argithupash.app.data.model.CreateTreeRequest
import com.argithupash.app.data.model.DiffChangeItem
import com.argithupash.app.data.model.DiffStatus
import com.argithupash.app.data.model.GitHubRepo
import com.argithupash.app.data.model.GitHubUser
import com.argithupash.app.data.model.GitTreeItem
import com.argithupash.app.data.model.PutFileContentRequest
import com.argithupash.app.data.model.TreeNodeUi
import com.argithupash.app.data.model.UpdateRefRequest
import com.argithupash.app.data.model.UpdateRepoRequest
import com.argithupash.app.data.model.WorkflowArtifact
import com.argithupash.app.data.model.WorkflowRun
import com.argithupash.app.data.remote.GitHubApiService
import com.argithupash.app.data.remote.RetrofitClient
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class WorkflowErrorLogResult(
    val jobName: String,
    val failedSteps: List<String>,
    val filteredErrorLines: String,
    val fullTailLines: String
)

class GitHubRepository(
    private val apiService: GitHubApiService,
    private val tokenManager: TokenManager
) {

    private val copilotHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    suspend fun loginAndSaveToken(rawToken: String): Result<GitHubUser> {
        val cleanToken = rawToken.trim()
        if (cleanToken.isBlank()) {
            return Result.failure(IllegalArgumentException("Token tidak boleh kosong."))
        }

        return try {
            val response = apiService.verifyUser("Bearer $cleanToken")
            if (response.isSuccessful && response.body() != null) {
                val user = response.body()!!
                tokenManager.saveToken(cleanToken)
                Result.success(user)
            } else {
                val msg = when (response.code()) {
                    401 -> "Token tidak valid atau sudah kedaluwarsa (401 Unauthorized)."
                    403 -> "Akses ditolak / Rate limit tercapai (403 Forbidden)."
                    else -> "Gagal verifikasi token (HTTP ${response.code()})."
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal terhubung ke GitHub: ${e.localizedMessage ?: "Periksa koneksi internet"}"))
        }
    }

    suspend fun fetchCurrentUser(): Result<GitHubUser> {
        return try {
            val response = apiService.getAuthenticatedUser()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Gagal memuat profil akun (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Koneksi bermasalah: ${e.localizedMessage}"))
        }
    }

    suspend fun fetchRepositories(): Result<List<GitHubRepo>> {
        return try {
            val response = apiService.getUserRepositories()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Gagal memuat daftar repository (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Koneksi bermasalah: ${e.localizedMessage}"))
        }
    }

    suspend fun createRepository(
        name: String,
        description: String?,
        isPrivate: Boolean,
        autoInit: Boolean,
        gitignoreTemplate: String?
    ): Result<GitHubRepo> {
        val cleanName = name.trim().replace(" ", "-")
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama repository tidak boleh kosong."))
        }

        return try {
            val response = apiService.createRepository(
                CreateRepoRequest(
                    name = cleanName,
                    description = description?.trim()?.takeIf { it.isNotBlank() },
                    private = isPrivate,
                    autoInit = autoInit,
                    gitignoreTemplate = gitignoreTemplate?.takeIf { it.isNotBlank() }
                )
            )
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val msg = when (response.code()) {
                    401 -> "Sesi tidak valid (401 Unauthorized)."
                    403 -> "Token tidak memiliki izin membuat repository (pastikan scope 'repo' aktif)."
                    422 -> "Nama repository '$cleanName' sudah digunakan atau tidak valid (422)."
                    else -> "Gagal membuat repository (HTTP ${response.code()})."
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal terhubung ke GitHub: ${e.localizedMessage ?: "Periksa koneksi internet"}"))
        }
    }

    suspend fun updateRepository(
        owner: String,
        currentRepoName: String,
        newName: String,
        description: String,
        isPrivate: Boolean
    ): Result<GitHubRepo> {
        val cleanName = newName.trim().replace(" ", "-")
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama repository tidak boleh kosong."))
        }

        return try {
            val response = apiService.updateRepository(
                owner = owner,
                repo = currentRepoName,
                body = UpdateRepoRequest(
                    name = cleanName,
                    description = description.trim(),
                    private = isPrivate
                )
            )
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val msg = when (response.code()) {
                    401 -> "Sesi tidak valid (401 Unauthorized)."
                    403 -> "Token tidak memiliki izin mengubah repository (pastikan scope 'repo' aktif)."
                    404 -> "Repository tidak ditemukan atau kamu bukan admin repository ini (404)."
                    422 -> "Nama repository '$cleanName' sudah dipakai atau tidak valid (422)."
                    else -> "Gagal memperbarui repository (HTTP ${response.code()})."
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal terhubung ke GitHub: ${e.localizedMessage ?: "Periksa koneksi internet"}"))
        }
    }

    suspend fun deleteRepository(
        owner: String,
        repoName: String
    ): Result<Unit> {
        return try {
            val response = apiService.deleteRepository(owner = owner, repo = repoName)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val msg = when (response.code()) {
                    401 -> "Sesi tidak valid (401 Unauthorized)."
                    403 -> "Akses ditolak (403): Pastikan Classic Token mencentang scope 'delete_repo' di GitHub!"
                    404 -> "Repository tidak ditemukan atau kamu tidak memiliki hak hapus (404)."
                    else -> "Gagal menghapus repository (HTTP ${response.code()})."
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal terhubung ke GitHub: ${e.localizedMessage ?: "Periksa koneksi internet"}"))
        }
    }

    /**
     * Downloads the full source code ZIP archive of a repository branch
     * via Android's DownloadManager.
     */
    suspend fun downloadRepositoryZip(
        context: Context,
        owner: String,
        repoName: String,
        branch: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getToken()
                ?: return@withContext Result.failure(Exception("Token tidak ditemukan. Silakan login ulang."))

            val zipballApiUrl = "https://api.github.com/repos/$owner/$repoName/zipball/$branch"
            val resolvedUrl = RetrofitClient.resolveArtifactRedirectUrl(
                archiveDownloadUrl = zipballApiUrl,
                token = token
            )

            val sanitizedRepo = repoName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val sanitizedBranch = branch.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val fileName = "${sanitizedRepo}-${sanitizedBranch}.zip"

            val request = DownloadManager.Request(Uri.parse(resolvedUrl)).apply {
                setTitle(fileName)
                setDescription("Mengunduh source code ZIP $owner/$repoName ($branch)")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setMimeType("application/zip")
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                if (resolvedUrl == zipballApiUrl) {
                    addRequestHeader("Authorization", "Bearer $token")
                    addRequestHeader("Accept", "application/vnd.github+json")
                }
            }

            val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadManager.enqueue(request)
            Result.success(fileName)
        } catch (e: Exception) {
            Result.failure(Exception("Gagal mengunduh ZIP repository: ${e.localizedMessage}"))
        }
    }

    suspend fun fetchCommitHistory(
        owner: String,
        repo: String,
        branch: String
    ): Result<List<CommitListItem>> {
        return try {
            val response = apiService.getRepositoryCommits(owner, repo, branch, perPage = 35)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else if (response.code() == 409 || response.code() == 404) {
                Result.success(emptyList())
            } else {
                Result.failure(Exception("Gagal memuat riwayat commit (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error memuat commit: ${e.localizedMessage}"))
        }
    }

    suspend fun fetchCommitDetail(
        owner: String,
        repo: String,
        sha: String
    ): Result<CommitDetailResponse> {
        return try {
            val response = apiService.getCommitDetail(owner, repo, sha)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Gagal memuat detail commit (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error detail commit: ${e.localizedMessage}"))
        }
    }

    suspend fun fetchDirectoryTree(owner: String, repo: String, branch: String): Result<List<TreeNodeUi>> {
        return try {
            val response = apiService.getRepositoryTree(owner, repo, branch, recursive = 1)
            if (response.isSuccessful && response.body() != null) {
                val rawItems = response.body()!!.tree
                Result.success(buildSortedTreeNodes(rawItems))
            } else if (response.code() == 409 || response.code() == 404) {
                Result.success(emptyList())
            } else {
                Result.failure(Exception("Gagal memuat struktur file (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal mengambil tree: ${e.localizedMessage}"))
        }
    }

    suspend fun fetchFilePreview(owner: String, repo: String, path: String, branch: String): Result<String> {
        return try {
            val response = apiService.getFileContent(owner, repo, path, branch)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.size > 512_000) {
                    return Result.success("// File terlalu besar untuk pratinjau langsung (${body.size / 1024} KB)")
                }
                val encoded = body.content?.replace("\n", "")?.replace("\r", "")
                if (!encoded.isNullOrBlank() && body.encoding == "base64") {
                    val decodedBytes = Base64.decode(encoded, Base64.DEFAULT)
                    Result.success(String(decodedBytes, Charsets.UTF_8))
                } else {
                    Result.success("// Konten biner atau kosong")
                }
            } else {
                Result.failure(Exception("Gagal membaca isi file (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error membaca file: ${e.localizedMessage}"))
        }
    }

    suspend fun fetchWorkflowRuns(owner: String, repo: String): Result<List<WorkflowRun>> {
        return try {
            val response = apiService.getWorkflowRuns(owner, repo)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.workflowRuns)
            } else {
                Result.failure(Exception("Gagal memuat workflow runs (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error workflow: ${e.localizedMessage}"))
        }
    }

    suspend fun fetchRunArtifacts(owner: String, repo: String, runId: Long): Result<List<WorkflowArtifact>> {
        return try {
            val response = apiService.getWorkflowRunArtifacts(owner, repo, runId)
            if (response.isSuccessful && response.body() != null) {
                val validArtifacts = response.body()!!.artifacts.filter { !it.expired }
                Result.success(validArtifacts)
            } else {
                Result.failure(Exception("Gagal memuat artifact (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error mengambil artifact: ${e.localizedMessage}"))
        }
    }

    suspend fun enqueueArtifactDownload(
        context: Context,
        artifact: WorkflowArtifact,
        repoName: String,
        runNumber: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getToken()
                ?: return@withContext Result.failure(Exception("Token tidak ditemukan. Silakan login ulang."))

            val resolvedUrl = RetrofitClient.resolveArtifactRedirectUrl(
                archiveDownloadUrl = artifact.archiveDownloadUrl,
                token = token
            )

            val sanitizedArtifactName = artifact.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val fileName = "${repoName}-run${runNumber}-${sanitizedArtifactName}.zip"

            val request = DownloadManager.Request(Uri.parse(resolvedUrl)).apply {
                setTitle(fileName)
                setDescription("Mengunduh artifact APK dari $repoName (#$runNumber)")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setMimeType("application/zip")
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                if (resolvedUrl == artifact.archiveDownloadUrl) {
                    addRequestHeader("Authorization", "Bearer $token")
                    addRequestHeader("Accept", "application/vnd.github+json")
                }
            }

            val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadManager.enqueue(request)
            Result.success(fileName)
        } catch (e: Exception) {
            Result.failure(Exception("Gagal memulai unduhan: ${e.localizedMessage}"))
        }
    }

    suspend fun fetchWorkflowErrorLogs(
        owner: String,
        repo: String,
        runId: Long
    ): Result<WorkflowErrorLogResult> = withContext(Dispatchers.IO) {
        try {
            val jobsResponse = apiService.getWorkflowRunJobs(owner, repo, runId)
            if (!jobsResponse.isSuccessful || jobsResponse.body() == null) {
                return@withContext Result.failure(Exception("Gagal memuat daftar job (HTTP ${jobsResponse.code()})"))
            }

            val jobs = jobsResponse.body()!!.jobs
            val targetJob = jobs.firstOrNull { it.conclusion == "failure" }
                ?: jobs.firstOrNull()
                ?: return@withContext Result.failure(Exception("Tidak ada job ditemukan pada workflow ini."))

            val failedSteps = targetJob.steps
                ?.filter { it.conclusion == "failure" }
                ?.map { "Step ${it.number}: ${it.name}" }
                ?: emptyList()

            val logResponse = apiService.getWorkflowJobLogs(owner, repo, targetJob.id)
            if (!logResponse.isSuccessful || logResponse.body() == null) {
                return@withContext Result.failure(Exception("Gagal mengunduh log job (HTTP ${logResponse.code()})"))
            }

            val rawLog = logResponse.body()!!.string()
            val allLines = rawLog.lines()

            val errorKeywords = listOf(
                "e:",
                "ERROR",
                "FAILURE",
                "Exception",
                "What went wrong",
                "Execution failed",
                "BUILD FAILED",
                "##[error]",
                "Unresolved reference",
                "Compilation error"
            )

            val matchedIndices = mutableSetOf<Int>()
            allLines.forEachIndexed { index, line ->
                if (errorKeywords.any { kw -> line.contains(kw, ignoreCase = false) }) {
                    for (ctx in (index - 1)..(index + 2)) {
                        if (ctx in allLines.indices) {
                            matchedIndices.add(ctx)
                        }
                    }
                }
            }

            val filteredText = if (matchedIndices.isNotEmpty()) {
                matchedIndices.sorted().joinToString("\n") { idx ->
                    val cleanLine = allLines[idx].replace(Regex("""^\d{4}-\d{2}-\d{2}T[0-9:.]+Z\s*"""), "")
                    "L${idx + 1}: $cleanLine"
                }
            } else {
                "Tidak ditemukan pola error spesifik. Periksa tab 'Log Terakhir' di bawah."
            }

            val tailLines = allLines.takeLast(120).joinToString("\n") { line ->
                line.replace(Regex("""^\d{4}-\d{2}-\d{2}T[0-9:.]+Z\s*"""), "")
            }

            Result.success(
                WorkflowErrorLogResult(
                    jobName = targetJob.name,
                    failedSteps = failedSteps,
                    filteredErrorLines = filteredText,
                    fullTailLines = tailLines
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("Gagal membaca log error: ${e.localizedMessage}"))
        }
    }

    /**
     * Queries GitHub Copilot / GitHub Models Chat Completions API using the user's GitHub Token,
     * enriched with repository structure and optional attached source file context.
     */
    suspend fun askGitHubCopilot(
        repo: GitHubRepo,
        treeNodes: List<TreeNodeUi>,
        conversationHistory: List<CopilotChatMessage>,
        userPrompt: String,
        attachedFileName: String?,
        attachedFileContent: String?,
        modelOption: CopilotModelOption
    ): Result<String> = withContext(Dispatchers.IO) {
        val token = tokenManager.getToken()
            ?: return@withContext Result.failure(Exception("Token GitHub tidak ditemukan. Silakan login ulang."))

        val fileSummary = treeNodes
            .filter { !it.isFolder }
            .take(80)
            .joinToString("\n") { "- ${it.fullPath}" }

        val systemPrompt = buildString {
            appendLine("Kamu adalah GitHub Copilot AI Assistant yang terintegrasi di dalam aplikasi Android ArGithuPash.")
            appendLine("Jawab dalam Bahasa Indonesia yang jelas, ringkas, praktis, dan berikan contoh kode yang siap pakai bila diminta.")
            appendLine("Konteks Repository Saat Ini:")
            appendLine("- Nama Repo: ${repo.fullName}")
            appendLine("- Branch Utama: ${repo.defaultBranch}")
            appendLine("- Bahasa Utama: ${repo.language ?: "Tidak terdeteksi"}")
            appendLine("- Deskripsi: ${repo.description ?: "-"}")
            if (fileSummary.isNotBlank()) {
                appendLine("Daftar File Utama di Repository:")
                appendLine(fileSummary)
            }
        }

        val messagesArray = JsonArray().apply {
            add(JsonObject().apply {
                addProperty("role", "system")
                addProperty("content", systemPrompt)
            })

            conversationHistory.filter { !it.isError }.takeLast(8).forEach { msg ->
                add(JsonObject().apply {
                    addProperty("role", if (msg.isUser) "user" else "assistant")
                    addProperty("content", msg.content)
                })
            }

            val finalUserContent = buildString {
                append(userPrompt.trim())
                if (!attachedFileName.isNullOrBlank() && !attachedFileContent.isNullOrBlank()) {
                    appendLine()
                    appendLine()
                    appendLine("--- Lampiran File: $attachedFileName ---")
                    appendLine(attachedFileContent.take(14_000))
                }
            }

            add(JsonObject().apply {
                addProperty("role", "user")
                addProperty("content", finalUserContent)
            })
        }

        val endpoints = listOf(
            "https://models.github.ai/inference/chat/completions" to modelOption.modelId,
            "https://models.inference.ai.azure.com/chat/completions" to modelOption.modelId.substringAfter("/")
        )

        var lastErrorMsg = "Gagal menghubungi GitHub Copilot."

        for ((endpointUrl, modelName) in endpoints) {
            try {
                val payload = JsonObject().apply {
                    addProperty("model", modelName)
                    add("messages", messagesArray)
                    addProperty("temperature", 0.3)
                    addProperty("max_tokens", 1800)
                }

                val requestBody = Gson().toJson(payload)
                    .toRequestBody("application/json; charset=utf-8".toMediaType())

                val request = Request.Builder()
                    .url(endpointUrl)
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/vnd.github+json")
                    .header("Content-Type", "application/json")
                    .post(requestBody)
                    .build()

                copilotHttpClient.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (response.isSuccessful && rawBody.isNotBlank()) {
                        val jsonObj = JsonParser.parseString(rawBody).asJsonObject
                        val choices = jsonObj.getAsJsonArray("choices")
                        if (choices != null && choices.size() > 0) {
                            val content = choices[0].asJsonObject
                                .getAsJsonObject("message")
                                ?.get("content")
                                ?.asString
                            if (!content.isNullOrBlank()) {
                                return@withContext Result.success(content.trim())
                            }
                        }
                    } else {
                        lastErrorMsg = when (response.code) {
                            401, 403 -> "Token GitHub belum memiliki izin 'models:read' untuk GitHub Copilot / Models (HTTP ${response.code}).\n\nTips: Buat Fine-Grained Token atau aktifkan permission 'Models: Read-only' di pengaturan token GitHub kamu."
                            429 -> "Batas permintaan (Rate Limit) GitHub Copilot tercapai. Coba lagi beberapa saat."
                            else -> "GitHub Copilot mengembalikan status HTTP ${response.code}."
                        }
                    }
                }
            } catch (e: Exception) {
                lastErrorMsg = "Koneksi ke GitHub Copilot gagal: ${e.localizedMessage ?: "Periksa jaringan"}"
            }
        }

        Result.failure(Exception(lastErrorMsg))
    }

    suspend fun pushChangesInSingleCommit(
        context: Context,
        owner: String,
        repo: String,
        branch: String,
        changes: List<DiffChangeItem>,
        commitMessage: String,
        onProgress: (stepText: String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val selectedChanges = changes.filter { it.selected }
        if (selectedChanges.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Tidak ada perubahan file yang dipilih untuk di-push."))
        }

        val finalMessage = commitMessage.trim().ifBlank { "Update via ArGithuPash" }

        try {
            onProgress("Memeriksa status branch '$branch'...")
            var refResponse = apiService.getBranchRef(owner, repo, branch)

            var remainingChanges = selectedChanges
            if (refResponse.code() == 404 || refResponse.code() == 409) {
                val firstAdded = selectedChanges.firstOrNull { it.status == DiffStatus.ADDED && it.localFile != null }
                    ?: return@withContext Result.failure(Exception("Repository kosong membutuhkan minimal 1 file baru untuk inisialisasi branch."))

                onProgress("Inisialisasi repository kosong dengan ${firstAdded.path}...")
                val firstBytes = context.contentResolver.openInputStream(firstAdded.localFile!!.uri)?.use { it.readBytes() }
                    ?: ByteArray(0)
                val firstBase64 = Base64.encodeToString(firstBytes, Base64.NO_WRAP)

                val initResp = apiService.putFileContent(
                    owner = owner,
                    repo = repo,
                    path = firstAdded.path,
                    body = PutFileContentRequest(
                        message = finalMessage,
                        content = firstBase64,
                        branch = branch
                    )
                )
                if (!initResp.isSuccessful) {
                    return@withContext Result.failure(Exception("Gagal inisialisasi repo kosong (HTTP ${initResp.code()})"))
                }

                remainingChanges = selectedChanges.filterNot { it.path == firstAdded.path }
                if (remainingChanges.isEmpty()) {
                    return@withContext Result.success(initResp.body()?.commit?.sha?.take(7) ?: "initial")
                }

                refResponse = apiService.getBranchRef(owner, repo, branch)
            }

            if (!refResponse.isSuccessful || refResponse.body() == null) {
                return@withContext Result.failure(Exception("Gagal membaca ref branch '$branch' (HTTP ${refResponse.code()})"))
            }

            val latestCommitSha = refResponse.body()!!.refObject.sha

            onProgress("Mengambil base tree commit...")
            val commitResponse = apiService.getGitCommit(owner, repo, latestCommitSha)
            if (!commitResponse.isSuccessful || commitResponse.body() == null) {
                return@withContext Result.failure(Exception("Gagal membaca commit terakhir (HTTP ${commitResponse.code()})"))
            }
            val baseTreeSha = commitResponse.body()!!.tree.sha

            val treeEntries = mutableListOf<CreateTreeEntry>()
            val filesToUpload = remainingChanges.filter { it.status == DiffStatus.ADDED || it.status == DiffStatus.MODIFIED }
            val filesToDelete = remainingChanges.filter { it.status == DiffStatus.DELETED }

            filesToUpload.forEachIndexed { index, item ->
                val localFile = item.localFile ?: return@forEachIndexed
                onProgress("Mengunggah file (${index + 1}/${filesToUpload.size}): ${item.path}")

                val fileBytes = context.contentResolver.openInputStream(localFile.uri)?.use { it.readBytes() }
                    ?: throw Exception("Gagal membaca file lokal: ${item.path}")
                val base64Content = Base64.encodeToString(fileBytes, Base64.NO_WRAP)

                val blobResponse = apiService.createBlob(
                    owner = owner,
                    repo = repo,
                    body = CreateBlobRequest(content = base64Content, encoding = "base64")
                )
                if (!blobResponse.isSuccessful || blobResponse.body() == null) {
                    val hint = if (item.path.startsWith(".github/workflows/")) {
                        " (Pastikan Classic Token mencentang scope 'workflow'!)"
                    } else ""
                    return@withContext Result.failure(
                        Exception("Gagal upload blob '${item.path}' (HTTP ${blobResponse.code()})$hint")
                    )
                }

                treeEntries.add(
                    CreateTreeEntry(
                        path = item.path,
                        mode = "100644",
                        type = "blob",
                        sha = blobResponse.body()!!.sha
                    )
                )
            }

            for (deletedItem in filesToDelete) {
                treeEntries.add(
                    CreateTreeEntry(
                        path = deletedItem.path,
                        mode = "100644",
                        type = "blob",
                        sha = null
                    )
                )
            }

            onProgress("Menyusun Git Tree baru (${treeEntries.size} perubahan)...")
            val createTreeResponse = apiService.createTree(
                owner = owner,
                repo = repo,
                body = CreateTreeRequest(baseTree = baseTreeSha, tree = treeEntries)
            )
            if (!createTreeResponse.isSuccessful || createTreeResponse.body() == null) {
                val hint = if (treeEntries.any { it.path.startsWith(".github/workflows/") }) {
                    " — Pastikan scope 'workflow' dicentang pada token GitHub!"
                } else ""
                return@withContext Result.failure(
                    Exception("Gagal membuat Git Tree (HTTP ${createTreeResponse.code()})$hint")
                )
            }
            val newTreeSha = createTreeResponse.body()!!.sha

            onProgress("Membuat objek Commit...")
            val createCommitResponse = apiService.createCommit(
                owner = owner,
                repo = repo,
                body = CreateCommitRequest(
                    message = finalMessage,
                    tree = newTreeSha,
                    parents = listOf(latestCommitSha)
                )
            )
            if (!createCommitResponse.isSuccessful || createCommitResponse.body() == null) {
                return@withContext Result.failure(Exception("Gagal membuat Commit (HTTP ${createCommitResponse.code()})"))
            }
            val newCommitSha = createCommitResponse.body()!!.sha

            onProgress("Memperbarui pointer branch '$branch'...")
            val updateRefResponse = apiService.updateBranchRef(
                owner = owner,
                repo = repo,
                branch = branch,
                body = UpdateRefRequest(sha = newCommitSha, force = false)
            )
            if (!updateRefResponse.isSuccessful) {
                return@withContext Result.failure(Exception("Gagal update ref branch (HTTP ${updateRefResponse.code()})"))
            }

            Result.success(newCommitSha.take(7))
        } catch (e: Exception) {
            Result.failure(Exception("Gagal push ke GitHub: ${e.localizedMessage ?: "Error tidak diketahui"}"))
        }
    }


    suspend fun deleteRepositoryPaths(
        owner: String,
        repo: String,
        branch: String,
        paths: List<String>,
        onProgress: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        if (paths.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Tidak ada file/folder dipilih."))
        try {
            onProgress("Memeriksa branch '$branch'...")
            val ref = apiService.getBranchRef(owner, repo, branch)
            if (!ref.isSuccessful || ref.body() == null)
                return@withContext Result.failure(Exception("Gagal membaca branch (HTTP ${ref.code()})"))
            val parentSha = ref.body()!!.refObject.sha
            val commit = apiService.getGitCommit(owner, repo, parentSha)
            if (!commit.isSuccessful || commit.body() == null)
                return@withContext Result.failure(Exception("Gagal membaca commit terakhir (HTTP ${commit.code()})"))
            val baseTree = commit.body()!!.tree.sha
            onProgress("Memuat struktur repository...")
            val tree = apiService.getRepositoryTree(owner, repo, branch, recursive = 1)
            if (!tree.isSuccessful || tree.body() == null)
                return@withContext Result.failure(Exception("Gagal memuat tree (HTTP ${tree.code()})"))
            val filePaths = tree.body()!!.tree
                .filter { it.type == "blob" }
                .map { it.path }
            val targets = filePaths.filter { path ->
                paths.any { selected -> path == selected || path.startsWith("$selected/") }
            }.distinct()
            if (targets.isEmpty())
                return@withContext Result.failure(Exception("File/folder yang dipilih tidak ditemukan di repository."))
            val entries = targets.map { path ->
                CreateTreeEntry(path = path, mode = "100644", type = "blob", sha = null)
            }
            onProgress("Menghapus ${targets.size} item dari Git Tree...")
            val newTree = apiService.createTree(owner, repo, CreateTreeRequest(baseTree = baseTree, tree = entries))
            if (!newTree.isSuccessful || newTree.body() == null)
                return@withContext Result.failure(Exception("Gagal membuat tree penghapusan (HTTP ${newTree.code()})"))
            val newCommit = apiService.createCommit(
                owner, repo,
                CreateCommitRequest(
                    message = if (paths.size == 1) "Delete ${paths.first()}" else "Delete ${paths.size} files/folders",
                    tree = newTree.body()!!.sha,
                    parents = listOf(parentSha)
                )
            )
            if (!newCommit.isSuccessful || newCommit.body() == null)
                return@withContext Result.failure(Exception("Gagal membuat commit penghapusan (HTTP ${newCommit.code()})"))
            val updated = apiService.updateBranchRef(owner, repo, branch, UpdateRefRequest(sha = newCommit.body()!!.sha))
            if (!updated.isSuccessful)
                return@withContext Result.failure(Exception("Gagal memperbarui branch (HTTP ${updated.code()})"))
            Result.success("${targets.size} item berhasil dihapus")
        } catch (e: Exception) {
            Result.failure(Exception("Gagal menghapus item: ${e.localizedMessage ?: "Error tidak diketahui"}"))
        }
    }

    private fun buildSortedTreeNodes(items: List<GitTreeItem>): List<TreeNodeUi> {
        val comparator = Comparator<GitTreeItem> { a, b ->
            val partsA = a.path.split("/")
            val partsB = b.path.split("/")
            val minLen = minOf(partsA.size, partsB.size)

            for (i in 0 until minLen) {
                if (partsA[i] != partsB[i]) {
                    val isLastA = (i == partsA.size - 1)
                    val isLastB = (i == partsB.size - 1)
                    val isFolderAtLevelA = !isLastA || a.type == "tree"
                    val isFolderAtLevelB = !isLastB || b.type == "tree"

                    if (isFolderAtLevelA != isFolderAtLevelB) {
                        return@Comparator if (isFolderAtLevelA) -1 else 1
                    }
                    return@Comparator partsA[i].lowercase().compareTo(partsB[i].lowercase())
                }
            }
            partsA.size.compareTo(partsB.size)
        }

        return items.sortedWith(comparator).map { item ->
            val lastSlash = item.path.lastIndexOf('/')
            val name = if (lastSlash >= 0) item.path.substring(lastSlash + 1) else item.path
            val parentPath = if (lastSlash >= 0) item.path.substring(0, lastSlash) else ""
            val depth = item.path.count { it == '/' }

            TreeNodeUi(
                name = name,
                fullPath = item.path,
                parentPath = parentPath,
                depth = depth,
                isFolder = item.type == "tree",
                size = item.size,
                sha = item.sha
            )
        }
    }
}
