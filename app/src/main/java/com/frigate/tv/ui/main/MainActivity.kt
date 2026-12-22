package com.frigate.tv.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.grid.TvLazyGrid
import androidx.tv.foundation.lazy.grid.TvLazyGridDsl
import androidx.tv.foundation.lazy.grid.TvLazyGridItemProvider
import androidx.tv.foundation.lazy.grid.TvLazyGridScope
import androidx.tv.foundation.lazy.grid.items
import androidx.tv.foundation.lazy.grid.rememberTvLazyGridState
import androidx.tv.material3.carousel.Carousel
import androidx.tv.material3.carousel.CarouselItem
import androidx.tv.material3.carousel.CarouselState
import androidx.tv.material3.carousel.rememberCarouselState
import com.frigate.tv.data.model.Camera
import com.frigate.tv.data.model.Event
import com.frigate.tv.data.repository.CameraRepository
import com.frigate.tv.data.repository.EventRepository
import com.frigate.tv.data.repository.ServerRepository
import com.frigate.tv.di.HiltEntryPoints
import com.frigate.tv.ui.theme.FrigateTVTheme
import com.frigate.tv.ui.components.CameraCard
import com.frigate.tv.ui.components.EventCard
import com.frigate.tv.ui.components.LoadingOverlay
import com.frigate.tv.ui.player.PlayerActivity
import com.frigate.tv.ui.settings.SettingsActivity
import com.frigate.tv.util.AppLogger
import dagger.hilt.android.AndroidEntryPoint
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.schedulers.Schedulers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var cameraRepository: CameraRepository

    @Inject
    lateinit var eventRepository: EventRepository

    @Inject
    lateinit var serverRepository: ServerRepository

    private val disposables = CompositeDisposable()
    private val uiScope = CoroutineScope(Dispatchers.Main)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FrigateTVTheme {
                MainScreen(
                    cameraRepository = cameraRepository,
                    eventRepository = eventRepository,
                    serverRepository = serverRepository,
                    onCameraClick = { camera ->
                        val intent = Intent(this, PlayerActivity::class.java).apply {
                            putExtra("camera_name", camera.name)
                            putExtra("camera_stream_url", camera.hlsUrl)
                        }
                        startActivity(intent)
                    },
                    onEventClick = { event ->
                        val intent = Intent(this, PlayerActivity::class.java).apply {
                            putExtra("event_id", event.id)
                            putExtra("camera_name", event.camera)
                        }
                        startActivity(intent)
                    },
                    onSettingsClick = {
                        startActivity(Intent(this, SettingsActivity::class.java))
                    }
                )
            }
        }

        loadInitialData()
    }

    private fun loadInitialData() {
        // Load cameras
        disposables.add(
            cameraRepository.getCameras()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                    { cameras ->
                        AppLogger.d("MainActivity", "Loaded ${cameras.size} cameras")
                    },
                    { error ->
                        AppLogger.e("MainActivity", "Failed to load cameras", error)
                    }
                )
        )

        // Load recent events
        disposables.add(
            eventRepository.getEvents(limit = 20)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                    { events ->
                        AppLogger.d("MainActivity", "Loaded ${events.size} recent events")
                    },
                    { error ->
                        AppLogger.e("MainActivity", "Failed to load events", error)
                    }
                )
        )

        // Check server health
        disposables.add(
            serverRepository.healthCheck()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                    { isHealthy ->
                        AppLogger.d("MainActivity", "Server health: $isHealthy")
                    },
                    { error ->
                        AppLogger.e("MainActivity", "Server health check failed", error)
                    }
                )
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        disposables.clear()
        uiScope.cancel()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // Handle TV remote keys
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                // Handled by Compose focus system
                super.onKeyDown(keyCode, event)
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }
}

