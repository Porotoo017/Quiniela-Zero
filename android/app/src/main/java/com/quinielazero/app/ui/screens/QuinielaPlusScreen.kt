package com.quinielazero.app.ui.screens

import com.quinielazero.app.core.model.formatFechaAr
import com.quinielazero.app.core.model.formatFechaCortaAr

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Surface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quinielazero.app.R
import com.quinielazero.app.core.plus.EstadoJugada
import com.quinielazero.app.core.plus.ModalidadPlus
import com.quinielazero.app.core.plus.PlusCsvMappingSuggestion
import com.quinielazero.app.core.plus.PlusEstrategia
import com.quinielazero.app.core.plus.QuinielaPlusEngine
import com.quinielazero.app.core.plus.PlusJugada
import com.quinielazero.app.core.plus.PlusNumeroStats
import com.quinielazero.app.core.plus.PlusPesosMotor
import com.quinielazero.app.core.plus.PlusReglasPremios
import com.quinielazero.app.core.plus.PlusResultadoAnalisis
import com.quinielazero.app.core.plus.PlusSorteo
import com.quinielazero.app.core.plus.PlusSubTab
import com.quinielazero.app.core.plus.VentanaPlus
import com.quinielazero.app.ui.MainUiState
import com.quinielazero.app.ui.QuinielaViewModel
import com.quinielazero.app.ui.components.Plus3BoletasCalendarCard
import com.quinielazero.app.ui.components.TicketScannerDialog
import com.quinielazero.app.ui.components.GlassCard
import com.quinielazero.app.ui.components.GoldNumberPill
import com.quinielazero.app.ui.components.LuckyBannerCard
import com.quinielazero.app.ui.components.ResponsibleGamingFooter
import com.quinielazero.app.ui.components.TempNumberBadge
import com.quinielazero.app.ui.components.UniformPlusSlot
import com.quinielazero.app.ui.components.UniformSelectorCell
import com.quinielazero.app.ui.theme.AlertRed
import com.quinielazero.app.ui.theme.EmeraldNeon
import com.quinielazero.app.ui.theme.GoldBright
import com.quinielazero.app.ui.theme.HotCoral
import com.quinielazero.app.ui.theme.NumericCellStyle
import com.quinielazero.app.ui.theme.NumericDisplayStyle
import com.quinielazero.app.ui.theme.PendingAmber
import com.quinielazero.app.ui.theme.VerifiedGreen
import java.util.Locale
import kotlin.math.roundToInt

private enum class JugadaEstadoFiltro(val label: String) {
    TODAS("Todas"),
    GANO("Ganó"),
    NO_GANO("No ganó"),
    PENDIENTE("Pendiente")
}

@Composable
fun QuinielaPlusModuleScreen(
    state: MainUiState,
    viewModel: QuinielaViewModel
) {
    QuinielaPlus(state = state, viewModel = viewModel)
}

