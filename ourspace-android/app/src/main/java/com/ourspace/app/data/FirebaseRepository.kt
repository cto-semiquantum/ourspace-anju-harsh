package com.ourspace.app.data

import android.content.Context
import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.ourspace.app.BuildConfig
import com.ourspace.app.data.model.CalendarEventDto
import com.ourspace.app.data.model.CapsuleDto
import com.ourspace.app.data.model.CommentDto
import com.ourspace.app.data.model.CoupleDto
import com.ourspace.app.data.model.GameDto
import com.ourspace.app.data.model.LetterDto
import com.ourspace.app.data.model.MessageDto
import com.ourspace.app.data.model.MoodDto
import com.ourspace.app.data.model.PartnerDto
import com.ourspace.app.data.model.PetDto
import com.ourspace.app.data.model.PhotoDto
import com.ourspace.app.data.model.PingDto
import com.ourspace.app.data.model.QuestionDto
import com.ourspace.app.data.model.SongDto
import com.ourspace.app.data.model.TogetherItemDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class FirebaseRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val signedUrlCache = ConcurrentHashMap<String, Pair<String, Long>>()
    private val codeAlphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()

    private fun generateInviteCode(length: Int = 8): String =
        buildString(length) {
            repeat(length) {
                append(codeAlphabet[random.nextInt(codeAlphabet.length)])
            }
        }

    private suspend fun callBroker(payload: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val brokerUrl = BuildConfig.SUPABASE_BROKER_URL
        require(brokerUrl.isNotBlank()) {
            "Supabase storage-broker URL not configured in local.properties (ourspace.supabaseBrokerUrl)."
        }
        val token = auth.currentUser?.getIdToken(false)?.await()?.token
            ?: error("Not authenticated")

        val body = payload.toString().toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url(brokerUrl)
            .addHeader("Authorization", "Bearer $token")
            .post(body)
            .build()

        http.newCall(req).execute().use { res ->
            val text = res.body?.string().orEmpty()
            val json = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
            if (!res.isSuccessful) {
                error(json.optString("error", "Storage request failed (${res.code})"))
            }
            json
        }
    }

    suspend fun upsertProfile(displayName: String) {
        val user = auth.currentUser ?: error("Not signed in")
        val docRef = db.collection("users").document(user.uid)
        val snapshot = docRef.get().await()
        if (!snapshot.exists()) {
            docRef.set(
                mapOf(
                    "uid" to user.uid,
                    "email" to (user.email ?: ""),
                    "displayName" to displayName.ifBlank { user.email?.substringBefore("@") ?: "Partner" },
                    "coupleId" to null
                )
            ).await()
        } else {
            docRef.update("displayName", displayName).await()
        }
    }

    suspend fun createInviteCode(): CoupleDto {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        val existingCoupleId = userSnap.getString("coupleId")
        if (!existingCoupleId.isNullOrBlank()) {
            error("You are already in a couple or have an active invite.")
        }

        val code = generateInviteCode(8)
        val coupleRef = db.collection("couples").document()
        val data = mapOf(
            "inviteCode" to code,
            "memberUids" to listOf(uid),
            "createdByUid" to uid,
            "pairedAt" to null
        )

        db.runTransaction { tx ->
            tx.set(coupleRef, data)
            tx.update(userRef, "coupleId", coupleRef.id)
        }.await()

        return CoupleDto(
            id = coupleRef.id,
            inviteCode = code,
            memberUids = listOf(uid),
            createdByUid = uid
        )
    }

    suspend fun redeemInviteCode(rawCode: String) {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val code = rawCode.trim().uppercase()
        require(code.length == 8) { "Invite code must be 8 characters." }

        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        val existingCoupleId = userSnap.getString("coupleId")
        if (!existingCoupleId.isNullOrBlank()) {
            val existingCouple = db.collection("couples").document(existingCoupleId).get().await()
            @Suppress("UNCHECKED_CAST")
            val existingMembers = (existingCouple.get("memberUids") as? List<String>) ?: emptyList()
            if (existingMembers.size >= 2) {
                error("You are already paired.")
            }
        }

        val query = db.collection("couples")
            .whereEqualTo("inviteCode", code)
            .limit(1)
            .get()
            .await()

        val coupleDoc = query.documents.firstOrNull()
            ?: error("Invalid or expired invite code.")

        val now = System.currentTimeMillis()
        db.runTransaction { tx ->
            val freshCouple = tx.get(coupleDoc.reference)
            @Suppress("UNCHECKED_CAST")
            val members = (freshCouple.get("memberUids") as? List<String>) ?: emptyList()
            if (members.size != 1 || members.contains(uid)) {
                error("Invite code is no longer available.")
            }
            tx.update(
                coupleDoc.reference,
                mapOf(
                    "memberUids" to members + uid,
                    "pairedAt" to now
                )
            )
            tx.update(userRef, "coupleId", coupleDoc.id)
        }.await()
    }

    suspend fun connectByUsername(partnerInput: String) {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val target = partnerInput.trim()
        require(target.isNotEmpty()) { "Enter partner's name or email." }

        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        val existingCoupleId = userSnap.getString("coupleId")
        if (!existingCoupleId.isNullOrBlank()) {
            val existingCouple = db.collection("couples").document(existingCoupleId).get().await()
            @Suppress("UNCHECKED_CAST")
            val existingMembers = (existingCouple.get("memberUids") as? List<String>) ?: emptyList()
            if (existingMembers.size >= 2) {
                error("You are already paired.")
            }
        }

        val byEmail = db.collection("users").whereEqualTo("email", target.lowercase()).limit(1).get().await()
        val partnerDoc = byEmail.documents.firstOrNull()
            ?: db.collection("users").whereEqualTo("displayName", target).limit(1).get().await().documents.firstOrNull()
            ?: error("No user found with that name or email.")

        val partnerUid = partnerDoc.id
        if (partnerUid == uid) error("You cannot pair with yourself.")

        val partnerCoupleId = partnerDoc.getString("coupleId")
        if (!partnerCoupleId.isNullOrBlank()) {
            val pCouple = db.collection("couples").document(partnerCoupleId).get().await()
            @Suppress("UNCHECKED_CAST")
            val pMembers = (pCouple.get("memberUids") as? List<String>) ?: emptyList()
            if (pMembers.size >= 2) {
                error("That user is already paired with someone else.")
            }
            val now = System.currentTimeMillis()
            db.runTransaction { tx ->
                tx.update(pCouple.reference, mapOf("memberUids" to pMembers + uid, "pairedAt" to now))
                tx.update(userRef, "coupleId", pCouple.id)
            }.await()
        } else {
            val code = generateInviteCode(8)
            val coupleRef = db.collection("couples").document()
            val now = System.currentTimeMillis()
            db.runTransaction { tx ->
                tx.set(
                    coupleRef,
                    mapOf(
                        "inviteCode" to code,
                        "memberUids" to listOf(uid, partnerUid),
                        "createdByUid" to uid,
                        "pairedAt" to now
                    )
                )
                tx.update(userRef, "coupleId", coupleRef.id)
            }.await()
        }
    }

    fun observePairing(uid: String): Flow<Triple<Boolean, CoupleDto?, PartnerDto?>> = callbackFlow {
        var coupleListener: com.google.firebase.firestore.ListenerRegistration? = null
        val userListener = db.collection("users").document(uid).addSnapshotListener { userSnap, _ ->
            val coupleId = userSnap?.getString("coupleId")
            coupleListener?.remove()
            if (coupleId.isNullOrBlank()) {
                trySend(Triple(false, null, null))
                return@addSnapshotListener
            }

            coupleListener = db.collection("couples").document(coupleId).addSnapshotListener { coupleSnap, _ ->
                if (coupleSnap == null || !coupleSnap.exists()) {
                    trySend(Triple(false, null, null))
                    return@addSnapshotListener
                }
                @Suppress("UNCHECKED_CAST")
                val members = (coupleSnap.get("memberUids") as? List<String>) ?: emptyList()
                val couple = CoupleDto(
                    id = coupleSnap.id,
                    inviteCode = coupleSnap.getString("inviteCode") ?: "",
                    memberUids = members,
                    createdByUid = coupleSnap.getString("createdByUid") ?: "",
                    pairedAt = coupleSnap.getLong("pairedAt"),
                    loveNote = coupleSnap.getString("loveNote") ?: "I love you, Anju ❤️"
                )
                val paired = members.size == 2
                val partnerUid = members.firstOrNull { it != uid }
                if (paired && partnerUid != null) {
                    db.collection("users").document(partnerUid).get().addOnSuccessListener { pSnap ->
                        val partner = PartnerDto(
                            uid = partnerUid,
                            displayName = pSnap.getString("displayName") ?: "Partner",
                            email = pSnap.getString("email") ?: ""
                        )
                        trySend(Triple(true, couple, partner))
                    }
                } else {
                    trySend(Triple(false, couple, null))
                }
            }
        }

        awaitClose {
            userListener.remove()
            coupleListener?.remove()
        }
    }

    fun observePhotos(coupleId: String, favouritesOnly: Boolean, sortByTimeline: Boolean): Flow<List<PhotoDto>> =
        callbackFlow {
            var query: Query = db.collection("couples").document(coupleId).collection("photos")
            if (favouritesOnly) {
                query = query.whereEqualTo("isFavourite", true)
            }
            query = if (sortByTimeline) {
                query.orderBy("memoryDate", Query.Direction.DESCENDING)
            } else {
                query.orderBy("createdAt", Query.Direction.DESCENDING)
            }

            val reg = query.addSnapshotListener { snap, _ ->
                val list = snap?.documents?.map { doc ->
                    PhotoDto(
                        id = doc.id,
                        coupleId = doc.getString("coupleId") ?: coupleId,
                        uploaderUid = doc.getString("uploaderUid") ?: "",
                        uploaderName = doc.getString("uploaderName") ?: "Partner",
                        caption = doc.getString("caption") ?: "",
                        memoryDate = doc.getLong("memoryDate") ?: 0L,
                        storagePath = doc.getString("storagePath") ?: "",
                        downloadUrl = doc.getString("downloadUrl") ?: "",
                        isFavourite = doc.getBoolean("isFavourite") ?: false,
                        section = doc.getString("section") ?: "cute",
                        mediaType = doc.getString("mediaType") ?: "image",
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                } ?: emptyList()
                trySend(list)
            }
            awaitClose { reg.remove() }
        }

    suspend fun getSignedDownloadUrl(storagePath: String): String {
        if (storagePath.isBlank()) return ""
        val cached = signedUrlCache[storagePath]
        val now = System.currentTimeMillis()
        if (cached != null && now - cached.second < 45 * 60 * 1000L) {
            return cached.first
        }
        val res = callBroker(
            JSONObject()
                .put("action", "download-url")
                .put("storagePath", storagePath)
        )
        val url = res.optString("signedUrl", "")
        if (url.isNotBlank()) {
            signedUrlCache[storagePath] = url to now
        }
        return url
    }

    suspend fun uploadPhoto(
        context: Context,
        coupleId: String,
        imageUri: Uri,
        caption: String,
        section: String = "cute",
        onProgress: (Float) -> Unit
    ) {
        val user = auth.currentUser ?: error("Not signed in")
        val userSnap = db.collection("users").document(user.uid).get().await()
        val uploaderName = userSnap.getString("displayName") ?: "Partner"

        val (bytes, mimeType) = withContext(Dispatchers.IO) {
            val mime = context.contentResolver.getType(imageUri) ?: "image/jpeg"
            val data = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                ?: error("Unable to read selected image")
            data to mime
        }

        onProgress(0.15f)
        val brokerRes = callBroker(
            JSONObject()
                .put("action", "upload-url")
                .put("mimeType", mimeType)
                .put("sizeBytes", bytes.size)
        )
        val storagePath = brokerRes.getString("storagePath")
        val signedUploadUrl = brokerRes.getString("signedUrl")

        onProgress(0.45f)
        withContext(Dispatchers.IO) {
            val putReq = Request.Builder()
                .url(signedUploadUrl)
                .put(bytes.toRequestBody(mimeType.toMediaType()))
                .build()
            http.newCall(putReq).execute().use { res ->
                if (!res.isSuccessful) {
                    error("Image upload failed (${res.code})")
                }
            }
        }
        onProgress(0.85f)

        val now = System.currentTimeMillis()
        val mediaType = if (mimeType.startsWith("video/")) "video" else "image"
        db.collection("couples").document(coupleId).collection("photos").add(
            mapOf(
                "coupleId" to coupleId,
                "uploaderUid" to user.uid,
                "uploaderName" to uploaderName,
                "caption" to caption.trim(),
                "memoryDate" to now,
                "storagePath" to storagePath,
                "downloadUrl" to "",
                "isFavourite" to false,
                "section" to section,
                "mediaType" to mediaType,
                "createdAt" to now
            )
        ).await()
        onProgress(1f)
    }

    suspend fun setFavourite(coupleId: String, photoId: String, isFavourite: Boolean) {
        db.collection("couples").document(coupleId)
            .collection("photos").document(photoId)
            .update("isFavourite", isFavourite)
            .await()
    }

    suspend fun deletePhoto(coupleId: String, photo: PhotoDto) {
        if (photo.storagePath.isNotBlank()) {
            callBroker(
                JSONObject()
                    .put("action", "delete")
                    .put("storagePath", photo.storagePath)
            )
            signedUrlCache.remove(photo.storagePath)
        }
        db.collection("couples").document(coupleId)
            .collection("photos").document(photo.id)
            .delete()
            .await()
    }

    fun observeComments(coupleId: String, photoId: String): Flow<List<CommentDto>> = callbackFlow {
        val reg = db.collection("couples").document(coupleId)
            .collection("photos").document(photoId)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.map { doc ->
                    CommentDto(
                        id = doc.id,
                        authorUid = doc.getString("authorUid") ?: "",
                        authorName = doc.getString("authorName") ?: "Partner",
                        text = doc.getString("text") ?: "",
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun addComment(coupleId: String, photoId: String, text: String) {
        val user = auth.currentUser ?: error("Not signed in")
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val userSnap = db.collection("users").document(user.uid).get().await()
        val authorName = userSnap.getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId)
            .collection("photos").document(photoId)
            .collection("comments")
            .add(
                mapOf(
                    "authorUid" to user.uid,
                    "authorName" to authorName,
                    "text" to trimmed,
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
    }

    fun observeMessages(coupleId: String): Flow<List<MessageDto>> = callbackFlow {
        val reg = db.collection("couples").document(coupleId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(100)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    val rx = (doc.get("reactions") as? Map<String, String>) ?: emptyMap()
                    MessageDto(
                        id = doc.id,
                        senderUid = doc.getString("senderUid") ?: "",
                        senderName = doc.getString("senderName") ?: "Partner",
                        text = doc.getString("text") ?: "",
                        audioPath = doc.getString("audioPath") ?: "",
                        imagePath = doc.getString("imagePath") ?: "",
                        replyToText = doc.getString("replyToText") ?: "",
                        reactions = rx,
                        editedAt = doc.getLong("editedAt"),
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun sendMessage(coupleId: String, text: String, replyToText: String = "") {
        val user = auth.currentUser ?: error("Not signed in")
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val userSnap = db.collection("users").document(user.uid).get().await()
        val senderName = userSnap.getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId)
            .collection("messages")
            .add(
                mapOf(
                    "senderUid" to user.uid,
                    "senderName" to senderName,
                    "text" to trimmed,
                    "audioPath" to "",
                    "replyToText" to replyToText,
                    "reactions" to emptyMap<String, String>(),
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
    }

    suspend fun reactToMessage(coupleId: String, messageId: String, emoji: String) {
        val uid = auth.currentUser?.uid ?: return
        db.collection("couples").document(coupleId)
            .collection("messages").document(messageId)
            .update("reactions.$uid", emoji)
            .await()
    }

    suspend fun deleteMessage(coupleId: String, messageId: String) {
        db.collection("couples").document(coupleId)
            .collection("messages").document(messageId)
            .delete()
            .await()
    }

    suspend fun sendImageMessage(context: Context, coupleId: String, imageUri: Uri) {
        val user = auth.currentUser ?: error("Not signed in")
        val (bytes, mimeType) = withContext(Dispatchers.IO) {
            val mime = context.contentResolver.getType(imageUri) ?: "image/jpeg"
            val data = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() } ?: error("Unable to read image")
            data to mime
        }
        val brokerRes = callBroker(JSONObject().put("action", "upload-url").put("mimeType", mimeType).put("sizeBytes", bytes.size))
        val storagePath = brokerRes.getString("storagePath")
        val signedUploadUrl = brokerRes.getString("signedUrl")
        withContext(Dispatchers.IO) {
            val putReq = Request.Builder().url(signedUploadUrl).put(bytes.toRequestBody(mimeType.toMediaType())).build()
            http.newCall(putReq).execute().use { res -> if (!res.isSuccessful) error("Image upload failed (${res.code})") }
        }
        val senderName = db.collection("users").document(user.uid).get().await().getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId).collection("messages").add(
            mapOf("senderUid" to user.uid, "senderName" to senderName, "text" to "📷 Photo", "audioPath" to "", "imagePath" to storagePath, "replyToText" to "", "reactions" to emptyMap<String, String>(), "createdAt" to System.currentTimeMillis())
        ).await()
    }

    suspend fun sendVoiceMessage(coupleId: String, audioFile: java.io.File) {
        val user = auth.currentUser ?: error("Not signed in")
        val bytes = withContext(Dispatchers.IO) { audioFile.readBytes() }
        val brokerRes = callBroker(
            JSONObject()
                .put("action", "upload-url")
                .put("mimeType", "audio/mp4")
                .put("sizeBytes", bytes.size)
        )
        val storagePath = brokerRes.getString("storagePath")
        val signedUploadUrl = brokerRes.getString("signedUrl")
        withContext(Dispatchers.IO) {
            val putReq = Request.Builder()
                .url(signedUploadUrl)
                .put(bytes.toRequestBody("audio/mp4".toMediaType()))
                .build()
            http.newCall(putReq).execute().use { res ->
                if (!res.isSuccessful) error("Voice upload failed (${res.code})")
            }
        }
        val userSnap = db.collection("users").document(user.uid).get().await()
        val senderName = userSnap.getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId)
            .collection("messages")
            .add(
                mapOf(
                    "senderUid" to user.uid,
                    "senderName" to senderName,
                    "text" to "🎤 Voice Note",
                    "audioPath" to storagePath,
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
    }

    fun observeQuestions(coupleId: String): Flow<List<QuestionDto>> = callbackFlow {
        val reg = db.collection("couples").document(coupleId)
            .collection("questions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    val ans = (doc.get("answers") as? Map<String, String>) ?: emptyMap()
                    QuestionDto(
                        id = doc.id,
                        authorUid = doc.getString("authorUid") ?: "",
                        authorName = doc.getString("authorName") ?: "Partner",
                        question = doc.getString("question") ?: "",
                        category = doc.getString("category") ?: "Romantic",
                        answers = ans,
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun addQuestion(coupleId: String, question: String, category: String = "Romantic") {
        val user = auth.currentUser ?: error("Not signed in")
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        val userSnap = db.collection("users").document(user.uid).get().await()
        val authorName = userSnap.getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId)
            .collection("questions")
            .add(
                mapOf(
                    "authorUid" to user.uid,
                    "authorName" to authorName,
                    "question" to trimmed,
                    "category" to category,
                    "answers" to emptyMap<String, String>(),
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
    }

    suspend fun answerQuestion(coupleId: String, questionId: String, answer: String) {
        val user = auth.currentUser ?: error("Not signed in")
        val trimmed = answer.trim()
        if (trimmed.isEmpty()) return
        val userSnap = db.collection("users").document(user.uid).get().await()
        val name = userSnap.getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId)
            .collection("questions").document(questionId)
            .update("answers.$name", trimmed)
            .await()
    }

    fun observeLetters(coupleId: String): Flow<List<LetterDto>> = callbackFlow {
        val reg = db.collection("couples").document(coupleId)
            .collection("letters")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.map { doc ->
                    LetterDto(
                        id = doc.id,
                        authorUid = doc.getString("authorUid") ?: "",
                        authorName = doc.getString("authorName") ?: "Partner",
                        title = doc.getString("title") ?: "",
                        body = doc.getString("body") ?: "",
                        unlockAt = doc.getLong("unlockAt"),
                        isRead = doc.getBoolean("isRead") ?: false,
                        isPrivate = doc.getBoolean("isPrivate") ?: false,
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun addLetter(coupleId: String, title: String, body: String, unlockAt: Long? = null) {
        val user = auth.currentUser ?: error("Not signed in")
        val t = title.trim()
        val b = body.trim()
        if (t.isEmpty() || b.isEmpty()) return
        val userSnap = db.collection("users").document(user.uid).get().await()
        val authorName = userSnap.getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId)
            .collection("letters")
            .add(
                mapOf(
                    "authorUid" to user.uid,
                    "authorName" to authorName,
                    "title" to t,
                    "body" to b,
                    "unlockAt" to unlockAt,
                    "isRead" to false,
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
    }

    suspend fun markLetterRead(coupleId: String, letterId: String) {
        db.collection("couples").document(coupleId)
            .collection("letters").document(letterId)
            .update("isRead", true)
            .await()
    }

    fun observeDiary(coupleId: String): Flow<List<LetterDto>> = callbackFlow {
        val reg = db.collection("couples").document(coupleId)
            .collection("diary")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.map { doc ->
                    LetterDto(
                        id = doc.id,
                        authorUid = doc.getString("authorUid") ?: "",
                        authorName = doc.getString("authorName") ?: "Partner",
                        title = doc.getString("title") ?: "",
                        body = doc.getString("body") ?: "",
                        unlockAt = doc.getLong("unlockAt"),
                        isRead = doc.getBoolean("isRead") ?: false,
                        isPrivate = doc.getBoolean("isPrivate") ?: false,
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun updateLoveNote(coupleId: String, note: String) {
        val trimmed = note.trim()
        if (trimmed.isEmpty()) return
        db.collection("couples").document(coupleId)
            .update("loveNote", trimmed)
            .await()
    }

    suspend fun addDiaryEntry(coupleId: String, moodOrTitle: String, body: String, isPrivate: Boolean = false) {
        val user = auth.currentUser ?: error("Not signed in")
        val b = body.trim()
        if (b.isEmpty()) return
        val t = moodOrTitle.trim().ifEmpty { "Tonight's Note 🌙" }
        val userSnap = db.collection("users").document(user.uid).get().await()
        val authorName = userSnap.getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId)
            .collection("diary")
            .add(
                mapOf(
                    "authorUid" to user.uid,
                    "authorName" to authorName,
                    "title" to t,
                    "body" to b,
                    "isPrivate" to isPrivate,
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
    }

    suspend fun deleteDiaryEntry(coupleId: String, entryId: String) {
        db.collection("couples").document(coupleId)
            .collection("diary").document(entryId)
            .delete()
            .await()
    }

    fun observeTogether(coupleId: String): Flow<List<TogetherItemDto>> = callbackFlow {
        val reg = db.collection("couples").document(coupleId)
            .collection("together")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    val v = (doc.get("votes") as? Map<String, String>) ?: emptyMap()
                    TogetherItemDto(
                        id = doc.id,
                        type = doc.getString("type") ?: "goal",
                        title = doc.getString("title") ?: "",
                        optionA = doc.getString("optionA") ?: "",
                        optionB = doc.getString("optionB") ?: "",
                        votes = v,
                        completed = doc.getBoolean("completed") ?: false,
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun addTogetherItem(coupleId: String, type: String, title: String, optionA: String = "", optionB: String = "") {
        if (title.isBlank()) return
        db.collection("couples").document(coupleId)
            .collection("together")
            .add(
                mapOf(
                    "type" to type,
                    "title" to title.trim(),
                    "optionA" to optionA.trim(),
                    "optionB" to optionB.trim(),
                    "votes" to emptyMap<String, String>(),
                    "completed" to false,
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
    }

    suspend fun voteTogetherItem(coupleId: String, itemId: String, choice: String) {
        val uid = auth.currentUser?.uid ?: return
        db.collection("couples").document(coupleId)
            .collection("together").document(itemId)
            .update("votes.$uid", choice)
            .await()
    }

    suspend fun toggleTogetherGoal(coupleId: String, itemId: String, completed: Boolean) {
        db.collection("couples").document(coupleId)
            .collection("together").document(itemId)
            .update("completed", completed)
            .await()
    }

    fun observePet(coupleId: String): Flow<PetDto> = callbackFlow {
        val reg = db.collection("couples").document(coupleId).collection("pet").document("state")
            .addSnapshotListener { snap, _ ->
                val pet = if (snap != null && snap.exists()) {
                    PetDto(
                        name = snap.getString("name") ?: "Mochi",
                        species = snap.getString("species") ?: "🐱",
                        happiness = (snap.getLong("happiness") ?: 80L).toInt(),
                        energy = (snap.getLong("energy") ?: 80L).toInt(),
                        xp = (snap.getLong("xp") ?: 0L).toInt(),
                        level = (snap.getLong("level") ?: 1L).toInt(),
                        streak = (snap.getLong("streak") ?: 1L).toInt()
                    )
                } else PetDto()
                trySend(pet)
            }
        awaitClose { reg.remove() }
    }

    suspend fun interactPet(coupleId: String, action: String) {
        val ref = db.collection("couples").document(coupleId).collection("pet").document("state")
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val happiness = (snap.getLong("happiness") ?: 80L).toInt()
            val energy = (snap.getLong("energy") ?: 80L).toInt()
            val xp = (snap.getLong("xp") ?: 0L).toInt() + 15
            val level = 1 + (xp / 100)
            val newHappiness = if (action == "play") (happiness + 12).coerceAtMost(100) else (happiness + 6).coerceAtMost(100)
            val newEnergy = if (action == "feed") (energy + 18).coerceAtMost(100) else (energy - 8).coerceAtLeast(10)
            tx.set(ref, mapOf(
                "name" to (snap.getString("name") ?: "Mochi"),
                "species" to (snap.getString("species") ?: "🐱"),
                "happiness" to newHappiness,
                "energy" to newEnergy,
                "xp" to xp,
                "level" to level,
                "streak" to (snap.getLong("streak") ?: 1L).toInt()
            ))
        }.await()
    }

    fun observePings(coupleId: String): Flow<List<PingDto>> = callbackFlow {
        val reg = db.collection("couples").document(coupleId).collection("pings")
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(20)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.map { d ->
                    PingDto(d.id, d.getString("senderUid") ?: "", d.getString("senderName") ?: "Partner", d.getString("type") ?: "miss_you", d.getLong("createdAt") ?: 0L)
                } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    suspend fun sendPing(coupleId: String, type: String) {
        val user = auth.currentUser ?: return
        val name = db.collection("users").document(user.uid).get().await().getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId).collection("pings").add(
            mapOf("senderUid" to user.uid, "senderName" to name, "type" to type, "createdAt" to System.currentTimeMillis())
        ).await()
    }

    fun observeCapsules(coupleId: String): Flow<List<CapsuleDto>> = callbackFlow {
        val reg = db.collection("couples").document(coupleId).collection("capsules")
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(30)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.map { d ->
                    CapsuleDto(d.id, d.getString("authorUid") ?: "", d.getString("authorName") ?: "Partner", d.getString("title") ?: "", d.getString("message") ?: "", d.getLong("unlockAt") ?: 0L, d.getLong("createdAt") ?: 0L)
                } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    suspend fun createCapsule(coupleId: String, title: String, message: String, unlockAt: Long) {
        val user = auth.currentUser ?: return
        val name = db.collection("users").document(user.uid).get().await().getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId).collection("capsules").add(
            mapOf("authorUid" to user.uid, "authorName" to name, "title" to title.trim(), "message" to message.trim(), "unlockAt" to unlockAt, "createdAt" to System.currentTimeMillis())
        ).await()
    }

    fun observeSongs(coupleId: String): Flow<List<SongDto>> = callbackFlow {
        val reg = db.collection("couples").document(coupleId).collection("songs")
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(30)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.map { d ->
                    SongDto(d.id, d.getString("addedByName") ?: "Partner", d.getString("title") ?: "", d.getString("artist") ?: "", d.getString("url") ?: "", d.getLong("createdAt") ?: 0L)
                } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    suspend fun addSong(coupleId: String, title: String, artist: String, url: String) {
        val user = auth.currentUser ?: return
        val name = db.collection("users").document(user.uid).get().await().getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId).collection("songs").add(
            mapOf("addedByName" to name, "title" to title.trim(), "artist" to artist.trim(), "url" to url.trim(), "createdAt" to System.currentTimeMillis())
        ).await()
    }

    fun observeMoods(coupleId: String): Flow<List<MoodDto>> = callbackFlow {
        val reg = db.collection("couples").document(coupleId).collection("moods")
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.map { d ->
                    MoodDto(d.id, d.getString("uid") ?: "", d.getString("name") ?: "Partner", d.getString("mood") ?: "😊", d.getString("note") ?: "", d.getLong("updatedAt") ?: 0L)
                } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    suspend fun setMood(coupleId: String, mood: String, note: String) {
        val user = auth.currentUser ?: return
        val name = db.collection("users").document(user.uid).get().await().getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId).collection("moods").document(user.uid).set(
            mapOf("uid" to user.uid, "name" to name, "mood" to mood, "note" to note.trim(), "updatedAt" to System.currentTimeMillis())
        ).await()
    }

    fun observeCalendar(coupleId: String): Flow<List<CalendarEventDto>> = callbackFlow {
        val reg = db.collection("couples").document(coupleId).collection("calendar")
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(30)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.map { d ->
                    CalendarEventDto(d.id, d.getString("title") ?: "", d.getString("dateText") ?: "", d.getString("addedByName") ?: "Partner", d.getLong("createdAt") ?: 0L)
                } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    suspend fun addCalendarEvent(coupleId: String, title: String, dateText: String) {
        val user = auth.currentUser ?: return
        val name = db.collection("users").document(user.uid).get().await().getString("displayName") ?: "Partner"
        db.collection("couples").document(coupleId).collection("calendar").add(
            mapOf("title" to title.trim(), "dateText" to dateText.trim(), "addedByName" to name, "createdAt" to System.currentTimeMillis())
        ).await()
    }
}
