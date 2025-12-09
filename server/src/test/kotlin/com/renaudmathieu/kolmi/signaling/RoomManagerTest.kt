package com.renaudmathieu.kolmi.signaling

import io.ktor.websocket.*
import kotlinx.coroutines.runBlocking
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomManagerTest {

    private fun createMockSession(): WebSocketSession {
        // Simple mock that throws on any operation (we won't use it in unit tests)
        return object : WebSocketSession {
            override val coroutineContext get() = throw NotImplementedError()
            override val incoming get() = throw NotImplementedError()
            override val outgoing get() = throw NotImplementedError()
            override val extensions get() = emptyList<WebSocketExtension<*>>()
            override var masking: Boolean = false
            override var maxFrameSize: Long = Long.MAX_VALUE
            override suspend fun flush() {}
            @Deprecated("Use cancel() instead.", replaceWith = ReplaceWith("cancel()", "kotlinx.coroutines.cancel"))
            override fun terminate() {}
        }
    }

    @Test
    fun `joinRoom should add participant and return empty list for first user`() {
        val roomManager = RoomManager()
        val session = createMockSession()

        val existingUsers = roomManager.joinRoom("room1", "user1", session)

        assertTrue(existingUsers.isEmpty())
        assertNotNull(roomManager.getParticipant("room1", "user1"))
    }

    @Test
    fun `joinRoom should return existing users for second user`() {
        val roomManager = RoomManager()
        val session1 = createMockSession()
        val session2 = createMockSession()

        roomManager.joinRoom("room1", "user1", session1)
        val existingUsers = roomManager.joinRoom("room1", "user2", session2)

        assertEquals(listOf("user1"), existingUsers)
    }

    @Test
    fun `joinRoom should return all existing users for third user`() {
        val roomManager = RoomManager()

        roomManager.joinRoom("room1", "user1", createMockSession())
        roomManager.joinRoom("room1", "user2", createMockSession())
        val existingUsers = roomManager.joinRoom("room1", "user3", createMockSession())

        assertEquals(2, existingUsers.size)
        assertTrue(existingUsers.contains("user1"))
        assertTrue(existingUsers.contains("user2"))
    }

    @Test
    fun `leaveRoom should remove participant`() {
        val roomManager = RoomManager()
        roomManager.joinRoom("room1", "user1", createMockSession())

        roomManager.leaveRoom("room1", "user1")

        assertNull(roomManager.getParticipant("room1", "user1"))
    }

    @Test
    fun `leaveRoom should cleanup empty room`() {
        val roomManager = RoomManager()
        roomManager.joinRoom("room1", "user1", createMockSession())

        roomManager.leaveRoom("room1", "user1")

        val stats = roomManager.getStats()
        assertEquals(0, stats.activeRooms)
    }

    @Test
    fun `leaveRoom should not affect other participants`() {
        val roomManager = RoomManager()
        roomManager.joinRoom("room1", "user1", createMockSession())
        roomManager.joinRoom("room1", "user2", createMockSession())

        roomManager.leaveRoom("room1", "user1")

        assertNull(roomManager.getParticipant("room1", "user1"))
        assertNotNull(roomManager.getParticipant("room1", "user2"))
    }

    @Test
    fun `getParticipant should return null for unknown user`() {
        val roomManager = RoomManager()

        val participant = roomManager.getParticipant("room1", "unknown")

        assertNull(participant)
    }

    @Test
    fun `getParticipant should return participant for known user`() {
        val roomManager = RoomManager()
        val session = createMockSession()
        roomManager.joinRoom("room1", "user1", session)

        val participant = roomManager.getParticipant("room1", "user1")

        assertNotNull(participant)
        assertEquals("user1", participant.userId)
    }

    @Test
    fun `getOtherParticipants should exclude specified user`() {
        val roomManager = RoomManager()
        roomManager.joinRoom("room1", "user1", createMockSession())
        roomManager.joinRoom("room1", "user2", createMockSession())
        roomManager.joinRoom("room1", "user3", createMockSession())

        val others = roomManager.getOtherParticipants("room1", "user2")

        assertEquals(2, others.size)
        assertTrue(others.none { it.userId == "user2" })
    }

    @Test
    fun `getRoomParticipants should return all participants`() {
        val roomManager = RoomManager()
        roomManager.joinRoom("room1", "user1", createMockSession())
        roomManager.joinRoom("room1", "user2", createMockSession())

        val participants = roomManager.getRoomParticipants("room1")

        assertEquals(2, participants.size)
    }

    @Test
    fun `getRoomParticipants should return empty for unknown room`() {
        val roomManager = RoomManager()

        val participants = roomManager.getRoomParticipants("unknown")

        assertTrue(participants.isEmpty())
    }

    @Test
    fun `getStats should return correct counts`() {
        val roomManager = RoomManager()
        roomManager.joinRoom("room1", "user1", createMockSession())
        roomManager.joinRoom("room1", "user2", createMockSession())
        roomManager.joinRoom("room2", "user3", createMockSession())

        val stats = roomManager.getStats()

        assertEquals(2, stats.activeRooms)
        assertEquals(3, stats.totalParticipants)
        assertEquals(2, stats.rooms.size)
    }

    @Test
    fun `multiple rooms should be independent`() {
        val roomManager = RoomManager()
        roomManager.joinRoom("room1", "user1", createMockSession())
        roomManager.joinRoom("room2", "user1", createMockSession()) // Same userId, different room

        assertNotNull(roomManager.getParticipant("room1", "user1"))
        assertNotNull(roomManager.getParticipant("room2", "user1"))

        roomManager.leaveRoom("room1", "user1")

        assertNull(roomManager.getParticipant("room1", "user1"))
        assertNotNull(roomManager.getParticipant("room2", "user1"))
    }
}
