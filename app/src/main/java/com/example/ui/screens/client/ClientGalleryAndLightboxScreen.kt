package com.example.ui.screens.client

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.EventEntity
import com.example.data.local.PhotoEntity
import com.example.data.local.PhotoFolderType
import com.example.data.repository.SelectionCategory
import com.example.ui.components.EventStatusBadge
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LockedSelectionBanner
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.theme.AlbumGold
import com.example.ui.theme.AlbumGoldContainer
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceVariant
import com.example.ui.theme.DeepBronzeContainer
import com.example.ui.theme.EditingTeal
import com.example.ui.theme.EditingTealContainer
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HeartRose
import com.example.ui.theme.HeartRoseContainer
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.WarmGoldHighlight
import com.example.ui.theme.WarmSilver
import java.io.File

enum class GalleryFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    ALBUM("Album"),
    EDITING("Editing"),
    UNSELECTED("Unselected"),
    FINAL_EDITED("Final Edited")
}

private const val GALLERY_PAGE_SIZE = 30

@Composable
fun ClientGalleryScreen(
    event: EventEntity?,
    photos: List<PhotoEntity>,
    initialFilterKey: String,
    isBusy: Boolean,
    onGalleryOpened: (String) -> Unit,
    onBack: (() -> Unit)?,
    onToggleSelection: (photoId: String, category: SelectionCategory) -> Unit,
    onSubmitFinalSelection: (eventId: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember(initialFilterKey) {
        mutableStateOf(
            GalleryFilter.entries.firstOrNull { it.name.equals(initialFilterKey, ignoreCase = true) }
                ?: GalleryFilter.ALL
        )
    }
    var visibleLimit by remember(event?.id, activeFilter, searchQuery) { mutableIntStateOf(GALLERY_PAGE_SIZE) }
    var previewPhotoId by remember { mutableStateOf<String?>(null) }
    var showSubmitConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(event?.id) {
        event?.id?.let { onGalleryOpened(it) }
    }

    if (event == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            StudioEmptyState(
                title = "No Gallery Selected",
                subtitle = "Select an event from your dashboard to browse and curate your photos."
            )
        }
        return
    }

    val isLocked = event.isSelectionLocked()
    val favCount = photos.count { it.favorite }
    val albumCount = photos.count { it.selectedForAlbum }
    val editingCount = photos.count { it.selectedForEditing }

    val filteredPhotos = remember(photos, activeFilter, searchQuery) {
        val byFilter = when (activeFilter) {
            GalleryFilter.ALL -> photos
            GalleryFilter.FAVORITES -> photos.filter { it.favorite }
            GalleryFilter.ALBUM -> photos.filter { it.selectedForAlbum }
            GalleryFilter.EDITING -> photos.filter { it.selectedForEditing }
            GalleryFilter.UNSELECTED -> photos.filter { !it.favorite && !it.selectedForAlbum && !it.selectedForEditing }
            GalleryFilter.FINAL_EDITED -> photos.filter { it.parsedFolderType() == PhotoFolderType.FINAL_EDITED }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) byFilter
        else byFilter.filter {
            it.formattedNumber().lowercase().contains(q) ||
                it.photoNumber.toString().contains(q) ||
                it.fileName.lowercase().contains(q)
        }
    }

    val pagedPhotos = remember(filteredPhotos, visibleLimit) {
        filteredPhotos.take(visibleLimit)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("client_gallery_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back), tint = IvoryWhite)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    event.eventName,
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${photos.size} Photos • ${event.eventDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSilver
                )
            }
            EventStatusBadge(status = event.parsedStatus())
        }

        if (isLocked) {
            LockedSelectionBanner(submittedAt = event.submittedAt, status = event.parsedStatus())
        }

        // Selection Counter Summary Strip (with configured limits)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.dp, GoldHairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CounterBadge(
                    label = "Favorites",
                    count = favCount,
                    limit = event.maxFavorites,
                    accent = HeartRose
                )
                CounterBadge(
                    label = "Album",
                    count = albumCount,
                    limit = event.maxAlbumSelections,
                    accent = AlbumGold
                )
                CounterBadge(
                    label = "Editing",
                    count = editingCount,
                    limit = event.maxEditingSelections,
                    accent = EditingTeal
                )
            }
        }

        // Search & Filter Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by photo # (e.g. 012) or filename...") },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = ChampagneGold) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, "Clear search", tint = WarmSilver)
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("client_gallery_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GalleryFilter.entries.forEach { filter ->
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeepBronzeContainer,
                        selectedLabelColor = WarmGoldHighlight
                    )
                )
            }
        }

        // Responsive Photo Grid with Pagination
        if (filteredPhotos.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                StudioEmptyState(
                    title = if (photos.isEmpty()) "Photos Coming Soon" else "No Matching Photos",
                    subtitle = if (photos.isEmpty()) {
                        "Your photographer has not uploaded photos to this event yet."
                    } else {
                        "Try switching filter categories or clearing your search query."
                    }
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                itemsIndexed(pagedPhotos, key = { _, p -> p.id }) { _, photo ->
                    ClientPhotoGridCard(
                        photo = photo,
                        isLocked = isLocked,
                        onOpenPreview = { previewPhotoId = photo.id },
                        onToggleFavorite = { onToggleSelection(photo.id, SelectionCategory.FAVORITE) },
                        onToggleAlbum = { onToggleSelection(photo.id, SelectionCategory.ALBUM) },
                        onToggleEditing = { onToggleSelection(photo.id, SelectionCategory.EDITING) }
                    )
                }

                if (pagedPhotos.size < filteredPhotos.size) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        OutlinedButton(
                            onClick = { visibleLimit += GALLERY_PAGE_SIZE },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .testTag("gallery_load_more_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldHairline)
                        ) {
                            Text(
                                "Load More Photos (${pagedPhotos.size} of ${filteredPhotos.size})",
                                color = WarmGoldHighlight
                            )
                        }
                    }
                }
            }
        }

        // Submit Final Selection CTA
        if (!isLocked && photos.isNotEmpty()) {
            GoldPrimaryButton(
                text = stringResource(R.string.action_submit_selection),
                icon = Icons.Default.CheckCircle,
                enabled = !isBusy && (favCount + albumCount + editingCount > 0),
                testTag = "submit_final_selection_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = { showSubmitConfirm = true }
            )
        }
    }

    // Full-Screen Zoomable Photo Preview Lightbox
    val previewIndex = previewPhotoId?.let { id -> filteredPhotos.indexOfFirst { it.id == id } } ?: -1
    if (previewIndex >= 0 && previewIndex < filteredPhotos.size) {
        FullScreenPhotoPreviewDialog(
            photos = filteredPhotos,
            currentIndex = previewIndex,
            isLocked = isLocked,
            onNavigateIndex = { nextIdx ->
                if (nextIdx in filteredPhotos.indices) {
                    previewPhotoId = filteredPhotos[nextIdx].id
                }
            },
            onToggleSelection = onToggleSelection,
            onDismiss = { previewPhotoId = null }
        )
    }

    if (showSubmitConfirm) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            containerColor = CharcoalSurface,
            title = { Text("Submit Final Selection?", color = IvoryWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Once submitted, your gallery selections will be locked and sent to your photographer for editing and album printing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSilver
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CharcoalSurfaceVariant,
                        border = BorderStroke(1.dp, GoldHairline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("♥ Favorites: $favCount photo(s)", color = HeartRose, style = MaterialTheme.typography.titleSmall)
                            Text("★ Album Selected: $albumCount photo(s)", color = ChampagneGold, style = MaterialTheme.typography.titleSmall)
                            Text("✦ Editing Selected: $editingCount photo(s)", color = EditingTeal, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Confirm & Lock",
                    testTag = "confirm_final_selection_button",
                    onClick = {
                        showSubmitConfirm = false
                        onSubmitFinalSelection(event.id)
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) {
                    Text("Review More", color = WarmSilver)
                }
            }
        )
    }
}

