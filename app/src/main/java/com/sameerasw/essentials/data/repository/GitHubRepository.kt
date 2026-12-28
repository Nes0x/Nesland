/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Data & Repository Layer
 * File: GitHubRepository.kt
 * Description: Data repository and storage component for GitHubRepository.kt.
 */

package com.sameerasw.essentials.data.repository

import com.google.gson.Gson
import com.sameerasw.essentials.domain.model.github.GitHubUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class GitHubRepository {
    private val gson = Gson()

    suspend fun getUserProfile(token: String): GitHubUser? =
        withContext(Dispatchers.IO) {
            try {
                val url = URL("https://api.github.com/user")
                val connection = url.openConnection() as HttpURLConnection
                connection.setRequestProperty("Authorization", "Bearer $token")
                connection.setRequestProperty("Accept", "application/vnd.github+json")

                if (connection.responseCode == 200) {
                    val data = connection.inputStream.bufferedReader().readText()
                    gson.fromJson(data, GitHubUser::class.java)
                } else if (connection.responseCode == 403 || connection.responseCode == 429) {
                    throw Exception("RATE_LIMIT")
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

}
