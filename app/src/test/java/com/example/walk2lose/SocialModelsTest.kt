package com.example.walk2lose

import com.example.walk2lose.social.buildDirectRoomId
import com.example.walk2lose.social.buildFriendshipId
import com.example.walk2lose.social.buildInitials
import com.example.walk2lose.social.extractPeerUidFromDirectRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SocialModelsTest {

    @Test
    fun buildDirectRoomId_isSymmetricAndDeterministic() {
        val roomAB = buildDirectRoomId("uid_alpha", "uid_beta")
        val roomBA = buildDirectRoomId("uid_beta", "uid_alpha")
        assertEquals("dm_uid_alpha_uid_beta", roomAB)
        assertEquals(roomAB, roomBA)
    }

    @Test
    fun buildFriendshipId_isSymmetric() {
        assertEquals(
            buildFriendshipId("user1", "user2"),
            buildFriendshipId("user2", "user1")
        )
        assertEquals("user1_user2", buildFriendshipId("user2", "user1"))
    }

    @Test
    fun extractPeerUidFromDirectRoom_returnsPeerFromEitherPosition() {
        val room = buildDirectRoomId("alice123", "bob456")
        assertEquals("bob456", extractPeerUidFromDirectRoom(room, "alice123"))
        assertEquals("alice123", extractPeerUidFromDirectRoom(room, "bob456"))
        assertNull(extractPeerUidFromDirectRoom("global_lounge", "alice123"))
        assertNull(extractPeerUidFromDirectRoom(room, ""))
    }

    @Test
    fun buildInitials_handlesFullSingleAndEmptyNames() {
        assertEquals("AY", buildInitials("Ali", "Yilmaz"))
        assertEquals("ED", buildInitials(" ece ", " demir "))
        assertEquals("A", buildInitials("Ali", ""))
        assertEquals("W", buildInitials("  ", ""))
    }
}
