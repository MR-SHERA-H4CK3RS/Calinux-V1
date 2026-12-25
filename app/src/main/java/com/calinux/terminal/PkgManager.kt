
package com.calinux.terminal

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class PkgManager(
    private val home: File,
    private val printLine: (String) -> Unit
) {
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val baseUrl =
        "https://raw.githubusercontent.com/MR-SHERA-H4CK3RS/Calinux-Packages/main/"

    private val cacheDir = File(home, ".pkg")
    private val cacheFile = File(cacheDir, "repository.json")

    private var repository: JSONObject? = try {
        if (cacheFile.exists()) {
            JSONObject(cacheFile.readText())
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }

    private fun output(message: String) {
        mainHandler.post {
            printLine(message)
        }
    }

    private fun download(url: String): String {
        val connection =
            URL(url).openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty(
                "User-Agent",
                "Calinux-Package-Manager/1.0"
            )

            val code = connection.responseCode

            if (code !in 200..299) {
                throw Exception("HTTP error: $code")
            }

            return connection.inputStream
                .bufferedReader()
                .use { it.readText() }

        } finally {
            connection.disconnect()
        }
    }

    fun update() {
        executor.execute {
            try {
                output("Connecting to Calinux repository...")

                val data = download(baseUrl + "repository.json")
                val parsed = JSONObject(data)

                if (!parsed.has("packages")) {
                    throw Exception("Invalid repository catalogue")
                }

                cacheDir.mkdirs()
                cacheFile.writeText(parsed.toString(2))
                repository = parsed

                val count = parsed.getJSONArray("packages").length()

                output("Repository updated successfully.")
                output("$count packages available.")

            } catch (error: Exception) {
                output("Repository update failed: ${error.message}")
            }
        }
    }

    fun search(query: String) {
        val repo = repository

        if (repo == null) {
            output("No repository data. Run pkg update first.")
            return
        }

        val packages = repo.getJSONArray("packages")
        var found = 0

        for (i in 0 until packages.length()) {
            val item = packages.getJSONObject(i)

            val name = item.optString("name")
            val description = item.optString("description")
            val version = item.optString("version")

            if (
                name.contains(query, ignoreCase = true) ||
                description.contains(query, ignoreCase = true)
            ) {
                output("$name ($version)")
                output("  $description")
                found++
            }
        }

        if (found == 0) {
            output("No packages found for: $query")
        }
    }

    fun listAvailable() {
        val repo = repository

        if (repo == null) {
            output("No repository data. Run pkg update first.")
            return
        }

        val packages = repo.getJSONArray("packages")

        output("Available Calinux packages:")

        for (i in 0 until packages.length()) {
            val item = packages.getJSONObject(i)

            output(
                "${item.optString("name")} " +
                "- ${item.optString("version")}"
            )
        }
    }
}
