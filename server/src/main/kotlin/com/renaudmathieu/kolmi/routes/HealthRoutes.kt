package com.renaudmathieu.kolmi.routes

import com.renaudmathieu.kolmi.Greeting
import com.renaudmathieu.kolmi.signaling.RoomManager
import io.ktor.http.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable

@Serializable
data class Stats(
    val activeRooms: Int,
    val totalParticipants: Int,
    val rooms: List<RoomInfo>
)

@Serializable
data class RoomInfo(
    val roomId: String,
    val participants: Int
)

fun Route.healthRoutes(roomManager: RoomManager) {
    get("/") {
        call.respondText("Ktor: ${Greeting().greet()}")
    }

    get("/health") {
        call.respondText("OK")
    }

    get("/stats") {
        val stats = roomManager.getStats()
        call.respond(stats)
    }
}