@Composable
private fun CounterBadge(
    label: String,
    count: Int,
    limit: Int,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (limit > 0) "$count / $limit" else "$count",
            style = MaterialTheme.typography.titleMedium,
            color = accent
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = WarmSilver)
    }
}

@Composable
private fun ClientPhotoGridCard(
    photo: PhotoEntity,
    isLocked: Boolean,
    onOpenPreview: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleAlbum: () -> Unit,
    onToggleEditing: () -> Unit
) {
    val hasSelection = photo.favorite || photo.selectedForAlbum || photo.selectedForEditing
    StudioCard(highlightGold = hasSelection) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(CharcoalSurfaceVariant)
                    .clickable(onClick = onOpenPreview)
                    .testTag("gallery_photo_card_${photo.id}")
            ) {
                AsyncImage(
                    model = File(photo.thumbnailPath),
                    contentDescription = "Photo ${photo.formattedNumber()} ${photo.fileName}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Photo Number Badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBlack.copy(alpha = 0.78f)
                ) {
                    Text(
                        photo.formattedNumber(),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGoldHighlight,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
                if (photo.parsedFolderType() == PhotoFolderType.FINAL_EDITED) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = StatusSuccess.copy(alpha = 0.9f)
                    ) {
                        Text(
                            "EDITED",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianBlack,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // 3 Independent Selection Controls (Favorite, Album, Editing)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectionToggleIcon(
                    selected = photo.favorite,
                    enabled = !isLocked,
                    activeIcon = Icons.Default.Favorite,
                    inactiveIcon = Icons.Default.FavoriteBorder,
                    activeColor = HeartRose,
                    activeBg = HeartRoseContainer,
                    contentDesc = stringResource(R.string.cd_toggle_favorite),
                    testTag = "toggle_fav_${photo.id}",
                    onClick = onToggleFavorite
                )
                SelectionToggleIcon(
                    selected = photo.selectedForAlbum,
                    enabled = !isLocked,
                    activeIcon = Icons.Default.PhotoAlbum,
                    inactiveIcon = Icons.Outlined.PhotoAlbum,
                    activeColor = AlbumGold,
                    activeBg = AlbumGoldContainer,
                    contentDesc = stringResource(R.string.cd_toggle_album),
                    testTag = "toggle_album_${photo.id}",
                    onClick = onToggleAlbum
                )
                SelectionToggleIcon(
                    selected = photo.selectedForEditing,
                    enabled = !isLocked,
                    activeIcon = Icons.Default.AutoFixHigh,
                    inactiveIcon = Icons.Outlined.AutoFixHigh,
                    activeColor = EditingTeal,
                    activeBg = EditingTealContainer,
                    contentDesc = stringResource(R.string.cd_toggle_editing),
                    testTag = "toggle_editing_${photo.id}",
                    onClick = onToggleEditing
                )
            }
        }
    }
}

