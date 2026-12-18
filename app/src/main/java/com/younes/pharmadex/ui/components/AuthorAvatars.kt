package com.younes.pharmadex.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Other people's uploaded photos, fetched once and kept for the run.
 *
 * Paths are asked for in one batch per screenful (the screen registers every author it is about to
 * draw, then a single call fetches them all), and each photo is downloaded once and decoded once.
 * An author with no photo is remembered as "asked", so a list that scrolls does not keep asking.
 * The drawn role avatar stays the fallback for everyone without a photo and while a photo loads.
 */
object AuthorAvatarCache {
    /** Marks a path that is already decoded in this process, so nothing asks the network for it. */
    private const val FRAME_PREFIX = "frame:"

    /**
     * Test-only: one decoded photo, so a frame can draw the photo path without a network. Null in
     * the app, where a photo comes from talk_avatars and the private avatars bucket.
     */
    @Volatile var framePhoto: Pair<String, android.graphics.Bitmap>? = null

    private val paths = mutableStateMapOf<String, String>()
    private val bitmaps = mutableStateMapOf<String, android.graphics.Bitmap>()
    private val asked = java.util.Collections.synchronizedSet(HashSet<String>())
    private val pending = java.util.Collections.synchronizedSet(LinkedHashSet<String>())
    private val loading = java.util.Collections.synchronizedSet(HashSet<String>())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val avatarScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(4))
    @Volatile private var draining = false

    fun pathFor(authorId: String): String? {
        framePhoto?.let { if (it.first == authorId) return FRAME_PREFIX + authorId }
        return if (authorId.isBlank()) null else paths[authorId]
    }

    fun bitmapFor(path: String): android.graphics.Bitmap? {
        framePhoto?.let { if (path == FRAME_PREFIX + it.first) return it.second }
        return bitmaps[path]
    }

    /** Register an author whose photo we may want. Cheap to call on every composition. */
    fun ensure(authorId: String) {
        if (authorId.isBlank() || authorId == "null") return
        framePhoto?.let { if (it.first == authorId) return }
        if (paths.containsKey(authorId) || asked.contains(authorId)) return
        if (!pending.add(authorId)) return
        if (draining) return
        draining = true
        avatarScope.launch {
            try {
                delay(150) // let one screenful of cards register, then ask for them in one call
                while (true) {
                    val batch = synchronized(pending) { pending.toList().also { pending.clear() } }
                    if (batch.isEmpty()) break
                    val r = com.younes.pharmadex.data.CommunityApi.avatars(org.json.JSONArray(batch))
                    // Only mark ids as asked when the request actually succeeded; transient network
                    // errors leave them retryable on the next composition.
                    if (!r.ok || r.data == null) continue
                    asked.addAll(batch)
                    val arr = r.data.optJSONArray("avatars") ?: continue
                    for (k in 0 until arr.length()) {
                        val o = arr.optJSONObject(k) ?: continue
                        val id = o.optString("id")
                        val path = o.optString("path")
                        if (id.isNotBlank() && path.isNotBlank() && path != "null") paths[id] = path
                    }
                }
            } catch (_: Throwable) {
            } finally {
                draining = false
            }
        }
    }

    /** Download and decode one photo, once. */
    fun load(path: String) {
        if (path.isBlank() || path.startsWith(FRAME_PREFIX)) return
        if (bitmaps.containsKey(path) || !loading.add(path)) return
        avatarScope.launch {
            try {
                val b = com.younes.pharmadex.data.CommunityApi.avatarBytes(path)
                if (b != null && b.isNotEmpty()) {
                    android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size)?.let { bitmaps[path] = it }
                }
            } catch (_: Throwable) {
            } finally {
                loading.remove(path)
            }
        }
    }

    /** The signed-in user changed their photo: forget everything so the next draw refetches. */
    fun invalidate() {
        paths.clear()
        bitmaps.clear()
        asked.clear()
        pending.clear()
    }
}

/**
 * Round avatar for another person: their uploaded photo when they have one, otherwise the drawn
 * role avatar for their role and seed. Falls back instantly, so a list never waits on the network.
 */
@Composable
fun AuthorAvatar(authorId: String, role: String, seed: String, size: Dp, modifier: Modifier = Modifier) {
    if (authorId.isNotBlank()) {
        LaunchedEffect(authorId) { AuthorAvatarCache.ensure(authorId) }
        val path = AuthorAvatarCache.pathFor(authorId)
        if (path != null) {
            LaunchedEffect(path) { AuthorAvatarCache.load(path) }
            val bmp = AuthorAvatarCache.bitmapFor(path)
            if (bmp != null) {
                Box(modifier.size(size).clip(CircleShape)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(size)
                    )
                }
                return
            }
        }
    }
    RoleAvatar(role = role, seed = seed, size = size, modifier = modifier)
}