/**
 * Contenedor principal 'QuinielaPlus' con estructura de pestañas (Tabs) persistente
 * para navegar entre Control de Jugadas, Historial de Sorteos y Análisis Predictivo Plus.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuinielaPlus(
    state: MainUiState,
    viewModel: QuinielaViewModel
) {
    LaunchedEffect(Unit) {
        viewModel.onQuinielaPlusOpened()
    }

    val plusState = state.plusModule
    val activeSubTab = plusState.activeSubTab
    val selectedIndex = PlusSubTab.entries.indexOf(activeSubTab).coerceAtLeast(0)
    val clipboard = LocalClipboardManager.current
    val combos = plusState.analisis?.combinacionesSugeridas.orEmpty()
    val ruedas = plusState.analisis?.sistemasRueda.orEmpty()
    var comboIdx by remember { mutableStateOf(0) }
    var activeWheelCount by remember { mutableStateOf(0) }
    var showPlusTools by remember { mutableStateOf(false) }
    var copiedBanner by remember { mutableStateOf(false) }

    val safeComboIdx = if (combos.isNotEmpty()) comboIdx % combos.size else 0
    val bestNums = if (combos.isNotEmpty()) combos[safeComboIdx].numeros else state.plusNumbers
    val selectedWheel = remember(ruedas, activeWheelCount) {
        if (activeWheelCount > 0) ruedas.firstOrNull { it.cantidadBoletas == activeWheelCount } else null
    }
    val lastPlusFecha = plusState.historial.firstOrNull()?.fechaIso

    Column(modifier = Modifier.fillMaxSize()) {
        // Vista limpia por defecto: SOLO los números para salir en Quiniela Plus
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!showPlusTools) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Quiniela Plus",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (lastPlusFecha != null) "8 números · Último: ${formatFechaAr(lastPlusFecha)}" else "8 números",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            GlassCard(highlightBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (combos.isNotEmpty()) "JUGADA #${safeComboIdx + 1} · 8 NÚMEROS" else "8 NÚMEROS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (copiedBanner) {
                        Text(
                            text = "Copiado",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldNeon,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    bestNums.forEach { n ->
                        GoldNumberPill(number = n, size = 48.dp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(bestNums.joinToString(" - ")))
                            copiedBanner = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            if (combos.isNotEmpty()) {
                                comboIdx = (comboIdx + 1) % combos.size
                                copiedBanner = false
                            } else {
                                viewModel.autocompletarPlusDesdeMotor(comboIdx + 1)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Otra jugada", maxLines = 1)
                    }
                }
                if (ruedas.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ruedas.forEach { r ->
                            val isSel = activeWheelCount == r.cantidadBoletas
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    activeWheelCount = if (isSel) 0 else r.cantidadBoletas
                                    copiedBanner = false
                                },
                                label = { Text("Rueda ${r.cantidadBoletas}", fontSize = 12.sp, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }

            if (selectedWheel != null) {
                GlassCard {
                    Text(
                        text = "${selectedWheel.cantidadBoletas} jugadas (sin repetir)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedWheel.boletas.forEachIndexed { idx, boleta ->
                            Surface(
                                onClick = {
                                    clipboard.setText(AnnotatedString(boleta.joinToString(" - ")))
                                    copiedBanner = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Boleta ${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        boleta.forEach { num ->
                                            GoldNumberPill(number = num, size = 34.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showPlusTools = !showPlusTools },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (showPlusTools) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (showPlusTools) "Ocultar control, historial y análisis" else "Ver control, historial y análisis")
            }

            if (!showPlusTools) {
                ResponsibleGamingFooter()
            }
        }

        if (showPlusTools) {
        // Barra persistente de pestañas (Tabs) dentro del contenedor QuinielaPlus
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
        ) {
            TabRow(
                selectedTabIndex = selectedIndex,
                containerColor = Color.Transparent,
                contentColor = GoldBright,
                indicator = { tabPositions ->
                    if (selectedIndex < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                            height = 3.dp,
                            color = GoldBright
                        )
                    }
                },
                divider = {}
            ) {
                PlusSubTab.entries.forEach { tab ->
                    val selected = activeSubTab == tab
                    val badge = when (tab) {
                        PlusSubTab.CONTROL_JUGADAS -> "${plusState.jugadasEvaluadas.size}"
                        PlusSubTab.HISTORIAL_SORTEOS -> "${plusState.historial.size}"
                        PlusSubTab.ANALISIS_PREDICTIVO -> if (plusState.analisis?.tieneDatos == true) "ON" else "--"
                    }
                    Tab(
                        selected = selected,
                        onClick = { viewModel.selectPlusSubTab(tab) },
                        selectedContentColor = GoldBright,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = when (tab) {
                                        PlusSubTab.CONTROL_JUGADAS -> Icons.Outlined.CheckCircle
                                        PlusSubTab.HISTORIAL_SORTEOS -> Icons.Outlined.History
                                        PlusSubTab.ANALISIS_PREDICTIVO -> Icons.Outlined.Analytics
                                    },
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (selected) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = badge,
                                    style = NumericCellStyle,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = if (selected) EmeraldNeon else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = tab.compactLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeSubTab) {
                PlusSubTab.CONTROL_JUGADAS -> ControlDeJugadasSection(
                    state = state,
                    viewModel = viewModel,
                    onOpenHistorial = { viewModel.selectPlusSubTab(PlusSubTab.HISTORIAL_SORTEOS) },
                    onOpenAnalisis = { viewModel.selectPlusSubTab(PlusSubTab.ANALISIS_PREDICTIVO) }
                )
                PlusSubTab.HISTORIAL_SORTEOS -> HistorialDeSorteosSection(
                    state = state,
                    viewModel = viewModel
                )
                PlusSubTab.ANALISIS_PREDICTIVO -> AnalisisPredictivoPlusSection(
                    state = state,
                    viewModel = viewModel,
                    onGoToControl = { viewModel.selectPlusSubTab(PlusSubTab.CONTROL_JUGADAS) },
                    onGoToHistorial = { viewModel.selectPlusSubTab(PlusSubTab.HISTORIAL_SORTEOS) }
                )
            }
        }
        }
    }
}

// =============================================================================
// SUBMÓDULO 1: CONTROL DE JUGADAS
// =============================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlDeJugadasSection(
    state: MainUiState,
    viewModel: QuinielaViewModel,
    onOpenHistorial: () -> Unit,
    onOpenAnalisis: () -> Unit
) {
    val plus = state.plusModule
    val resumen = plus.resumenJugadas
    val editing = plus.editingJugada

    var fechaTxt by remember(plus.defaultFechaIso) { mutableStateOf(formatFechaAr(plus.defaultFechaIso.ifBlank { "2026-12-21" })) }
    var modalidad by remember { mutableStateOf(ModalidadPlus.QUINIELA_PLUS) }
    var montoTxt by remember { mutableStateOf("1000") }
    var notasTxt by remember { mutableStateOf("") }
    var manualNumsTxt by remember { mutableStateOf("") }
    var showGridSelector by remember { mutableStateOf(false) }
    var seed by remember { mutableStateOf(0) }

    var filtroEstado by remember { mutableStateOf(JugadaEstadoFiltro.TODAS) }
    var filtroFechaTxt by remember { mutableStateOf("") }

    var showRulesDialog by remember { mutableStateOf(false) }
    var showPlusScanner by rememberSaveable { mutableStateOf(false) }

    if (showPlusScanner) {
        TicketScannerDialog(
            initialPlusMode = true,
            defaultFechaIso = plus.defaultFechaIso.ifBlank { "2026-12-22" },
            allDraws = state.allDraws,
            plusHistory = plus.historial,
            onDismiss = { showPlusScanner = false },
            onLoadPlusTicket = { sFecha, sNums8, sBarcode ->
                fechaTxt = formatFechaAr(sFecha)
                manualNumsTxt = sNums8.joinToString(" ")
                if (sBarcode.isNotBlank()) {
                    notasTxt = if (notasTxt.isBlank()) "Código: $sBarcode" else "$notasTxt · Código: $sBarcode"
                }
            }
        )
    }

    // Sincronizar campos al entrar en modo edición
    LaunchedEffect(editing?.id) {
        if (editing != null) {
            fechaTxt = formatFechaAr(editing.fechaIso)
            modalidad = editing.modalidad
            montoTxt = editing.montoApostado.toLong().toString()
            notasTxt = editing.notas
            manualNumsTxt = editing.numeros.joinToString(" ")
        }
    }

    val filteredJugadas = remember(plus.jugadasEvaluadas, filtroEstado, filtroFechaTxt) {
        plus.jugadasEvaluadas.filter { j ->
            val okEstado = when (filtroEstado) {
                JugadaEstadoFiltro.TODAS -> true
                JugadaEstadoFiltro.GANO -> j.estado == EstadoJugada.GANO
                JugadaEstadoFiltro.NO_GANO -> j.estado == EstadoJugada.NO_GANO
                JugadaEstadoFiltro.PENDIENTE -> j.estado == EstadoJugada.PENDIENTE
            }
            val q = filtroFechaTxt.trim()
            val okFecha = q.isEmpty() || formatFechaAr(j.fechaIso).contains(q, ignoreCase = true) || j.fechaIso.contains(q, ignoreCase = true) ||
                j.numeros.any { it.contains(q) }
            okEstado && okFecha
        }
    }

    val plusCalendar by viewModel.plusCalendarState.collectAsState()
    val suggestedSet = remember(plus.analisis) {
        plus.analisis?.rankingCandidatos?.take(12)?.map { it.numero }?.toSet().orEmpty()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LuckyBannerCard(
                drawableRes = R.drawable.banner_lucky_leprechaun,
                title = "Quiniela Plus · Control de Jugadas",
                subtitle = "${plus.historial.size} sorteos guardados en automático · Control y sugeridos al día",
                badgeText = "CONTROL",
                height = 112.dp
            )
        }

        plusCalendar?.let { cal ->
            item {
                GlassCard(highlightBorder = true, modifier = Modifier.clickable { onOpenAnalisis() }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                "3 Boletas Plus · Calendario",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldBright
                            )
                            Text(
                                cal.resumenGanadoraSemana,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            "Ver mes →",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldNeon
                        )
                    }
                }
            }
        }

        // Resumen estadístico
        item {
            GlassCard(highlightBorder = resumen.balanceNeto > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Resumen de Control Plus", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${resumen.jugadasResueltas} resueltas · ${resumen.jugadasPendientes} pend.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlusStatMiniBox(
                        label = "Total jugado",
                        value = "$${String.format(Locale.US, "%,.0f", resumen.totalApostado)}",
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    PlusStatMiniBox(
                        label = "Total ganado",
                        value = "$${String.format(Locale.US, "%,.0f", resumen.totalGanado)}",
                        valueColor = VerifiedGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val balColor = when {
                        resumen.balanceNeto > 0.0 -> VerifiedGreen
                        resumen.balanceNeto < 0.0 -> AlertRed
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    PlusStatMiniBox(
                        label = "Balance neto",
                        value = (if (resumen.balanceNeto >= 0) "+$" else "-$") +
                            String.format(Locale.US, "%,.0f", kotlin.math.abs(resumen.balanceNeto)),
                        valueColor = balColor,
                        modifier = Modifier.weight(1f)
                    )
                    PlusStatMiniBox(
                        label = "% de acierto",
                        value = "${String.format(Locale.US, "%.1f", resumen.porcentajeAcierto)}% (${resumen.jugadasGanadoras}/${resumen.jugadasResueltas})",
                        valueColor = GoldBright,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showRulesDialog = true },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ajustar reglas de premios", maxLines = 1)
                }
            }
        }

        // Último sorteo oficial automático de Quiniela Plus (sincronizado con Nocturna Provincia)
        item {
            val ultimoPlus = plus.historial.firstOrNull()
            GlassCard(highlightBorder = ultimoPlus != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Último Sorteo Oficial · Quiniela Plus", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                        Text(
                            if (ultimoPlus != null) {
                                "Fecha ${formatFechaAr(ultimoPlus.fechaIso)} · Sincronizado en automático (Cabeza ${ultimoPlus.numerosPlus.firstOrNull() ?: "--"})"
                            } else {
                                "Sincronizando resultados oficiales en automático..."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.refreshFromSources(true) },
                        enabled = !state.isSyncing,
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.isSyncing) "Sinc..." else "Actualizar", maxLines = 1)
                    }
                }
                if (ultimoPlus != null) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        ultimoPlus.numerosPlus.forEachIndexed { idx, num ->
                            val isHead = idx == 0
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isHead) GoldBright.copy(alpha = 0.24f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isHead) GoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = num,
                                    style = NumericCellStyle,
                                    color = if (isHead) GoldBright else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Resumen rápido de Calientes, Fríos y Sugerencia de hoy
        plus.analisis?.takeIf { it.tieneDatos }?.let { ana ->
            item {
                GlassCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Números para jugar en Quiniela Plus", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                            Text(
                                "Base: ${ana.totalSorteosAnalizados} sorteos · Tocá un número para sumarlo",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onOpenAnalisis) {
                            Text("Ver detalle", maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Calientes (los que más salen)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = HotCoral)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ana.calientes.take(5).forEach { s ->
                            TempNumberBadge(
                                number = s.numero,
                                subLabel = "${s.frecuenciaAbsoluta}x",
                                isHot = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.togglePlusNumber(s.numero) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Fríos (los más atrasados)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldNeon)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ana.mayorAtraso.take(5).forEach { s ->
                            TempNumberBadge(
                                number = s.numero,
                                subLabel = "${s.atrasoSorteos}s",
                                isHot = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.togglePlusNumber(s.numero) }
                            )
                        }
                    }
                    val topCombo = ana.combinacionesSugeridas.firstOrNull()
                    if (topCombo != null) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                viewModel.cargarCombinacionEnControl(topCombo.numeros)
                                manualNumsTxt = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color(0xFF04140D)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                        ) {
                            Text("Usar sugeridos hoy: ${topCombo.numeros.joinToString(" ")}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Formulario cargar / editar jugada
        item {
            GlassCard(highlightBorder = editing != null || state.plusEvaluacion.esValida) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (editing != null) "Editando tu boleta" else "Tu boleta Plus (control automático)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    if (editing != null) {
                        TextButton(onClick = {
                            viewModel.cancelEditPlusJugada()
                            manualNumsTxt = ""
                            notasTxt = ""
                        }) {
                            Text("Cancelar edición", color = AlertRed)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { showPlusScanner = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Escanear", fontSize = 11.sp)
                            }
                            Button(
                                onClick = {
                                    seed++
                                    viewModel.autocompletarPlusDesdeMotor(seed)
                                    manualNumsTxt = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color(0xFF04140D)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Text("Sugerir", fontSize = 11.sp)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = fechaTxt,
                        onValueChange = { fechaTxt = it },
                        label = { Text("Fecha (DD/MM/AAAA)") },
                        singleLine = true,
                        colors = plusTextFieldColors(),
                        modifier = Modifier.weight(1.1f)
                    )
                    OutlinedTextField(
                        value = montoTxt,
                        onValueChange = { montoTxt = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Monto ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = plusTextFieldColors(),
                        modifier = Modifier.weight(0.9f)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text("Modalidad", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModalidadPlus.entries.forEach { mod ->
                        FilterChip(
                            selected = modalidad == mod,
                            onClick = { modalidad = mod },
                            label = { Text(mod.label) },
                            colors = plusChipColors()
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Números seleccionados (${state.plusNumbers.size}/8)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    TextButton(onClick = { showGridSelector = !showGridSelector }) {
                        Text(if (showGridSelector) "Ocultar tabla 00–99" else "Elegir en tabla 00–99")
                    }
                }

                val slots = List(8) { idx -> state.plusNumbers.getOrNull(idx) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slots.chunked(4).forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSlots.forEach { num ->
                                UniformPlusSlot(
                                    number = num,
                                    modifier = Modifier.weight(1f),
                                    onClick = { if (num != null) viewModel.togglePlusNumber(num) }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                val audit = remember(state.plusNumbers) {
                    QuinielaPlusEngine.auditarBoleta(state.plusNumbers)
                }
                val auditColor = when {
                    audit.esOptima -> EmeraldNeon
                    audit.paresCercanos.isNotEmpty() -> PendingAmber
                    else -> MaterialTheme.colorScheme.secondary
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(auditColor.copy(alpha = 0.10f))
                        .border(1.dp, auditColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = audit.resumenCorto,
                        style = MaterialTheme.typography.labelMedium,
                        color = auditColor,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    if (!audit.esOptima) {
                        TextButton(
                            onClick = {
                                viewModel.optimizarBoletaPlus()
                                manualNumsTxt = ""
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Optimizar", color = auditColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = manualNumsTxt,
                    onValueChange = { manualNumsTxt = it },
                    label = { Text("O escribí números manuales (ej: 07 14 22 33 48 59 71 88)") },
                    singleLine = true,
                    colors = plusTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notasTxt,
                    onValueChange = { notasTxt = it },
                    label = { Text("Nota opcional (agencia, boleta, etc.)") },
                    singleLine = true,
                    colors = plusTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (showGridSelector) {
                    Spacer(Modifier.height(10.dp))
                    Text("Selector uniforme 00–99 (dorado = sugerido por análisis)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (row in 0 until 10) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (col in 0 until 10) {
                                    val num = String.format(Locale.US, "%02d", row * 10 + col)
                                    UniformSelectorCell(
                                        number = num,
                                        selected = num in state.plusNumbers,
                                        isSuggested = num in suggestedSet,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            manualNumsTxt = ""
                                            viewModel.togglePlusNumber(num)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val chosenNums = if (manualNumsTxt.isNotBlank()) {
                                Regex("\\d{1,4}").findAll(manualNumsTxt).map { it.value }.toList()
                            } else {
                                state.plusNumbers
                            }
                            val monto = montoTxt.toDoubleOrNull() ?: 1000.0
                            val ok = viewModel.saveOrUpdatePlusJugada(
                                fechaRaw = fechaTxt,
                                numerosInput = chosenNums,
                                modalidad = modalidad,
                                montoApostado = monto,
                                notas = notasTxt
                            )
                            if (ok) {
                                manualNumsTxt = ""
                                notasTxt = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF002112)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (editing != null) "Actualizar jugada" else "Guardar y controlar", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenAnalisis,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Ver Análisis", maxLines = 1)
                    }
                }
            }
        }

        // Filtros y listado de jugadas guardadas
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Jugadas registradas (${filteredJugadas.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    TextButton(onClick = onOpenHistorial) {
                        Text("Ver sorteos (${plus.historial.size})", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = filtroFechaTxt,
                    onValueChange = { filtroFechaTxt = it },
                    label = { Text("Filtrar por fecha o número") },
                    singleLine = true,
                    colors = plusTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    JugadaEstadoFiltro.entries.forEach { est ->
                        FilterChip(
                            selected = filtroEstado == est,
                            onClick = { filtroEstado = est },
                            label = { Text(est.label) },
                            colors = plusChipColors()
                        )
                    }
                }
            }
        }

        if (filteredJugadas.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        "No hay jugadas Plus que coincidan con el filtro actual. Cargá una arriba para compararla automáticamente contra el historial oficial.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredJugadas, key = { it.id }) { jugada ->
                PlusJugadaCard(
                    jugada = jugada,
                    onEdit = { viewModel.startEditPlusJugada(jugada) },
                    onDelete = { viewModel.deletePlusJugada(jugada.id) }
                )
            }
        }

        item { ResponsibleGamingFooter() }
    }

    if (showRulesDialog) {
        ConfigurePlusRulesDialog(
            reglas = plus.reglasPremios,
            onSave = { updated ->
                viewModel.updatePlusReglasPremios { updated }
                showRulesDialog = false
            },
            onDismiss = { showRulesDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlusJugadaCard(
    jugada: PlusJugada,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (statusColor, statusBg) = when (jugada.estado) {
        EstadoJugada.GANO -> VerifiedGreen to VerifiedGreen.copy(alpha = 0.16f)
        EstadoJugada.NO_GANO -> AlertRed to AlertRed.copy(alpha = 0.16f)
        EstadoJugada.PENDIENTE -> PendingAmber to PendingAmber.copy(alpha = 0.16f)
    }

    GlassCard(highlightBorder = jugada.estado == EstadoJugada.GANO) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${formatFechaAr(jugada.fechaIso)} · ${jugada.modalidad.label}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                if (jugada.notas.isNotBlank()) {
                    Text(jugada.notas, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(statusBg)
                    .border(1.dp, statusColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(jugada.estado.label, style = MaterialTheme.typography.labelMedium, color = statusColor, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            jugada.numeros.forEach { num ->
                val isExact = num in jugada.aciertosExactos
                val isPartial = num in jugada.aciertosParciales
                val chipColor = when {
                    isExact -> VerifiedGreen
                    isPartial -> PendingAmber
                    else -> MaterialTheme.colorScheme.outline
                }
                val txtColor = when {
                    isExact -> VerifiedGreen
                    isPartial -> PendingAmber
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(chipColor.copy(alpha = if (isExact || isPartial) 0.18f else 0.10f))
                        .border(1.dp, chipColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = when {
                            isExact -> "$num ★"
                            isPartial -> "$num ≈"
                            else -> num
                        },
                        style = NumericCellStyle,
                        color = txtColor
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(jugada.detalleComparacion, style = MaterialTheme.typography.labelMedium, color = statusColor)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Apostado: $${String.format(Locale.US, "%,.0f", jugada.montoApostado)} · Premio: $${String.format(Locale.US, "%,.0f", jugada.premioGanado)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar", tint = AlertRed)
                }
            }
        }
    }
}

@Composable
private fun ConfigurePlusRulesDialog(
    reglas: PlusReglasPremios,
    onSave: (PlusReglasPremios) -> Unit,
    onDismiss: () -> Unit
) {
    var m8 by remember { mutableStateOf(reglas.mult8Aciertos.toString()) }
    var m7 by remember { mutableStateOf(reglas.mult7Aciertos.toString()) }
    var m6 by remember { mutableStateOf(reglas.mult6Aciertos.toString()) }
    var m5 by remember { mutableStateOf(reglas.mult5Aciertos.toString()) }
    var mCab by remember { mutableStateOf(reglas.multCabezaExacta.toString()) }
    var approx by remember { mutableStateOf(reglas.habilitarParcialAproximacion) }
    var term by remember { mutableStateOf(reglas.habilitarParcialTerminacion) }
    var mParcial by remember { mutableStateOf(reglas.multAciertoParcial.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reglas de Premios Plus") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Multiplicadores sobre el monto apostado:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = m8, onValueChange = { m8 = it }, label = { Text("8 ac.") }, singleLine = true, modifier = Modifier.weight(1f), colors = plusTextFieldColors())
                    OutlinedTextField(value = m7, onValueChange = { m7 = it }, label = { Text("7 ac.") }, singleLine = true, modifier = Modifier.weight(1f), colors = plusTextFieldColors())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = m6, onValueChange = { m6 = it }, label = { Text("6 ac.") }, singleLine = true, modifier = Modifier.weight(1f), colors = plusTextFieldColors())
                    OutlinedTextField(value = m5, onValueChange = { m5 = it }, label = { Text("5 ac.") }, singleLine = true, modifier = Modifier.weight(1f), colors = plusTextFieldColors())
                }
                OutlinedTextField(value = mCab, onValueChange = { mCab = it }, label = { Text("Cabeza Exacta (x monto)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = plusTextFieldColors())
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Acierto parcial ±1 (aprox.)", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = approx, onCheckedChange = { approx = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Acierto parcial terminación", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = term, onCheckedChange = { term = it })
                }
                OutlinedTextField(value = mParcial, onValueChange = { mParcial = it }, label = { Text("Multiplicador por parcial (0 = sin pago)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = plusTextFieldColors())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        PlusReglasPremios(
                            mult8Aciertos = m8.toDoubleOrNull() ?: reglas.mult8Aciertos,
                            mult7Aciertos = m7.toDoubleOrNull() ?: reglas.mult7Aciertos,
                            mult6Aciertos = m6.toDoubleOrNull() ?: reglas.mult6Aciertos,
                            mult5Aciertos = m5.toDoubleOrNull() ?: reglas.mult5Aciertos,
                            multCabezaExacta = mCab.toDoubleOrNull() ?: reglas.multCabezaExacta,
                            habilitarParcialAproximacion = approx,
                            habilitarParcialTerminacion = term,
                            multAciertoParcial = mParcial.toDoubleOrNull() ?: reglas.multAciertoParcial
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color(0xFF04140D))
            ) {
                Text("Aplicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

// =============================================================================
// SUBMÓDULO 2: HISTORIAL AUTOMÁTICO DE SORTEOS PLUS
// =============================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistorialDeSorteosSection(
    state: MainUiState,
    viewModel: QuinielaViewModel
) {
    val plus = state.plusModule
    val historial = plus.historial

    var searchQuery by remember { mutableStateOf("") }
    var visibleLimit by remember { mutableStateOf(40) }

    val filteredDraws = remember(historial, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) historial
        else historial.filter { d ->
            formatFechaAr(d.fechaIso).contains(q, ignoreCase = true) || d.fechaIso.contains(q, ignoreCase = true) ||
                d.origen.contains(q, ignoreCase = true) ||
                d.numerosPlus.any { it.contains(q) }
        }
    }

    val newestDate = historial.firstOrNull()?.fechaIso?.let(::formatFechaAr) ?: "--"
    val oldestDate = historial.lastOrNull()?.fechaIso?.let(::formatFechaAr) ?: "--"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(highlightBorder = historial.isNotEmpty()) {
                Text("Historial Oficial de Quiniela Plus", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Total sorteos guardados: ${historial.size} · Rango: $oldestDate a $newestDate",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldBright
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Se actualiza automáticamente todos los días con cada sorteo nocturno de Provincia, controla tus jugadas y recalcula el Análisis Predictivo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    visibleLimit = 40
                },
                label = { Text("Filtrar historial (fecha, número u origen)") },
                singleLine = true,
                colors = plusTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filteredDraws.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        "No hay sorteos en el historial Plus para mostrar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val pageItems = filteredDraws.take(visibleLimit)
            items(pageItems, key = { it.fechaIso }) { sorteo ->
                PlusSorteoHistoryCard(sorteo = sorteo)
            }
            if (filteredDraws.size > visibleLimit) {
                item {
                    OutlinedButton(
                        onClick = { visibleLimit += 50 },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                    ) {
                        Text("Mostrar más (${filteredDraws.size - visibleLimit} restantes)")
                    }
                }
            }
        }

        item { ResponsibleGamingFooter() }
    }

}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlusSorteoHistoryCard(
    sorteo: PlusSorteo
) {
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Sorteo ${formatFechaAr(sorteo.fechaIso)} · Cabeza ${sorteo.numerosPlus.firstOrNull() ?: "--"}", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                Text(
                    "Sincronizado automáticamente (Nocturna Provincia)",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldNeon,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            sorteo.numerosPlus.forEachIndexed { idx, num ->
                val isHead = idx == 0
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isHead) GoldBright.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        )
                        .border(
                            1.dp,
                            if (isHead) GoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = num,
                        style = NumericCellStyle,
                        color = if (isHead) GoldBright else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

// =============================================================================
// SUBMÓDULO 3: ANÁLISIS PREDICTIVO PLUS (100% DETERMINÍSTICO)
// =============================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnalisisPredictivoPlusSection(
    state: MainUiState,
    viewModel: QuinielaViewModel,
    onGoToControl: () -> Unit,
    onGoToHistorial: () -> Unit
) {
    val plus = state.plusModule
    val analisis = plus.analisis
    var showWeightsPanel by remember { mutableStateOf(false) }
    var showTechnical by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    if (analisis == null || !analisis.tieneDatos) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard {
                    Text("Sin datos históricos cargados", style = MaterialTheme.typography.titleMedium, color = PendingAmber)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        analisis?.mensajeSinDatos ?: "No hay sorteos históricos de Quiniela Plus cargados. El motor predictivo nunca inventa números ni usa generación aleatoria.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.refreshFromSources(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color(0xFF04140D))
                        ) {
                            Text("Actualizar sorteos")
                        }
                        OutlinedButton(onClick = onGoToHistorial) {
                            Text("Ir a Historial")
                        }
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cabecera de metadata + ventana + ponderación configurable
        item {
            GlassCard(highlightBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Análisis Predictivo Plus", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "Último: ${formatFechaAr(analisis.fechaUltimoSorteo)} · ${analisis.totalSorteosAnalizados} sorteos analizados",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldBright
                        )
                    }
                    OutlinedButton(onClick = { showWeightsPanel = !showWeightsPanel }) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pesos")
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Calculado en automático con ${analisis.totalSorteosAnalizados} sorteos oficiales reales (desde ${formatFechaAr(analisis.fechaPrimerSorteo)}).",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldNeon
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlusEstrategia.entries.forEach { strat ->
                        FilterChip(
                            selected = plus.estrategia == strat,
                            onClick = { viewModel.selectPlusEstrategia(strat) },
                            label = { Text(strat.label) },
                            colors = plusChipColors()
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VentanaPlus.entries.forEach { win ->
                        FilterChip(
                            selected = plus.ventanaAnalisis == win,
                            onClick = { viewModel.selectPlusVentana(win) },
                            label = { Text(win.label) },
                            colors = plusChipColors()
                        )
                    }
                }

                if (showWeightsPanel) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    WeightsControlPanel(
                        pesos = plus.pesosMotor,
                        topCombinaciones = plus.topCombinaciones,
                        onUpdatePesos = { viewModel.updatePlusPesos(it) },
                        onUpdateTopN = { viewModel.setPlusTopCombinaciones(it) }
                    )
                }
            }
        }

        // Calientes y Fríos destacados en Quiniela Plus (tocables para armar boleta)
        item {
            GlassCard(highlightBorder = true) {
                Text("Números Calientes y Fríos (Quiniela Plus)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GoldBright)
                Text(
                    "Tocá cualquier número para sumarlo o quitarlo de tu boleta en Control de Jugadas.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Text("Calientes (los que más salen)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = HotCoral)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    analisis.calientes.take(5).forEach { s ->
                        TempNumberBadge(
                            number = s.numero,
                            subLabel = "${s.frecuenciaAbsoluta}x",
                            isHot = true,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.togglePlusNumber(s.numero) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Fríos (los que más tardan en salir)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldNeon)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    analisis.mayorAtraso.take(5).forEach { s ->
                        TempNumberBadge(
                            number = s.numero,
                            subLabel = "${s.atrasoSorteos}s",
                            isHot = false,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.togglePlusNumber(s.numero) }
                        )
                    }
                }
            }
        }

        // Rendimiento real completo (1 boleta: Plus solo vs 3 modalidades + distribución 0..4+)
        if (analisis.backtest.sorteosEvaluados > 0) {
            item {
                val bt = analisis.backtest
                GlassCard(highlightBorder = true) {
                    Text(
                        "Puntería real · ${bt.sorteosEvaluados} sorteos Plus",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "1 boleta (8 núm.) · azar teórico: 4+ = 4,1% · 5+ = 0,69% · 3 mod. 4+ = 11,9%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlusStatMiniBox(
                            label = "Cabeza",
                            value = "${String.format(Locale.US, "%.1f", bt.pctCabeza)}%",
                            valueColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        PlusStatMiniBox(
                            label = "3+ ac.",
                            value = "${String.format(Locale.US, "%.1f", bt.pctAlMenos3)}%",
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        PlusStatMiniBox(
                            label = "4+ (Plus)",
                            value = "${String.format(Locale.US, "%.1f", bt.pctAlMenos4)}%",
                            valueColor = EmeraldNeon,
                            modifier = Modifier.weight(1f)
                        )
                        if (bt.tiene4Digitos) {
                            PlusStatMiniBox(
                                label = "4+ (3 mod.)",
                                value = "${String.format(Locale.US, "%.1f", bt.pctMejor3AlMenos4)}%",
                                valueColor = EmeraldNeon,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (bt.distribucionAciertos.size == 5) {
                        Spacer(Modifier.height(10.dp))
                        val totalD = bt.distribucionAciertos.sum().coerceAtLeast(1).toFloat()
                        val labels = listOf("0 ac.", "1 ac.", "2 ac.", "3 ac.", "4+ ac.")
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            bt.distribucionAciertos.forEachIndexed { idx, cnt ->
                                val frac = cnt / totalD
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        labels[idx],
                                        style = NumericCellStyle,
                                        color = if (idx >= 4) EmeraldNeon else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(46.dp)
                                    )
                                    LinearProgressIndicator(
                                        progress = { frac.coerceIn(0f, 1f) },
                                        modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp)),
                                        color = if (idx >= 4) EmeraldNeon else MaterialTheme.colorScheme.secondary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    Text(
                                        "${cnt} (${String.format(Locale.US, "%.1f", frac * 100)}%)",
                                        style = NumericCellStyle,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(74.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Rigor científico & calibración estadística (v14.2.0)
        if (analisis.backtest.sorteosEvaluados > 0) {
            item {
                val bt = analisis.backtest
                GlassCard(highlightBorder = true) {
                    Text(
                        "Rigor científico & calibración (v14.2)",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright
                    )
                    Text(
                        "Target exacto: presencia única P(n ∈ 20) = 18,21% · E[8] = 1,457 aciertos",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlusStatMiniBox(
                            label = "E[8] obs.",
                            value = String.format(Locale.US, "%.3f", bt.promedioAciertos),
                            valueColor = EmeraldNeon,
                            modifier = Modifier.weight(1f)
                        )
                        PlusStatMiniBox(
                            label = "IC 95%",
                            value = "${String.format(Locale.US, "%.2f", bt.ci95Low)}–${String.format(Locale.US, "%.2f", bt.ci95High)}",
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        PlusStatMiniBox(
                            label = "z / p",
                            value = "${String.format(Locale.US, "%+.2f", bt.zScore)} / ${String.format(Locale.US, "%.2f", bt.pValor)}",
                            valueColor = GoldBright,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlusStatMiniBox(
                            label = "Brier obs/teor",
                            value = "${String.format(Locale.US, "%.4f", bt.brierObservado)}",
                            valueColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        PlusStatMiniBox(
                            label = "LogLoss",
                            value = "${String.format(Locale.US, "%.4f", bt.logLossObservado)}",
                            valueColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        PlusStatMiniBox(
                            label = "χ² (df=99)",
                            value = String.format(Locale.US, "%.1f", bt.chi2Presencia),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (bt.comparativaMetodos.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Comparativa walk-forward (${bt.sorteosEvaluados} sorteos reales)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text("Método", style = NumericCellStyle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.4f))
                            Text("Media", style = NumericCellStyle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.8f))
                            Text("4+%", style = NumericCellStyle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.7f))
                            Text("z", style = NumericCellStyle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.7f))
                            Text("Brier", style = NumericCellStyle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.9f))
                        }
                        bt.comparativaMetodos.forEach { m ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (m.nombre == "Activa") EmeraldNeon.copy(alpha = 0.12f) else Color.Transparent)
                                    .padding(vertical = 3.dp, horizontal = 2.dp)
                            ) {
                                Text(m.nombre, style = NumericCellStyle, fontSize = 11.sp, fontWeight = if (m.nombre == "Activa") FontWeight.Bold else FontWeight.Normal, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1.4f))
                                Text(String.format(Locale.US, "%.3f", m.promedioAciertos), style = NumericCellStyle, fontSize = 11.sp, color = if (m.diferenciaVsAzar >= 0) EmeraldNeon else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.8f))
                                Text(String.format(Locale.US, "%.1f%%", m.pct4Plus), style = NumericCellStyle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(0.7f))
                                Text(String.format(Locale.US, "%+.2f", m.zScore), style = NumericCellStyle, fontSize = 11.sp, color = if (m.zScore >= 1.5) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.7f))
                                Text(String.format(Locale.US, "%.4f", m.brierScore), style = NumericCellStyle, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(0.9f))
                            }
                        }
                    }
                    if (bt.veredictoHonesto.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            bt.veredictoHonesto,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Sistema de cobertura sin repetir (3 o 4 boletas = 24 o 32 números únicos!)
        if (analisis.sistemasRueda.isNotEmpty()) {
            item {
                var selectedWheelIdx by remember { mutableStateOf(0) }
                val wheel = analisis.sistemasRueda.getOrElse(selectedWheelIdx) { analisis.sistemasRueda.first() }
                GlassCard(highlightBorder = true) {
                    Text(
                        "Sistema para buscar 4+ aciertos",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Boletas sin repetir números: multiplica cobertura real (y costo).",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        analisis.sistemasRueda.forEachIndexed { idx, w ->
                            FilterChip(
                                selected = selectedWheelIdx == idx,
                                onClick = { selectedWheelIdx = idx },
                                label = { Text("${w.cantidadBoletas} boletas (${w.numerosUnicos} núm.)") },
                                colors = plusChipColors()
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlusStatMiniBox(
                            label = "Cabeza",
                            value = "${String.format(Locale.US, "%.1f", wheel.pctCabeza)}%",
                            valueColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        PlusStatMiniBox(
                            label = "4+ (Plus)",
                            value = "${String.format(Locale.US, "%.1f", wheel.pct4Plus)}%",
                            valueColor = EmeraldNeon,
                            modifier = Modifier.weight(1f)
                        )
                        if (wheel.pct4Plus3Mod > 0.0) {
                            PlusStatMiniBox(
                                label = "4+ (3 mod.)",
                                value = "${String.format(Locale.US, "%.1f", wheel.pct4Plus3Mod)}%",
                                valueColor = EmeraldNeon,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        wheel.boletas.forEachIndexed { bIdx, nums ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f))
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.50f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Boleta #${bIdx + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                    Text(nums.joinToString(" · "), style = NumericCellStyle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                                TextButton(onClick = {
                                    viewModel.cargarCombinacionEnControl(nums)
                                    onGoToControl()
                                }) {
                                    Text("Cargar", color = EmeraldNeon, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = {
                            val txtAll = wheel.boletas.mapIndexed { i, n -> "B${i + 1}: ${n.joinToString(" - ")}" }.joinToString("\n")
                            clipboard.setText(AnnotatedString(txtAll))
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Copiar todas (${wheel.cantidadBoletas})", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            val plusCalendar by viewModel.plusCalendarState.collectAsState()
            plusCalendar?.let { cal ->
                Plus3BoletasCalendarCard(summary = cal)
            }
        }

        // Control real sorteo por sorteo (últimos 12 sorteos Nocturna Provincia)
        if (analisis.backtest.ultimosVerificados.isNotEmpty()) {
            item {
                GlassCard {
                    Text(
                        "Control real · Últimos ${analisis.backtest.ultimosVerificados.size} sorteos Plus",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Evaluados antes de cada sorteo (sin trampa ni datos futuros).",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        analisis.backtest.ultimosVerificados.forEach { v ->
                            val highlight = v.acertoCabeza || v.mejorAciertos >= 4
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (highlight) EmeraldNeon.copy(alpha = 0.13f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    )
                                    .border(
                                        1.dp,
                                        if (highlight) EmeraldNeon.copy(alpha = 0.6f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${formatFechaCortaAr(v.fechaIso)} · Cab. ${v.cabezaReal}" + if (v.acertoCabeza) " · ✓ CABEZA" else "",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (v.acertoCabeza) EmeraldNeon else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        if (v.numerosAcertados.isNotEmpty()) "Acertados: ${v.numerosAcertados.joinToString(" ")}" else "Sin aciertos en Plus",
                                        style = NumericCellStyle,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "Plus ${v.aciertosPlus}/8",
                                        style = NumericCellStyle,
                                        fontWeight = FontWeight.Bold,
                                        color = if (v.aciertosPlus >= 4) EmeraldNeon else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (analisis.backtest.tiene4Digitos && v.mejorAciertos > v.aciertosPlus) {
                                        Text(
                                            "${v.mejorModalidad} ${v.mejorAciertos}/8",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // C2) Trío de precisión (3 n°) y Núcleo (5 n°) basados en los 6 cruces
        if (analisis.trioPrecision.size == 3 || analisis.nucleo5.size == 5) {
            item {
                GlassCard(highlightBorder = true) {
                    Text("Trío de precisión (3 n°) · Núcleo (5 n°)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (analisis.detalleTrio.isNotBlank()) analisis.detalleTrio
                        else "Máxima separación (term. y dec. distintas) con consenso multi-familia.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (analisis.trioPrecision.size == 3) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Trío 3 n°", style = MaterialTheme.typography.labelLarge, color = GoldBright, fontWeight = FontWeight.Bold)
                            TextButton(onClick = {
                                clipboard.setText(AnnotatedString(analisis.trioPrecision.joinToString(" - ")))
                            }) {
                                Text("Copiar 3 n°", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            analisis.trioPrecision.forEach { num ->
                                GoldNumberPill(number = num, size = 46.dp)
                            }
                        }
                    }
                    if (analisis.nucleo5.size == 5) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Núcleo 5 n°", style = MaterialTheme.typography.labelLarge, color = EmeraldNeon, fontWeight = FontWeight.Bold)
                            TextButton(onClick = {
                                clipboard.setText(AnnotatedString(analisis.nucleo5.joinToString(" - ")))
                            }) {
                                Text("Copiar 5 n°", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            analisis.nucleo5.forEach { num ->
                                GoldNumberPill(number = num)
                            }
                        }
                    }
                    if (analisis.detalleCruces.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${analisis.detalleCruces.size} cruces activos: " + analisis.detalleCruces.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (analisis.backtest.chi2Presencia > 0.0) {
                        Spacer(Modifier.height(4.dp))
                        val uniformLabel = if (analisis.backtest.chi2Presencia < 123.2) "compatible con azar uniforme" else "con leve desvío muestral"
                        Text(
                            "Nota estadística: χ² = ${String.format(Locale.US, "%.1f", analisis.backtest.chi2Presencia)} (gl=99, $uniformLabel). El motor ordena cobertura y cruces, no garantiza aciertos.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // D) Combinaciones sugeridas coherentes (8/8 terminaciones, máxima cobertura ±1 = 24/100)
        item {
            GlassCard(highlightBorder = true) {
                Text("Combinaciones listas (8 números)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(
                    "8 terminaciones distintas sin choques ±1 para cubrir el máximo del tablero.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    analisis.combinacionesSugeridas.forEach { combo ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Opción #${combo.ranking}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                                    if (combo.etiquetaEstrategia.isNotBlank()) {
                                        Text(combo.etiquetaEstrategia, style = MaterialTheme.typography.labelSmall, color = GoldBright)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    TextButton(onClick = {
                                        clipboard.setText(AnnotatedString(combo.numeros.joinToString(" - ")))
                                    }) {
                                        Text("Copiar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick = {
                                        viewModel.cargarCombinacionEnControl(combo.numeros)
                                        onGoToControl()
                                    }) {
                                        Text("Cargar", color = EmeraldNeon, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                combo.numeros.forEach { num ->
                                    GoldNumberPill(number = num)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                combo.justificacion,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Detalle técnico colapsable (oculto por defecto para evitar ruido visual)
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
                            "Ver detalle técnico",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (showTechnical) "Tocar para ocultar cálculos" else "Top 15, patrones, terminaciones y tendencias",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        if (showTechnical) "Ocultar" else "Abrir",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                AnimatedVisibility(visible = showTechnical) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        Text(
                            "Nota transparente: en Nocturna Provincia (${analisis.totalSorteosAnalizados} sorteos reales), la correlación entre mitades es cercana a cero. Ningún algoritmo garantiza 4 aciertos en 1 boleta; el sistema maximiza cobertura usando ruedas disjuntas de 3 a 8 boletas sin repetir y mide cada sorteo con total honestidad.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Ranking ampliado (tocá para cargar)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            analisis.rankingCandidatos.take(15).forEachIndexed { idx, stat ->
                                CandidateExplanationRow(
                                    rank = idx + 1,
                                    stat = stat,
                                    selected = stat.numero in state.plusNumbers,
                                    onToggle = { viewModel.togglePlusNumber(stat.numero) }
                                )
                            }
                        }
                        BasicStatsCard(analisis = analisis)
                        PatternsStatsCard(analisis = analisis)
                        TemporalStatsCard(analisis = analisis)
                    }
                }
            }
        }

        item { ResponsibleGamingFooter() }
    }
}

@Composable
private fun WeightsControlPanel(
    pesos: PlusPesosMotor,
    topCombinaciones: Int,
    onUpdatePesos: (PlusPesosMotor) -> Unit,
    onUpdateTopN: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Ponderación personalizada del motor:", style = MaterialTheme.typography.labelMedium, color = GoldBright)
        WeightSliderRow("Frecuencia", pesos.pesoFrecuencia) { v -> onUpdatePesos(pesos.copy(pesoFrecuencia = v)) }
        WeightSliderRow("Atraso (gap)", pesos.pesoAtraso) { v -> onUpdatePesos(pesos.copy(pesoAtraso = v)) }
        WeightSliderRow("Patrones", pesos.pesoPatrones) { v -> onUpdatePesos(pesos.copy(pesoPatrones = v)) }
        WeightSliderRow("Temporal / Markov", pesos.pesoTemporalMarkov) { v -> onUpdatePesos(pesos.copy(pesoTemporalMarkov = v)) }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Cantidad combinaciones:", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(2, 4, 6).forEach { n ->
                    FilterChip(
                        selected = topCombinaciones == n,
                        onClick = { onUpdateTopN(n) },
                        label = { Text("Top $n") },
                        colors = plusChipColors()
                    )
                }
            }
        }
    }
}

@Composable
private fun WeightSliderRow(
    label: String,
    value: Double,
    onChange: (Double) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("${(value * 100).roundToInt()}%", style = NumericCellStyle, color = GoldBright)
        }
        Slider(
            value = value.toFloat().coerceIn(0f, 1f),
            onValueChange = { onChange(it.toDouble()) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = EmeraldNeon)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CandidateExplanationRow(
    rank: Int,
    stat: PlusNumeroStats,
    selected: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) EmeraldNeon.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            )
            .border(
                1.dp,
                if (selected) EmeraldNeon else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                RoundedCornerShape(10.dp)
            )
            .clickable { onToggle() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("#$rank", style = NumericCellStyle, color = GoldBright)
        TempNumberBadge(number = stat.numero, subLabel = "${stat.frecuenciaAbsoluta}x", isHot = stat.puntaje0a100 >= 75)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stat.explicacion,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Prob. ${String.format(Locale.US, "%.1f", stat.probCalibradaPct)}% · Fam. ${stat.consensoFamilias}/4 · Estab. ${stat.estabilidadPct.toInt()}% · ${if (selected) "En tu boleta" else "Tocar para sumar"}",
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) EmeraldNeon else if (stat.consensoFamilias >= 3) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BasicStatsCard(analisis: PlusResultadoAnalisis) {
    GlassCard {
        Text("Frecuencia y atraso de números", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(4.dp))
        Text(
            "Media de apariciones: ${String.format(Locale.US, "%.2f", analisis.mediaApariciones)} · Desvío estándar: ±${String.format(Locale.US, "%.2f", analisis.desvioEstandarApariciones)}",
            style = MaterialTheme.typography.labelMedium,
            color = GoldBright
        )
        Spacer(Modifier.height(10.dp))

        Text("Calientes (mayor frecuencia reciente y acumulada):", style = MaterialTheme.typography.labelMedium, color = HotCoral)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            analisis.calientes.take(10).forEach { s ->
                MiniBadgePill("${s.numero} (${s.frecuenciaAbsoluta}x)", HotCoral)
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Fríos (menor aparición en ventana):", style = MaterialTheme.typography.labelMedium, color = EmeraldNeon)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            analisis.frios.take(10).forEach { s ->
                MiniBadgePill("${s.numero} (${s.frecuenciaAbsoluta}x)", EmeraldNeon)
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Mayor atraso (sorteos sin salir):", style = MaterialTheme.typography.labelMedium, color = PendingAmber)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            analisis.mayorAtraso.take(10).forEach { s ->
                MiniBadgePill("${s.numero} (-${s.atrasoSorteos})", PendingAmber)
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Números fuera de lo común: ${if (analisis.outliers.isEmpty()) "Ninguno en este período" else "${analisis.outliers.size} destacados"}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (analisis.outliers.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                analisis.outliers.take(8).forEach { o ->
                    val sign = if (o.zScore >= 0) "+" else ""
                    MiniBadgePill("${o.numero} (z=$sign${String.format(Locale.US, "%.1f", o.zScore)})", GoldBright)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PatternsStatsCard(analisis: PlusResultadoAnalisis) {
    val p = analisis.patrones
    GlassCard {
        Text("Pares, tríos y terminaciones frecuentes", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlusStatMiniBox(
                label = "Pares / Impares",
                value = "${String.format(Locale.US, "%.1f", p.pctPares)}% / ${String.format(Locale.US, "%.1f", p.pctImpares)}%",
                valueColor = GoldBright,
                modifier = Modifier.weight(1f)
            )
            PlusStatMiniBox(
                label = "Altos / Bajos",
                value = "${String.format(Locale.US, "%.1f", p.pctAltos)}% / ${String.format(Locale.US, "%.1f", p.pctBajos)}%",
                valueColor = EmeraldNeon,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Suma de dígitos modal: ${p.rangoSumaDigitosModal} (boleta 8: ${p.rangoSuma8SugeridaMin}–${p.rangoSuma8SugeridaMax}) · Repeticiones del sorteo previo: ${String.format(Locale.US, "%.2f", p.promedioRepeticionesAnterior)} (último: ${p.ultimoSorteoRepetidos})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(10.dp))
        Text("Pares más frecuentes:", style = MaterialTheme.typography.labelMedium, color = GoldBright)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            p.paresFrecuentes.take(8).forEach { pair ->
                MiniBadgePill("${pair.numeros.joinToString("-")} (${pair.apariciones}x)", GoldBright)
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Tríos más frecuentes:", style = MaterialTheme.typography.labelMedium, color = EmeraldNeon)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            p.triosFrecuentes.take(6).forEach { trio ->
                MiniBadgePill("${trio.numeros.joinToString("-")} (${trio.apariciones}x)", EmeraldNeon)
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Terminaciones (0–9) con frecuencia y atraso:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            p.terminaciones.forEach { t ->
                MiniBadgePill("Term.${t.digito}: ${String.format(Locale.US, "%.1f", t.porcentaje)}% · atr.${t.atrasoSorteos}", MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Distribución por decena:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        val maxDecPct = p.distribucionDecenas.maxOfOrNull { it.porcentaje }?.coerceAtLeast(1.0) ?: 10.0
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            p.distribucionDecenas.forEach { d ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(d.etiqueta, style = NumericCellStyle, modifier = Modifier.width(56.dp))
                    LinearProgressIndicator(
                        progress = { (d.porcentaje / maxDecPct).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = EmeraldNeon,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text("${String.format(Locale.US, "%.1f", d.porcentaje)}%", style = NumericCellStyle, modifier = Modifier.width(46.dp))
                }
            }
        }
    }
}

@Composable
private fun TemporalStatsCard(analisis: PlusResultadoAnalisis) {
    GlassCard {
        Text("Tendencias por día de la semana", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.dp))

        Text("Secuencias probables después del último sorteo (${formatFechaAr(analisis.fechaUltimoSorteo)}):", style = MaterialTheme.typography.labelMedium, color = GoldBright)
        Spacer(Modifier.height(4.dp))
        val topMarkov = analisis.rankingCandidatos.sortedByDescending { it.markovLift }.take(8)
        topMarkov.forEach { m ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Número ${m.numero} · Repetición ${String.format(Locale.US, "%.2f", m.markovLift)}x", style = MaterialTheme.typography.labelMedium)
                Text("P=${String.format(Locale.US, "%.1f", m.probabilidadMarkov * 100)}%", style = NumericCellStyle, color = EmeraldNeon)
            }
        }

        if (analisis.tendenciasDiaSemana.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Tendencia por día de la semana:", style = MaterialTheme.typography.labelMedium, color = EmeraldNeon)
            Spacer(Modifier.height(4.dp))
            analisis.tendenciasDiaSemana.forEach { dow ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${dow.diaNombre} (${dow.cantidadSorteos} sort.)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(dow.numerosTop.joinToString(" · "), style = NumericCellStyle, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                }
            }
        }

        if (analisis.estacionalidadMensual.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Estacionalidad mensual:", style = MaterialTheme.typography.labelMedium, color = GoldBright)
            Spacer(Modifier.height(4.dp))
            analisis.estacionalidadMensual.forEach { mes ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${mes.etiquetaMes} (${mes.cantidadSorteos})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(mes.numerosTop.joinToString(" · "), style = NumericCellStyle, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PlusStatMiniBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MiniBadgePill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = color, fontSize = 11.sp)
    }
}

@Composable
private fun plusChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
    labelColor = MaterialTheme.colorScheme.onSurface,
    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
    selectedLabelColor = MaterialTheme.colorScheme.primary
)

@Composable
private fun plusTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    cursorColor = MaterialTheme.colorScheme.primary
)
