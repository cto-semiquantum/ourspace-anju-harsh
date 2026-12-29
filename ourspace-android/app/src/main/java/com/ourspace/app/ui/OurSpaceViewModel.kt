package com.ourspace.app.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.ourspace.app.data.FirebaseRepository
import com.ourspace.app.data.model.CalendarEventDto
import com.ourspace.app.data.model.CapsuleDto
import com.ourspace.app.data.model.CommentDto
import com.ourspace.app.data.model.CoupleDto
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class GalleryTab { HOME, CUTE, PRIVATE, FAVOURITES, TIMELINE, CHAT, QUESTIONS, LETTERS, DIARY, TOGETHER, PROFILE }

data class OurSpaceUiState(
    val isAuthenticated: Boolean = false,
    val currentUid: String = "",
    val isLoading: Boolean = false,
    val uploadProgress: Float? = null,
    val error: String? = null,
    val paired: Boolean = false,
    val couple: CoupleDto? = null,
    val partner: PartnerDto? = null,
    val photos: List<PhotoDto> = emptyList(),
    val comments: List<CommentDto> = emptyList(),
    val messages: List<MessageDto> = emptyList(),
    val questions: List<QuestionDto> = emptyList(),
    val letters: List<LetterDto> = emptyList(),
    val diary: List<LetterDto> = emptyList(),
    val together: List<TogetherItemDto> = emptyList(),
    val pet: PetDto = PetDto(),
    val pings: List<PingDto> = emptyList(),
    val moods: List<MoodDto> = emptyList(),
    val songs: List<SongDto> = emptyList(),
    val calendar: List<CalendarEventDto> = emptyList(),
    val capsules: List<CapsuleDto> = emptyList(),
    val selectedTab: GalleryTab = GalleryTab.HOME,
    val selectedPhoto: PhotoDto? = null
)

class OurSpaceViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val repo = FirebaseRepository()

    private val _uiState = MutableStateFlow(
        OurSpaceUiState(
            isAuthenticated = auth.currentUser != null,
            currentUid = auth.currentUser?.uid.orEmpty(),
            isLoading = auth.currentUser != null
        )
    )
    val uiState: StateFlow<OurSpaceUiState> = _uiState.asStateFlow()

    private var pairingJob: Job? = null
    private var photosJob: Job? = null
    private var commentsJob: Job? = null
    private var messagesJob: Job? = null
    private var questionsJob: Job? = null
    private var lettersJob: Job? = null
    private var diaryJob: Job? = null
    private var togetherJob: Job? = null

    init {
        auth.currentUser?.uid?.let { startObservingPairing(it) }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                auth.signInWithEmailAndPassword(email.trim(), password).await()
                val uid = auth.currentUser?.uid.orEmpty()
                _uiState.update { it.copy(isAuthenticated = true, currentUid = uid, isLoading = false) }
                startObservingPairing(uid)
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Sign in failed") }
            }
        }
    }

    fun signUp(email: String, password: String, displayName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                auth.createUserWithEmailAndPassword(email.trim(), password).await()
                val uid = auth.currentUser?.uid.orEmpty()
                repo.upsertProfile(displayName.trim())
                _uiState.update { it.copy(isAuthenticated = true, currentUid = uid, isLoading = false) }
                startObservingPairing(uid)
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Sign up failed") }
            }
        }
    }

    fun signOut() {
        pairingJob?.cancel()
        photosJob?.cancel()
        auth.signOut()
        _uiState.value = OurSpaceUiState(isAuthenticated = false)
    }

    private fun startObservingPairing(uid: String) {
        pairingJob?.cancel()
        pairingJob = viewModelScope.launch {
            repo.observePairing(uid).collect { (paired, couple, partner) ->
                _uiState.update { it.copy(paired = paired, couple = couple, partner = partner, isLoading = false) }
                if (paired && couple != null) {
                    startObservingPhotos(couple.id)
                    startObservingMessages(couple.id)
                    startObservingQuestions(couple.id)
                    startObservingLetters(couple.id)
                    startObservingDiary(couple.id)
                    startObservingTogether(couple.id)
                    viewModelScope.launch { repo.observePet(couple.id).collect { p -> _uiState.update { it.copy(pet = p) } } }
                    viewModelScope.launch { repo.observePings(couple.id).collect { p -> _uiState.update { it.copy(pings = p) } } }
                    viewModelScope.launch { repo.observeMoods(couple.id).collect { m -> _uiState.update { it.copy(moods = m) } } }
                    viewModelScope.launch { repo.observeSongs(couple.id).collect { s -> _uiState.update { it.copy(songs = s) } } }
                    viewModelScope.launch { repo.observeCalendar(couple.id).collect { c -> _uiState.update { it.copy(calendar = c) } } }
                    viewModelScope.launch { repo.observeCapsules(couple.id).collect { c -> _uiState.update { it.copy(capsules = c) } } }
                } else {
                    photosJob?.cancel()
                    messagesJob?.cancel()
                    questionsJob?.cancel()
                    lettersJob?.cancel()
                    diaryJob?.cancel()
                    togetherJob?.cancel()
                    _uiState.update { it.copy(photos = emptyList(), messages = emptyList(), questions = emptyList(), letters = emptyList(), diary = emptyList(), together = emptyList()) }
                }
            }
        }
    }

    private fun startObservingPhotos(coupleId: String) {
        photosJob?.cancel()
        val tab = _uiState.value.selectedTab
        photosJob = viewModelScope.launch {
            repo.observePhotos(
                coupleId = coupleId,
                favouritesOnly = tab == GalleryTab.FAVOURITES,
                sortByTimeline = tab == GalleryTab.TIMELINE
            ).collect { allPhotos ->
                val filtered = when (tab) {
                    GalleryTab.CUTE -> allPhotos.filter { it.section != "private" }
                    GalleryTab.PRIVATE -> allPhotos.filter { it.section == "private" }
                    else -> allPhotos
                }
                _uiState.update { state ->
                    val updatedSelected = state.selectedPhoto?.let { sel ->
                        filtered.firstOrNull { it.id == sel.id }
                    }
                    state.copy(photos = filtered, selectedPhoto = updatedSelected)
                }
            }
        }
    }

    fun createInviteCode() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                repo.createInviteCode()
                _uiState.update { it.copy(isLoading = false) }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Could not create invite") }
            }
        }
    }

    fun redeemInviteCode(code: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                repo.redeemInviteCode(code)
                _uiState.update { it.copy(isLoading = false) }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Invalid invite code") }
            }
        }
    }

    fun connectByUsername(partnerInput: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                repo.connectByUsername(partnerInput)
                _uiState.update { it.copy(isLoading = false) }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Could not connect") }
            }
        }
    }

    fun selectTab(tab: GalleryTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        _uiState.value.couple?.id?.let { startObservingPhotos(it) }
    }

    fun uploadPhoto(context: Context, uri: Uri, caption: String, section: String = "cute") {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, uploadProgress = 0f, error = null) }
            runCatching {
                repo.uploadPhoto(context, coupleId, uri, caption, section) { progress ->
                    _uiState.update { it.copy(uploadProgress = progress) }
                }
                _uiState.update { it.copy(isLoading = false, uploadProgress = null) }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, uploadProgress = null, error = e.message ?: "Upload failed") }
            }
        }
    }

    fun toggleFavourite(photo: PhotoDto) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch {
            runCatching {
                repo.setFavourite(coupleId, photo.id, !photo.isFavourite)
            }.onFailure { e ->
                _uiState.update { it.copy(error = e.message ?: "Failed to update favourite") }
            }
        }
    }

    fun deletePhoto(photo: PhotoDto) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch {
            runCatching {
                repo.deletePhoto(coupleId, photo)
                _uiState.update { it.copy(selectedPhoto = null) }
            }.onFailure { e ->
                _uiState.update { it.copy(error = e.message ?: "Delete failed") }
            }
        }
    }

    suspend fun resolveImageUrl(photo: PhotoDto): String {
        if (photo.downloadUrl.isNotBlank()) return photo.downloadUrl
        return runCatching { repo.getSignedDownloadUrl(photo.storagePath) }.getOrDefault("")
    }

    private fun startObservingMessages(coupleId: String) {
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            repo.observeMessages(coupleId).collect { list ->
                _uiState.update { it.copy(messages = list) }
            }
        }
    }

    fun sendMessage(text: String, replyToText: String = "") {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch {
            runCatching { repo.sendMessage(coupleId, text, replyToText) }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Failed to send") } }
        }
    }

    fun reactToMessage(messageId: String, emoji: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.reactToMessage(coupleId, messageId, emoji) } }
    }

    fun deleteMessage(messageId: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.deleteMessage(coupleId, messageId) } }
    }

    fun sendVoiceMessage(audioFile: java.io.File) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch {
            runCatching { repo.sendVoiceMessage(coupleId, audioFile) }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Voice note failed") } }
        }
    }

    fun sendImageMessage(context: Context, uri: Uri) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch {
            runCatching { repo.sendImageMessage(context, coupleId, uri) }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Photo send failed") } }
        }
    }

    suspend fun resolveAudioUrl(audioPath: String): String =
        runCatching { repo.getSignedDownloadUrl(audioPath) }.getOrDefault("")

    private fun startObservingQuestions(coupleId: String) {
        questionsJob?.cancel()
        questionsJob = viewModelScope.launch {
            repo.observeQuestions(coupleId).collect { list ->
                _uiState.update { it.copy(questions = list) }
            }
        }
    }

    fun addQuestion(question: String, category: String = "Romantic") {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch {
            runCatching { repo.addQuestion(coupleId, question, category) }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Failed to add question") } }
        }
    }

    fun answerQuestion(questionId: String, answer: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch {
            runCatching { repo.answerQuestion(coupleId, questionId, answer) }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Failed to save answer") } }
        }
    }

    private fun startObservingLetters(coupleId: String) {
        lettersJob?.cancel()
        lettersJob = viewModelScope.launch {
            repo.observeLetters(coupleId).collect { list ->
                _uiState.update { it.copy(letters = list) }
            }
        }
    }

    fun addLetter(title: String, body: String, unlockAt: Long? = null) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch {
            runCatching { repo.addLetter(coupleId, title, body, unlockAt) }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Failed to save letter") } }
        }
    }

    fun markLetterRead(letterId: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.markLetterRead(coupleId, letterId) } }
    }

    private fun startObservingDiary(coupleId: String) {
        diaryJob?.cancel()
        diaryJob = viewModelScope.launch {
            repo.observeDiary(coupleId).collect { list ->
                _uiState.update { it.copy(diary = list) }
            }
        }
    }

    fun updateLoveNote(note: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch {
            runCatching { repo.updateLoveNote(coupleId, note) }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Failed to update note") } }
        }
    }

    fun addDiaryEntry(moodOrTitle: String, body: String, isPrivate: Boolean = false) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch {
            runCatching { repo.addDiaryEntry(coupleId, moodOrTitle, body, isPrivate) }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Failed to save diary") } }
        }
    }

    fun deleteDiaryEntry(entryId: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.deleteDiaryEntry(coupleId, entryId) } }
    }

    private fun startObservingTogether(coupleId: String) {
        togetherJob?.cancel()
        togetherJob = viewModelScope.launch {
            repo.observeTogether(coupleId).collect { list ->
                _uiState.update { it.copy(together = list) }
            }
        }
    }

    fun addTogetherItem(type: String, title: String, optionA: String = "", optionB: String = "") {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.addTogetherItem(coupleId, type, title, optionA, optionB) } }
    }

    fun voteTogetherItem(itemId: String, choice: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.voteTogetherItem(coupleId, itemId, choice) } }
    }

    fun toggleTogetherGoal(itemId: String, completed: Boolean) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.toggleTogetherGoal(coupleId, itemId, completed) } }
    }

    fun interactPet(action: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.interactPet(coupleId, action) } }
    }

    fun sendPing(type: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.sendPing(coupleId, type) } }
    }

    fun setMood(mood: String, note: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.setMood(coupleId, mood, note) } }
    }

    fun addSong(title: String, artist: String, url: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.addSong(coupleId, title, artist, url) } }
    }

    fun addCalendarEvent(title: String, dateText: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.addCalendarEvent(coupleId, title, dateText) } }
    }

    fun createCapsule(title: String, message: String, unlockAt: Long) {
        val coupleId = _uiState.value.couple?.id ?: return
        viewModelScope.launch { runCatching { repo.createCapsule(coupleId, title, message, unlockAt) } }
    }

    fun openPhoto(photo: PhotoDto?) {
        commentsJob?.cancel()
        _uiState.update { it.copy(selectedPhoto = photo, comments = emptyList()) }
        val coupleId = _uiState.value.couple?.id
        if (photo != null && coupleId != null) {
            commentsJob = viewModelScope.launch {
                repo.observeComments(coupleId, photo.id).collect { list ->
                    _uiState.update { it.copy(comments = list) }
                }
            }
        }
    }

    fun addComment(text: String) {
        val coupleId = _uiState.value.couple?.id ?: return
        val photoId = _uiState.value.selectedPhoto?.id ?: return
        viewModelScope.launch {
            runCatching { repo.addComment(coupleId, photoId, text) }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Failed to post comment") } }
        }
    }
}
