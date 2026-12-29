package com.ourspace.app.data.model

data class UserDto(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val coupleId: String? = null
)

data class CoupleDto(
    val id: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val pairedAt: Long? = null,
    val loveNote: String = "I love you, Anju ❤️"
)

data class PartnerDto(
    val uid: String = "",
    val displayName: String = "",
    val email: String = ""
)

data class PhotoDto(
    val id: String = "",
    val coupleId: String = "",
    val uploaderUid: String = "",
    val uploaderName: String = "",
    val caption: String = "",
    val memoryDate: Long = 0L,
    val storagePath: String = "",
    val downloadUrl: String = "",
    val isFavourite: Boolean = false,
    val section: String = "cute",
    val mediaType: String = "image",
    val createdAt: Long = 0L
)

data class CommentDto(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val text: String = "",
    val createdAt: Long = 0L
)

data class MessageDto(
    val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val audioPath: String = "",
    val imagePath: String = "",
    val replyToText: String = "",
    val reactions: Map<String, String> = emptyMap(),
    val editedAt: Long? = null,
    val createdAt: Long = 0L
)

data class QuestionDto(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val question: String = "",
    val category: String = "Romantic",
    val answers: Map<String, String> = emptyMap(),
    val createdAt: Long = 0L
)

data class LetterDto(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val title: String = "",
    val body: String = "",
    val unlockAt: Long? = null,
    val isRead: Boolean = false,
    val isPrivate: Boolean = false,
    val mood: String = "🌙",
    val createdAt: Long = 0L
)

data class TogetherItemDto(
    val id: String = "",
    val type: String = "goal", // "goal" | "wyr"
    val title: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val votes: Map<String, String> = emptyMap(),
    val completed: Boolean = false,
    val createdAt: Long = 0L
)

data class CapsuleDto(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val title: String = "",
    val message: String = "",
    val unlockAt: Long = 0L,
    val createdAt: Long = 0L
)

data class PetDto(
    val name: String = "Mochi",
    val species: String = "🐱",
    val happiness: Int = 80,
    val energy: Int = 80,
    val xp: Int = 0,
    val level: Int = 1,
    val streak: Int = 1
)

data class GameDto(
    val id: String = "",
    val board: List<String> = List(9) { "" },
    val turnUid: String = "",
    val winner: String = "",
    val createdAt: Long = 0L
)

data class PingDto(
    val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val type: String = "miss_you",
    val createdAt: Long = 0L
)

data class SongDto(
    val id: String = "",
    val addedByName: String = "",
    val title: String = "",
    val artist: String = "",
    val url: String = "",
    val createdAt: Long = 0L
)

data class MoodDto(
    val id: String = "",
    val uid: String = "",
    val name: String = "",
    val mood: String = "😊",
    val note: String = "",
    val updatedAt: Long = 0L
)

data class CalendarEventDto(
    val id: String = "",
    val title: String = "",
    val dateText: String = "",
    val addedByName: String = "",
    val createdAt: Long = 0L
)
