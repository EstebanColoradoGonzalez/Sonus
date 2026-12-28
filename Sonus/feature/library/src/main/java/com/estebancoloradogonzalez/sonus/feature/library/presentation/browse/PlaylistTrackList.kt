package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.core.ui.drag.DragHandle
import com.estebancoloradogonzalez.sonus.core.ui.drag.KeepComposed
import com.estebancoloradogonzalez.sonus.core.ui.drag.KeepScroll
import com.estebancoloradogonzalez.sonus.core.ui.drag.ListDragState
import com.estebancoloradogonzalez.sonus.core.ui.drag.ScrollAtEdges
import com.estebancoloradogonzalez.sonus.core.ui.drag.dragged
import com.estebancoloradogonzalez.sonus.core.ui.drag.moveActions

/**
 * Tracks of a playlist, in its order. When they can be reordered, each one has a control to drag it to another place
 * (US-036), and the same move as actions of the screen reader. Meanwhile, the other controls of the rows do not answer
 * (RN-05).
 */
@Composable
internal fun PlaylistTrackList(
    content: LibraryContent.PlaylistTracks,
    node: LibraryNode,
    reorder: PlaylistReorder,
    onCommand: (LibraryCommand) -> Unit,
    trackActions: TrackActions,
) {
    val isBlocked = reorder.move?.playlistId == content.playlistId
    val drag = reorder.move?.takeIf { it.startsFrom(content) }?.drag
    val tracks = drag?.arrange(content.items, TrackView::id) ?: content.items
    val draggedId = drag?.takeIf { !it.isDropped }?.itemId
    val listState = rememberLazyListState()
    val dragState = remember(listState) { ListDragState(listState) }
    KeepScroll(listState, remember(tracks) { tracks.map(TrackView::id) }, onlyWhenReordered = true)
    ScrollAtEdges(dragState, draggedId, reorder.actions::onDragMove)
    LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
        itemsIndexed(tracks, key = { _, track -> track.id }) { place, track ->
            val isDragged = track.id == draggedId
            // The others make room for it.
            val placement = if (draggedId != null && !isDragged) Modifier.animateItem() else Modifier
            Column(modifier = placement.dragged(isDragged, dragState)) {
                if (reorder.isAvailable) {
                    TrackRow(
                        track = track,
                        node = node,
                        source = content.source,
                        onCommand = onCommand,
                        actions = trackActions,
                        modifier = Modifier.moveActions(track.id, place, tracks.lastIndex, reorder.actions::onMove),
                        isBlocked = isBlocked,
                        dragHandle = { DragHandle(track.id, isBlocked, dragState, reorder.actions) },
                    )
                } else {
                    TrackRow(track, node, content.source, onCommand, trackActions, isBlocked = isBlocked)
                }
                HorizontalDivider()
            }
            if (isDragged) {
                KeepComposed()
            }
        }
    }
}
