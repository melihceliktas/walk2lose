package com.example.walk2lose.social

data class PublicProfile(
    val uid: String = "",
    val displayName: String = "",
    val initials: String = "",
    val totalSteps: Int = 0,
    val totalCalories: Int = 0,
    val photoBase64: String = ""
)

data class Friendship(
    val id: String = "",
    val userIds: List<String> = emptyList(),
    val requesterUid: String = "",
    val requesterName: String = "",
    val addresseeUid: String = "",
    val addresseeName: String = "",
    val status: String = "pending", // "pending" | "accepted"
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class SocialPost(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorInitials: String = "",
    val authorPhotoBase64: String = "",
    val steps: Int = 0,
    val calories: Int = 0,
    val duration: String = "00:00",
    val distanceKm: Double = 0.0,
    val routeMode: String = "Gidiş-Dönüş",
    val caption: String = "",
    val likedBy: List<String> = emptyList(),
    val createdAtMillis: Long = 0L
)

data class DuelChallenge(
    val id: String = "",
    val creatorUid: String = "",
    val creatorName: String = "",
    val opponentUid: String = "",
    val opponentName: String = "",
    val targetSteps: Int = 3000,
    val isRoundTrip: Boolean = true,
    val status: String = "pending", // "pending" | "open" | "active" | "declined" | "completed" | "cancelled"
    val creatorSteps: Int = 0,
    val opponentSteps: Int = 0,
    val creatorDurationSec: Int = 0,
    val opponentDurationSec: Int = 0,
    val creatorCalories: Int = 0,
    val opponentCalories: Int = 0,
    val creatorFinished: Boolean = false,
    val opponentFinished: Boolean = false,
    val creatorLat: Double = 0.0,
    val creatorLng: Double = 0.0,
    val creatorLocationUpdatedAt: Long = 0L,
    val opponentLat: Double = 0.0,
    val opponentLng: Double = 0.0,
    val opponentLocationUpdatedAt: Long = 0L,
    val shareLocation: Boolean = true,
    val winnerUid: String = "",
    val createdAtMillis: Long = 0L,
    val startedAtMillis: Long = 0L,
    val completedAtMillis: Long = 0L
)

data class ChatMessage(
    val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val type: String = "text", // "text" | "duel_invite"
    val duelId: String = "",
    val targetSteps: Int = 0,
    val createdAtMillis: Long = 0L
)

fun buildDirectRoomId(uidA: String, uidB: String): String {
    return if (uidA <= uidB) "dm_${uidA}_${uidB}" else "dm_${uidB}_${uidA}"
}

fun buildFriendshipId(uidA: String, uidB: String): String {
    return if (uidA <= uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"
}

fun extractPeerUidFromDirectRoom(roomId: String, myUid: String): String? {
    if (!roomId.startsWith("dm_") || myUid.isBlank()) return null
    val rest = roomId.removePrefix("dm_")
    return when {
        rest.startsWith("${myUid}_") -> rest.removePrefix("${myUid}_").takeIf { it.isNotBlank() }
        rest.endsWith("_$myUid") -> rest.removeSuffix("_$myUid").takeIf { it.isNotBlank() }
        else -> null
    }
}

fun buildInitials(firstName: String, lastName: String): String {
    return buildString {
        firstName.trim().firstOrNull()?.let { append(it.uppercaseChar()) }
        lastName.trim().firstOrNull()?.let { append(it.uppercaseChar()) }
    }.ifEmpty { "W" }
}
