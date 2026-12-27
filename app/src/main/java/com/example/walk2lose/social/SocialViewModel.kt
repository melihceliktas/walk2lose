package com.example.walk2lose.social

import android.util.Log
import androidx.lifecycle.ViewModel
import com.example.walk2lose.UserData
import com.example.walk2lose.data.ProfilePhotoHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SocialViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val _posts = MutableStateFlow<List<SocialPost>>(emptyList())
    val posts: StateFlow<List<SocialPost>> = _posts.asStateFlow()

    private val _walkers = MutableStateFlow<List<PublicProfile>>(emptyList())
    val walkers: StateFlow<List<PublicProfile>> = _walkers.asStateFlow()

    private val _duels = MutableStateFlow<List<DuelChallenge>>(emptyList())
    val duels: StateFlow<List<DuelChallenge>> = _duels.asStateFlow()

    private val _friendships = MutableStateFlow<List<Friendship>>(emptyList())
    val friendships: StateFlow<List<Friendship>> = _friendships.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _duelChatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val duelChatMessages: StateFlow<List<ChatMessage>> = _duelChatMessages.asStateFlow()

    private val _activeDuel = MutableStateFlow<DuelChallenge?>(null)
    val activeDuel: StateFlow<DuelChallenge?> = _activeDuel.asStateFlow()

    private val _myDisplayName = MutableStateFlow("Walk2Lose Kullanıcısı")
    val myDisplayName: StateFlow<String> = _myDisplayName.asStateFlow()

    private val _myInitials = MutableStateFlow("W")
    val myInitials: StateFlow<String> = _myInitials.asStateFlow()

    private val _myPhotoBase64 = MutableStateFlow("")
    val myPhotoBase64: StateFlow<String> = _myPhotoBase64.asStateFlow()

    private val _statusError = MutableStateFlow<String?>(null)
    val statusError: StateFlow<String?> = _statusError.asStateFlow()

    private var listeningUid: String? = null
    private var identityLoaded = false
    private var postsListener: ListenerRegistration? = null
    private var walkersListener: ListenerRegistration? = null
    private var createdDuelsListener: ListenerRegistration? = null
    private var invitedDuelsListener: ListenerRegistration? = null
    private var friendshipsListener: ListenerRegistration? = null
    private var messagesListener: ListenerRegistration? = null
    private var duelChatListener: ListenerRegistration? = null
    private var activeDuelListener: ListenerRegistration? = null
    private var activeDuelListenerId: String? = null
    private var activeDuelListenerRefCount: Int = 0
    private var myProfileListener: ListenerRegistration? = null

    private var createdDuelsMap: Map<String, DuelChallenge> = emptyMap()
    private var invitedDuelsMap: Map<String, DuelChallenge> = emptyMap()

    val currentUid: String?
        get() = auth.currentUser?.uid

    init {
        loadMyPublicIdentity()
    }

    private fun loadMyPublicIdentity() {
        val uid = auth.currentUser?.uid ?: return
        myProfileListener?.remove()
        myProfileListener = firestore.collection("public_profiles").document(uid)
            .addSnapshotListener { snap, _ ->
                snap?.toObject(PublicProfile::class.java)?.let { profile ->
                    if (profile.displayName.isNotBlank()) _myDisplayName.value = profile.displayName
                    if (profile.initials.isNotBlank()) _myInitials.value = profile.initials
                    _myPhotoBase64.value = profile.photoBase64
                    identityLoaded = true
                }
            }
    }

    private fun mergeParticipantDuels() {
        val merged = (createdDuelsMap + invitedDuelsMap).values
            .sortedByDescending { it.createdAtMillis }
        _duels.value = merged
    }

    fun startSocialListeners() {
        val uid = auth.currentUser?.uid ?: return
        if (listeningUid != null && listeningUid != uid) {
            stopAllListeners()
        }
        listeningUid = uid

        if (myProfileListener == null) {
            loadMyPublicIdentity()
        }

        if (postsListener == null) {
            postsListener = firestore.collection("social_posts")
                .orderBy("createdAtMillis", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("SocialVM", "Posts listener error", error)
                        _statusError.value = "Topluluk akışı yüklenemedi."
                        return@addSnapshotListener
                    }
                    _posts.value = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(SocialPost::class.java)?.copy(id = doc.id)
                    }.orEmpty()
                }
        }

        if (walkersListener == null) {
            walkersListener = firestore.collection("public_profiles")
                .orderBy("totalSteps", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("SocialVM", "Walkers listener error", error)
                        return@addSnapshotListener
                    }
                    _walkers.value = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(PublicProfile::class.java)?.copy(uid = doc.id)
                    }.orEmpty()
                }
        }

        // Two single-field participant-scoped listeners satisfy privacy rules without composite indexes
        if (createdDuelsListener == null) {
            createdDuelsListener = firestore.collection("duel_challenges")
                .whereEqualTo("creatorUid", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("SocialVM", "Created duels listener error", error)
                        return@addSnapshotListener
                    }
                    createdDuelsMap = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(DuelChallenge::class.java)?.copy(id = doc.id)
                    }?.associateBy { it.id }.orEmpty()
                    mergeParticipantDuels()
                }
        }

        if (invitedDuelsListener == null) {
            invitedDuelsListener = firestore.collection("duel_challenges")
                .whereEqualTo("opponentUid", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("SocialVM", "Invited duels listener error", error)
                        return@addSnapshotListener
                    }
                    invitedDuelsMap = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(DuelChallenge::class.java)?.copy(id = doc.id)
                    }?.associateBy { it.id }.orEmpty()
                    mergeParticipantDuels()
                }
        }

        if (friendshipsListener == null) {
            friendshipsListener = firestore.collection("friendships")
                .whereArrayContains("userIds", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("SocialVM", "Friendships listener error", error)
                        return@addSnapshotListener
                    }
                    _friendships.value = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(Friendship::class.java)?.copy(id = doc.id)
                    }?.sortedByDescending { it.updatedAtMillis }.orEmpty()
                }
        }
    }

    fun startChatListener(roomId: String) {
        if (auth.currentUser == null) return
        messagesListener?.remove()
        _messages.value = emptyList()
        messagesListener = firestore.collection("chat_rooms")
            .document(roomId)
            .collection("messages")
            .orderBy("createdAtMillis", Query.Direction.ASCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("SocialVM", "Chat listener error", error)
                    return@addSnapshotListener
                }
                _messages.value = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(ChatMessage::class.java)?.copy(id = doc.id)
                }.orEmpty()
            }
    }

    fun stopChatListener() {
        messagesListener?.remove()
        messagesListener = null
    }

    fun startDuelChatListener(roomId: String) {
        if (roomId.isBlank() || auth.currentUser == null) return
        duelChatListener?.remove()
        _duelChatMessages.value = emptyList()
        duelChatListener = firestore.collection("chat_rooms")
            .document(roomId)
            .collection("messages")
            .orderBy("createdAtMillis", Query.Direction.ASCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("SocialVM", "Duel chat listener error", error)
                    return@addSnapshotListener
                }
                _duelChatMessages.value = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(ChatMessage::class.java)?.copy(id = doc.id)
                }.orEmpty()
            }
    }

    fun stopDuelChatListener() {
        duelChatListener?.remove()
        duelChatListener = null
        _duelChatMessages.value = emptyList()
    }

    fun startActiveDuelListener(duelId: String) {
        if (duelId.isBlank() || auth.currentUser == null) return
        if (activeDuelListener != null && activeDuelListenerId == duelId) {
            activeDuelListenerRefCount++
            return
        }
        activeDuelListener?.remove()
        activeDuelListenerId = duelId
        activeDuelListenerRefCount = 1
        activeDuelListener = firestore.collection("duel_challenges")
            .document(duelId)
            .addSnapshotListener { doc, error ->
                if (error != null) {
                    Log.e("SocialVM", "Active duel listener error", error)
                    return@addSnapshotListener
                }
                _activeDuel.value = doc?.toObject(DuelChallenge::class.java)?.copy(id = doc.id)
            }
    }

    fun stopActiveDuelListener() {
        if (activeDuelListenerRefCount > 1) {
            activeDuelListenerRefCount--
            return
        }
        activeDuelListenerRefCount = 0
        activeDuelListenerId = null
        activeDuelListener?.remove()
        activeDuelListener = null
        _activeDuel.value = null
    }

    fun stopAllListeners() {
        postsListener?.remove()
        postsListener = null
        walkersListener?.remove()
        walkersListener = null
        createdDuelsListener?.remove()
        createdDuelsListener = null
        invitedDuelsListener?.remove()
        invitedDuelsListener = null
        friendshipsListener?.remove()
        friendshipsListener = null
        messagesListener?.remove()
        messagesListener = null
        duelChatListener?.remove()
        duelChatListener = null
        activeDuelListener?.remove()
        activeDuelListener = null
        activeDuelListenerId = null
        activeDuelListenerRefCount = 0
        myProfileListener?.remove()
        myProfileListener = null

        listeningUid = null
        identityLoaded = false
        createdDuelsMap = emptyMap()
        invitedDuelsMap = emptyMap()
        _posts.value = emptyList()
        _walkers.value = emptyList()
        _duels.value = emptyList()
        _friendships.value = emptyList()
        _messages.value = emptyList()
        _duelChatMessages.value = emptyList()
        _activeDuel.value = null
        _myDisplayName.value = "Walk2Lose Kullanıcısı"
        _myInitials.value = "W"
        _myPhotoBase64.value = ""
    }

    private fun resolveMyIdentity(onReady: (name: String, initials: String, photoBase64: String) -> Unit) {
        val uid = auth.currentUser?.uid ?: run {
            onReady(_myDisplayName.value, _myInitials.value, _myPhotoBase64.value)
            return
        }
        if (identityLoaded) {
            onReady(_myDisplayName.value, _myInitials.value, _myPhotoBase64.value)
            return
        }
        firestore.collection("public_profiles").document(uid).get()
            .addOnSuccessListener { snap ->
                val profile = snap.toObject(PublicProfile::class.java)
                val name = profile?.displayName?.takeIf { it.isNotBlank() } ?: _myDisplayName.value
                val initials = profile?.initials?.takeIf { it.isNotBlank() } ?: _myInitials.value
                val photo = profile?.photoBase64 ?: _myPhotoBase64.value
                if (profile != null) {
                    _myDisplayName.value = name
                    _myInitials.value = initials
                    _myPhotoBase64.value = photo
                    identityLoaded = true
                }
                onReady(name, initials, photo)
            }
            .addOnFailureListener {
                onReady(_myDisplayName.value, _myInitials.value, _myPhotoBase64.value)
            }
    }

    fun publishWorkoutPost(
        steps: Int,
        calories: Int,
        duration: String,
        distanceKm: Double,
        routeMode: String,
        caption: String,
        onDone: (Boolean) -> Unit
    ) {
        val uid = auth.currentUser?.uid ?: run {
            onDone(false)
            return
        }
        if (steps <= 0) {
            onDone(false)
            return
        }

        resolveMyIdentity { displayName, initials, photoBase64 ->
            val docRef = firestore.collection("social_posts").document()
            val postMap = hashMapOf(
                "id" to docRef.id,
                "authorUid" to uid,
                "authorName" to displayName.take(80),
                "authorInitials" to initials.take(4),
                "authorPhotoBase64" to photoBase64.take(ProfilePhotoHelper.MAX_BASE64_LENGTH),
                "steps" to steps.coerceIn(1, 500000),
                "calories" to calories.coerceIn(0, 100000),
                "duration" to duration.take(20),
                "distanceKm" to distanceKm.coerceIn(0.0, 500.0),
                "routeMode" to routeMode.take(40),
                "caption" to caption.trim().take(280),
                "likedBy" to emptyList<String>(),
                "createdAtMillis" to System.currentTimeMillis()
            )
            docRef.set(postMap)
                .addOnSuccessListener { onDone(true) }
                .addOnFailureListener { e ->
                    Log.e("SocialVM", "Error publishing post", e)
                    onDone(false)
                }
        }
    }

    fun toggleLike(post: SocialPost) {
        val uid = auth.currentUser?.uid ?: return
        val isLiked = post.likedBy.contains(uid)
        val update = if (isLiked) {
            FieldValue.arrayRemove(uid)
        } else {
            FieldValue.arrayUnion(uid)
        }
        firestore.collection("social_posts").document(post.id)
            .update("likedBy", update)
            .addOnFailureListener { e ->
                Log.e("SocialVM", "Error toggling like", e)
            }
    }

    fun sendFriendRequest(
        target: PublicProfile,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val uid = auth.currentUser?.uid ?: run {
            onResult(false, "Oturum bulunamadı.")
            return
        }
        if (target.uid.isBlank() || target.uid == uid) {
            onResult(false, "Geçersiz kullanıcı.")
            return
        }

        val pairId = buildFriendshipId(uid, target.uid)
        val existing = _friendships.value.find { it.id == pairId }
        if (existing != null) {
            when {
                existing.status == "accepted" -> {
                    onResult(true, "Zaten arkadaşsınız.")
                    return
                }
                existing.status == "pending" && existing.addresseeUid == uid -> {
                    acceptFriendRequest(existing.id) { ok ->
                        onResult(ok, if (ok) "Arkadaşlık isteği kabul edildi!" else "İşlem başarısız.")
                    }
                    return
                }
                existing.status == "pending" && existing.requesterUid == uid -> {
                    onResult(true, "İstek zaten gönderildi.")
                    return
                }
            }
        }

        resolveMyIdentity { displayName, _, _ ->
            val now = System.currentTimeMillis()
            val sortedIds = listOf(uid, target.uid).sorted()
            val map = hashMapOf(
                "id" to pairId,
                "userIds" to sortedIds,
                "requesterUid" to uid,
                "requesterName" to displayName.take(80),
                "addresseeUid" to target.uid,
                "addresseeName" to target.displayName.ifBlank { "Yürüyüşçü" }.take(80),
                "status" to "pending",
                "createdAtMillis" to now,
                "updatedAtMillis" to now
            )
            firestore.collection("friendships").document(pairId)
                .set(map)
                .addOnSuccessListener {
                    onResult(true, "${target.displayName.ifBlank { "Kullanıcı" }} kişisine arkadaşlık isteği gönderildi!")
                }
                .addOnFailureListener { e ->
                    Log.e("SocialVM", "Error sending friend request", e)
                    onResult(false, "Arkadaşlık isteği gönderilemedi.")
                }
        }
    }

    fun acceptFriendRequest(friendshipId: String, onDone: (Boolean) -> Unit = {}) {
        if (auth.currentUser == null || friendshipId.isBlank()) {
            onDone(false)
            return
        }
        val updates = mapOf(
            "status" to "accepted",
            "updatedAtMillis" to System.currentTimeMillis()
        )
        firestore.collection("friendships").document(friendshipId)
            .update(updates)
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { e ->
                Log.e("SocialVM", "Error accepting friend request", e)
                onDone(false)
            }
    }

    fun declineOrCancelOrRemoveFriend(friendshipId: String, onDone: (Boolean) -> Unit = {}) {
        if (auth.currentUser == null || friendshipId.isBlank()) {
            onDone(false)
            return
        }
        firestore.collection("friendships").document(friendshipId)
            .delete()
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { e ->
                Log.e("SocialVM", "Error deleting friendship", e)
                onDone(false)
            }
    }

    fun sendChallengeOffer(
        opponent: PublicProfile,
        targetSteps: Int,
        isRoundTrip: Boolean,
        shareLocation: Boolean = true,
        onSent: (String) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        val uid = auth.currentUser?.uid ?: run {
            onError("Oturum bulunamadı.")
            return
        }
        if (opponent.uid.isBlank() || opponent.uid == uid) {
            onError("Lütfen geçerli bir arkadaş seç.")
            return
        }
        val safeSteps = targetSteps.coerceIn(500, 100000)

        resolveMyIdentity { displayName, _, _ ->
            val docRef = firestore.collection("duel_challenges").document()
            val duelMap = hashMapOf(
                "id" to docRef.id,
                "creatorUid" to uid,
                "creatorName" to displayName.take(80),
                "opponentUid" to opponent.uid,
                "opponentName" to opponent.displayName.ifBlank { "Arkadaş" }.take(80),
                "targetSteps" to safeSteps,
                "isRoundTrip" to isRoundTrip,
                "status" to "pending",
                "creatorSteps" to 0,
                "opponentSteps" to 0,
                "creatorLat" to 0.0,
                "creatorLng" to 0.0,
                "creatorLocationUpdatedAt" to 0L,
                "opponentLat" to 0.0,
                "opponentLng" to 0.0,
                "opponentLocationUpdatedAt" to 0L,
                "shareLocation" to shareLocation,
                "winnerUid" to "",
                "createdAtMillis" to System.currentTimeMillis(),
                "startedAtMillis" to 0L
            )
            docRef.set(duelMap)
                .addOnSuccessListener {
                    val modeText = if (isRoundTrip) "Gidiş-Dönüş" else "Tek Yön"
                    val dmRoomId = buildDirectRoomId(uid, opponent.uid)
                    sendChatMessage(
                        roomId = dmRoomId,
                        text = "Seni %,d adımlık %s canlı yürüyüş düellosuna davet ediyorum!".format(safeSteps, modeText),
                        type = "duel_invite",
                        duelId = docRef.id,
                        targetSteps = safeSteps
                    )
                    onSent(docRef.id)
                }
                .addOnFailureListener { e ->
                    Log.e("SocialVM", "Error sending challenge offer", e)
                    onError("Teklif gönderilemedi.")
                }
        }
    }

    fun acceptDuel(
        duelId: String,
        onAccepted: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        val uid = auth.currentUser?.uid ?: return
        val acceptedDuel = _duels.value.find { it.id == duelId }
        val peerUid = acceptedDuel?.let { if (it.creatorUid == uid) it.opponentUid else it.creatorUid }.orEmpty()
        resolveMyIdentity { displayName, _, _ ->
            val updates = hashMapOf<String, Any>(
                "opponentUid" to uid,
                "opponentName" to displayName.take(80),
                "status" to "active",
                "startedAtMillis" to System.currentTimeMillis()
            )
            firestore.collection("duel_challenges").document(duelId)
                .update(updates)
                .addOnSuccessListener {
                    // Auto-cancel any older stale active duels with the same friend so duplicates never pile up
                    if (peerUid.isNotBlank()) {
                        _duels.value
                            .filter { old ->
                                old.id != duelId &&
                                    old.status == "active" &&
                                    ((old.creatorUid == uid && old.opponentUid == peerUid) ||
                                        (old.creatorUid == peerUid && old.opponentUid == uid))
                            }
                            .forEach { old -> cancelDuel(old.id) }
                    }
                    onAccepted()
                }
                .addOnFailureListener { e ->
                    Log.e("SocialVM", "Error accepting duel", e)
                    onError("Teklif kabul edilemedi.")
                }
        }
    }

    fun declineDuel(duelId: String, onDone: () -> Unit = {}) {
        if (auth.currentUser == null || duelId.isBlank()) return
        firestore.collection("duel_challenges").document(duelId)
            .update("status", "declined")
            .addOnSuccessListener { onDone() }
            .addOnFailureListener { e ->
                Log.e("SocialVM", "Error declining duel", e)
            }
    }

    fun cancelDuel(duelId: String, onDone: () -> Unit = {}) {
        if (auth.currentUser == null || duelId.isBlank()) return
        firestore.collection("duel_challenges").document(duelId)
            .update("status", "cancelled")
            .addOnSuccessListener { onDone() }
            .addOnFailureListener { e ->
                Log.e("SocialVM", "Error cancelling duel", e)
            }
    }

    fun updateDuelLocation(duelId: String, latitude: Double, longitude: Double) {
        val uid = auth.currentUser?.uid ?: return
        val duel = _activeDuel.value?.takeIf { it.id == duelId }
            ?: _duels.value.find { it.id == duelId }
            ?: return
        if (duel.status != "active" || !duel.shareLocation) return
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return

        val now = System.currentTimeMillis()
        val updates: Map<String, Any> = when (uid) {
            duel.creatorUid -> mapOf(
                "creatorLat" to latitude,
                "creatorLng" to longitude,
                "creatorLocationUpdatedAt" to now
            )
            duel.opponentUid -> mapOf(
                "opponentLat" to latitude,
                "opponentLng" to longitude,
                "opponentLocationUpdatedAt" to now
            )
            else -> return
        }

        firestore.collection("duel_challenges").document(duelId)
            .update(updates)
            .addOnFailureListener { e ->
                Log.e("SocialVM", "Error updating duel location", e)
            }
    }

    fun updateDuelProgress(
        duelId: String,
        currentSteps: Int,
        targetSteps: Int,
        durationSec: Int = 0,
        calories: Int = 0
    ) {
        val uid = auth.currentUser?.uid ?: return
        val duel = _activeDuel.value?.takeIf { it.id == duelId }
            ?: _duels.value.find { it.id == duelId }
            ?: return
        if (duel.status != "active") return
        val safeSteps = currentSteps.coerceIn(0, 500000)

        val updates = hashMapOf<String, Any>()
        when (uid) {
            duel.creatorUid -> updates["creatorSteps"] = maxOf(safeSteps, duel.creatorSteps)
            duel.opponentUid -> updates["opponentSteps"] = maxOf(safeSteps, duel.opponentSteps)
            else -> return
        }

        if (safeSteps >= targetSteps) {
            completeDuelForPlayer(
                duelId = duelId,
                finalSteps = safeSteps,
                durationSec = durationSec,
                calories = calories,
                targetSteps = targetSteps
            )
            return
        }

        firestore.collection("duel_challenges").document(duelId)
            .update(updates)
            .addOnFailureListener { e ->
                Log.e("SocialVM", "Error updating duel progress", e)
            }
    }

    /**
     * Atomically records a player's final duel metrics (steps, duration, calories) and marks
     * the duel completed + sets winnerUid if not already claimed.
     * Gracefully falls back to legacy fields if updated firestore.rules are not deployed yet.
     */
    fun completeDuelForPlayer(
        duelId: String,
        finalSteps: Int,
        durationSec: Int,
        calories: Int,
        targetSteps: Int,
        markWinnerIfUnset: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        val uid = auth.currentUser?.uid ?: run {
            onDone()
            return
        }
        if (duelId.isBlank()) {
            onDone()
            return
        }
        val docRef = firestore.collection("duel_challenges").document(duelId)
        val safeSteps = finalSteps.coerceIn(0, 500000)
        val safeDuration = durationSec.coerceIn(1, 86400)
        val safeCalories = calories.coerceIn(0, 100000)
        val now = System.currentTimeMillis()

        fun runCompletionTx(includeRichMetrics: Boolean, onComplete: (Boolean, Exception?) -> Unit) {
            firestore.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) return@runTransaction
                val currentStatus = snap.getString("status").orEmpty()
                if (!includeRichMetrics && currentStatus != "active") return@runTransaction
                if (includeRichMetrics && currentStatus != "active" && currentStatus != "completed") return@runTransaction

                val creatorUid = snap.getString("creatorUid").orEmpty()
                val opponentUid = snap.getString("opponentUid").orEmpty()
                val existingWinner = snap.getString("winnerUid").orEmpty()
                val existingCreatorSteps = (snap.getLong("creatorSteps") ?: 0L).toInt()
                val existingOpponentSteps = (snap.getLong("opponentSteps") ?: 0L).toInt()

                val updates = hashMapOf<String, Any>()
                when (uid) {
                    creatorUid -> {
                        updates["creatorSteps"] = maxOf(safeSteps, existingCreatorSteps)
                        if (includeRichMetrics) {
                            updates["creatorDurationSec"] = safeDuration
                            updates["creatorCalories"] = safeCalories
                            updates["creatorFinished"] = true
                        }
                    }
                    opponentUid -> {
                        updates["opponentSteps"] = maxOf(safeSteps, existingOpponentSteps)
                        if (includeRichMetrics) {
                            updates["opponentDurationSec"] = safeDuration
                            updates["opponentCalories"] = safeCalories
                            updates["opponentFinished"] = true
                        }
                    }
                    else -> return@runTransaction
                }

                if (existingWinner.isBlank() && (markWinnerIfUnset || safeSteps >= targetSteps)) {
                    updates["winnerUid"] = uid
                    updates["status"] = "completed"
                    if (includeRichMetrics) {
                        updates["completedAtMillis"] = now
                    }
                }

                tx.update(docRef, updates)
            }.addOnCompleteListener { task ->
                onComplete(task.isSuccessful, task.exception)
            }
        }

        runCompletionTx(includeRichMetrics = true) { ok, err ->
            if (ok) {
                onDone()
            } else {
                val isPermissionDenied = err is com.google.firebase.firestore.FirebaseFirestoreException &&
                    err.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
                if (isPermissionDenied) {
                    runCompletionTx(includeRichMetrics = false) { fallbackOk, fallbackErr ->
                        if (!fallbackOk) {
                            Log.e("SocialVM", "Error completing duel (legacy fallback)", fallbackErr)
                        }
                        onDone()
                    }
                } else {
                    Log.e("SocialVM", "Error completing duel for player", err)
                    onDone()
                }
            }
        }
    }

    fun sendChatMessage(
        roomId: String,
        text: String,
        type: String = "text",
        duelId: String = "",
        targetSteps: Int = 0
    ) {
        val uid = auth.currentUser?.uid ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        resolveMyIdentity { displayName, _, _ ->
            val docRef = firestore.collection("chat_rooms")
                .document(roomId)
                .collection("messages")
                .document()

            val msgMap = hashMapOf(
                "id" to docRef.id,
                "senderUid" to uid,
                "senderName" to displayName.take(80),
                "text" to trimmed.take(500),
                "type" to type,
                "duelId" to duelId.take(100),
                "targetSteps" to targetSteps.coerceIn(0, 100000),
                "createdAtMillis" to System.currentTimeMillis()
            )
            docRef.set(msgMap)
                .addOnFailureListener { e ->
                    Log.e("SocialVM", "Error sending message", e)
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopAllListeners()
    }

    companion object {
        const val GLOBAL_LOUNGE_ROOM = "global_lounge"

        fun syncPublicProfile(
            userData: UserData,
            totalSteps: Int,
            totalCalories: Int
        ) {
            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
            val displayName = "${userData.firstName} ${userData.lastName}".trim()
                .ifEmpty { userData.email.substringBefore("@").ifEmpty { "Walk2Lose" } }
                .take(80)
            val initials = buildInitials(userData.firstName, userData.lastName)
                .ifEmpty { displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "W" }

            val profileMap = hashMapOf(
                "uid" to uid,
                "displayName" to displayName,
                "initials" to initials.take(4),
                "totalSteps" to totalSteps.coerceIn(0, 50_000_000),
                "totalCalories" to totalCalories.coerceIn(0, 10_000_000),
                "photoBase64" to userData.photoBase64.take(ProfilePhotoHelper.MAX_BASE64_LENGTH)
            )
            FirebaseFirestore.getInstance()
                .collection("public_profiles")
                .document(uid)
                .set(profileMap)
                .addOnFailureListener { e ->
                    Log.e("SocialVM", "Error syncing public profile", e)
                }
        }
    }
}
