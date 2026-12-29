package com.ourspace.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.ourspace.app.ui.OurSpaceViewModel
import com.ourspace.app.ui.screens.AuthScreen
import com.ourspace.app.ui.screens.GalleryScreen
import com.ourspace.app.ui.screens.PairingScreen
import com.ourspace.app.ui.screens.PhotoViewerScreen
import com.ourspace.app.ui.theme.OledCard
import com.ourspace.app.ui.theme.OurSpaceTheme
import com.ourspace.app.ui.theme.PinkAccent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            OurSpaceTheme {
                val vm: OurSpaceViewModel = viewModel()
                val state by vm.uiState.collectAsState()
                val context = LocalContext.current
                val scope = rememberCoroutineScope()

                var availableUpdate by remember { mutableStateOf<com.ourspace.app.update.AppReleaseInfo?>(null) }
                var updateProgress by remember { mutableStateOf<Float?>(null) }
                var updateError by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(state.isAuthenticated) {
                    if (state.isAuthenticated) {
                        availableUpdate = com.ourspace.app.update.UpdateManager.checkForUpdate()
                    }
                }

                BackHandler(enabled = state.selectedPhoto != null || state.selectedTab != com.ourspace.app.ui.GalleryTab.HOME) {
                    if (state.selectedPhoto != null) {
                        vm.openPhoto(null)
                    } else {
                        vm.selectTab(com.ourspace.app.ui.GalleryTab.HOME)
                    }
                }

                LaunchedEffect(state.photos.firstOrNull()?.id) {
                    val latest = state.photos.firstOrNull()
                    if (latest != null) {
                        com.ourspace.app.widget.OurSpaceWidgetProvider.updateLatestMemory(
                            context,
                            latest.uploaderName,
                            latest.caption
                        )
                    }
                }

                var pendingUri by remember { mutableStateOf<Uri?>(null) }
                var captionInput by remember { mutableStateOf("") }

                val photoPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) {
                        pendingUri = uri
                        captionInput = ""
                    }
                }

                when {
                    !state.isAuthenticated -> {
                        AuthScreen(
                            isLoading = state.isLoading,
                            error = state.error,
                            onSignIn = vm::signIn,
                            onSignUp = vm::signUp
                        )
                    }
                    state.isLoading && !state.paired && state.couple == null -> {
                        androidx.compose.foundation.layout.Box(
                            modifier = androidx.compose.ui.Modifier
                                .fillMaxSize()
                                .background(com.ourspace.app.ui.theme.OledBackground),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            CircularProgressIndicator(color = PinkAccent)
                        }
                    }
                    !state.paired -> {
                        PairingScreen(
                            inviteCode = state.couple?.inviteCode,
                            isLoading = state.isLoading,
                            error = state.error,
                            onCreateInvite = vm::createInviteCode,
                            onRedeemInvite = vm::redeemInviteCode,
                            onConnectByUsername = vm::connectByUsername,
                            onSignOut = vm::signOut
                        )
                    }
                    state.selectedPhoto != null -> {
                        val photo = state.selectedPhoto!!
                        PhotoViewerScreen(
                            photo = photo,
                            comments = state.comments,
                            canDelete = photo.uploaderUid == state.currentUid,
                            resolveImageUrl = vm::resolveImageUrl,
                            onBack = { vm.openPhoto(null) },
                            onToggleFavourite = { vm.toggleFavourite(photo) },
                            onDelete = { vm.deletePhoto(photo) },
                            onAddComment = vm::addComment
                        )
                    }
                    else -> {
                        GalleryScreen(
                            currentUid = state.currentUid,
                            partnerName = state.partner?.displayName ?: "Partner",
                            loveNote = state.couple?.loveNote ?: "I love you, Anju ❤️",
                            photos = state.photos,
                            messages = state.messages,
                            questions = state.questions,
                            letters = state.letters,
                            diary = state.diary,
                            together = state.together,
                            pet = state.pet,
                            moods = state.moods,
                            songs = state.songs,
                            calendar = state.calendar,
                            capsules = state.capsules,
                            selectedTab = state.selectedTab,
                            isLoading = state.isLoading,
                            error = state.error,
                            onSelectTab = vm::selectTab,
                            onPickImage = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onToggleFavourite = vm::toggleFavourite,
                            onOpenPhoto = vm::openPhoto,
                            resolveImageUrl = vm::resolveImageUrl,
                            onSendMessage = vm::sendMessage,
                            onReactMessage = vm::reactToMessage,
                            onDeleteMessage = vm::deleteMessage,
                            onSendVoice = vm::sendVoiceMessage,
                            onSendImage = { uri -> vm.sendImageMessage(context, uri) },
                            resolveAudioUrl = vm::resolveAudioUrl,
                            onAddQuestion = vm::addQuestion,
                            onAnswerQuestion = vm::answerQuestion,
                            onAddLetter = vm::addLetter,
                            onAddDiary = vm::addDiaryEntry,
                            onDeleteDiary = vm::deleteDiaryEntry,
                            onAddTogether = vm::addTogetherItem,
                            onVoteTogether = vm::voteTogetherItem,
                            onToggleGoal = vm::toggleTogetherGoal,
                            onInteractPet = vm::interactPet,
                            onSetMood = vm::setMood,
                            onAddSong = vm::addSong,
                            onAddCalendar = vm::addCalendarEvent,
                            onCreateCapsule = vm::createCapsule,
                            onUpdateLoveNote = vm::updateLoveNote,
                            onCheckUpdate = {
                                scope.launch {
                                    val found = com.ourspace.app.update.UpdateManager.checkForUpdate()
                                    if (found != null) {
                                        availableUpdate = found
                                    } else {
                                        android.widget.Toast.makeText(context, "You are on the latest version!", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onSignOut = vm::signOut
                        )
                    }
                }

                if (pendingUri != null) {
                    AlertDialog(
                        containerColor = OledCard,
                        onDismissRequest = { pendingUri = null },
                        title = { Text("Add Memory Caption") },
                        text = {
                            OutlinedTextField(
                                value = captionInput,
                                onValueChange = { captionInput = it },
                                label = { Text("Caption (optional)") },
                                singleLine = true
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val uri = pendingUri!!
                                    pendingUri = null
                                    val targetSection = if (state.selectedTab == com.ourspace.app.ui.GalleryTab.PRIVATE) "private" else "cute"
                                    vm.uploadPhoto(context, uri, captionInput, targetSection)
                                }
                            ) {
                                Text("Upload", color = PinkAccent)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingUri = null }) {
                                Text("Cancel")
                            }
                        }
                    )
                }

                availableUpdate?.let { release ->
                    AlertDialog(
                        containerColor = OledCard,
                        onDismissRequest = { if (!release.mandatory && updateProgress == null) availableUpdate = null },
                        title = { Text("Update Available (${release.versionName})") },
                        text = {
                            androidx.compose.foundation.layout.Column {
                                if (release.releaseNotes.isNotBlank()) {
                                    Text(release.releaseNotes)
                                }
                                updateProgress?.let { p ->
                                    LinearProgressIndicator(progress = { p }, color = PinkAccent)
                                }
                                updateError?.let { err ->
                                    Text(err, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(
                                enabled = updateProgress == null,
                                onClick = {
                                    updateError = null
                                    updateProgress = 0f
                                    scope.launch {
                                        runCatching {
                                            val file = com.ourspace.app.update.UpdateManager.downloadAndVerify(context, release) { updateProgress = it }
                                            updateProgress = null
                                            com.ourspace.app.update.UpdateManager.installApk(context, file)
                                        }.onFailure { e ->
                                            updateProgress = null
                                            updateError = e.message ?: "Update failed"
                                        }
                                    }
                                }
                            ) { Text("Update Now", color = PinkAccent) }
                        },
                        dismissButton = {
                            if (!release.mandatory && updateProgress == null) {
                                TextButton(onClick = { availableUpdate = null }) { Text("Later") }
                            }
                        }
                    )
                }
            }
        }
    }
}
