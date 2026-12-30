package com.shinkai.wallpapers.data.repository

import com.shinkai.wallpapers.ShinkaiHttpClient
import com.shinkai.wallpapers.data.model.GitHubContributor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

object ContributorRepository {
    private const val GITHUB_API_URL =
        "https://api.github.com/repos/ShinkaiProject/packages_apps_ShinkaiWalls/contributors"

    private val FallbackContributors =
        listOf(
            GitHubContributor(
                login = "Pavelc4",
                avatarUrl = "https://avatars.githubusercontent.com/u/101870119?v=4",
                htmlUrl = "https://github.com/Pavelc4",
                contributions = 16,
            ),
            GitHubContributor(
                login = "ShinkaiProject",
                avatarUrl = "https://avatars.githubusercontent.com/u/144186595?v=4",
                htmlUrl = "https://github.com/ShinkaiProject",
                contributions = 18,
            ),
        )

    suspend fun getContributors(): List<GitHubContributor> = withContext(Dispatchers.IO) {
        try {
            val jsonString =
                ShinkaiHttpClient.getString(
                    url = GITHUB_API_URL,
                    headers =
                        mapOf(
                            "User-Agent" to "ShinkaiWalls-App",
                            "Accept" to "application/vnd.github.v3+json",
                        ),
                )
            val jsonArray = JSONArray(jsonString)
            val list = ArrayList<GitHubContributor>(jsonArray.length())
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val login = obj.optString("login", "")
                val htmlUrl = obj.optString("html_url", "").ifBlank { "https://github.com/$login" }
                list.add(
                    GitHubContributor(
                        login = login,
                        avatarUrl = obj.optString("avatar_url", ""),
                        htmlUrl = htmlUrl,
                        contributions = obj.optInt("contributions", 0),
                    )
                )
            }
            list.ifEmpty { FallbackContributors }
        } catch (_: Exception) {
            FallbackContributors
        }
    }
}
