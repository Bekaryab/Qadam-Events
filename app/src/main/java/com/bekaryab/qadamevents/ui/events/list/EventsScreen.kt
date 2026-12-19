package com.bekaryab.qadamevents.ui.events.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bekaryab.qadamevents.R
import com.bekaryab.qadamevents.domain.model.Event
import com.bekaryab.qadamevents.ui.events.create.EventCategories
import com.bekaryab.qadamevents.ui.theme.AlumniSansSc
import com.bekaryab.qadamevents.ui.theme.QadamBackground
import com.bekaryab.qadamevents.ui.theme.QadamBorder
import com.bekaryab.qadamevents.ui.theme.QadamMutedText
import com.bekaryab.qadamevents.ui.theme.QadamNavy
import com.bekaryab.qadamevents.ui.theme.QadamPurple

private val EventsBackground = QadamBackground
private val EventsNavy = QadamNavy
private val EventsMuted = QadamMutedText
private val EventsBorder = QadamBorder
private val EventsPurple = QadamPurple

/**
 * Stateless Events screen that renders community posts: renders [uiState] and
 * emits user actions through callbacks. Never touches a ViewModel, repository,
 * or use case, and performs no filtering itself. The sealed state renders
 * exactly one branch: Loading, Error, or Success (with an empty fallback).
 */
@Composable
fun EventsScreen(
    uiState: EventsUiState,
    searchQuery: String,
    selectedCategory: String?,
    favoriteEventIds: Set<String>,
    onSearchQueryChanged: (String) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onFavoriteClick: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EventsBackground)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Community Posts",
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Black,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            color = EventsNavy,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "Search posts",
                    fontFamily = AlumniSansSc,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = EventsMuted
                )
            },
            textStyle = LocalTextStyle.current.copy(
                fontFamily = AlumniSansSc,
                fontSize = 16.sp,
                lineHeight = 22.sp
            ),
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.tab_explore_search),
                    contentDescription = null,
                    tint = EventsMuted,
                    modifier = Modifier.size(22.dp)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = EventsPurple,
                unfocusedBorderColor = EventsBorder
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "all") {
                CategoryChip(
                    label = "All",
                    selected = selectedCategory == null,
                    onClick = { onCategorySelected(null) }
                )
            }
            items(EventCategories, key = { it }) { category ->
                CategoryChip(
                    label = category,
                    selected = selectedCategory == category,
                    onClick = { onCategorySelected(category) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (uiState) {
                EventsUiState.Loading -> LoadingContent()

                is EventsUiState.Error -> ErrorContent(
                    message = uiState.message,
                    onRetry = onRetry
                )

                is EventsUiState.Success -> if (uiState.events.isEmpty()) {
                    EmptyContent()
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom =8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.events, key = { it.id }) { event ->
                            EventRow(
                                event = event,
                                isFavorite = event.id in favoriteEventIds,
                                onFavoriteClick = { onFavoriteClick(event.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) EventsPurple else Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            color = if (selected) Color.White else EventsNavy,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun EventRow(
    event: Event,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.title,
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                color = EventsNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${event.category} · ${event.location}",
                fontFamily = AlumniSansSc,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = EventsMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
            onClick = onFavoriteClick,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painter = painterResource(
                    id = if (isFavorite) R.drawable.ic_heart
                    else R.drawable.ic_heart_outline
                ),
                contentDescription = if (isFavorite) "Remove from favorites"
                else "Add to favorites",
                tint = if (isFavorite) EventsPurple else EventsMuted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = message,
            fontFamily = AlumniSansSc,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = EventsPurple)
        ) {
            Text(
                text = "Retry",
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun EmptyContent() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_schedule),
            contentDescription = null,
            tint = EventsMuted,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "No posts found",
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            color = EventsMuted,
            textAlign = TextAlign.Center
        )
    }
}

private fun previewEvents() = listOf(
    Event(
        id = "preview-1",
        title = "Example post title",
        location = "Online · User #121",
        time = "305 views · 192 likes",
        dateBadge = "POST",
        description = "Example post content",
        category = "History"
    ),
    Event(
        id = "preview-2",
        title = "Community update",
        location = "Online · User #84",
        time = "88 views · 12 likes",
        dateBadge = "POST",
        description = "A short community post",
        category = "Fiction"
    )
)

@Preview(showBackground = true)
@Composable
private fun EventsLoadingPreview() {
    MaterialTheme {
        EventsScreen(
            uiState = EventsUiState.Loading,
            searchQuery = "",
            selectedCategory = null,
            favoriteEventIds = emptySet(),
            onSearchQueryChanged = {},
            onCategorySelected = {},
            onFavoriteClick = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EventsContentPreview() {
    MaterialTheme {
        EventsScreen(
            uiState = EventsUiState.Success(previewEvents()),
            searchQuery = "hack",
            selectedCategory = null,
            favoriteEventIds = setOf("preview-1"),
            onSearchQueryChanged = {},
            onCategorySelected = {},
            onFavoriteClick = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EventsEmptyPreview() {
    MaterialTheme {
        EventsScreen(
            uiState = EventsUiState.Success(emptyList()),
            searchQuery = "",
            selectedCategory = null,
            favoriteEventIds = emptySet(),
            onSearchQueryChanged = {},
            onCategorySelected = {},
            onFavoriteClick = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EventsErrorPreview() {
    MaterialTheme {
        EventsScreen(
            uiState = EventsUiState.Error("Couldn't load events. Try again."),
            searchQuery = "",
            selectedCategory = null,
            favoriteEventIds = emptySet(),
            onSearchQueryChanged = {},
            onCategorySelected = {},
            onFavoriteClick = {},
            onRetry = {}
        )
    }
}
