package com.loudless.teacherutils

import com.loudless.teacherutils.config.BackendConfig
import com.loudless.teacherutils.grades.GradeManager
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.http.content.default
import io.ktor.server.http.content.staticFiles
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.callid.CallId
import io.ktor.server.plugins.callid.callId
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.forwardedheaders.XForwardedHeaders
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import org.slf4j.event.Level
import java.io.File
import java.net.URI
import java.util.UUID

@Serializable
private data class HealthResponse(val status: String)

@Serializable
private data class ErrorResponse(
    val message: String,
    val requestId: String,
)

fun main() {
    val host = System.getenv("KTOR_HOST") ?: "0.0.0.0"
    val port = System.getenv("KTOR_PORT")?.toIntOrNull() ?: 8080
    embeddedServer(Netty, host = host, port = port) {
        configureTeacherUtils()
    }.start(wait = true)
}

fun Application.configureTeacherUtils() {
    install(XForwardedHeaders)
    install(ContentNegotiation) { json() }
    install(CallId) {
        header("X-Request-ID")
        generate { UUID.randomUUID().toString() }
        replyToHeader("X-Request-ID")
    }
    install(CallLogging) {
        level = Level.INFO
        disableDefaultColors()
        disableForStaticContent()
        format { call ->
            val status = call.response.status()?.value ?: "unhandled"
            val requestId = call.callId ?: "unknown"
            "request_id=$requestId method=${call.request.httpMethod.value} path=${call.request.path()} status=$status"
        }
    }
    install(StatusPages) {
        exception<Throwable> { call, _ ->
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("Internal server error", call.callId ?: "unknown"))
        }
    }

    val allowedOrigins = BackendConfig.corsOriginsForRuntime
    if (allowedOrigins.isNotEmpty()) {
        install(CORS) {
            allowedOrigins.forEach { origin ->
                val uri = URI(if (origin.contains("://")) origin else "http://$origin")
                val hostWithPort = uri.host + (if (uri.port >= 0) ":${uri.port}" else "")
                allowHost(hostWithPort, schemes = listOf(uri.scheme ?: "http"))
            }
            allowMethod(HttpMethod.Post)
            allowMethod(HttpMethod.Options)
            allowHeader(HttpHeaders.ContentType)
            allowNonSimpleContentTypes = true
            maxAgeInSeconds = 3600
        }
    }

    routing {
        get("/health/live") { call.respond(HttpStatusCode.OK, HealthResponse("UP")) }
        get("/health/ready") { call.respond(HttpStatusCode.OK, HealthResponse("UP")) }
        route("/api") { GradeManager().initRouting(this) }
        staticFiles("/", File("app/browser")) { default("index.html") }
    }
}
