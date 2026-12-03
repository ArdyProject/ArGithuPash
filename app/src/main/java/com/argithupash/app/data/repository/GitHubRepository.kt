package com.argithupash.app.data.repository

import android.util.Base64
import com.argithupash.app.data.local.TokenManager
import com.argithupash.app.data.model.GitHubRepo
import com.argithupash.app.data.model.GitHubUser
import com.argithupash.app.data.model.GitTreeItem
import com.argithupash.app.data.model.TreeNodeUi
import com.argithupash.app.data.model.WorkflowRun
import com.argithupash.app.data.remote.GitHubApiService

class GitHubRepository(
    private val apiService: GitHubApiService,
    private val tokenManager: TokenManager
) {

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

    suspend fun fetchDirectoryTree(owner: String, repo: String, branch: String): Result<List<TreeNodeUi>> {
        return try {
            val response = apiService.getRepositoryTree(owner, repo, branch, recursive = 1)
            if (response.isSuccessful && response.body() != null) {
                val rawItems = response.body()!!.tree
                Result.success(buildSortedTreeNodes(rawItems))
            } else if (response.code() == 409 || response.code() == 404) {
                // Empty repository (no commits yet)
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

    /**
     * Sorts flat GitHub Tree items into natural hierarchical directory order:
     * folders before files at each directory level, sorted alphabetically.
     */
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
