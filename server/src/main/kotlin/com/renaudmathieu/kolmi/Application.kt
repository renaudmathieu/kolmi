package com.renaudmathieu.kolmi

import com.renaudmathieu.kolmi.plugins.configureHTTP
import com.renaudmathieu.kolmi.plugins.configureWebSockets
import com.renaudmathieu.kolmi.routes.healthRoutes
import com.renaudmathieu.kolmi.signaling.RoomManager
import com.renaudmathieu.kolmi.signaling.signalingRoutes
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.routing.*

fun main() {
    embeddedServer(Netty, port = SERVER_PORT, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    // Plugins
    configureWebSockets()
    configureHTTP()

    install(ContentNegotiation) {
        json()
    }

    // Dependencies
    val roomManager = RoomManager()

    // Routes
    routing {
        healthRoutes(roomManager)
        signalingRoutes(roomManager)
    }
}
