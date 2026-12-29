package com.ourspace.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ourspace.app.data.model.CalendarEventDto
import com.ourspace.app.data.model.CapsuleDto
import com.ourspace.app.data.model.LetterDto
import com.ourspace.app.data.model.MessageDto
import com.ourspace.app.data.model.MoodDto
import com.ourspace.app.data.model.PetDto
import com.ourspace.app.data.model.PhotoDto
import com.ourspace.app.data.model.QuestionDto
import com.ourspace.app.data.model.SongDto
import com.ourspace.app.data.model.TogetherItemDto
import com.ourspace.app.ui.FeatureRegistry
import com.ourspace.app.ui.GalleryTab
import com.ourspace.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    currentUid: String,
    partnerName: String,
    loveNote: String,
    photos: List<PhotoDto>,
    messages: List<MessageDto>,
    questions: List<QuestionDto>,
    letters: List<LetterDto>,
    diary: List<LetterDto>,
    together: List<TogetherItemDto>,
    pet: PetDto,
    moods: List<MoodDto>,
    songs: List<SongDto>,
    calendar: List<CalendarEventDto>,
    capsules: List<CapsuleDto>,
    selectedTab: GalleryTab,
    isLoading: Boolean,
    error: String?,
    onSelectTab: (GalleryTab) -> Unit,
    onPickImage: () -> Unit,
    onToggleFavourite: (PhotoDto) -> Unit,
    onOpenPhoto: (PhotoDto) -> Unit,
    resolveImageUrl: suspend (PhotoDto) -> String,
    onSendMessage: (String, String) -> Unit,
    onReactMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onSendVoice: (java.io.File) -> Unit,
    onSendImage: (android.net.Uri) -> Unit,
    resolveAudioUrl: suspend (String) -> String,
    onAddQuestion: (String, String) -> Unit,
    onAnswerQuestion: (String, String) -> Unit,
    onAddLetter: (String, String, Long?) -> Unit,
    onAddDiary: (String, String, Boolean) -> Unit,
    onDeleteDiary: (String) -> Unit,
    onAddTogether: (String, String, String, String) -> Unit,
    onVoteTogether: (String, String) -> Unit,
    onToggleGoal: (String, Boolean) -> Unit,
    onInteractPet: (String) -> Unit,
    onSetMood: (String, String) -> Unit,
    onAddSong: (String, String, String) -> Unit,
    onAddCalendar: (String, String) -> Unit,
    onCreateCapsule: (String, String, Long) -> Unit,
    onUpdateLoveNote: (String) -> Unit,
    onCheckUpdate: () -> Unit,
    onSignOut: () -> Unit
) {
    val isGallery = selectedTab == GalleryTab.CUTE || selectedTab == GalleryTab.PRIVATE ||
        selectedTab == GalleryTab.FAVOURITES || selectedTab == GalleryTab.TIMELINE

    Scaffold(
        containerColor = OledBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OledBackground),
                title = {
                    Column {
                        Text("ANJU × HARSH ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("Paired with $partnerName", color = TextSecondary, fontSize = 12.sp)
                    }
                },
                actions = {
                    IconButton(onClick = { onSelectTab(GalleryTab.PROFILE) }) {
                        Icon(Icons.Default.Person, contentDescription = "Profile", tint = PinkAccent)
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = TextSecondary)
                    }
                }
            )
        },
        floatingActionButton = {
            if (isGallery) {
                FloatingActionButton(
                    onClick = onPickImage,
                    containerColor = PinkAccent,
                    contentColor = OledBackground,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Upload photo")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = OledCard) {
                val navItems = listOf(
                    Triple("Home", Icons.Default.Home, (selectedTab == GalleryTab.HOME) to GalleryTab.HOME),
                    Triple("Gallery", Icons.Default.PhotoLibrary, isGallery to GalleryTab.CUTE),
                    Triple("Chat", Icons.Default.ChatBubble, (selectedTab == GalleryTab.CHAT) to GalleryTab.CHAT),
                    Triple("Ask", Icons.Default.QuestionAnswer, (selectedTab == GalleryTab.QUESTIONS) to GalleryTab.QUESTIONS),
                    Triple("More", Icons.Default.Favorite, (selectedTab == GalleryTab.LETTERS || selectedTab == GalleryTab.DIARY || selectedTab == GalleryTab.TOGETHER) to GalleryTab.TOGETHER)
                )
                navItems.forEach { (label, icon, pair) ->
                    val (selected, targetTab) = pair
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelectTab(targetTab) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = PinkAccent,
                            selectedTextColor = PinkAccent,
                            indicatorColor = PinkAccent.copy(alpha = 0.18f),
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            val harshDays = remember { daysUntilBirthday(11, 3) }
            val anjuDays = remember { daysUntilBirthday(11, 28) }
            var showNoteDialog by remember { mutableStateOf(false) }
            var noteDraft by remember(loveNote) { mutableStateOf(loveNote) }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Card(
                    onClick = { noteDraft = loveNote; showNoteDialog = true },
                    colors = CardDefaults.cardColors(containerColor = OledCard),
                    border = BorderStroke(1.dp, PinkAccent.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = loveNote,
                        color = PinkAccent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = OledCard),
                    border = BorderStroke(1.dp, BlueAccent.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "🎂 Harsh ${harshDays}d • Anju ${anjuDays}d",
                        color = BlueAccent,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            if (showNoteDialog) {
                AlertDialog(
                    containerColor = OledCard,
                    onDismissRequest = { showNoteDialog = false },
                    title = { Text("Send a Cute Note ❤️") },
                    text = {
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            placeholder = { Text("Write a random note...") },
                            singleLine = true
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            if (noteDraft.isNotBlank()) onUpdateLoveNote(noteDraft)
                            showNoteDialog = false
                        }) { Text("Send ❤️", color = PinkAccent) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") }
                    }
                )
            }

            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), color = PinkAccent)
            }
            if (!error.isNullOrBlank()) {
                Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }

            if (selectedTab == GalleryTab.HOME) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(PurpleAccent.copy(alpha = 0.25f), PinkAccent.copy(alpha = 0.22f), OledCard)
                                    )
                                )
                                .border(
                                    1.dp,
                                    Brush.linearGradient(listOf(PurpleAccent.copy(0.5f), PinkAccent.copy(0.5f))),
                                    RoundedCornerShape(24.dp)
                                )
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Anju × Harsh ♡", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                Spacer(Modifier.height(4.dp))
                                Text("Our Private World ♡", color = PinkAccent, fontSize = 12.sp)
                            }
                        }
                    }
                    item {
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            listOf(
                                Triple("Chat", Icons.Default.ChatBubble, GalleryTab.CHAT),
                                Triple("Gallery", Icons.Default.PhotoLibrary, GalleryTab.CUTE),
                                Triple("Letters", Icons.Default.Mail, GalleryTab.LETTERS),
                                Triple("Ask", Icons.Default.QuestionAnswer, GalleryTab.QUESTIONS),
                                Triple("Diary", Icons.Default.Book, GalleryTab.DIARY)
                            ).forEach { (label, icon, target) ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { onSelectTab(target) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(OledCard)
                                            .border(1.dp, PurpleAccent.copy(alpha = 0.45f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = label, tint = PinkAccent)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(label, color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    item {
                        var featureQuery by remember { mutableStateOf("") }
                        var featureCat by remember { mutableStateOf("All") }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Explore Our Space ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            OutlinedTextField(
                                value = featureQuery,
                                onValueChange = { featureQuery = it },
                                placeholder = { Text("Search features...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("All", "Relationship", "Memories", "Together", "Special").forEach { c ->
                                    FilterChip(selected = featureCat == c, onClick = { featureCat = c }, label = { Text(c, fontSize = 11.sp) })
                                }
                            }
                            val filteredFeatures = remember(featureQuery, featureCat) {
                                FeatureRegistry.all.filter { f ->
                                    (featureCat == "All" || f.category == featureCat) &&
                                        (featureQuery.isBlank() || f.title.contains(featureQuery, true) || f.subtitle.contains(featureQuery, true))
                                }
                            }
                            filteredFeatures.forEach { f ->
                                Card(
                                    onClick = { f.targetTab?.let(onSelectTab) },
                                    colors = CardDefaults.cardColors(containerColor = OledCard),
                                    border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.28f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(f.icon, contentDescription = f.title, tint = PinkAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(f.subtitle, color = TextSecondary, fontSize = 12.sp)
                                        }
                                        Text("Open →", color = PurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            onClick = { onSelectTab(GalleryTab.TOGETHER) },
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Together ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("Diary, Letters, Goals & More", color = TextSecondary, fontSize = 12.sp)
                                }
                                Text("Open →", color = PurpleAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                    item {
                        val latestMsg = messages.lastOrNull()
                        Card(
                            onClick = { onSelectTab(GalleryTab.CHAT) },
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Recent Chat 💬", color = BlueAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (latestMsg != null) "${latestMsg.senderName}: ${latestMsg.text}" else "No messages yet",
                                    color = TextPrimary,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                    item {
                        val latestQ = questions.firstOrNull()
                        Card(
                            onClick = { onSelectTab(GalleryTab.QUESTIONS) },
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Daily Question 💭", color = PinkAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = latestQ?.question ?: "Ask your first couple question!",
                                    color = TextPrimary,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                    item {
                        var featureQuery by remember { mutableStateOf("") }
                        var featureCat by remember { mutableStateOf("All") }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Explore Our Space ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            OutlinedTextField(
                                value = featureQuery,
                                onValueChange = { featureQuery = it },
                                placeholder = { Text("Search features...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("All", "Relationship", "Memories", "Together", "Special").forEach { c ->
                                    FilterChip(selected = featureCat == c, onClick = { featureCat = c }, label = { Text(c, fontSize = 11.sp) })
                                }
                            }
                            val filteredFeatures = remember(featureQuery, featureCat) {
                                FeatureRegistry.all.filter { f ->
                                    (featureCat == "All" || f.category == featureCat) &&
                                        (featureQuery.isBlank() || f.title.contains(featureQuery, true) || f.subtitle.contains(featureQuery, true))
                                }
                            }
                            filteredFeatures.forEach { f ->
                                Card(
                                    onClick = { f.targetTab?.let(onSelectTab) },
                                    colors = CardDefaults.cardColors(containerColor = OledCard),
                                    border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.28f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(f.icon, contentDescription = f.title, tint = PinkAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(f.subtitle, color = TextSecondary, fontSize = 12.sp)
                                        }
                                        Text("Open →", color = PurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            onClick = { onSelectTab(GalleryTab.CUTE) },
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Memories 📸", color = BlueAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Spacer(Modifier.height(4.dp))
                                Text("${photos.size} shared memories • Tap to open Gallery", color = TextPrimary, fontSize = 14.sp)
                            }
                        }
                    }
                }
            } else if (isGallery) {
                var searchQuery by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search captions...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 6.dp)
                ) {
                    listOf(GalleryTab.CUTE, GalleryTab.PRIVATE, GalleryTab.FAVOURITES, GalleryTab.TIMELINE).forEach { tab ->
                        FilterChip(
                            selected = tab == selectedTab,
                            onClick = { onSelectTab(tab) },
                            label = {
                                Text(
                                    when (tab) {
                                        GalleryTab.CUTE -> "Cute ♡"
                                        GalleryTab.PRIVATE -> "Private 🔒"
                                        GalleryTab.FAVOURITES -> "Favourites"
                                        GalleryTab.TIMELINE -> "Timeline"
                                        else -> ""
                                    }
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BlueAccent,
                                selectedLabelColor = OledBackground,
                                containerColor = OledCard,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }
                val filteredPhotos = remember(photos, searchQuery) {
                    if (searchQuery.isBlank()) photos
                    else photos.filter { it.caption.contains(searchQuery, ignoreCase = true) || it.uploaderName.contains(searchQuery, ignoreCase = true) }
                }
                if (filteredPhotos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No memories yet. Tap + to share.", color = TextSecondary)
                    }
                } else if (selectedTab == GalleryTab.PROFILE) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Brush.linearGradient(listOf(PurpleAccent.copy(alpha = 0.25f), PinkAccent.copy(alpha = 0.22f), OledCard)))
                                .border(1.dp, Brush.linearGradient(listOf(PurpleAccent.copy(0.5f), PinkAccent.copy(0.5f))), RoundedCornerShape(24.dp))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Harsh ♡ Anju", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                Text("A private world, just yours and mine. ♡", color = PinkAccent, fontSize = 12.sp)
                                Text("Paired with $partnerName", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                    item {
                        var featureQuery by remember { mutableStateOf("") }
                        var featureCat by remember { mutableStateOf("All") }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Explore Our Space ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            OutlinedTextField(
                                value = featureQuery,
                                onValueChange = { featureQuery = it },
                                placeholder = { Text("Search features...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("All", "Relationship", "Memories", "Together", "Special").forEach { c ->
                                    FilterChip(selected = featureCat == c, onClick = { featureCat = c }, label = { Text(c, fontSize = 11.sp) })
                                }
                            }
                            val filteredFeatures = remember(featureQuery, featureCat) {
                                FeatureRegistry.all.filter { f ->
                                    (featureCat == "All" || f.category == featureCat) &&
                                        (featureQuery.isBlank() || f.title.contains(featureQuery, true) || f.subtitle.contains(featureQuery, true))
                                }
                            }
                            filteredFeatures.forEach { f ->
                                Card(
                                    onClick = { f.targetTab?.let(onSelectTab) },
                                    colors = CardDefaults.cardColors(containerColor = OledCard),
                                    border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.28f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(f.icon, contentDescription = f.title, tint = PinkAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(f.subtitle, color = TextSecondary, fontSize = 12.sp)
                                        }
                                        Text("Open →", color = PurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Our Highlights ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        "Photos" to "${photos.size}",
                                        "Chat" to "${messages.size}",
                                        "Letters" to "${letters.size}",
                                        "Diary" to "${diary.size}"
                                    ).forEach { (label, count) ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(count, color = PurpleAccent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                            Text(label, color = TextSecondary, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        var featureQuery by remember { mutableStateOf("") }
                        var featureCat by remember { mutableStateOf("All") }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Explore Our Space ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            OutlinedTextField(
                                value = featureQuery,
                                onValueChange = { featureQuery = it },
                                placeholder = { Text("Search features...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("All", "Relationship", "Memories", "Together", "Special").forEach { c ->
                                    FilterChip(selected = featureCat == c, onClick = { featureCat = c }, label = { Text(c, fontSize = 11.sp) })
                                }
                            }
                            val filteredFeatures = remember(featureQuery, featureCat) {
                                FeatureRegistry.all.filter { f ->
                                    (featureCat == "All" || f.category == featureCat) &&
                                        (featureQuery.isBlank() || f.title.contains(featureQuery, true) || f.subtitle.contains(featureQuery, true))
                                }
                            }
                            filteredFeatures.forEach { f ->
                                Card(
                                    onClick = { f.targetTab?.let(onSelectTab) },
                                    colors = CardDefaults.cardColors(containerColor = OledCard),
                                    border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.28f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(f.icon, contentDescription = f.title, tint = PinkAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(f.subtitle, color = TextSecondary, fontSize = 12.sp)
                                        }
                                        Text("Open →", color = PurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            border = BorderStroke(1.dp, PinkAccent.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Our Next Up ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("🎂 Harsh's Birthday in $harshDays days • Anju's in $anjuDays days", color = TextPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = onCheckUpdate,
                            colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent, contentColor = OledBackground),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Check for Updates (v${com.ourspace.app.BuildConfig.VERSION_NAME})", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Sign Out", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(filteredPhotos, key = { it.id }) { photo ->
                            PhotoCard(
                                photo = photo,
                                resolveImageUrl = resolveImageUrl,
                                onClick = { onOpenPhoto(photo) },
                                onToggleFavourite = { onToggleFavourite(photo) }
                            )
                        }
                    }
                }
            } else if (selectedTab == GalleryTab.CHAT) {
                var msgInput by remember { mutableStateOf("") }
                var replyTo by remember { mutableStateOf("") }
                val context = androidx.compose.ui.platform.LocalContext.current
                val coroutineScope = rememberCoroutineScope()
                var isRecording by remember { mutableStateOf(false) }
                var recorder by remember { mutableStateOf<android.media.MediaRecorder?>(null) }
                var voiceFile by remember { mutableStateOf<java.io.File?>(null) }
                var playingId by remember { mutableStateOf<String?>(null) }
                var player by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
                val chatListState = androidx.compose.foundation.lazy.rememberLazyListState()
                LaunchedEffect(messages.size) {
                    if (messages.isNotEmpty()) chatListState.animateScrollToItem(messages.lastIndex)
                }
                val chatPhotoPicker = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
                ) { uri -> if (uri != null) onSendImage(uri) }

                val micPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        val file = java.io.File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
                        val mr = android.media.MediaRecorder(context).apply {
                            setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
                            setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
                            setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
                            setOutputFile(file.absolutePath)
                            prepare()
                            start()
                        }
                        voiceFile = file
                        recorder = mr
                        isRecording = true
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.horizontalGradient(listOf(PurpleAccent.copy(alpha = 0.22f), PinkAccent.copy(alpha = 0.18f))))
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$partnerName ♡ • Online", color = PinkAccent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    LazyColumn(
                        state = chatListState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(messages, key = { it.id }) { m ->
                            val isMe = m.senderUid == currentUid
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                Card(
                                    onClick = { replyTo = m.text.take(40) },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isMe) PurpleAccent.copy(alpha = 0.28f) else OledCard
                                    ),
                                    border = BorderStroke(1.dp, if (isMe) PinkAccent.copy(alpha = 0.35f) else PurpleAccent.copy(alpha = 0.2f)),
                                    shape = if (isMe) RoundedCornerShape(18.dp, 4.dp, 18.dp, 18.dp) else RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        if (m.replyToText.isNotBlank()) {
                                            Text("↩ ${m.replyToText}", color = TextSecondary, fontSize = 11.sp)
                                        }
                                        Text(m.senderName, color = if (isMe) PinkAccent else BlueAccent, fontSize = 11.sp)
                                        if (m.audioPath.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = {
                                                    if (playingId == m.id) {
                                                        player?.stop(); player?.release(); player = null; playingId = null
                                                    } else {
                                                        player?.release()
                                                        coroutineScope.launch {
                                                            val url = resolveAudioUrl(m.audioPath)
                                                            if (url.isNotBlank()) {
                                                                val mp = android.media.MediaPlayer().apply {
                                                                    setDataSource(url); prepareAsync()
                                                                    setOnPreparedListener { start() }
                                                                    setOnCompletionListener { playingId = null; release(); player = null }
                                                                }
                                                                player = mp; playingId = m.id
                                                            }
                                                        }
                                                    }
                                                }) {
                                                    Icon(if (playingId == m.id) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = "Play", tint = PinkAccent)
                                                }
                                                Text("Voice Note 🎤", color = TextPrimary, fontSize = 13.sp)
                                            }
                                        } else if (selectedTab == GalleryTab.PROFILE) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Brush.linearGradient(listOf(PurpleAccent.copy(alpha = 0.25f), PinkAccent.copy(alpha = 0.22f), OledCard)))
                                .border(1.dp, Brush.linearGradient(listOf(PurpleAccent.copy(0.5f), PinkAccent.copy(0.5f))), RoundedCornerShape(24.dp))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Harsh ♡ Anju", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                Text("A private world, just yours and mine. ♡", color = PinkAccent, fontSize = 12.sp)
                                Text("Paired with $partnerName", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                    item {
                        var featureQuery by remember { mutableStateOf("") }
                        var featureCat by remember { mutableStateOf("All") }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Explore Our Space ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            OutlinedTextField(
                                value = featureQuery,
                                onValueChange = { featureQuery = it },
                                placeholder = { Text("Search features...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("All", "Relationship", "Memories", "Together", "Special").forEach { c ->
                                    FilterChip(selected = featureCat == c, onClick = { featureCat = c }, label = { Text(c, fontSize = 11.sp) })
                                }
                            }
                            val filteredFeatures = remember(featureQuery, featureCat) {
                                FeatureRegistry.all.filter { f ->
                                    (featureCat == "All" || f.category == featureCat) &&
                                        (featureQuery.isBlank() || f.title.contains(featureQuery, true) || f.subtitle.contains(featureQuery, true))
                                }
                            }
                            filteredFeatures.forEach { f ->
                                Card(
                                    onClick = { f.targetTab?.let(onSelectTab) },
                                    colors = CardDefaults.cardColors(containerColor = OledCard),
                                    border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.28f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(f.icon, contentDescription = f.title, tint = PinkAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(f.subtitle, color = TextSecondary, fontSize = 12.sp)
                                        }
                                        Text("Open →", color = PurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Our Highlights ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        "Photos" to "${photos.size}",
                                        "Chat" to "${messages.size}",
                                        "Letters" to "${letters.size}",
                                        "Diary" to "${diary.size}"
                                    ).forEach { (label, count) ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(count, color = PurpleAccent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                            Text(label, color = TextSecondary, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        var featureQuery by remember { mutableStateOf("") }
                        var featureCat by remember { mutableStateOf("All") }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Explore Our Space ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            OutlinedTextField(
                                value = featureQuery,
                                onValueChange = { featureQuery = it },
                                placeholder = { Text("Search features...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("All", "Relationship", "Memories", "Together", "Special").forEach { c ->
                                    FilterChip(selected = featureCat == c, onClick = { featureCat = c }, label = { Text(c, fontSize = 11.sp) })
                                }
                            }
                            val filteredFeatures = remember(featureQuery, featureCat) {
                                FeatureRegistry.all.filter { f ->
                                    (featureCat == "All" || f.category == featureCat) &&
                                        (featureQuery.isBlank() || f.title.contains(featureQuery, true) || f.subtitle.contains(featureQuery, true))
                                }
                            }
                            filteredFeatures.forEach { f ->
                                Card(
                                    onClick = { f.targetTab?.let(onSelectTab) },
                                    colors = CardDefaults.cardColors(containerColor = OledCard),
                                    border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.28f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(f.icon, contentDescription = f.title, tint = PinkAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(f.subtitle, color = TextSecondary, fontSize = 12.sp)
                                        }
                                        Text("Open →", color = PurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            border = BorderStroke(1.dp, PinkAccent.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Our Next Up ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("🎂 Harsh's Birthday in $harshDays days • Anju's in $anjuDays days", color = TextPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = onCheckUpdate,
                            colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent, contentColor = OledBackground),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Check for Updates (v${com.ourspace.app.BuildConfig.VERSION_NAME})", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Sign Out", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            } else {
                                            Text(m.text, color = TextPrimary, fontSize = 14.sp)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            listOf("❤️", "😍", "😂").forEach { em ->
                                                Text(
                                                    text = em,
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.clickable { onReactMessage(m.id, em) }
                                                )
                                            }
                                            if (m.reactions.isNotEmpty()) {
                                                Text(m.reactions.values.joinToString(""), fontSize = 12.sp)
                                            }
                                            if (isMe) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(14.dp).clickable { onDeleteMessage(m.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (replyTo.isNotBlank()) {
                        Text("Replying to: $replyTo (tap to clear)", color = BlueAccent, fontSize = 11.sp, modifier = Modifier.clickable { replyTo = "" })
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp)
                    ) {
                        listOf("Miss You ❤️", "Hug 🤗", "Good Morning ☀️", "Good Night 🌙").forEach { quick ->
                            SuggestionChip(
                                onClick = { onSendMessage(quick, "") },
                                label = { Text(quick, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        OutlinedTextField(
                            value = msgInput,
                            onValueChange = { msgInput = it },
                            placeholder = { Text(if (isRecording) "Recording..." else "Message...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            chatPhotoPicker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Send Photo", tint = PurpleAccent)
                        }
                        IconButton(onClick = {
                            if (isRecording) {
                                runCatching { recorder?.stop() }; recorder?.release(); recorder = null; isRecording = false
                                voiceFile?.let { onSendVoice(it) }
                            } else {
                                micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                            }
                        }) {
                            Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = "Voice", tint = if (isRecording) MaterialTheme.colorScheme.error else BlueAccent)
                        }
                        IconButton(onClick = {
                            if (msgInput.isNotBlank()) {
                                onSendMessage(msgInput, replyTo)
                                msgInput = ""; replyTo = ""
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = PinkAccent)
                        }
                    }
                }
            } else if (selectedTab == GalleryTab.QUESTIONS) {
                var qInput by remember { mutableStateOf("") }
                var cat by remember { mutableStateOf("Romantic") }
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("Romantic", "Funny", "Deep", "Memories", "Future").forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                        OutlinedTextField(value = qInput, onValueChange = { qInput = it }, placeholder = { Text("Ask a question...") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = { if (qInput.isNotBlank()) { onAddQuestion(qInput, cat); qInput = "" } }, colors = ButtonDefaults.buttonColors(containerColor = PinkAccent, contentColor = OledBackground)) { Text("Ask") }
                    }
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(questions, key = { it.id }) { q ->
                            var ansInput by remember(q.id) { mutableStateOf("") }
                            Card(colors = CardDefaults.cardColors(containerColor = OledCard), border = BorderStroke(1.dp, BlueAccent.copy(alpha = 0.25f)), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${q.authorName} • ${q.category}", color = BlueAccent, fontSize = 11.sp)
                                    Text(q.question, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    q.answers.forEach { (who, ans) -> Text("$who: $ans", color = PinkAccent, fontSize = 13.sp) }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(value = ansInput, onValueChange = { ansInput = it }, placeholder = { Text("Your answer...") }, singleLine = true, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { if (ansInput.isNotBlank()) { onAnswerQuestion(q.id, ansInput); ansInput = "" } }) {
                                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Answer", tint = PinkAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == GalleryTab.PROFILE) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Brush.linearGradient(listOf(PurpleAccent.copy(alpha = 0.25f), PinkAccent.copy(alpha = 0.22f), OledCard)))
                                .border(1.dp, Brush.linearGradient(listOf(PurpleAccent.copy(0.5f), PinkAccent.copy(0.5f))), RoundedCornerShape(24.dp))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Harsh ♡ Anju", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                Text("A private world, just yours and mine. ♡", color = PinkAccent, fontSize = 12.sp)
                                Text("Paired with $partnerName", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                    item {
                        var featureQuery by remember { mutableStateOf("") }
                        var featureCat by remember { mutableStateOf("All") }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Explore Our Space ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            OutlinedTextField(
                                value = featureQuery,
                                onValueChange = { featureQuery = it },
                                placeholder = { Text("Search features...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("All", "Relationship", "Memories", "Together", "Special").forEach { c ->
                                    FilterChip(selected = featureCat == c, onClick = { featureCat = c }, label = { Text(c, fontSize = 11.sp) })
                                }
                            }
                            val filteredFeatures = remember(featureQuery, featureCat) {
                                FeatureRegistry.all.filter { f ->
                                    (featureCat == "All" || f.category == featureCat) &&
                                        (featureQuery.isBlank() || f.title.contains(featureQuery, true) || f.subtitle.contains(featureQuery, true))
                                }
                            }
                            filteredFeatures.forEach { f ->
                                Card(
                                    onClick = { f.targetTab?.let(onSelectTab) },
                                    colors = CardDefaults.cardColors(containerColor = OledCard),
                                    border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.28f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(f.icon, contentDescription = f.title, tint = PinkAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(f.subtitle, color = TextSecondary, fontSize = 12.sp)
                                        }
                                        Text("Open →", color = PurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Our Highlights ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        "Photos" to "${photos.size}",
                                        "Chat" to "${messages.size}",
                                        "Letters" to "${letters.size}",
                                        "Diary" to "${diary.size}"
                                    ).forEach { (label, count) ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(count, color = PurpleAccent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                            Text(label, color = TextSecondary, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        var featureQuery by remember { mutableStateOf("") }
                        var featureCat by remember { mutableStateOf("All") }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Explore Our Space ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            OutlinedTextField(
                                value = featureQuery,
                                onValueChange = { featureQuery = it },
                                placeholder = { Text("Search features...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("All", "Relationship", "Memories", "Together", "Special").forEach { c ->
                                    FilterChip(selected = featureCat == c, onClick = { featureCat = c }, label = { Text(c, fontSize = 11.sp) })
                                }
                            }
                            val filteredFeatures = remember(featureQuery, featureCat) {
                                FeatureRegistry.all.filter { f ->
                                    (featureCat == "All" || f.category == featureCat) &&
                                        (featureQuery.isBlank() || f.title.contains(featureQuery, true) || f.subtitle.contains(featureQuery, true))
                                }
                            }
                            filteredFeatures.forEach { f ->
                                Card(
                                    onClick = { f.targetTab?.let(onSelectTab) },
                                    colors = CardDefaults.cardColors(containerColor = OledCard),
                                    border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.28f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(f.icon, contentDescription = f.title, tint = PinkAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(f.subtitle, color = TextSecondary, fontSize = 12.sp)
                                        }
                                        Text("Open →", color = PurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            border = BorderStroke(1.dp, PinkAccent.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Our Next Up ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("🎂 Harsh's Birthday in $harshDays days • Anju's in $anjuDays days", color = TextPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = onCheckUpdate,
                            colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent, contentColor = OledBackground),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Check for Updates (v${com.ourspace.app.BuildConfig.VERSION_NAME})", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Sign Out", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            } else {
                // Sub-switcher for Letters / Diary / Together under "More"
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        FilterChip(selected = selectedTab == GalleryTab.TOGETHER, onClick = { onSelectTab(GalleryTab.TOGETHER) }, label = { Text("Together ✨") })
                        FilterChip(selected = selectedTab == GalleryTab.LETTERS, onClick = { onSelectTab(GalleryTab.LETTERS) }, label = { Text("Letters 💌") })
                        FilterChip(selected = selectedTab == GalleryTab.DIARY, onClick = { onSelectTab(GalleryTab.DIARY) }, label = { Text("Diary 🌙") })
                    }
                    if (selectedTab == GalleryTab.LETTERS) {
                        var titleInput by remember { mutableStateOf("") }
                        var bodyInput by remember { mutableStateOf("") }
                        Card(colors = CardDefaults.cardColors(containerColor = OledCard), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, placeholder = { Text("Letter title...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = bodyInput, onValueChange = { bodyInput = it }, placeholder = { Text("Write a secret love letter...") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                Button(onClick = { if (titleInput.isNotBlank() && bodyInput.isNotBlank()) { onAddLetter(titleInput, bodyInput, null); titleInput = ""; bodyInput = "" } }, colors = ButtonDefaults.buttonColors(containerColor = PinkAccent, contentColor = OledBackground), modifier = Modifier.align(Alignment.End)) { Text("Save Letter 💌") }
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(letters, key = { it.id }) { l ->
                                Card(colors = CardDefaults.cardColors(containerColor = OledCard), border = BorderStroke(1.dp, PinkAccent.copy(alpha = 0.3f)), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(l.title, color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text("From ${l.authorName}", color = BlueAccent, fontSize = 11.sp)
                                        Spacer(Modifier.height(4.dp))
                                        Text(l.body, color = TextPrimary, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    } else if (selectedTab == GalleryTab.DIARY) {
                        var moodInput by remember { mutableStateOf("") }
                        var diaryBody by remember { mutableStateOf("") }
                        var isPrivate by remember { mutableStateOf(false) }
                        Card(colors = CardDefaults.cardColors(containerColor = OledCard), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(value = moodInput, onValueChange = { moodInput = it }, placeholder = { Text("Mood / title...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = diaryBody, onValueChange = { diaryBody = it }, placeholder = { Text("Aaj ka din kaisa tha?...") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = isPrivate, onCheckedChange = { isPrivate = it })
                                        Text("Private 🔒", color = TextSecondary, fontSize = 12.sp)
                                    }
                                    Button(onClick = { if (diaryBody.isNotBlank()) { onAddDiary(moodInput, diaryBody, isPrivate); moodInput = ""; diaryBody = "" } }, colors = ButtonDefaults.buttonColors(containerColor = BlueAccent, contentColor = OledBackground)) { Text("Save 🌙") }
                                }
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(diary, key = { it.id }) { d ->
                                Card(colors = CardDefaults.cardColors(containerColor = OledCard), border = BorderStroke(1.dp, BlueAccent.copy(alpha = 0.3f)), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("${d.title}${if (d.isPrivate) " 🔒" else ""}", color = BlueAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            if (d.authorUid == currentUid) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = TextSecondary, modifier = Modifier.size(16.dp).clickable { onDeleteDiary(d.id) })
                                            }
                                        }
                                        Text(d.authorName, color = PinkAccent, fontSize = 11.sp)
                                        Spacer(Modifier.height(4.dp))
                                        Text(d.body, color = TextPrimary, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    } else if (selectedTab == GalleryTab.PROFILE) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Brush.linearGradient(listOf(PurpleAccent.copy(alpha = 0.25f), PinkAccent.copy(alpha = 0.22f), OledCard)))
                                .border(1.dp, Brush.linearGradient(listOf(PurpleAccent.copy(0.5f), PinkAccent.copy(0.5f))), RoundedCornerShape(24.dp))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Harsh ♡ Anju", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                Text("A private world, just yours and mine. ♡", color = PinkAccent, fontSize = 12.sp)
                                Text("Paired with $partnerName", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                    item {
                        var featureQuery by remember { mutableStateOf("") }
                        var featureCat by remember { mutableStateOf("All") }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Explore Our Space ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            OutlinedTextField(
                                value = featureQuery,
                                onValueChange = { featureQuery = it },
                                placeholder = { Text("Search features...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("All", "Relationship", "Memories", "Together", "Special").forEach { c ->
                                    FilterChip(selected = featureCat == c, onClick = { featureCat = c }, label = { Text(c, fontSize = 11.sp) })
                                }
                            }
                            val filteredFeatures = remember(featureQuery, featureCat) {
                                FeatureRegistry.all.filter { f ->
                                    (featureCat == "All" || f.category == featureCat) &&
                                        (featureQuery.isBlank() || f.title.contains(featureQuery, true) || f.subtitle.contains(featureQuery, true))
                                }
                            }
                            filteredFeatures.forEach { f ->
                                Card(
                                    onClick = { f.targetTab?.let(onSelectTab) },
                                    colors = CardDefaults.cardColors(containerColor = OledCard),
                                    border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.28f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(f.icon, contentDescription = f.title, tint = PinkAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(f.subtitle, color = TextSecondary, fontSize = 12.sp)
                                        }
                                        Text("Open →", color = PurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Our Highlights ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        "Photos" to "${photos.size}",
                                        "Chat" to "${messages.size}",
                                        "Letters" to "${letters.size}",
                                        "Diary" to "${diary.size}"
                                    ).forEach { (label, count) ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(count, color = PurpleAccent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                            Text(label, color = TextSecondary, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        var featureQuery by remember { mutableStateOf("") }
                        var featureCat by remember { mutableStateOf("All") }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Explore Our Space ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            OutlinedTextField(
                                value = featureQuery,
                                onValueChange = { featureQuery = it },
                                placeholder = { Text("Search features...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf("All", "Relationship", "Memories", "Together", "Special").forEach { c ->
                                    FilterChip(selected = featureCat == c, onClick = { featureCat = c }, label = { Text(c, fontSize = 11.sp) })
                                }
                            }
                            val filteredFeatures = remember(featureQuery, featureCat) {
                                FeatureRegistry.all.filter { f ->
                                    (featureCat == "All" || f.category == featureCat) &&
                                        (featureQuery.isBlank() || f.title.contains(featureQuery, true) || f.subtitle.contains(featureQuery, true))
                                }
                            }
                            filteredFeatures.forEach { f ->
                                Card(
                                    onClick = { f.targetTab?.let(onSelectTab) },
                                    colors = CardDefaults.cardColors(containerColor = OledCard),
                                    border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.28f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(f.icon, contentDescription = f.title, tint = PinkAccent)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(f.subtitle, color = TextSecondary, fontSize = 12.sp)
                                        }
                                        Text("Open →", color = PurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = OledCard),
                            border = BorderStroke(1.dp, PinkAccent.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Our Next Up ♡", color = PinkAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("🎂 Harsh's Birthday in $harshDays days • Anju's in $anjuDays days", color = TextPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = onCheckUpdate,
                            colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent, contentColor = OledBackground),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Check for Updates (v${com.ourspace.app.BuildConfig.VERSION_NAME})", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Sign Out", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            } else {
                        var goalInput by remember { mutableStateOf("") }
                        Card(colors = CardDefaults.cardColors(containerColor = OledCard), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                                OutlinedTextField(value = goalInput, onValueChange = { goalInput = it }, placeholder = { Text("Add a shared goal...") }, singleLine = true, modifier = Modifier.weight(1f))
                                Button(onClick = { if (goalInput.isNotBlank()) { onAddTogether("goal", goalInput, "", ""); goalInput = "" } }, colors = ButtonDefaults.buttonColors(containerColor = PinkAccent, contentColor = OledBackground)) { Text("Add") }
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(together, key = { it.id }) { item ->
                                Card(colors = CardDefaults.cardColors(containerColor = OledCard), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                        Checkbox(checked = item.completed, onCheckedChange = { onToggleGoal(item.id, it) })
                                        Text(item.title, color = TextPrimary, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoCard(
    photo: PhotoDto,
    resolveImageUrl: suspend (PhotoDto) -> String,
    onClick: () -> Unit,
    onToggleFavourite: () -> Unit
) {
    var imageUrl by remember(photo.id, photo.storagePath) { mutableStateOf(photo.downloadUrl) }
    LaunchedEffect(photo.id, photo.storagePath) {
        if (imageUrl.isBlank()) {
            imageUrl = resolveImageUrl(photo)
        }
    }
    val dateText = remember(photo.createdAt) {
        java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
            .format(java.util.Date(photo.createdAt))
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = OledCard),
        border = BorderStroke(1.dp, BlueAccent.copy(alpha = 0.18f)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(modifier = Modifier.height(190.dp).fillMaxWidth()) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val imgRequest = remember(imageUrl, photo.storagePath) {
                    coil.request.ImageRequest.Builder(context)
                        .data(imageUrl)
                        .memoryCacheKey(photo.storagePath.ifBlank { photo.id })
                        .diskCacheKey(photo.storagePath.ifBlank { photo.id })
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = imgRequest,
                    contentDescription = photo.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                )
                IconButton(
                    onClick = onToggleFavourite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(34.dp)
                        .background(OledBackground.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (photo.isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favourite",
                        tint = if (photo.isFavourite) PinkAccent else TextPrimary
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                if (photo.caption.isNotBlank()) {
                    Text(
                        text = photo.caption,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${photo.uploaderName} • $dateText",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}

private fun daysUntilBirthday(month: Int, day: Int): Long {
    val today = java.time.LocalDate.now()
    var next = java.time.LocalDate.of(today.year, month, day)
    if (next.isBefore(today)) next = next.plusYears(1)
    return java.time.temporal.ChronoUnit.DAYS.between(today, next)
}
