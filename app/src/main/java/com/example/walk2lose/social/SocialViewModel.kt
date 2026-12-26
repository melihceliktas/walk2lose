package com.example.walk2lose.social

import android.util.Log
import androidx.lifecycle.ViewModel
import com.example.walk2lose.UserData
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

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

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

    private var identityLoaded = false
    private var postsListener: ListenerRegistration? = null
    private var walkersListener: ListenerRegistration? = null
    private var duelsListener: ListenerRegistration? = null
    private var messagesListener: ListenerRegistration? = null
    private var activeDuelListener: ListenerRegistration? = null
    private var myProfileListener: ListenerRegistration? = null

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

    fun startSocialListeners() {
        if (auth.currentUser == null) return
        loadMyPublicIdentity()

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

        if (duelsListener == null) {
            duelsListener = firestore.collection("duel_challenges")
                .orderBy("createdAtMillis", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("SocialVM", "Duels listener error", error)
                        return@addSnapshotListener
                    }
                    _duels.value = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(DuelChallenge::class.java)?.copy(id = doc.id)
                    }.orEmpty()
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

    fun startActiveDuelListener(duelId: String) {
        if (duelId.isBlank() || auth.currentUser == null) return
        activeDuelListener?.remove()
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

        val writePost: (String, String, String) -> Unit = { displayName, initials, photoBase64 ->
            val docRef = firestore.collection("social_posts").document()
            val postMap = hashMapOf(
                "id" to docRef.id,
                "authorUid" to uid,
                "authorName" to displayName.take(80),
                "authorInitials" to initials.take(4),
                "authorPhotoBase64" to photoBase64.take(com.example.walk2lose.data.ProfilePhotoHelper.MAX_BASE64_LENGTH),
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

        if (identityLoaded) {
            writePost(_myDisplayName.value, _myInitials.value, _myPhotoBase64.value)
        } else {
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
                    writePost(name, initials, photo)
                }
                .addOnFailureListener {
                    writePost(_myDisplayName.value, _myInitials.value, _myPhotoBase64.value)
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

    fun createDuel(
        targetSteps: Int,
        isRoundTrip: Boolean,
        opponent: PublicProfile? = null,
        chatRoomToNotify: String? = null,
        onCreated: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid ?: return
        val docRef = firestore.collection("duel_challenges").document()
        val duelMap = hashMapOf(
            "id" to docRef.id,
            "creatorUid" to uid,
            "creatorName" to _myDisplayName.value.take(80),
            "opponentUid" to (opponent?.uid ?: ""),
            "opponentName" to (opponent?.displayName?.take(80) ?: ""),
            "targetSteps" to targetSteps.coerceIn(500, 100000),
            "isRoundTrip" to isRoundTrip,
            "status" to "open",
            "creatorSteps" to 0,
            "opponentSteps" to 0,
            "winnerUid" to "",
            "createdAtMillis" to System.currentTimeMillis()
        )
        docRef.set(duelMap)
            .addOnSuccessListener {
                if (!chatRoomToNotify.isNullOrBlank()) {
                    val modeText = if (isRoundTrip) "Gidiş-Dönüş" else "Tek Yön"
                    sendChatMessage(
                        roomId = chatRoomToNotify,
                        text = "Seni %,d adımlık %s canlı düelloya davet ediyorum!".format(targetSteps, modeText),
                        type = "duel_invite",
                        duelId = docRef.id,
                        targetSteps = targetSteps
                    )
                }
                onCreated(docRef.id)
            }
            .addOnFailureListener { e ->
                Log.e("SocialVM", "Error creating duel", e)
            }
    }

    fun acceptDuel(duelId: String, onAccepted: () -> Unit) {
        val uid = auth.currentUser?.uid ?: return
        val updates = hashMapOf<String, Any>(
            "opponentUid" to uid,
            "opponentName" to _myDisplayName.value.take(80),
            "status" to "active"
        )
        firestore.collection("duel_challenges").document(duelId)
            .update(updates)
            .addOnSuccessListener { onAccepted() }
            .addOnFailureListener { e ->
                Log.e("SocialVM", "Error accepting duel", e)
            }
    }

    fun updateDuelProgress(duelId: String, currentSteps: Int, targetSteps: Int) {
        val uid = auth.currentUser?.uid ?: return
        val duel = _activeDuel.value ?: return
        val safeSteps = currentSteps.coerceIn(0, 500000)

        val updates = hashMapOf<String, Any>()
        when (uid) {
            duel.creatorUid -> updates["creatorSteps"] = safeSteps
            duel.opponentUid -> updates["opponentSteps"] = safeSteps
            else -> return
        }

        if (safeSteps >= targetSteps && duel.winnerUid.isEmpty() && duel.status != "completed") {
            updates["winnerUid"] = uid
            updates["status"] = "completed"
        }

        firestore.collection("duel_challenges").document(duelId)
            .update(updates)
            .addOnFailureListener { e ->
                Log.e("SocialVM", "Error updating duel progress", e)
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

        val docRef = firestore.collection("chat_rooms")
            .document(roomId)
            .collection("messages")
            .document()

        val msgMap = hashMapOf(
            "id" to docRef.id,
            "senderUid" to uid,
            "senderName" to _myDisplayName.value.take(80),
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

    override fun onCleared() {
        super.onCleared()
        postsListener?.remove()
        walkersListener?.remove()
        duelsListener?.remove()
        messagesListener?.remove()
        activeDuelListener?.remove()
        myProfileListener?.remove()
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
                "photoBase64" to userData.photoBase64.take(com.example.walk2lose.data.ProfilePhotoHelper.MAX_BASE64_LENGTH)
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
