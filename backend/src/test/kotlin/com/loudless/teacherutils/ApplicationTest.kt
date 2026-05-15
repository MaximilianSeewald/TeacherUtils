package com.loudless.teacherutils

import com.loudless.teacherutils.config.AppConfigLoader
import com.loudless.teacherutils.shared.RateLimiter
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.util.zip.ZipInputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ApplicationTest {
    @AfterTest
    fun resetConfig() {
        AppConfigLoader.reset()
        RateLimiter.reset()
    }

    @Test
    fun `health endpoints report up`() = testApplication {
        application { configureTeacherUtils() }

        assertEquals(HttpStatusCode.OK, client.get("/health/live").status)
        assertEquals(HttpStatusCode.OK, client.get("/health/ready").status)
    }

    @Test
    fun `grade upload returns fixed zip entries for valid csv`() = testApplication {
        application { configureTeacherUtils() }

        val response = client.uploadGrades("Alice;96\nBob;50\n", "100")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(listOf("grades.csv", "distribution.csv"), zipEntries(response.bodyAsBytes()))
    }

    @Test
    fun `grade upload rejects invalid public input with bad request`() = testApplication {
        application { configureTeacherUtils() }

        assertEquals(HttpStatusCode.BadRequest, client.post("/api/upload").status)
        assertEquals(HttpStatusCode.BadRequest, client.uploadGrades("Alice;96\n", "0").status)
        assertEquals(HttpStatusCode.BadRequest, client.uploadGrades("Alice\n", "100").status)
        assertEquals(HttpStatusCode.BadRequest, client.uploadGrades(";96\n", "100").status)
        assertEquals(HttpStatusCode.BadRequest, client.uploadGrades("Alice;-1\n", "100").status)
    }

    @Test
    fun `grade upload rejects oversized files`() = testApplication {
        val configPath = Files.createTempFile("teacher-utils-upload-limit-test", ".properties")
        Files.writeString(configPath, "GRADE_UPLOAD_MAX_BYTES=8\n")
        AppConfigLoader.configPath = configPath

        application { configureTeacherUtils() }

        assertEquals(HttpStatusCode.PayloadTooLarge, client.uploadGrades("Alice;96\n", "100").status)
    }

    @Test
    fun `grade upload is rate limited`() = testApplication {
        val configPath = Files.createTempFile("teacher-utils-rate-limit-test", ".properties")
        Files.writeString(configPath, "RATE_LIMIT_MAX_REQUESTS=2\nRATE_LIMIT_WINDOW_SECONDS=60\n")
        AppConfigLoader.configPath = configPath
        RateLimiter.reset()

        application { configureTeacherUtils() }

        assertEquals(HttpStatusCode.BadRequest, client.uploadGrades("Alice;96\n", "0").status)
        assertEquals(HttpStatusCode.BadRequest, client.uploadGrades("Alice;96\n", "0").status)
        assertEquals(HttpStatusCode.TooManyRequests, client.uploadGrades("Alice;96\n", "0").status)
    }

    private suspend fun io.ktor.client.HttpClient.uploadGrades(
        csv: String,
        points: String,
    ) = post("/api/upload") {
        setBody(
            MultiPartFormDataContent(
                formData {
                    append("points", points)
                    append(
                        "file",
                        csv.toByteArray(),
                        Headers.build {
                            append(HttpHeaders.ContentType, "text/csv")
                            append(HttpHeaders.ContentDisposition, "filename=\"grades.csv\"")
                        },
                    )
                },
            ),
        )
    }

    private fun zipEntries(bytes: ByteArray): List<String> {
        val entries = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries += entry.name
            }
        }
        assertTrue(entries.isNotEmpty())
        return entries
    }
}

