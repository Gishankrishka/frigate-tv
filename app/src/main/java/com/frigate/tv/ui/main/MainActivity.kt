package com.frigate.tv.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Card
import com.frigate.tv.R
import com.frigate.tv.data.model.Camera
import com.frigate.tv.data.model.Event
import com.frigate.tv.data.repository.CameraRepository
import com.frigate.tv.data.repository.EventRepository
import com.frigate.tv.ui.components.CameraCard
import com.frigate.tv.ui.components.EventCard
import com.frigate.tv.ui.components.LoadingOverlay
import com.frigate.tv.ui.player.PlayerActivity
import com.frigate.tv.ui.settings.SettingsActivity
import com.frigate.tv.ui.theme.FrigateTVTheme
import com.frigate.tv.util.AppLogger
import dagger.hilt.android.AndroidEntryPoint
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.schedulers.Schedulers
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var cameraRepository: CameraRepository

    @Inject
    lateinit var eventRepository: EventRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FrigateTVTheme {
                MainScreen(
                    cameraRepository = cameraRepository,
                    eventRepository = eventRepository,
                    onCameraClick = { camera ->
                        val intent = Intent(this, PlayerActivity::class.java).apply {
                            putExtra("camera_name", camera.name)
                            putExtra("camera_stream_url", cameraRepository.getHlsUrl(camera.name))
                            putExtra("is_live", true)
                        }
                        startActivity(intent)
                    },
                    onEventClick = { event ->
                        val intent = Intent(this, PlayerActivity::class.java).apply {
                            putExtra("event_id", event.id)
                            putExtra("camera_name", event.camera)
                            putExtra("is_live", false)
                        }
                        startActivity(intent)
                    },
                    onSettingsClick = {
                        startActivity(Intent(this, SettingsActivity::class.java))
                    }
                )
            }
        }
    }
}

@Composable
fun MainScreen(
    cameraRepository: CameraRepository,
    eventRepository: EventRepository,
    onCameraClick: (Camera) -> Unit,
    onEventClick: (Event) -> Unit,
    onSettingsClick: () -> Unit
) {
    var cameras by remember { mutableStateOf<List<Camera>>(emptyList()) }
    var events by remember { mutableStateOf<List<Event>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableStateOf(0) }
    var refreshKey by remember { mutableStateOf(0) }

    val disposables = remember { CompositeDisposable() }
    DisposableEffect(Unit) {
        onDispose { disposables.clear() }
    }

    LaunchedEffect(refreshKey) {
        isLoading = true
        error = null
        disposables.add(
            cameraRepository.getCameras()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                    { loaded -> cameras = loaded },
                    { err ->
                        error = err.message
                        AppLogger.e("MainScreen", "Failed to load cameras", err)
                    }
                )
        )
        disposables.add(
            eventRepository.getEvents(limit = 20)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                    { loaded ->
                        events = loaded
                        isLoading = false
                    },
                    { err ->
                        error = err.message
                        isLoading = false
                        AppLogger.e("MainScreen", "Failed to load events", err)
                    }
                )
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { refreshKey++ }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.refresh)
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.settings)
                        )
                    }
                }
            }

            // Tab row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TabItem(
                    text = stringResource(R.string.tab_live),
                    icon = Icons.Default.LiveTv,
                    isSelected = selectedTab == 0,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 0 }
                )
                TabItem(
                    text = stringResource(R.string.tab_events),
                    icon = Icons.Default.History,
                    isSelected = selectedTab == 1,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 1 }
                )
                TabItem(
                    text = stringResource(R.string.tab_search),
                    icon = Icons.Default.Search,
                    isSelected = selectedTab == 2,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 2 }
                )
            }

            // Content
            Box(modifier = Modifier.fillMaxSize()) {
                when (selectedTab) {
                    0 -> LiveTab(
                        cameras = cameras,
                        onCameraClick = onCameraClick
                    )
                    1 -> EventsTab(
                        events = events,
                        eventRepository = eventRepository,
                        onEventClick = onEventClick
                    )
                    2 -> SearchTab(
                        eventRepository = eventRepository,
                        onEventClick = onEventClick
                    )
                }

                if (error != null && cameras.isEmpty() && events.isEmpty()) {
                    EmptyState(
                        icon = Icons.Default.Videocam,
                        title = stringResource(R.string.error_loading),
                        message = error ?: stringResource(R.string.error_unknown)
                    )
                }

                if (isLoading) {
                    LoadingOverlay()
                }
            }
        }
    }
}

@Composable
fun TabItem(
    text: String,
    icon: ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = modifier.height(64.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) colors.primary else colors.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                fontSize = 18.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) colors.onSurface else colors.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LiveTab(
    cameras: List<Camera>,
    onCameraClick: (Camera) -> Unit
) {
    if (cameras.isEmpty()) {
        EmptyState(
            icon = Icons.Default.Videocam,
            title = stringResource(R.string.no_cameras),
            message = stringResource(R.string.no_cameras_message)
        )
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = rememberLazyGridState(),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            items(cameras, key = { it.name }) { camera ->
                CameraCard(
                    camera = camera,
                    onClick = { onCameraClick(camera) }
                )
            }
        }
    }
}

@Composable
fun EventsTab(
    events: List<Event>,
    eventRepository: EventRepository,
    onEventClick: (Event) -> Unit
) {
    if (events.isEmpty()) {
        EmptyState(
            icon = Icons.Default.History,
            title = stringResource(R.string.no_events),
            message = stringResource(R.string.no_events_message)
        )
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            state = rememberLazyGridState(),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(events, key = { it.id }) { event ->
                EventCard(
                    event = event,
                    eventRepository = eventRepository,
                    onClick = { onEventClick(event) }
                )
            }
        }
    }
}

@Composable
fun SearchTab(
    eventRepository: EventRepository,
    onEventClick: (Event) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Event>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }

    val disposables = remember { CompositeDisposable() }
    DisposableEffect(Unit) {
        onDispose { disposables.clear() }
    }

    fun runSearch() {
        val term = query.trim()
        if (term.isEmpty()) return
        isSearching = true
        disposables.add(
            eventRepository.getEvents(label = term, limit = 50)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                    { loaded ->
                        results = loaded
                        isSearching = false
                        hasSearched = true
                    },
                    { err ->
                        results = emptyList()
                        isSearching = false
                        hasSearched = true
                        AppLogger.e("SearchTab", "Search failed", err)
                    }
                )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.search_hint)) },
                modifier = Modifier.width(700.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runSearch() })
            )
            IconButton(onClick = { runSearch() }) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = stringResource(R.string.tab_search)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        when {
            isSearching -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingOverlay(message = stringResource(R.string.testing))
                }
            }

            hasSearched && results.isNotEmpty() -> {
                Text(
                    text = stringResource(R.string.search_results, results.size),
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    state = rememberLazyGridState(),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(results, key = { it.id }) { event ->
                        EventCard(
                            event = event,
                            eventRepository = eventRepository,
                            onClick = { onEventClick(event) }
                        )
                    }
                }
            }

            hasSearched -> {
                EmptyState(
                    icon = Icons.Default.Search,
                    title = stringResource(R.string.no_search_results),
                    message = stringResource(R.string.no_search_results_message)
                )
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(96.dp)
            )
            Text(
                text = title,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = message,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}