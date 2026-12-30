package com.quinielazero.app.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.quinielazero.app.R
import com.quinielazero.app.core.model.EstrategiaSeleccion
import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.NumeroConStats
import com.quinielazero.app.core.model.ThemeMode
import com.quinielazero.app.core.model.TurnoSorteo
import com.quinielazero.app.core.model.VentanaAnalisis
import com.quinielazero.app.core.model.formatFechaAr
import com.quinielazero.app.core.model.formatFechaCortaAr
import com.quinielazero.app.core.model.horaOficial
import com.quinielazero.app.core.model.turnosOficiales
import com.quinielazero.app.ui.MainUiState
import com.quinielazero.app.ui.QuinielaViewModel
import com.quinielazero.app.ui.components.DrawNumberCircle
import com.quinielazero.app.ui.components.EvolutionChart
import com.quinielazero.app.ui.components.GlassCard
import com.quinielazero.app.ui.components.GoldNumberPill
import com.quinielazero.app.ui.components.LuckyBannerCard
import com.quinielazero.app.ui.components.ResponsibleGamingFooter
import com.quinielazero.app.ui.components.TempNumberBadge
import com.quinielazero.app.ui.components.TicketBallBadge
import com.quinielazero.app.ui.components.VerificationBadge
import com.quinielazero.app.ui.theme.AlertRed
import com.quinielazero.app.ui.theme.CyanNeon
import com.quinielazero.app.ui.theme.EmeraldNeon
import com.quinielazero.app.ui.theme.GoldBright
import com.quinielazero.app.ui.theme.HotCoral
import com.quinielazero.app.ui.theme.IvoryBg
import com.quinielazero.app.ui.theme.NumericCellStyle
import com.quinielazero.app.ui.theme.NumericDisplayStyle
import com.quinielazero.app.ui.theme.ObsidianBg
import com.quinielazero.app.ui.theme.PendingAmber
import com.quinielazero.app.ui.theme.VerifiedGreen
import com.quinielazero.app.ui.components.QuinielaCalendarCard
import com.quinielazero.app.ui.components.TicketScannerDialog
import com.quinielazero.app.v12.ui.screens.OracleV12SuiteScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

enum class AppTab(
    val label: String,
    val fullTitle: String,
    val description: String,
    val icon: ImageVector
) {
    ESTIMACIONES("Inicio", "Quinielas y Plus", "Números para jugar y resultados al día", Icons.Outlined.AutoGraph),
    ORACULO("Oráculo", "Oráculo Estadístico", "Métodos cruzados, 5 loterías y ensemble", Icons.Outlined.Explore),
    PLUS("Q. Plus", "Quiniela Plus", "Resultados automáticos, jugadas y sugeridos", Icons.Outlined.StarOutline),
    HISTORIAL("Historial", "Historial Oficial", "Extractos de las 5 quinielas", Icons.Outlined.History),
    SIGNIFICADOS("Sueños", "Números y Sueños", "Tabla tradicional del 00 al 99", Icons.Outlined.MenuBook),
    JUGADAS("Jugadas", "Mis Boletas", "Control cifrado y presupuesto", Icons.Outlined.ConfirmationNumber),
    AJUSTES("Ajustes", "Fuentes y Ajustes", "Tema, feriados y alertas", Icons.Outlined.Settings);

    companion object {
        val bottomNavTabs = listOf(ESTIMACIONES, ORACULO, PLUS, HISTORIAL, JUGADAS)
    }
}

@Composable
private fun appChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
    labelColor = MaterialTheme.colorScheme.onSurface,
    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
    selectedLabelColor = MaterialTheme.colorScheme.primary
)

