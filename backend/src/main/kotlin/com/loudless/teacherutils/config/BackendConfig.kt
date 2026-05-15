package com.loudless.teacherutils.config

object BackendConfig {
    private const val defaultGradeUploadMaxBytes = 1024L * 1024L
    private const val defaultGradeUploadMaxRows = 10000
    private const val defaultGradeUploadMaxPoints = 10000F
    private const val defaultRateLimitWindowSeconds = 60L
    private const val defaultRateLimitMaxRequests = 120

    private val localDevelopmentCorsOrigins = listOf(
        "http://localhost:4200",
        "http://127.0.0.1:4200",
    )

    val appEnvironment: String
        get() = AppConfigLoader.load().appEnvironment

    val corsAllowedOrigins: List<String>
        get() = AppConfigLoader.load().corsAllowedOrigins

    val corsOriginsForRuntime: List<String>
        get() = corsAllowedOrigins.ifEmpty {
            if (isDevelopment) localDevelopmentCorsOrigins else emptyList()
        }

    val isDevelopment: Boolean
        get() = appEnvironment.equals("development", ignoreCase = true)

    val gradeUploadMaxBytes: Long
        get() = AppConfigLoader.load().gradeUploadMaxBytes?.takeIf { it > 0 } ?: defaultGradeUploadMaxBytes

    val gradeUploadMaxRows: Int
        get() = AppConfigLoader.load().gradeUploadMaxRows?.takeIf { it > 0 } ?: defaultGradeUploadMaxRows

    val gradeUploadMaxPoints: Float
        get() = AppConfigLoader.load().gradeUploadMaxPoints?.takeIf { it > 0 && it.isFinite() } ?: defaultGradeUploadMaxPoints

    val rateLimitWindowSeconds: Long
        get() = AppConfigLoader.load().rateLimitWindowSeconds?.takeIf { it > 0 } ?: defaultRateLimitWindowSeconds

    val rateLimitMaxRequests: Int
        get() = AppConfigLoader.load().rateLimitMaxRequests?.takeIf { it > 0 } ?: defaultRateLimitMaxRequests
}
