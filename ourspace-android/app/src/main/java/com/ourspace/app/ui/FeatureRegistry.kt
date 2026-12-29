package com.ourspace.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.ui.graphics.vector.ImageVector

data class FeatureItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val icon: ImageVector,
    val targetTab: GalleryTab?,
    val isAvailable: Boolean = true
)

object FeatureRegistry {
    val all: List<FeatureItem> = listOf(
        FeatureItem("chat", "Real-time Chat", "Text & voice notes", "Relationship", Icons.Default.ChatBubble, GalleryTab.CHAT),
        FeatureItem("ask", "Daily Ask", "Couple questions", "Relationship", Icons.Default.QuestionAnswer, GalleryTab.QUESTIONS),
        FeatureItem("diary", "Nightly Diary", "Shared & private notes", "Relationship", Icons.Default.Book, GalleryTab.DIARY),
        FeatureItem("letters", "Love Letters", "Secret & scheduled", "Relationship", Icons.Default.Mail, GalleryTab.LETTERS),
        FeatureItem("gallery", "Our Gallery", "Cute & Private photos", "Memories", Icons.Default.PhotoLibrary, GalleryTab.CUTE),
        FeatureItem("timeline", "Our Timeline", "Chronological memories", "Memories", Icons.Default.Timeline, GalleryTab.TIMELINE),
        FeatureItem("favourites", "Favourites", "Starred memories", "Memories", Icons.Default.Favorite, GalleryTab.FAVOURITES),
        FeatureItem("together", "Together Hub", "Goals & shared activities", "Together", Icons.Default.Favorite, GalleryTab.TOGETHER),
        FeatureItem("profile", "Profile & Updates", "Account & app updates", "Special", Icons.Default.Person, GalleryTab.PROFILE)
    )
}
