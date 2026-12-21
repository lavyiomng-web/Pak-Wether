package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.MausamDatabase
import com.example.data.repository.WeatherRepository
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.ui.screens.AiAdvisorScreen
import com.example.ui.screens.AirQualityScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CitiesScreen
import com.example.ui.screens.ForecastScreen
import com.example.ui.screens.PreferencesSheet
import com.example.ui.theme.CrescentAmber
import com.example.ui.theme.DeepSkySurface
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.IvoryPrimary
import com.example.ui.theme.MausamTheme
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.NightCanvas
import com.example.ui.viewmodel.AiAdvisorViewModel
import com.example.ui.viewmodel.ForecastUiState
import com.example.ui.viewmodel.MausamTab
import com.example.ui.viewmodel.WeatherViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            MausamTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            MausamApp(
                currentUserId = uid,
                userDisplayName = user.displayName,
                userEmail = user.email
            )
        }
    }
}

private data class NavItem(
    val tab: MausamTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mausamNavItems = listOf(
    NavItem(
        tab = MausamTab.FORECAST,
        labelRes = R.string.tab_forecast,
        selectedIcon = Icons.Rounded.WbSunny,
        unselectedIcon = Icons.Outlined.WbSunny,
        testTag = "nav_forecast"
    ),
    NavItem(
        tab = MausamTab.CITIES,
        labelRes = R.string.tab_cities,
        selectedIcon = Icons.Rounded.LocationCity,
        unselectedIcon = Icons.Outlined.LocationCity,
        testTag = "nav_cities"
    ),
    NavItem(
        tab = MausamTab.AIR_AND_TIPS,
        labelRes = R.string.tab_air,
        selectedIcon = Icons.Rounded.Air,
        unselectedIcon = Icons.Outlined.Air,
        testTag = "nav_air"
    ),
    NavItem(
        tab = MausamTab.ADVISOR,
        labelRes = R.string.tab_advisor,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_advisor"
    )
)

@Composable
private fun MausamApp(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: WeatherViewModel = viewModel(
        key = "weather_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val localRepo = WeatherRepository(MausamDatabase.getInstance(appContext).mausamDao())
                val cloudRepo = CloudSyncRepository(appContext)
                WeatherViewModel(
                    userId = currentUserId,
                    repository = localRepo,
                    cloudRepository = cloudRepo
                )
            }
        }
    )
    val advisorViewModel: AiAdvisorViewModel = viewModel(key = "advisor_$currentUserId")

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val advisorState by advisorViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(state.selectedCity.id) {
        advisorViewModel.resetBriefingIfCityChanged(state.selectedCity.id)
    }

    val permissionDeniedMsg = stringResource(R.string.location_permission_denied)
    val locationUnavailableMsg = stringResource(R.string.location_unavailable)

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val location = getBestLastKnownLocation(context)
            if (location != null) {
                viewModel.selectCityByCoordinates(location.latitude, location.longitude)
            } else {
                viewModel.emitMessage(locationUnavailableMsg)
            }
        } else {
            viewModel.emitMessage(permissionDeniedMsg)
        }
    }

    val onRequestLocation: () -> Unit = {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            val location = getBestLastKnownLocation(context)
            if (location != null) {
                viewModel.selectCityByCoordinates(location.latitude, location.longitude)
            } else {
                viewModel.emitMessage(locationUnavailableMsg)
            }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    // Back gesture returns from secondary tabs to Forecast home
    BackHandler(enabled = state.activeTab != MausamTab.FORECAST) {
        viewModel.selectTab(MausamTab.FORECAST)
    }

    val activeWeather = (state.forecastState as? ForecastUiState.Success)?.weather

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(NightCanvas)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = NightCanvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = DeepSkySurface.copy(alpha = 0.94f),
                        contentColor = IvoryPrimary,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        mausamNavItems.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CrescentAmber,
                                    selectedTextColor = CrescentAmber,
                                    indicatorColor = ElevatedGlass,
                                    unselectedIconColor = MistSecondary,
                                    unselectedTextColor = MistSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = DeepSkySurface.copy(alpha = 0.96f),
                        contentColor = IvoryPrimary,
                        modifier = Modifier
                            .fillMaxHeight()
                            .safeDrawingPadding()
                    ) {
                        mausamNavItems.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CrescentAmber,
                                    selectedTextColor = CrescentAmber,
                                    indicatorColor = ElevatedGlass,
                                    unselectedIconColor = MistSecondary,
                                    unselectedTextColor = MistSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(
                        targetState = state.activeTab,
                        animationSpec = tween(220),
                        label = "tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            MausamTab.FORECAST -> ForecastScreen(
                                selectedCity = state.selectedCity,
                                forecastState = state.forecastState,
                                isRefreshing = state.isRefreshing,
                                isPinned = state.isSelectedCityPinned,
                                tempUnit = state.preferences.temperatureUnit,
                                windUnit = state.preferences.windUnit,
                                onRefresh = { viewModel.refreshCurrentAndAll() },
                                onOpenCities = { viewModel.selectTab(MausamTab.CITIES) },
                                onOpenAirTab = { viewModel.selectTab(MausamTab.AIR_AND_TIPS) },
                                onOpenAdvisor = { viewModel.selectTab(MausamTab.ADVISOR) },
                                onTogglePin = { viewModel.togglePin(state.selectedCity) },
                                onRequestLocation = onRequestLocation,
                                onOpenPreferences = { viewModel.setPreferencesSheetVisible(true) }
                            )

                            MausamTab.CITIES -> CitiesScreen(
                                selectedCityId = state.selectedCity.id,
                                summaries = state.citySummaries,
                                pinnedCityIds = state.pinnedCityIds,
                                selectedProvinceFilter = state.selectedProvinceFilter,
                                searchQuery = state.searchQuery,
                                searchResults = state.searchResults,
                                isSearching = state.isSearching,
                                isBatchLoading = state.isBatchLoading,
                                tempUnit = state.preferences.temperatureUnit,
                                onSelectFilter = { viewModel.setProvinceFilter(it) },
                                onSearchQueryChanged = { viewModel.onSearchQueryChanged(it) },
                                onClearSearch = { viewModel.clearSearch() },
                                onSelectCity = { viewModel.selectCity(it, switchToForecast = true) },
                                onTogglePin = { viewModel.togglePin(it) },
                                onRequestLocation = onRequestLocation,
                                onRefreshAll = { viewModel.refreshAllCities() }
                            )

                            MausamTab.AIR_AND_TIPS -> AirQualityScreen(
                                selectedCity = state.selectedCity,
                                forecastState = state.forecastState,
                                summaries = state.citySummaries,
                                isRefreshing = state.isRefreshing,
                                onRefresh = { viewModel.refreshCurrentAndAll() },
                                onSelectCity = { viewModel.selectCity(it, switchToForecast = false) }
                            )

                            MausamTab.ADVISOR -> AiAdvisorScreen(
                                selectedCity = state.selectedCity,
                                activeWeather = activeWeather,
                                summaries = state.citySummaries,
                                tempUnit = state.preferences.temperatureUnit,
                                windUnit = state.preferences.windUnit,
                                advisorState = advisorState,
                                onGenerateBriefing = { weather ->
                                    advisorViewModel.generateBriefing(
                                        weather = weather,
                                        tempUnit = state.preferences.temperatureUnit,
                                        windUnit = state.preferences.windUnit
                                    )
                                },
                                onDraftChanged = { advisorViewModel.onDraftChanged(it) },
                                onSendMessage = { message ->
                                    advisorViewModel.sendMessage(
                                        text = message,
                                        weather = activeWeather,
                                        summaries = state.citySummaries,
                                        tempUnit = state.preferences.temperatureUnit,
                                        windUnit = state.preferences.windUnit
                                    )
                                },
                                onClearChat = { advisorViewModel.clearChat() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showPreferencesSheet) {
        PreferencesSheet(
            userDisplayName = userDisplayName,
            userEmail = userEmail,
            temperatureUnit = state.preferences.temperatureUnit,
            windUnit = state.preferences.windUnit,
            onSelectTemperatureUnit = { viewModel.setTemperatureUnit(it) },
            onSelectWindUnit = { viewModel.setWindUnit(it) },
            onSignOut = {
                signOutUser(
                    credentialManager = credentialManager,
                    scope = scope
                )
            },
            onDismiss = { viewModel.setPreferencesSheetVisible(false) }
        )
    }
}

@SuppressLint("MissingPermission")
private fun getBestLastKnownLocation(context: Context): Location? {
    return try {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    } catch (_: Exception) {
        null
    }
}
