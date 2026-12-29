package com.ourspace.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ourspace.app.data.model.CommentDto
import com.ourspace.app.data.model.PhotoDto
import com.ourspace.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoViewerScreen(
    photo: PhotoDto,
    comments: List<CommentDto>,
    canDelete: Boolean,
    resolveImageUrl: suspend (PhotoDto) -> String,
    onBack: () -> Unit,
    onToggleFavourite: () -> Unit,
    onDelete: () -> Unit,
    onAddComment: (String) -> Unit
) {
    var commentInput by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var scale by remember { mutableStateOf(1f) }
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

    Scaffold(
        containerColor = OledBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OledBackground),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                title = { Text(photo.uploaderName, color = TextPrimary, fontSize = 16.sp) },
                actions = {
                    IconButton(onClick = onToggleFavourite) {
                        Icon(
                            imageVector = if (photo.isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favourite",
                            tint = if (photo.isFavourite) PinkAccent else TextPrimary
                        )
                    }
                    if (canDelete) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(OledBackground),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (photo.mediaType == "video" && imageUrl.isNotBlank()) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { ctx ->
                            android.widget.VideoView(ctx).apply {
                                setVideoURI(android.net.Uri.parse(imageUrl))
                                setMediaController(android.widget.MediaController(ctx).also { it.setAnchorView(this) })
                                setOnPreparedListener { it.isLooping = true; start() }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = photo.caption,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, _, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(1f, 4f)
                                }
                            }
                            .graphicsLayer(scaleX = scale, scaleY = scale)
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                if (photo.caption.isNotBlank()) {
                    Text(photo.caption, color = TextPrimary, fontSize = 15.sp)
                    Spacer(Modifier.height(2.dp))
                }
                Text("Uploaded by ${photo.uploaderName} on $dateText", color = TextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(comments, key = { it.id }) { c ->
                        Text("${c.authorName}: ${c.text}", color = TextPrimary, fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it },
                        placeholder = { Text("Add a comment...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (commentInput.isNotBlank()) {
                                onAddComment(commentInput)
                                commentInput = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = PinkAccent)
                    }
                }
            }
        }
        if (showDeleteConfirm) {
            AlertDialog(
                containerColor = OledCard,
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text("Delete Memory?") },
                text = { Text("This will permanently remove the photo from both Firestore and Supabase Storage.") },
                confirmButton = {
                    TextButton(onClick = { showDeleteConfirm = false; onDelete() }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
                }
            )
        }
    }
}
