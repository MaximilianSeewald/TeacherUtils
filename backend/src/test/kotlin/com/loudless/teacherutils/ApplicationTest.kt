package com.loudless.teacherutils

import com.loudless.teacherutils.config.AppConfigLoader
import com.loudless.teacherutils.shared.RateLimiter
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
    fun `grade upload returns styled grade overview html for valid csv`() = testApplication {
        application { configureTeacherUtils() }

        val response = client.generateGradeHtml("Alice;96\nBob;50\n", "100")

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.headers[HttpHeaders.ContentType].orEmpty().startsWith("text/html"))

        val html = response.bodyAsText()
        println(html)
        assertTrue(html.startsWith("<!doctype html>"))
        assertTrue(html.contains("<title>Notenübersicht</title>"))
        assertTrue(html.contains("Datum"))
        assertTrue(html.contains("Klasse"))
        assertTrue(html.contains("Fach"))
        assertTrue(html.contains("Thema"))
        assertTrue(html.contains("Notenspiegel"))
        assertTrue(html.contains("Notenschlüssel"))
        assertTrue(html.contains("Differenziert"))
        assertTrue(html.contains("<th>Note</th><th>Punkte</th><th>Prozent</th>"))
        assertTrue(html.contains("<td>1</td><td>100 - 96</td><td>100 - 96</td>"))
        assertTrue(html.contains("<td>6</td><td>24 - 0</td><td>24 - 0</td>"))
        assertTrue(html.contains("Alice"))
        assertTrue(html.contains("Bob"))
        assertTrue(html.contains("<div class=\"point-value\">49</div>"))
        assertFalse(html.contains("<div class=\"point-value\">48,5</div>"))
        assertFalse(html.startsWith("PK"))
    }

    @Test
    fun `grade upload allows configured Angular development origin`() = testApplication {
        application { configureTeacherUtils() }

        val response = client.generateGradeHtml("Alice;96\n", "100", origin = "http://localhost:4200")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("http://localhost:4200", response.headers[HttpHeaders.AccessControlAllowOrigin])
    }

    @Test
    fun `grade upload accepts comma and dot decimal numbers`() = testApplication {
        application { configureTeacherUtils() }

        val response = client.generateGradeHtml("Alice;12,5\nBob;11.5\n", "12,5")

        assertEquals(HttpStatusCode.OK, response.status)
        val html = response.bodyAsText()
        assertTrue(html.contains("12,5"))
        assertTrue(html.contains("11,5"))
        assertTrue(html.contains("Alice"))
        assertTrue(html.contains("Bob"))
    }

    @Test
    fun `grade csv returns pupils and grades in input order`() = testApplication {
        application { configureTeacherUtils() }

        val response = client.generateGradeCsv("Bob;50\nAlice;96\n\"Eve; Example\";20\n", "100")

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.headers[HttpHeaders.ContentType].orEmpty().startsWith("text/csv"))
        assertEquals("Bob;4\nAlice;1\n\"Eve; Example\";6\n", response.bodyAsText())
    }

    @Test
    fun `grade csv marks grade range top as plus and bottom as minus`() = testApplication {
        application { configureTeacherUtils() }

        val response = client.generateGradeCsv("One plus;100\nOne minus;95,5\nTwo plus;95\nTwo minus;80.5\n", "100")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("One plus;1+\nOne minus;1-\nTwo plus;2+\nTwo minus;2-\n", response.bodyAsText())
    }

    @Test
    fun `grade csv marks 28 of 30 points as two plus`() = testApplication {
        application { configureTeacherUtils() }

        val response = client.generateGradeCsv("Hans;30\nMichi;28\nLea;28,5\nBea;23,5\nMaxi;30\n", "30")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("Hans;1+\nMichi;2+\nLea;1-\nBea;3\nMaxi;1+\n", response.bodyAsText())
    }

    @Test
    fun `grade upload rejects invalid public input with bad request`() = testApplication {
        application { configureTeacherUtils() }

        assertEquals(HttpStatusCode.BadRequest, client.post("/api/generateHTML").status)
        assertEquals(HttpStatusCode.BadRequest, client.generateGradeHtml("Alice;96\n", "0").status)
        assertEquals(HttpStatusCode.BadRequest, client.generateGradeHtml("Alice\n", "100").status)
        assertEquals(HttpStatusCode.BadRequest, client.generateGradeHtml(";96\n", "100").status)
        assertEquals(HttpStatusCode.BadRequest, client.generateGradeHtml("Alice;-1\n", "100").status)
    }

    @Test
    fun `grade upload rejects oversized files`() = testApplication {
        val configPath = Files.createTempFile("teacher-utils-upload-limit-test", ".properties")
        Files.writeString(configPath, "GRADE_UPLOAD_MAX_BYTES=8\n")
        AppConfigLoader.configPath = configPath

        application { configureTeacherUtils() }

        assertEquals(HttpStatusCode.PayloadTooLarge, client.generateGradeHtml("Alice;96\n", "100").status)
    }

    @Test
    fun `grade upload is rate limited`() = testApplication {
        val configPath = Files.createTempFile("teacher-utils-rate-limit-test", ".properties")
        Files.writeString(configPath, "RATE_LIMIT_MAX_REQUESTS=2\nRATE_LIMIT_WINDOW_SECONDS=60\n")
        AppConfigLoader.configPath = configPath
        RateLimiter.reset()

        application { configureTeacherUtils() }

        assertEquals(HttpStatusCode.BadRequest, client.generateGradeHtml("Alice;96\n", "0").status)
        assertEquals(HttpStatusCode.BadRequest, client.generateGradeHtml("Alice;96\n", "0").status)
        assertEquals(HttpStatusCode.TooManyRequests, client.generateGradeHtml("Alice;96\n", "0").status)
    }

    private suspend fun io.ktor.client.HttpClient.generateGradeHtml(
        csv: String,
        points: String,
        origin: String? = null,
    ) = generateGrades("/api/generateHTML", csv, points, origin)

    private suspend fun io.ktor.client.HttpClient.generateGradeCsv(
        csv: String,
        points: String,
        origin: String? = null,
    ) = generateGrades("/api/generateCSV", csv, points, origin)

    private suspend fun io.ktor.client.HttpClient.generateGrades(
        path: String,
        csv: String,
        points: String,
        origin: String? = null,
    ) = post(path) {
        origin?.let { header(HttpHeaders.Origin, it) }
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
}

