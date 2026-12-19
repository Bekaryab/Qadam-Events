package com.bekaryab.qadamevents.ui.events.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * Loads `content://`, `file://`, or `https://` event cover images through
 * Coil's [AsyncImage] (automatic downsampling, memory/disk caching, and safe
 * API 24+ decoding). Renders [fallback] underneath while loading or if
 * [uriString] is null/fails to decode.
 */
@Composable
fun EventCoverImage(
    uriString: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current
    var loadFailed by remember(uriString) { mutableStateOf(false) }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (uriString.isNullOrBlank() || loadFailed) {
            fallback()
        }
        if (!uriString.isNullOrBlank() && !loadFailed) {
            AsyncImage(
                model = remember(uriString, context) {
                    ImageRequest.Builder(context)
                        .data(uriString)
                        .crossfade(true)
                        .build()
                },
                contentDescription = contentDescription,
                contentScale = contentScale,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
