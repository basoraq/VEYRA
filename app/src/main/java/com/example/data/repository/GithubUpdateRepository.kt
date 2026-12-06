package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.model.GithubReleaseInfo
import com.example.data.remote.NetworkModule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.veyraPrefsDataStore by preferencesDataStore(name = "veyra_settings")

class GithubUpdateRepository(private val context: Context) {
    companion object {
        const val DEFAULT_OWNER = "veyra-cinema"
        const val DEFAULT_REPO = "veyra-android"
        private val KEY_GITHUB_OWNER = stringPreferencesKey("github_owner")
        private val KEY_GITHUB_REPO = stringPreferencesKey("github_repo")
    }

    val repoConfigFlow: Flow<Pair<String, String>> = context.veyraPrefsDataStore.data.map { prefs ->
        val owner = prefs[KEY_GITHUB_OWNER]?.takeIf { it.isNotBlank() } ?: DEFAULT_OWNER
        val repo = prefs[KEY_GITHUB_REPO]?.takeIf { it.isNotBlank() } ?: DEFAULT_REPO
        owner to repo
    }

    suspend fun saveRepoConfig(owner: String, repo: String) {
        val cleanOwner = owner.trim().replace(Regex("[^a-zA-Z0-9_\\-.]"), "")
        val cleanRepo = repo.trim().replace(Regex("[^a-zA-Z0-9_\\-.]"), "")
        if (cleanOwner.isNotBlank() && cleanRepo.isNotBlank()) {
            context.veyraPrefsDataStore.edit { prefs ->
                prefs[KEY_GITHUB_OWNER] = cleanOwner
                prefs[KEY_GITHUB_REPO] = cleanRepo
            }
        }
    }

    suspend fun checkLatestRelease(): Result<GithubReleaseInfo> {
        return try {
            val (owner, repo) = repoConfigFlow.first()
            val dto = try {
                NetworkModule.githubApi.getLatestRelease(owner, repo)
            } catch (httpErr: retrofit2.HttpException) {
                if (httpErr.code() == 404) {
                    val list = runCatching { NetworkModule.githubApi.getReleases(owner, repo, 1) }.getOrNull()
                    list?.firstOrNull()
                        ?: return Result.failure(
                            IllegalStateException("'$owner/$repo' deposunda henüz yayınlanmış bir GitHub Release sürümü bulunamadı.")
                        )
                } else {
                    throw httpErr
                }
            }
            val remoteVersion = dto.tagName.removePrefix("v").removePrefix("V").removePrefix(".").trim()
            val currentVersion = BuildConfig.VERSION_NAME.removePrefix("v").removePrefix("V").removePrefix(".").trim()
            val body = dto.body.orEmpty()
            val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
            val sha256Match = Regex("(?i)sha256[:\\s]+([a-f0-9]{64})").find(body)?.groupValues?.getOrNull(1)
            val isMandatory = body.contains("[MANDATORY]", ignoreCase = true) ||
                body.contains("[ZORUNLU]", ignoreCase = true)

            val isTrustedUrl = dto.htmlUrl.startsWith("https://github.com/")
            val isTrustedApk = apkAsset?.browserDownloadUrl?.let {
                it.startsWith("https://github.com/") || it.startsWith("https://objects.githubusercontent.com/")
            } ?: false

            val releaseInfo = GithubReleaseInfo(
                tagName = dto.tagName,
                versionName = remoteVersion,
                title = dto.name ?: dto.tagName,
                changelog = body.ifBlank { "Sürüm notları GitHub Release sayfasında yer almaktadır." },
                releasePageUrl = if (isTrustedUrl) dto.htmlUrl else "https://github.com/$owner/$repo/releases",
                apkDownloadUrl = if (isTrustedApk) apkAsset?.browserDownloadUrl else null,
                apkName = apkAsset?.name,
                apkSizeBytes = apkAsset?.size,
                expectedSha256 = sha256Match,
                isMandatory = isMandatory,
                isUpdateAvailable = isNewerSemver(remoteVersion, currentVersion),
                publishedAt = dto.publishedAt?.take(10).orEmpty()
            )
            Result.success(releaseInfo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun isNewerSemver(remote: String, current: String): Boolean {
        val rParts = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
