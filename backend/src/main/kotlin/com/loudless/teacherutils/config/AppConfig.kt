package com.loudless.teacherutils.config

import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties

data class AppConfig(
    val appEnvironment: String = "production",
    val corsAllowedOrigins: List<String> = emptyList(),
    val gradeUploadMaxBytes: Long? = null,
    val gradeUploadMaxRows: Int? = null,
    val gradeUploadMaxPoints: Float? = null,
    val rateLimitWindowSeconds: Long? = null,
    val rateLimitMaxRequests: Int? = null,
)

object AppConfigLoader {
    var configPath: Path = defaultConfigPath()

    fun load(path: Path = configPath): AppConfig {
        val properties = Properties()
        if (Files.exists(path)) {
            Files.newInputStream(path).use { properties.load(it) }
        }

        return AppConfig(
            appEnvironment = runtimeValue(properties, "APP_ENV")?.trim()?.ifEmpty { null } ?: "production",
            corsAllowedOrigins = runtimeValue(properties, "CORS_ALLOWED_ORIGINS")
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList(),
            gradeUploadMaxBytes = runtimeValue(properties, "GRADE_UPLOAD_MAX_BYTES")?.trim()?.toLongOrNull(),
            gradeUploadMaxRows = runtimeValue(properties, "GRADE_UPLOAD_MAX_ROWS")?.trim()?.toIntOrNull(),
            gradeUploadMaxPoints = runtimeValue(properties, "GRADE_UPLOAD_MAX_POINTS")?.trim()?.toFloatOrNull(),
            rateLimitWindowSeconds = runtimeValue(properties, "RATE_LIMIT_WINDOW_SECONDS")?.trim()?.toLongOrNull(),
            rateLimitMaxRequests = runtimeValue(properties, "RATE_LIMIT_MAX_REQUESTS")?.trim()?.toIntOrNull(),
        )
    }

    fun reset() {
        configPath = defaultConfigPath()
    }

    private fun runtimeValue(properties: Properties, key: String): String? {
        return System.getProperty(key) ?: System.getenv(key) ?: properties.getProperty(key)
    }

    private fun defaultConfigPath(): Path {
        return listOf(
            Path.of("config.properties"),
            Path.of("..", "config.properties"),
        ).firstOrNull { Files.exists(it) } ?: Path.of("config.properties")
    }
}