@Composable
private fun appTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    cursorColor = MaterialTheme.colorScheme.primary
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuinielaZeroRoot(
    state: MainUiState,
    viewModel: QuinielaViewModel,
    onRequestNotificationPermission: () -> Unit
) {
    var showSplash by remember { mutableStateOf(true) }
    var currentTab by remember { mutableStateOf(AppTab.ESTIMACIONES) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val isDarkActive = when (state.config.themeMode) {
        ThemeMode.AUTO -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    LaunchedEffect(Unit) {
        delay(850)
        showSplash = false
    }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeToast()
        }
    }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.app_wallpaper_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDarkActive) Color(0xFF03100A).copy(alpha = 0.22f)
                        else IvoryBg.copy(alpha = 0.80f)
                    )
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isTablet = maxWidth >= 600.dp

                if (isTablet) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            header = {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_clover_circuit),
                                    contentDescription = "Logo Quiniela-Zero",
                                    modifier = Modifier.padding(top = 12.dp).size(46.dp).clip(CircleShape)
                                )
                            }
                        ) {
                            AppTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1, softWrap = false) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    )
                                )
                            }
                        }
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onBackground
                        ) { pad ->
                            TabContent(
                                tab = currentTab,
                                state = state,
                                viewModel = viewModel,
                                isTablet = true,
                                snackbarHostState = snackbarHostState,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onNavigateToTab = { currentTab = it },
                                modifier = Modifier.padding(pad)
                            )
                        }
                    }
                } else {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(
                                drawerContainerColor = MaterialTheme.colorScheme.surface,
                                drawerContentColor = MaterialTheme.colorScheme.onSurface
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_clover_circuit),
                                        contentDescription = "Logo Quiniela-Zero",
                                        modifier = Modifier.size(44.dp).clip(CircleShape)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            "Quiniela-Zero",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            "${state.allDraws.size} sorteos guardados",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))
                                AppTab.entries.forEach { tab ->
                                    NavigationDrawerItem(
                                        selected = currentTab == tab,
                                        onClick = {
                                            currentTab = tab
                                            scope.launch { drawerState.close() }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.fullTitle) },
                                        label = {
                                            Column {
                                                Text(tab.fullTitle, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    tab.description,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        colors = NavigationDrawerItemDefaults.colors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    ) {
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                            topBar = {
                                TopAppBar(
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                        titleContentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    navigationIcon = {
                                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                            Icon(Icons.Outlined.Menu, contentDescription = "Abrir menú")
                                        }
                                    },
                                    title = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Image(
                                                painter = painterResource(id = R.drawable.logo_clover_circuit),
                                                contentDescription = null,
                                                modifier = Modifier.size(30.dp).clip(CircleShape)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Quiniela-Zero",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = currentTab.fullTitle,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = { viewModel.refreshFromSources(includeDirectScrape = true, manual = true) },
                                            enabled = !state.isSyncing
                                        ) {
                                            Icon(
                                                Icons.Outlined.Refresh,
                                                contentDescription = "Actualizar resultados",
                                                tint = if (state.isSyncing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        IconButton(onClick = { currentTab = AppTab.AJUSTES }) {
                                            Icon(
                                                Icons.Outlined.Settings,
                                                contentDescription = "Fuentes y Ajustes",
                                                tint = if (currentTab == AppTab.AJUSTES) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                )
                            },
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 8.dp
                                ) {
                                    AppTab.bottomNavTabs.forEach { tab ->
                                        NavigationBarItem(
                                            selected = currentTab == tab,
                                            onClick = { currentTab = tab },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            )
                                        )
                                    }
                                }
                            }
                        ) { pad ->
                            TabContent(
                                tab = currentTab,
                                state = state,
                                viewModel = viewModel,
                                isTablet = false,
                                snackbarHostState = snackbarHostState,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onNavigateToTab = { currentTab = it },
                                modifier = Modifier.padding(pad)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(),
                exit = fadeOut(animationSpec = tween(350))
            ) {
                CinematicSplashOverlay()
            }
        }
    }
}

@Composable
private fun CinematicSplashOverlay() {
    var animStarted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animStarted = true }
    val scale by animateFloatAsState(
        targetValue = if (animStarted) 1f else 0.92f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "splashScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (animStarted) 1f else 0.4f,
        animationSpec = tween(650),
        label = "splashAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_clover_bg),
            contentDescription = "Splash Quiniela-Zero",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().scale(scale).alpha(alpha)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Transparent, Color(0xFF020C07).copy(alpha = 0.88f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("QUINIELA-ZERO", style = MaterialTheme.typography.headlineMedium, color = GoldBright)
        }
    }
}

@Composable
private fun TabContent(
    tab: AppTab,
    state: MainUiState,
    viewModel: QuinielaViewModel,
    isTablet: Boolean,
    snackbarHostState: SnackbarHostState,
    onRequestNotificationPermission: () -> Unit,
    onNavigateToTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (tab) {
            AppTab.ESTIMACIONES -> EstimacionesScreen(state, viewModel, isTablet, snackbarHostState, onNavigateToTab)
            AppTab.ORACULO -> OracleV12SuiteScreen(state, viewModel, snackbarHostState, onNavigateToTab)
            AppTab.HISTORIAL -> HistorialScreen(state, viewModel)
            AppTab.PLUS -> QuinielaPlusScreen(state, viewModel)
            AppTab.SIGNIFICADOS -> SignificadosScreen(state, viewModel, isTablet, onNavigateToTab)
            AppTab.JUGADAS -> MisJugadasScreen(state, viewModel)
            AppTab.AJUSTES -> FuentesYAjustesScreen(state, viewModel, onRequestNotificationPermission)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EstimacionesScreen(
    state: MainUiState,
    viewModel: QuinielaViewModel,
    isTablet: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigateToTab: (AppTab) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val est = state.estadistica
    var showTechnical by remember { mutableStateOf(false) }

    val latestDrawForJur = remember(state.allDraws, state.selectedJurisdiccion) {
        state.allDraws.firstOrNull { it.loteria == state.selectedJurisdiccion }
    }
    val oppJur = if (state.selectedJurisdiccion == Jurisdiccion.PROVINCIA) Jurisdiccion.CIUDAD else Jurisdiccion.PROVINCIA
    val lastPlus = state.plusModule.historial.firstOrNull()
    val plusSugeridos = state.plusModule.analisis?.combinacionesSugeridas?.firstOrNull()?.numeros.orEmpty()
    val quinielaCalendar by viewModel.quinielaCalendarState.collectAsState()
    val calendarError by viewModel.calendarErrorState.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Clean Minimal Header + Latest Real Result
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = state.selectedJurisdiccion.label,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (latestDrawForJur != null) {
                                "Último: ${formatFechaAr(latestDrawForJur.fechaIso)} · ${latestDrawForJur.turno.label}"
                            } else if (state.allDraws.isNotEmpty()) {
                                "${state.allDraws.size} sorteos cargados"
                            } else {
                                "Sincronizando sorteos..."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (latestDrawForJur != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "CABEZA",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = latestDrawForJur.cabeza,
                                    style = NumericDisplayStyle,
                                    fontSize = 20.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.isSyncing || state.isBootstrapping) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        if (state.offlineMode) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PendingAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PendingAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Sin conexión · usando los ${state.allDraws.size} sorteos guardados.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PendingAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // 1b. Resumen rápido: las 5 quinielas + Quiniela Plus (solo números)
        val quick5 = state.oracleReport?.resumen5Quinielas.orEmpty()
        val oracleErrText = state.oracleError
        if (quick5.isNotEmpty() || plusSugeridos.isNotEmpty() || state.allDraws.isNotEmpty() || oracleErrText != null) {
            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Números para salir",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = { onNavigateToTab(AppTab.ORACULO) }) {
                            Text("Ver Oráculo", fontSize = 12.sp)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (quick5.isEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (oracleErrText == null) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Text(
                                    text = oracleErrText ?: "Calculando sugerencias de las 5 loterías...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (oracleErrText != null) AlertRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                if (oracleErrText != null) {
                                    TextButton(onClick = { viewModel.retryAnalysis() }) {
                                        Text("Reintentar", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                        quick5.forEach { qp ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (qp.jurisdiccion == state.selectedJurisdiccion)
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        else
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    )
                                    .clickable { viewModel.selectJurisdiccion(qp.jurisdiccion) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = qp.jurisdiccion.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (qp.jurisdiccion == state.selectedJurisdiccion) FontWeight.Bold else FontWeight.Medium,
                                    color = if (qp.jurisdiccion == state.selectedJurisdiccion) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = qp.numeros.joinToString("  "),
                                    style = NumericCellStyle,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (plusSugeridos.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f))
                                    .clickable { onNavigateToTab(AppTab.PLUS) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Plus (8)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = plusSugeridos.joinToString(" "),
                                    style = NumericCellStyle,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Simple Controls (clean single card, zero noise)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Jurisdiccion.entries.forEach { jur ->
                        val selected = state.selectedJurisdiccion == jur
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectJurisdiccion(jur) },
                            label = { Text(jur.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1) },
                            colors = appChipColors(),
                            modifier = Modifier.heightIn(min = 42.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VentanaAnalisis.entries.forEach { win ->
                        FilterChip(
                            selected = state.selectedVentana == win,
                            onClick = { viewModel.selectVentana(win) },
                            label = { Text(win.label, maxLines = 1) },
                            colors = appChipColors(),
                            modifier = Modifier.heightIn(min = 38.dp)
                        )
                    }
                    listOf(3, 5).forEach { cnt ->
                        FilterChip(
                            selected = state.config.topCount == cnt,
                            onClick = { viewModel.updateConfig { it.copy(topCount = cnt) } },
                            label = { Text("Top $cnt", maxLines = 1) },
                            colors = appChipColors(),
                            modifier = Modifier.heightIn(min = 38.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EstrategiaSeleccion.entries.forEach { strat ->
                        FilterChip(
                            selected = state.config.estrategia == strat,
                            onClick = { viewModel.updateConfig { it.copy(estrategia = strat) } },
                            label = { Text(strat.label, maxLines = 1) },
                            colors = appChipColors(),
                            modifier = Modifier.heightIn(min = 38.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.config.turnoFiltro == null,
                        onClick = { viewModel.updateConfig { it.copy(turnoFiltro = null) } },
                        label = { Text("Todos turnos", maxLines = 1) },
                        colors = appChipColors(),
                        modifier = Modifier.heightIn(min = 38.dp)
                    )
                    state.selectedJurisdiccion.turnosOficiales().forEach { t ->
                        FilterChip(
                            selected = state.config.turnoFiltro == t,
                            onClick = { viewModel.updateConfig { it.copy(turnoFiltro = t) } },
                            label = { Text("${t.label} ${state.selectedJurisdiccion.horaOficial(t)}", maxLines = 1) },
                            colors = appChipColors(),
                            modifier = Modifier.heightIn(min = 38.dp)
                        )
                    }
                }
            }
        }

        // 2b. Calendario Semana / Mes: SIEMPRE visible (independiente de si "Jugada recomendada" terminó)
        item {
            val calSummary = quinielaCalendar
            val calErrText = calendarError
            if (calSummary != null) {
                QuinielaCalendarCard(
                    summary = calSummary,
                    selectedJurisdiccion = state.selectedJurisdiccion,
                    onSelectLottery = { jur -> viewModel.selectJurisdiccion(jur) }
                )
            } else {
                GlassCard(highlightBorder = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Cabezas acertadas · Calendario",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (calErrText != null) {
                            Text(
                                text = calErrText,
                                style = MaterialTheme.typography.bodySmall,
                                color = AlertRed
                            )
                            OutlinedButton(onClick = { viewModel.retryAnalysis() }) {
                                Text("Reintentar")
                            }
                        } else if (state.allDraws.isEmpty() && !state.isBootstrapping) {
                            Text(
                                text = "Todavía no hay sorteos locales para evaluar la semana o el mes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Calculando cabezas acertadas de las 5 loterías...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. ONE Crystal-Clear "Jugada recomendada" Card (Zero Clutter!)
        val analysisErrText = state.analysisError
        if (est == null) {
            item {
                GlassCard(highlightBorder = true) {
                    when {
                        analysisErrText != null -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "No se pudo calcular la jugada",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AlertRed
                                )
                                Text(
                                    text = analysisErrText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(onClick = { viewModel.retryAnalysis() }) {
                                    Text("Reintentar cálculo")
                                }
                            }
                        }
                        state.allDraws.isEmpty() && !state.isBootstrapping -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Sin sorteos cargados",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tocá actualizar para cargar los sorteos oficiales.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(onClick = { viewModel.refreshFromSources(includeDirectScrape = true, manual = true) }) {
                                    Text("Actualizar ahora")
                                }
                            }
                        }
                        else -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Column {
                                    Text(
                                        "Preparando tus números...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (state.allDraws.isNotEmpty()) {
                                        Text(
                                            "${state.allDraws.size} sorteos listos · analizando ${state.selectedJurisdiccion.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                GlassCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Jugada recomendada",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${est.estrategia.label} · ${est.turnoFiltro?.label ?: "Todos los turnos"} · ${est.totalSorteos} sorteos",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (est.candidatos.isEmpty()) {
                        Text(
                            "Tocá actualizar arriba para cargar sorteos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // Big scannable picks (only once cleanly!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            est.candidatos.forEach { cand ->
                                GoldNumberPill(number = cand.numero, size = 56.dp)
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Cobertura ±1: ${est.coberturaAprox}/100 · ${est.terminacionesUnicas}/${est.candidatos.size} term. · ${est.decenasUnicas}/${est.candidatos.size} dec.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        if (est.cabezaEvaluados > 0) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "A la cabeza (últ. ${est.cabezaEvaluados}): ${est.cabezaAciertos}/${est.cabezaEvaluados} (${String.format(Locale.US, "%.1f%%", est.efectividadCabezaPct)} vs ${String.format(Locale.US, "%.1f%%", est.azarTeoricoCabezaPct)} azar)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (est.cabezaAciertos > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        Spacer(Modifier.height(6.dp))

                        // Simple human-readable meanings (NO raw Z-scores / Puntajes!)
                        est.candidatos.forEachIndexed { idx, cand ->
                            val tagText = when {
                                cand.rachaCaliente -> "En racha"
                                cand.atrasoSorteos >= 10 -> "Atrasado"
                                else -> "Equilibrado"
                            }
                            val tagColor = when {
                                cand.rachaCaliente -> HotCoral
                                cand.atrasoSorteos >= 10 -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cand.numero,
                                    style = NumericDisplayStyle,
                                    fontSize = 22.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(44.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cand.significado.ifEmpty { "Número ${cand.numero}" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${cand.apariciones} salidas · ${cand.atrasoSorteos} sorteos sin salir",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = tagText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tagColor
                                )
                            }
                            if (idx < est.candidatos.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val text = est.candidatos.joinToString(" · ") { it.numero }
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Quiniela-Zero Picks", text))
                                    scope.launch { snackbarHostState.showSnackbar("Copiados: $text") }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copiar")
                            }
                            Button(
                                onClick = {
                                    val combined = (est.candidatos.map { it.numero } + est.numerosCalientes.map { it.numero } + est.numerosFrios.map { it.numero })
                                        .distinct()
                                        .take(8)
                                    viewModel.cargarCombinacionEnControl(combined)
                                    onNavigateToTab(AppTab.PLUS)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = Color(0xFF04110B)
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Text("Enviar a Plus", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // (El calendario Semana / Mes se renderiza siempre fuera del else para que nunca quede oculto)

            // Control real draw-by-draw: ¿acertó LA CABEZA (1° premio)? (No los 20!)
            if (est.ultimosCabeza.isNotEmpty()) {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Control real · A la Cabeza",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Solo 1° premio · sugerencia previa a cada sorteo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${est.cabezaAciertos}/${est.cabezaEvaluados}",
                                style = NumericDisplayStyle,
                                fontSize = 18.sp,
                                color = if (est.cabezaAciertos > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            est.ultimosCabeza.take(10).forEach { chk ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (chk.acertoCabeza) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        )
                                        .border(
                                            1.dp,
                                            if (chk.acertoCabeza) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${formatFechaCortaAr(chk.fechaIso)} · ${chk.turnoLabel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "Jugados: ${chk.pronostico.joinToString(" ")}",
                                            style = NumericCellStyle,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "Salió ${chk.cabezaReal}",
                                            style = NumericCellStyle,
                                            fontWeight = FontWeight.Bold,
                                            color = if (chk.acertoCabeza) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            if (chk.acertoCabeza) "✓ CABEZA" else "No acertó",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (chk.acertoCabeza) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Clean Hot vs Overdue Strip
            if (est.numerosCalientes.isNotEmpty() || est.numerosFrios.isNotEmpty()) {
                item {
                    val hotCard: @Composable () -> Unit = {
                        GlassCard {
                            Text("Calientes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = HotCoral)
                            Text("Más salidas recientes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                est.numerosCalientes.forEach { item ->
                                    TempNumberBadge(
                                        number = item.numero,
                                        subLabel = "${item.apariciones}x",
                                        isHot = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    val coldCard: @Composable () -> Unit = {
                        GlassCard {
                            Text("Atrasados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            Text("Más sorteos sin salir", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                est.numerosFrios.forEach { item ->
                                    TempNumberBadge(
                                        number = item.numero,
                                        subLabel = "${item.atrasoSorteos}s",
                                        isHot = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    if (isTablet) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f)) { hotCard() }
                            Box(Modifier.weight(1f)) { coldCard() }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            hotCard()
                            coldCard()
                        }
                    }
                }
            }

            // 5. Compact Quick Access: Other Lottery + Quiniela Plus (1 clean card!)
            item {
                GlassCard {
                    val opp = state.estadisticaOpuesta
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(oppJur.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = opp?.candidatos?.joinToString(" · ") { it.numero }?.ifEmpty { "--" } ?: "--",
                                style = NumericDisplayStyle,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(onClick = { viewModel.selectJurisdiccion(oppJur) }) {
                            Text("Ver", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lastPlus != null) "Quiniela Plus · Cab. ${lastPlus.numerosPlus.firstOrNull() ?: "--"}" else "Quiniela Plus (8 números)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (plusSugeridos.isNotEmpty()) plusSugeridos.joinToString(" · ") else "Abrir combinación",
                                style = NumericDisplayStyle,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        TextButton(onClick = { onNavigateToTab(AppTab.PLUS) }) {
                            Text("Abrir", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 5b. Compact Oracle & Cross-Data Teaser Card
            state.oracleReport?.let { orac ->
                item {
                    GlassCard(highlightBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Oráculo y Cruce · ${orac.jurisdiccion.label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Consenso: ${orac.consensoPicks.joinToString(" · ")}",
                                    style = NumericDisplayStyle,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Auto-aprendizaje diario · Fixed-Share + Softmax SGD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onNavigateToTab(AppTab.ORACULO) }) {
                                Text("Abrir", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 6. Collapsible Technical Detail (HIDDEN by default — zero clutter!)
            item {
                GlassCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTechnical = !showTechnical }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ver detalle técnico",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (showTechnical) "Tocar para ocultar cálculos" else "Efectividad real, diversidad y gráfica",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (showTechnical) "Ocultar" else "Abrir",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    AnimatedVisibility(visible = showTechnical) {
                        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Evitar repetidos del último sorteo", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = state.config.avoidImmediateRepeat,
                                    onCheckedChange = { checked -> viewModel.updateConfig { it.copy(avoidImmediateRepeat = checked) } }
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("En 20 premios", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(String.format(Locale.US, "%.1f%%", est.efectividadWalkForwardPct), style = NumericDisplayStyle, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                                    Text("Azar: ${String.format(Locale.US, "%.1f%%", est.azarTeoricoEn20Pct)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("A la cabeza", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(String.format(Locale.US, "%.1f%%", est.efectividadCabezaPct), style = NumericDisplayStyle, fontSize = 18.sp, color = MaterialTheme.colorScheme.secondary)
                                    Text("Azar: ${String.format(Locale.US, "%.1f%%", est.azarTeoricoCabezaPct)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Uniformidad", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(String.format(Locale.US, "%.2f b", est.entropiaShannonBits), style = NumericDisplayStyle, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Chi²: ${String.format(Locale.US, "%.1f", est.chiCuadradoTerminaciones)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                text = "Nota transparente: en ${state.allDraws.size} sorteos reales de las 5 loterías la correlación entre años es casi nula. Ningún sistema predice sorteos independientes; el motor quita ruido, permite filtrar por turno oficial y maximiza la cobertura ±1 sin choques.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (est.evolucionTop.size >= 2) {
                                EvolutionChart(
                                    points = est.evolucionTop,
                                    leadNumber = est.candidatos.firstOrNull()?.numero ?: "--"
                                )
                            }
                        }
                    }
                }
            }
        }

        item { ResponsibleGamingFooter() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistorialScreen(
    state: MainUiState,
    viewModel: QuinielaViewModel
) {
    var filterJur by remember { mutableStateOf<Jurisdiccion?>(null) }
    var filterTurno by remember { mutableStateOf<TurnoSorteo?>(null) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(state.allDraws, filterJur, filterTurno, query) {
        state.allDraws
            .asSequence()
            .filter { filterJur == null || it.loteria == filterJur }
            .filter { filterTurno == null || it.turno == filterTurno }
            .filter { drawItem ->
                val clean = query.trim()
                clean.isEmpty() || formatFechaAr(drawItem.fechaIso).contains(clean) || drawItem.fechaIso.contains(clean) || drawItem.numeros.any { n -> n.contains(clean) }
            }
            .take(120)
            .toList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LuckyBannerCard(
                drawableRes = R.drawable.banner_dreams_clover,
                title = "Historial Oficial",
                subtitle = "${state.allDraws.size} sorteos guardados · 5 loterías + Plus",
                height = 110.dp
            )
        }
        item {
            Text("Historial (${state.allDraws.size} sorteos)", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Buscar fecha (DD/MM/AAAA) o número") },
                singleLine = true,
                colors = appTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = filterJur == null, onClick = { filterJur = null }, label = { Text("Todas", maxLines = 1) }, colors = appChipColors(), modifier = Modifier.heightIn(min = 44.dp))
                Jurisdiccion.entries.forEach { j ->
                    FilterChip(
                        selected = filterJur == j,
                        onClick = {
                            filterJur = j
                            if (filterTurno != null && filterTurno !in j.turnosOficiales()) {
                                filterTurno = null
                            }
                        },
                        label = { Text(j.label, maxLines = 1) },
                        colors = appChipColors(),
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                }
                val availableFilterTurnos = filterJur?.turnosOficiales() ?: TurnoSorteo.entries.toList()
                availableFilterTurnos.forEach { t ->
                    FilterChip(
                        selected = filterTurno == t,
                        onClick = { filterTurno = if (filterTurno == t) null else t },
                        label = { Text(t.label, maxLines = 1) },
                        colors = appChipColors(),
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { viewModel.exportCsv() }, modifier = Modifier.heightIn(min = 44.dp)) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Exportar CSV")
                }
                OutlinedButton(onClick = { viewModel.exportPdf() }, modifier = Modifier.heightIn(min = 44.dp)) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Exportar PDF")
                }
            }
        }

        items(filtered, key = { "${it.loteria.dbValue}_${it.fechaIso}_${it.turno.dbValue}" }) { draw ->
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("${draw.loteria.label} · ${draw.turno.label}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(formatFechaAr(draw.fechaIso), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    VerificationBadge(draw.estado)
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    draw.numeros.chunked(4).forEachIndexed { rIdx, rowNums ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowNums.forEachIndexed { cIdx, n ->
                                val pos = rIdx * 4 + cIdx + 1
                                DrawNumberCircle(
                                    position = pos,
                                    number = n,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuinielaPlusScreen(
    state: MainUiState,
    viewModel: QuinielaViewModel
) {
    QuinielaPlus(state = state, viewModel = viewModel)
}

@Composable
fun SignificadosScreen(
    state: MainUiState,
    viewModel: QuinielaViewModel,
    isTablet: Boolean,
    onNavigateToTab: (AppTab) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var activeItem by remember { mutableStateOf<NumeroConStats?>(null) }

    val categorias = listOf("Todos", "Tradición", "Animales", "Personas", "Naturaleza", "Objetos", "Cotidiano", "Suerte")

    val filtered = remember(state.significadosConStats, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        state.significadosConStats.filter { item ->
            val matchCat = selectedCategory == "Todos" || item.significado.categoria == selectedCategory
            val matchQ = q.isEmpty() ||
                item.significado.numero.contains(q) ||
                item.significado.significado.lowercase().contains(q) ||
                item.significado.detalle.lowercase().contains(q)
            matchCat && matchQ
        }
    }

    val columns = if (isTablet) 3 else 2

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LuckyBannerCard(
                drawableRes = R.drawable.banner_dreams_clover,
                title = "Números y Sueños (00–99)",
                subtitle = "Tabla tradicional con estadísticas de ${state.selectedJurisdiccion.label}",
                badgeText = "SUEÑOS",
                height = 114.dp
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Buscar número (ej. 48) o sueño (ej. agua)") },
                singleLine = true,
                colors = appTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categorias.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, maxLines = 1) },
                        colors = appChipColors(),
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                }
            }
        }

        items(filtered.chunked(columns)) { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { item ->
                    GlassCard(
                        highlightBorder = item.enTopMotor,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeItem = item }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GoldNumberPill(number = item.significado.numero, size = 48.dp)
                            if (item.enTopMotor) {
                                Text("TOP", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            item.significado.significado,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            item.significado.categoria,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Salidas: ${item.apariciones} · Atraso: ${item.atrasoSorteos}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    activeItem?.let { detail ->
        AlertDialog(
            onDismissRequest = { activeItem = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.primary,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = {
                Text("${detail.significado.numero} · ${detail.significado.significado}")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Categoría: ${detail.significado.categoria}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    Text(detail.significado.detalle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Historial (${state.selectedJurisdiccion.label}): ${detail.apariciones} apariciones totales · Atraso actual: ${detail.atrasoSorteos} sorteos · Última vez: ${formatFechaAr(detail.ultimaFecha)}.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.togglePlusNumber(detail.significado.numero)
                        activeItem = null
                        onNavigateToTab(AppTab.PLUS)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color(0xFF04140D))
                ) {
                    Text("Sumar a Q. Plus")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeItem = null }) {
                    Text("Cerrar")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MisJugadasScreen(
    state: MainUiState,
    viewModel: QuinielaViewModel
) {
    var jur by remember { mutableStateOf(Jurisdiccion.PROVINCIA) }
    var turno by remember { mutableStateOf(TurnoSorteo.NOCTURNA) }
    var numsInput by remember { mutableStateOf("") }
    var montoInput by remember { mutableStateOf("500") }
    var showScanner by rememberSaveable { mutableStateOf(false) }

    if (showScanner) {
        TicketScannerDialog(
            initialPlusMode = false,
            defaultFechaIso = state.calendarStatus?.date?.toString() ?: "2026-12-22",
            allDraws = state.allDraws,
            plusHistory = state.plusModule.historial,
            onDismiss = { showScanner = false },
            onSaveRegularTicket = { sJur, sTurno, sFecha, sNums, sMonto, sBarcode ->
                viewModel.addTicket(sJur, sTurno, sNums, sMonto, fechaIso = sFecha, codigoBarras = sBarcode)
            }
        )
    }

    val totalHoy = remember(state.tickets, state.calendarStatus) {
        val hoy = state.calendarStatus?.date?.toString().orEmpty()
        state.tickets.filter { it.fechaIso == hoy }.sumOf { it.montoArs }
    }
    val limitRatio = (totalHoy / state.config.dailyLimitArs.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LuckyBannerCard(
                drawableRes = R.drawable.banner_dreams_clover,
                title = "Mis Jugadas",
                subtitle = "Boletas cifradas y control automático contra extractos",
                badgeText = "BOLETAS",
                height = 112.dp
            )
        }
        item {
            Text("Presupuesto y registro", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(8.dp))
            GlassCard {
                Text(
                    text = String.format(Locale.US, "Presupuesto de hoy: $ %,.0f / $ %,.0f ARS", totalHoy, state.config.dailyLimitArs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (totalHoy > state.config.dailyLimitArs) AlertRed else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { limitRatio },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (totalHoy > state.config.dailyLimitArs) AlertRed else MaterialTheme.colorScheme.primary
                )
            }
        }

        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Registrar boleta física", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { showScanner = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 38.dp)
                    ) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Escanear", fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Jurisdiccion.entries.forEach { j ->
                        FilterChip(
                            selected = jur == j,
                            onClick = {
                                jur = j
                                val allowed = j.turnosOficiales()
                                if (turno !in allowed) turno = allowed.last()
                            },
                            label = { Text(j.label, maxLines = 1) },
                            colors = appChipColors(),
                            modifier = Modifier.heightIn(min = 44.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    jur.turnosOficiales().forEach { t ->
                        FilterChip(selected = turno == t, onClick = { turno = t }, label = { Text("${t.label} ${jur.horaOficial(t)}", maxLines = 1) }, colors = appChipColors(), modifier = Modifier.heightIn(min = 44.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = numsInput,
                    onValueChange = { numsInput = it },
                    label = { Text("Números jugados (ej: 14, 32, 4820)") },
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = montoInput,
                    onValueChange = { montoInput = it.filter(Char::isDigit) },
                    label = { Text("Monto apostado (ARS)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.addTicket(jur, turno, numsInput, montoInput.toDoubleOrNull() ?: 0.0)
                        numsInput = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color(0xFF04140D)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Guardar boleta cifrada")
                }
            }
        }

        items(state.tickets, key = { it.id }) { ticket ->
            GlassCard(highlightBorder = ticket.aciertos.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("${ticket.jurisdiccion.label} · ${ticket.turno.label} (${formatFechaAr(ticket.fechaIso)})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Apostado: $ ${ticket.montoArs.toInt()} ARS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (ticket.codigoBarras.isNotBlank()) {
                            Text("Ticket / Código: ${ticket.codigoBarras}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ticket.numeros.forEach { num ->
                                TicketBallBadge(
                                    number = num,
                                    isHit = ticket.aciertos.any { hit -> hit == num || hit.endsWith(num) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val estadoTxt = when {
                            !ticket.controlado -> "Esperando extracto oficial para comparar"
                            ticket.aciertos.isEmpty() -> "Sin aciertos registrados en el extracto"
                            else -> "¡Aciertos encontrados!: ${ticket.aciertos.joinToString(", ")}"
                        }
                        Text(
                            text = estadoTxt,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (ticket.aciertos.isNotEmpty()) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.deleteTicket(ticket.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Eliminar boleta", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        item { ResponsibleGamingFooter() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FuentesYAjustesScreen(
    state: MainUiState,
    viewModel: QuinielaViewModel,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current
    val hasNotifPerm = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    val diasSemana = listOf(
        1 to "Lun", 2 to "Mar", 3 to "Mié", 4 to "Jue", 5 to "Vie", 6 to "Sáb", 7 to "Dom"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LuckyBannerCard(
                drawableRes = R.drawable.banner_lucky_leprechaun,
                title = "Fuentes y Ajustes",
                subtitle = "Tema automático/oscuro, feriados y notificaciones ART",
                height = 112.dp
            )
        }

        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Estado técnico de fuentes",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    OutlinedButton(
                        onClick = { viewModel.refreshFromSources(includeDirectScrape = true, manual = true) },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text("Probar ahora", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (state.fuentesSalud.isEmpty()) {
                    Text("Sin chequeos registrados todavía.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    state.fuentesSalud.forEach { src ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(src.nombre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${src.jurisdiccion} · ${src.detalle} (${src.latenciaMs}ms)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = src.estado,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (src.estado == "OK" || src.estado == "ESPERA") VerifiedGreen else AlertRed
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("Apariencia y Calendario", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { tm ->
                        FilterChip(
                            selected = state.config.themeMode == tm,
                            onClick = { viewModel.updateConfig { it.copy(themeMode = tm) } },
                            label = { Text(tm.label, maxLines = 1) },
                            colors = appChipColors(),
                            modifier = Modifier.heightIn(min = 44.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Modo Feriado (sin sorteos)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Desactiva predicciones de sorteo en días no laborables.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = state.config.holidayMode,
                        onCheckedChange = { checked -> viewModel.updateConfig { it.copy(holidayMode = checked) } }
                    )
                }
            }
        }

        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Notificaciones ART (${state.config.morningHour}:00 y ${state.config.nightHour}:00)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.height(8.dp))
                if (!hasNotifPerm) {
                    Button(
                        onClick = onRequestNotificationPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color(0xFF04140D)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Habilitar permisos de notificación")
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.updateConfig { it.copy(morningHour = if (it.morningHour == 9) 8 else 9) } },
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                    ) {
                        Text("Mañana: ${state.config.morningHour}:00", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { viewModel.updateConfig { it.copy(nightHour = if (it.nightHour == 23) 22 else 23) } },
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                    ) {
                        Text("Noche: ${state.config.nightHour}:00", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Silenciar días específicos:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    diasSemana.forEach { (dow, lbl) ->
                        val muted = dow in state.config.mutedDays
                        FilterChip(
                            selected = muted,
                            onClick = {
                                viewModel.updateConfig { cfg ->
                                    val next = cfg.mutedDays.toMutableSet()
                                    if (muted) next.remove(dow) else next.add(dow)
                                    cfg.copy(mutedDays = next)
                                }
                            },
                            label = { Text(if (muted) "$lbl (Sil.)" else lbl, maxLines = 1) },
                            colors = appChipColors(),
                            modifier = Modifier.heightIn(min = 44.dp)
                        )
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("Juego Responsable y Privacidad", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tus boletas y topes se guardan únicamente en tu dispositivo con cifrado AES-256 (Android Keystore). Sin cuentas ni rastreo externo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://saberjugar.gob.ar/"))) },
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                    ) { Text("Saber Jugar", maxLines = 1) }
                    OutlinedButton(
                        onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.loteria.gba.gov.ar/"))) },
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                    ) { Text("Lotería PBA", maxLines = 1) }
                }
            }
        }

        item { ResponsibleGamingFooter() }
    }
}
