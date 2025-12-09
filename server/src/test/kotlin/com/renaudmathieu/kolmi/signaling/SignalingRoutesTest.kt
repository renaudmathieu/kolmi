package com.renaudmathieu.kolmi.signaling

import com.renaudmathieu.kolmi.module
import io.ktor.client.plugins.websocket.*
import io.ktor.server.testing.*
import io.ktor.websocket.*
import kotlinx.serialization.json.*
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SignalingRoutesTest {

    @Test
    fun `websocket connection should be established`() = testApplication {
        application { module() }

        val client = createClient {
            install(WebSockets)
        }

        client.webSocket("/signaling/test-room") {
            // Connection established, close it
            close()
        }
    }

    @Test
    fun `join should return user-joined with empty existing users for first user`() = testApplication {
        application { module() }

        val client = createClient {
            install(WebSockets)
        }

        client.webSocket("/signaling/test-room") {
            // Send join message
            send(Frame.Text("""{"type":"join","userId":"user1"}"""))

            // Receive response
            val response = (incoming.receive() as Frame.Text).readText()
            val json = Json.parseToJsonElement(response).jsonObject

            assertEquals("user-joined", json["type"]?.jsonPrimitive?.content)
            assertEquals("user1", json["userId"]?.jsonPrimitive?.content)
            assertTrue(json["existingUsers"]?.jsonArray?.isEmpty() == true)

            close()
        }
    }

    @Test
    fun `second user should receive existing users list`() = testApplication {
        application { module() }

        val client = createClient {
            install(WebSockets)
        }

        // First user joins
        client.webSocket("/signaling/test-room") {
            send(Frame.Text("""{"type":"join","userId":"user1"}"""))
            incoming.receive() // Consume user-joined response

            // Keep connection open while second user joins
            // Second user joins in nested scope
            client.webSocket("/signaling/test-room") {
                send(Frame.Text("""{"type":"join","userId":"user2"}"""))

                val response = (incoming.receive() as Frame.Text).readText()
                val json = Json.parseToJsonElement(response).jsonObject

                assertEquals("user-joined", json["type"]?.jsonPrimitive?.content)
                assertEquals("user2", json["userId"]?.jsonPrimitive?.content)

                val existingUsers = json["existingUsers"]?.jsonArray
                assertEquals(1, existingUsers?.size)
                assertEquals("user1", existingUsers?.get(0)?.jsonPrimitive?.content)

                close()
            }

            close()
        }
    }

    @Test
    fun `existing user should be notified when new user joins`() = testApplication {
        application { module() }

        val client = createClient {
            install(WebSockets)
        }

        client.webSocket("/signaling/test-room") {
            send(Frame.Text("""{"type":"join","userId":"user1"}"""))
            incoming.receive() // Consume own user-joined

            // Second user joins in parallel
            client.webSocket("/signaling/test-room") {
                send(Frame.Text("""{"type":"join","userId":"user2"}"""))
                incoming.receive() // Consume own user-joined
                close()
            }

            // First user should receive notification about user2
            val notification = (incoming.receive() as Frame.Text).readText()
            val json = Json.parseToJsonElement(notification).jsonObject

            assertEquals("user-joined", json["type"]?.jsonPrimitive?.content)
            assertEquals("user2", json["userId"]?.jsonPrimitive?.content)

            close()
        }
    }

    @Test
    fun `offer should be relayed to target user`() = testApplication {
        application { module() }

        val client = createClient {
            install(WebSockets)
        }

        client.webSocket("/signaling/test-room") {
            send(Frame.Text("""{"type":"join","userId":"user1"}"""))
            incoming.receive()

            client.webSocket("/signaling/test-room") {
                send(Frame.Text("""{"type":"join","userId":"user2"}"""))
                incoming.receive()

                // user2 sends offer to user1
                send(Frame.Text("""{"type":"offer","userId":"user2","targetUserId":"user1","sdp":"test-sdp"}"""))

                close()
            }

            // Consume user-joined notification for user2
            incoming.receive()

            // user1 should receive the offer
            val offer = (incoming.receive() as Frame.Text).readText()
            val json = Json.parseToJsonElement(offer).jsonObject

            assertEquals("offer", json["type"]?.jsonPrimitive?.content)
            assertEquals("user2", json["userId"]?.jsonPrimitive?.content)
            assertEquals("test-sdp", json["sdp"]?.jsonPrimitive?.content)

            close()
        }
    }

    @Test
    fun `user-left should be broadcast when user disconnects`() = testApplication {
        application { module() }

        val client = createClient {
            install(WebSockets)
        }

        client.webSocket("/signaling/test-room") {
            send(Frame.Text("""{"type":"join","userId":"user1"}"""))
            incoming.receive()

            client.webSocket("/signaling/test-room") {
                send(Frame.Text("""{"type":"join","userId":"user2"}"""))
                incoming.receive()
                close() // user2 disconnects
            }

            // Consume user-joined notification
            incoming.receive()

            // user1 should receive user-left notification
            val notification = (incoming.receive() as Frame.Text).readText()
            val json = Json.parseToJsonElement(notification).jsonObject

            assertEquals("user-left", json["type"]?.jsonPrimitive?.content)
            assertEquals("user2", json["userId"]?.jsonPrimitive?.content)

            close()
        }
    }

    @Test
    fun `unknown message type should return error`() = testApplication {
        application { module() }

        val client = createClient {
            install(WebSockets)
        }

        client.webSocket("/signaling/test-room") {
            send(Frame.Text("""{"type":"unknown"}"""))

            val response = (incoming.receive() as Frame.Text).readText()
            val json = Json.parseToJsonElement(response).jsonObject

            assertEquals("error", json["type"]?.jsonPrimitive?.content)
            assertTrue(json["message"]?.jsonPrimitive?.content?.contains("Unknown message type") == true)

            close()
        }
    }

    @Test
    fun `invalid json should return error`() = testApplication {
        application { module() }

        val client = createClient {
            install(WebSockets)
        }

        client.webSocket("/signaling/test-room") {
            send(Frame.Text("not valid json"))

            val response = (incoming.receive() as Frame.Text).readText()
            val json = Json.parseToJsonElement(response).jsonObject

            assertEquals("error", json["type"]?.jsonPrimitive?.content)

            close()
        }
    }
}