@Composable
private fun SelectionToggleIcon(
    selected: Boolean,
    enabled: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    activeColor: Color,
    activeBg: Color,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) activeBg else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) activeIcon else inactiveIcon,
                contentDescription = contentDesc,
                tint = if (selected) activeColor else WarmSilver.copy(alpha = if (enabled) 0.75f else 0.35f),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
fun FullScreenPhotoPreviewDialog(
    photos: List<PhotoEntity>,
    currentIndex: Int,
    isLocked: Boolean,
    onNavigateIndex: (Int) -> Unit,
    onToggleSelection: (photoId: String, category: SelectionCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val photo = photos[currentIndex]
    var scale by remember(photo.id) { mutableFloatStateOf(1f) }
    var offset by remember(photo.id) { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
        ) {
            // Zoomable & Pannable High-Res Photo
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(photo.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            offset = if (newScale > 1f) {
                                Offset(
                                    (offset.x + pan.x).coerceIn(-600f, 600f),
                                    (offset.y + pan.y).coerceIn(-600f, 600f)
                                )
                            } else {
                                Offset.Zero
                            }
                        }
                    }
                    .pointerInput(photo.id) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.1f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.4f
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = File(photo.localPath),
                    contentDescription = "Full preview of ${photo.formattedNumber()}",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        ),
                    contentScale = ContentScale.Fit
                )
            }

            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(ObsidianBlack.copy(alpha = 0.72f))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${photo.formattedNumber()}  •  ${currentIndex + 1} of ${photos.size}",
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmGoldHighlight
                    )
                    Text(
                        photo.fileName,
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_fullscreen_preview")
                ) {
                    Icon(Icons.Default.Close, stringResource(R.string.cd_close_preview), tint = IvoryWhite)
                }
            }

            // Previous / Next Floating Controls
            if (currentIndex > 0) {
                IconButton(
                    onClick = { onNavigateIndex(currentIndex - 1) },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.65f))
                        .testTag("preview_prev_photo")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_previous_photo), tint = IvoryWhite)
                }
            }
            if (currentIndex < photos.lastIndex) {
                IconButton(
                    onClick = { onNavigateIndex(currentIndex + 1) },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.65f))
                        .testTag("preview_next_photo")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.cd_next_photo), tint = IvoryWhite)
                }
            }

            // Bottom Selection Bar (3 Independent Controls)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(14.dp),
                shape = RoundedCornerShape(18.dp),
                color = CharcoalSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, GoldHairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LightboxActionButton(
                        label = "Favorite",
                        selected = photo.favorite,
                        enabled = !isLocked,
                        icon = if (photo.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        activeColor = HeartRose,
                        onClick = { onToggleSelection(photo.id, SelectionCategory.FAVORITE) }
                    )
                    LightboxActionButton(
                        label = "Album",
                        selected = photo.selectedForAlbum,
                        enabled = !isLocked,
                        icon = if (photo.selectedForAlbum) Icons.Default.PhotoAlbum else Icons.Outlined.PhotoAlbum,
                        activeColor = AlbumGold,
                        onClick = { onToggleSelection(photo.id, SelectionCategory.ALBUM) }
                    )
                    LightboxActionButton(
                        label = "Editing",
                        selected = photo.selectedForEditing,
                        enabled = !isLocked,
                        icon = if (photo.selectedForEditing) Icons.Default.AutoFixHigh else Icons.Outlined.AutoFixHigh,
                        activeColor = EditingTeal,
                        onClick = { onToggleSelection(photo.id, SelectionCategory.EDITING) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LightboxActionButton(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    icon: ImageVector,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeColor.copy(alpha = 0.18f) else CharcoalSurfaceVariant,
        border = BorderStroke(1.dp, if (selected) activeColor else HairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, label, tint = if (selected) activeColor else WarmSilver, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) activeColor else IvoryWhite)
        }
    }
}