@Composable
fun MainScreen(
    cameraRepository: CameraRepository,
    eventRepository: EventRepository,
    serverRepository: ServerRepository,
    onCameraClick: (Camera) -> Unit,
    onEventClick: (Event) -> Unit,
    onSettingsClick: () -> Unit
) {
    val context = LocalContext.current
    val cameras by cameraRepository.observeCameras().collectAsStateWithLifecycle(initialValue = emptyList())
    val recentEvents by remember { mutableStateOf<List<Event>>(emptyList()) }
    val isLoading by remember { mutableStateOf(true) }
    val selectedTab by remember { mutableStateOf(0) }

    // Load recent events
    androidx.compose.runtime.LaunchedEffect(Unit) {
        eventRepository.getEvents(limit = 20)
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { events ->
                    recentEvents = events
                    isLoading = false
                },
                { error ->
                    AppLogger.e("MainScreen", "Failed to load events", error)
                    isLoading = false
                }
            )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(com.frigate.tv.R.string.app_name),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { /* Refresh */ }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(com.frigate.tv.R.string.refresh)
                                )
                            }
                            IconButton(onClick = onSettingsClick) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = stringResource(com.frigate.tv.R.string.settings)
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            )

            // Tab Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                TabItem(
                    text = stringResource(com.frigate.tv.R.string.tab_live),
                    icon = Icons.Default.LiveTv,
                    isSelected = selectedTab == 0,
                    onClick = { selectedTab = 0 }
                )
                TabItem(
                    text = stringResource(com.frigate.tv.R.string.tab_events),
                    icon = Icons.Default.History,
                    isSelected = selectedTab == 1,
                    onClick = { selectedTab = 1 }
                )
                TabItem(
                    text = stringResource(com.frigate.tv.R.string.tab_search),
                    icon = Icons.Default.Search,
                    isSelected = selectedTab == 2,
                    onClick = { selectedTab = 2 }
                )
            }

            // Content
            androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                when (selectedTab) {
                    0 -> LiveTab(cameras = cameras, onCameraClick = onCameraClick, isLoading = isLoading)
                    1 -> EventsTab(events = recentEvents, onEventClick = onEventClick, isLoading = isLoading)
                    2 -> SearchTab(eventRepository = eventRepository, onEventClick = onEventClick)
                    else -> LiveTab(cameras = cameras, onCameraClick = onCameraClick, isLoading = isLoading)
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
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .weight(1f),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) colors.primaryContainer else colors.surfaceContainer,
            contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface
        ),
        shape = MaterialTheme.shapes.medium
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
                tint = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                fontSize = 18.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LiveTab(
    cameras: List<Camera>,
    onCameraClick: (Camera) -> Unit,
    isLoading: Boolean
) {
    if (cameras.isEmpty()) {
        EmptyState(
            icon = Icons.Default.Videocam,
            title = stringResource(com.frigate.tv.R.string.no_cameras),
            message = stringResource(com.frigate.tv.R.string.no_cameras_message)
        )
    } else {
        val gridState = rememberTvLazyGridState()

        TvLazyGrid(
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            cellsFixed = 3,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            items(cameras) { camera ->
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
    onEventClick: (Event) -> Unit,
    isLoading: Boolean
) {
    if (events.isEmpty()) {
        EmptyState(
            icon = Icons.Default.History,
            title = stringResource(com.frigate.tv.R.string.no_events),
            message = stringResource(com.frigate.tv.R.string.no_events_message)
        )
    } else {
        val gridState = rememberTvLazyGridState()

        TvLazyGrid(
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            cellsFixed = 4,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            items(events) { event ->
                EventCard(
                    event = event,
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
    val query by remember { mutableStateOf("") }
    val searchResults by remember { mutableStateOf<List<Event>>(emptyList()) }
    val isSearching by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(48.dp))

        // Search input (TV on-screen keyboard)
        androidx.tv.material3.TextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(com.frigate.tv.R.string.search_hint)) },
            modifier = Modifier
                .width(800.dp)
                .padding(horizontal = 48.dp),
            singleLine = true
        )

        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(24.dp))

        if (isSearching) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        } else if (searchResults.isNotEmpty()) {
            Text(
                text = stringResource(com.frigate.tv.R.string.search_results, searchResults.size),
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))

            val gridState = rememberTvLazyGridState()
            TvLazyGrid(
                state = gridState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 48.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                cellsFixed = 4
            ) {
                items(searchResults) { event ->
                    EventCard(event = event, onClick = { onEventClick(event) })
                }
            }
        } else if (query.isNotBlank()) {
            EmptyState(
                icon = Icons.Default.Search,
                title = stringResource(com.frigate.tv.R.string.no_search_results),
                message = stringResource(com.frigate.tv.R.string.no_search_results_message)
            )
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