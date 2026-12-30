package com.quinielazero.app.v12.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quinielazero.app.R
import com.quinielazero.app.core.model.formatFechaAr
import com.quinielazero.app.core.model.formatFechaCortaAr
import com.quinielazero.app.core.model.toFechaAr
import com.quinielazero.app.ui.MainUiState
import com.quinielazero.app.ui.QuinielaViewModel
import com.quinielazero.app.ui.screens.AppTab
import com.quinielazero.app.ui.screens.OracleCrossScreen
import com.quinielazero.app.v12.data.repository.OracleV12CacheLogic
import kotlinx.coroutines.launch
import com.quinielazero.app.ui.theme.CyanNeon
import com.quinielazero.app.ui.theme.NumericCellStyle
import com.quinielazero.app.ui.theme.PendingAmber
import com.quinielazero.app.ui.theme.VerifiedGreen
import com.quinielazero.app.v12.data.model.EnsembleResultV12
import com.quinielazero.app.v12.data.model.LoteriaV12Bundle
import com.quinielazero.app.v12.data.model.NotaPersonalV12
import com.quinielazero.app.v12.data.model.ReporteV12Completo
import com.quinielazero.app.v12.data.model.WatchlistItemV12
import com.quinielazero.app.v12.data.repository.LOTERIAS_V12_ORDEN
import com.quinielazero.app.v12.data.repository.OracleRepository
import com.quinielazero.app.v12.data.repository.OracleV12Math
import com.quinielazero.app.v12.ui.components.ConfidenceBadge
import com.quinielazero.app.v12.ui.components.RankingCard
import com.quinielazero.app.v12.ui.components.ScoreBar
import com.quinielazero.app.v12.ui.components.SimpleBarChart
import com.quinielazero.app.v12.ui.components.SimpleLineChart
import com.quinielazero.app.v12.ui.components.StatCard
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.UUID

private enum class SuiteSeccion(val label: String) {
    ORACULO("Sugerencias"),
    CRUCES("Cruces 5Q"),
    ENSEMBLE("Ensemble"),
    HISTORIAL("Historial"),
    ESTADISTICAS("Estadísticas"),
    SEGUIMIENTO("Seguimiento"),
    NOTAS("Notas"),
    METODOLOGIA("Metodología"),
    METRICAS("Métricas")
}

private enum class StatsSubtab(val label: String) {
    ALEATORIEDAD("Aleatoriedad"),
    FRECUENCIAS("Frecuencias"),
    MONTE_CARLO("Monte Carlo"),
    PATRONES("Patrones"),
    COMPARACION("Comparar 6"),
    EV("Valor Esperado")
}

@Composable
private fun V12Card(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

@Composable
fun OracleV12SuiteScreen(
    state: MainUiState,
    viewModel: QuinielaViewModel,
    snackbarHostState: SnackbarHostState,
    onNavigateToTab: (AppTab) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) { OracleRepository(context) }
    var reporte by remember(repo) { mutableStateOf(repo.cargarReporte()) }
    var actualizando by remember { mutableStateOf(false) }
    var avisoSync by remember { mutableStateOf<String?>(null) }
    var usaRemoto by remember(repo) { mutableStateOf(repo.obtenerOrigenEsRemoto()) }

    val okMsg = stringResource(R.string.v13_refresh_ok)
    val sameMsg = stringResource(R.string.v13_refresh_same)
    val errMsg = stringResource(R.string.v13_refresh_err)

    fun ejecutarActualizacion(silencioso: Boolean) {
        if (actualizando) return
        actualizando = true
        scope.launch {
            val res = repo.actualizarDesdeRemoto()
            res.onSuccess { (nuevo, cambio) ->
                reporte = nuevo
                usaRemoto = repo.obtenerOrigenEsRemoto()
                if (!silencioso) {
                    avisoSync = if (cambio) okMsg else sameMsg
                }
            }.onFailure {
                if (!silencioso) {
                    avisoSync = errMsg
                }
            }
            actualizando = false
        }
    }

    LaunchedEffect(repo) {
        ejecutarActualizacion(silencioso = true)
    }

    val repActual = reporte

    if (repActual == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Reporte estadístico offline no disponible.",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        return
    }

    var seccion by remember { mutableStateOf(SuiteSeccion.ORACULO) }
    var loteriaSel by remember { mutableStateOf("PROVINCIA") }
    var posSel by remember { mutableIntStateOf(0) }
    var metodoDetalleNombre by remember { mutableStateOf<String?>(null) }

    val savedPesos = remember(repo) { repo.cargarPesos() }
    val pesosEstado = remember {
        mutableStateMapOf<String, Double>().apply {
            val nombres = repActual.loterias["PROVINCIA"]?.recomendacion?.posiciones?.firstOrNull()
                ?.detalleMetodos?.map { it.nombre }.orEmpty()
            nombres.forEach { n -> put(n, savedPesos[n] ?: 1.0) }
        }
    }

    val bundle = repActual.loterias[loteriaSel] ?: repActual.loterias.values.first()
    val safePos = posSel.coerceIn(0, (bundle.recomendacion.cifrasReales - 1).coerceAtLeast(0))
    val posicionesRecalc = remember(bundle, pesosEstado.toMap()) {
        bundle.recomendacion.posiciones.map { ens ->
            OracleV12Math.recalcularEnsemble(ens, pesosEstado.toMap())
        }
    }
    val ensActual = posicionesRecalc.getOrElse(safePos) { bundle.recomendacion.posiciones.first() }
    val combosRecalc = remember(posicionesRecalc) {
        OracleV12Math.recalcularCombinaciones(posicionesRecalc, posicionesRecalc.indices.toList(), topN = 5)
    }

    // Vista detalle de método individual si el usuario tocó un método
    val metodoObj = metodoDetalleNombre?.let { nombre ->
        ensActual.detalleMetodos.firstOrNull { it.nombre == nombre }
    }
    if (metodoObj != null) {
        MethodDetailContent(
            loteria = bundle.nombre,
            etiquetaPos = ensActual.etiquetaPosicion,
            metodo = metodoObj,
            ensemble = ensActual,
            onBack = { metodoDetalleNombre = null }
        )
        return
    }

    val fechaReportAr = OracleV12CacheLogic.formatearFechaUtcAr(repActual.generadoUtc)
    val origenTexto = if (usaRemoto) stringResource(R.string.v13_origin_remote) else stringResource(R.string.v13_origin_local)

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.v12_suite_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("oracle_title")
                    )
                    Text(
                        text = "${repActual.totalSorteosReales} sorteos · $fechaReportAr · $origenTexto",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { ejecutarActualizacion(silencioso = false) },
                    enabled = !actualizando,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 36.dp).testTag("oracle_refresh_btn")
                ) {
                    if (actualizando) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.v13_refresh_busy), fontSize = 11.sp)
                    } else {
                        Text(stringResource(R.string.v13_refresh_btn), fontSize = 11.sp)
                    }
                }
            }
            avisoSync?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SuiteSeccion.entries.forEach { sec ->
                    FilterChip(
                        selected = seccion == sec,
                        onClick = { seccion = sec },
                        label = { Text(sec.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(),
                        modifier = Modifier.heightIn(min = 38.dp).testTag("oracle_tab_${sec.name}")
                    )
                }
            }
        }

        if (seccion == SuiteSeccion.CRUCES) {
            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                OracleCrossScreen(state, viewModel, snackbarHostState, onNavigateToTab)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (seccion !in setOf(SuiteSeccion.METODOLOGIA, SuiteSeccion.METRICAS, SuiteSeccion.NOTAS, SuiteSeccion.SEGUIMIENTO)) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LOTERIAS_V12_ORDEN.filter { it in repActual.loterias }.forEach { lot ->
                                val cif = repActual.loterias[lot]?.validacion?.cifrasReales ?: 4
                                FilterChip(
                                    selected = loteriaSel == lot,
                                    onClick = {
                                        loteriaSel = lot
                                        posSel = 0
                                    },
                                    label = { Text("${lot.lowercase().replaceFirstChar { it.uppercase() }} (${cif}D)", maxLines = 1) },
                                    modifier = Modifier.heightIn(min = 38.dp)
                                )
                            }
                        }
                    }
                }

                when (seccion) {
                    SuiteSeccion.ORACULO -> item {
                        OracleV12Content(
                            bundle = bundle,
                            ensActual = ensActual,
                            posicionesRecalc = posicionesRecalc,
                            safePos = safePos,
                            combos = combosRecalc,
                            onSelectPos = { posSel = it },
                            onVerMetodo = { metodoDetalleNombre = it },
                            onAbrirEnsemble = { seccion = SuiteSeccion.ENSEMBLE }
                        )
                    }
                    SuiteSeccion.ENSEMBLE -> item {
                        EnsembleContent(
                            ensActual = ensActual,
                            pesosEstado = pesosEstado,
                            onReset = {
                                pesosEstado.keys.forEach { pesosEstado[it] = 1.0 }
                                repo.guardarPesos(pesosEstado.toMap())
                            },
                            onAplicar = {
                                repo.guardarPesos(pesosEstado.toMap())
                            }
                        )
                    }
                    SuiteSeccion.HISTORIAL -> item {
                        OracleHistoryContent(bundle = bundle)
                    }
                    SuiteSeccion.ESTADISTICAS -> item {
                        StatsHubContent(reporte = repActual, bundle = bundle, safePos = safePos, onSelectPos = { posSel = it })
                    }
                    SuiteSeccion.SEGUIMIENTO -> item {
                        WatchlistContent(repo = repo, state = state)
                    }
                    SuiteSeccion.NOTAS -> item {
                        NotesContent(repo = repo)
                    }
                    SuiteSeccion.METODOLOGIA -> item {
                        MethodologyContent(bundle = bundle)
                    }
                    SuiteSeccion.METRICAS -> item {
                        MetricsContent(reporte = repActual)
                    }
                    SuiteSeccion.CRUCES -> Unit
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OracleV12Content(
    bundle: LoteriaV12Bundle,
    ensActual: EnsembleResultV12,
    posicionesRecalc: List<EnsembleResultV12>,
    safePos: Int,
    combos: List<com.quinielazero.app.v12.data.model.CombinacionSugeridaV12>,
    onSelectPos: (Int) -> Unit,
    onVerMetodo: (String) -> Unit,
    onAbrirEnsemble: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        V12Card {
            Text(stringResource(R.string.v12_oracle_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "${bundle.nombre} · ${bundle.recomendacion.cifrasReales} cifras reales · Último: ${formatFechaAr(bundle.recomendacion.fechaUltimoSorteoIso)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.v12_oracle_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                posicionesRecalc.forEachIndexed { idx, p ->
                    FilterChip(
                        selected = idx == safePos,
                        onClick = { onSelectPos(idx) },
                        label = { Text(p.etiquetaPosicion, maxLines = 1) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    ensActual.detalleMetodos.firstOrNull()?.let { onVerMetodo(it.nombre) }
                }) {
                    Text(stringResource(R.string.v12_oracle_cta_detail))
                }
                OutlinedButton(onClick = onAbrirEnsemble) {
                    Text("Ajustar pesos")
                }
            }
        }

        Text(
            text = "Top 5 dígitos · ${ensActual.etiquetaPosicion}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        ensActual.ranking.take(5).forEach { d ->
            RankingCard(
                etiquetaNumero = "Dígito $d",
                score100 = ensActual.scoresFinales[d] * 100.0,
                confianza = ensActual.confianzaPorDigito[d],
                metodos = ensActual.metodosRespaldo[d],
                onMetodoClick = onVerMetodo
            )
        }

        Text(
            text = "Combinaciones rankeadas (${bundle.recomendacion.cifrasReales} cifras)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        combos.forEach { c ->
            RankingCard(
                etiquetaNumero = c.numero,
                score100 = c.score100,
                confianza = c.confianza,
                metodos = c.metodosRespaldo,
                onMetodoClick = onVerMetodo
            )
        }
    }
}

@Composable
private fun MethodDetailContent(
    loteria: String,
    etiquetaPos: String,
    metodo: com.quinielazero.app.v12.data.model.MetodoScoreV12,
    ensemble: EnsembleResultV12,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TextButton(onClick = onBack) { Text("← Volver al Oráculo") }
            V12Card {
                Text(metodo.nombre, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("$loteria · $etiquetaPos · Peso actual: ${String.format(Locale.US, "%.1f%%", metodo.pesoNormalizado * 100.0)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(metodo.descripcion, style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            V12Card {
                Text("Scores del método (0..9)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                SimpleBarChart(
                    valores = metodo.scores.map { it * 100.0 },
                    etiquetas = (0..9).map { it.toString() },
                    colorBarra = CyanNeon
                )
            }
        }
        item {
            V12Card {
                Text("Comparación vs. Ensemble", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                metodo.ranking.forEachIndexed { pos, d ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#${pos + 1} · Dígito $d", style = NumericCellStyle, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Método ${String.format(Locale.US, "%.1f", metodo.scores[d] * 100.0)}  |  Ensemble ${String.format(Locale.US, "%.1f", ensemble.scoresFinales[d] * 100.0)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnsembleContent(
    ensActual: EnsembleResultV12,
    pesosEstado: MutableMap<String, Double>,
    onReset: () -> Unit,
    onAplicar: () -> Unit
) {
    var guardadoMsg by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        V12Card {
            Text(stringResource(R.string.v12_ensemble_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "Ajustá la ponderación de los 8 métodos y observá el ranking resultante en tiempo real.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ensActual.detalleMetodos.forEach { m ->
                val actual = (pesosEstado[m.nombre] ?: 1.0).toFloat()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(m.nombre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            String.format(Locale.US, "%.1f%%", m.pesoNormalizado * 100.0),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = actual,
                        onValueChange = {
                            pesosEstado[m.nombre] = it.toDouble()
                            guardadoMsg = false
                        },
                        valueRange = 0f..5f
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    onAplicar()
                    guardadoMsg = true
                }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.v12_ensemble_apply))
                }
                OutlinedButton(onClick = {
                    onReset()
                    guardadoMsg = false
                }) {
                    Text(stringResource(R.string.v12_ensemble_reset))
                }
            }
            if (guardadoMsg) {
                Text("Configuración guardada localmente.", style = MaterialTheme.typography.labelSmall, color = VerifiedGreen)
            }
        }
        V12Card {
            Text("Vista previa ranking · ${ensActual.etiquetaPosicion}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            ensActual.ranking.take(5).forEach { d ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("D$d", style = NumericCellStyle, fontWeight = FontWeight.Bold)
                    ScoreBar(ensActual.scoresFinales[d] * 100.0, modifier = Modifier.weight(1f))
                    ConfidenceBadge(ensActual.confianzaPorDigito[d])
                }
            }
        }
    }
}

@Composable
private fun OracleHistoryContent(bundle: LoteriaV12Bundle) {
    val h = bundle.historialCausal
    val mediaPos = if (h.pctPorPosicion.isNotEmpty()) h.pctPorPosicion.values.average() else 0.0
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        V12Card {
            Text(stringResource(R.string.v12_history_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.v12_history_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Top-1 / dígito", String.format(Locale.US, "%.2f%%", mediaPos), "Azar: 10.00%", Modifier.weight(1f))
                StatCard("Top-3 / dígito", String.format(Locale.US, "%.2f%%", h.pctTop3Digito), "Azar: 30.00%", Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Top-5 / dígito", String.format(Locale.US, "%.2f%%", h.pctTop5Digito), "Azar: 50.00%", Modifier.weight(1f))
                StatCard("Exacto", String.format(Locale.US, "%.2f%%", h.pctExacto), String.format(Locale.US, "Azar: %.2f%%", h.pctExactoAzar), Modifier.weight(1f))
            }
        }

        V12Card {
            Text("Rendimiento causal por método (Top-1 y Top-5)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            h.evaluacionMetodos.forEach { m ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(m.metodo, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text(
                        String.format(Locale.US, "Top1 %.1f%% | Top5 %.1f%%", m.pctTop1, m.pctTop5),
                        style = NumericCellStyle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        V12Card {
            Text("Coincidencias por sorteo reciente (evaluación causal)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            val serie = h.registrosRecientes.map { reg ->
                if (reg.coincidenciasPosicion.isEmpty()) 0.0
                else reg.coincidenciasPosicion.count { it } * 100.0 / reg.coincidenciasPosicion.size
            }
            SimpleLineChart(serie = serie, referencia = 10.0)
            Spacer(Modifier.height(6.dp))
            h.registrosRecientes.takeLast(12).reversed().forEach { r ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatFechaCortaAr(r.fechaIso), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Sug: ${r.sugerido}  |  Real: ${r.real}", style = NumericCellStyle, fontSize = 12.sp)
                    Text("${r.coincidenciasPosicion.count { it }}/${r.coincidenciasPosicion.size}", style = MaterialTheme.typography.labelSmall, color = if (r.aciertoExacto) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun StatsHubContent(
    reporte: ReporteV12Completo,
    bundle: LoteriaV12Bundle,
    safePos: Int,
    onSelectPos: (Int) -> Unit
) {
    var subtab by remember { mutableStateOf(StatsSubtab.ALEATORIEDAD) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatsSubtab.entries.forEach { st ->
                FilterChip(selected = subtab == st, onClick = { subtab = st }, label = { Text(st.label, maxLines = 1) })
            }
        }

        when (subtab) {
            StatsSubtab.ALEATORIEDAD -> {
                val r = bundle.aleatoriedad
                V12Card {
                    Text("Pruebas de aleatoriedad · ${bundle.nombre} (${r.cifrasReales} cifras)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("χ² global", String.format(Locale.US, "%.2f", r.chi2Global), String.format(Locale.US, "p = %.4f", r.chi2GlobalP), Modifier.weight(1f))
                        StatCard("Entropía media", String.format(Locale.US, "%.4f", r.entropiaMediaBits), "máx 3.3219 bits", Modifier.weight(1f))
                    }
                    Text(
                        text = "Pares (00–99) p = ${String.format(Locale.US, "%.4f", r.paresP)}  ·  Tríos p = ${r.triosP?.let { String.format(Locale.US, "%.4f", it) } ?: "N/A"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider()
                    r.posiciones.forEach { p ->
                        Text(
                            text = "${p.etiqueta}: χ²=${String.format(Locale.US, "%.2f", p.chi2)} (p=${String.format(Locale.US, "%.3f", p.pValor)}) · Rachas p=${String.format(Locale.US, "%.3f", p.rachasP)} · KS p=${String.format(Locale.US, "%.3f", p.ksP)} · H=${String.format(Locale.US, "%.4f", p.entropiaBits)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            StatsSubtab.FRECUENCIAS -> {
                val freqs = bundle.frecuencias
                val f = freqs.getOrElse(safePos) { freqs.first() }
                V12Card {
                    Text("Frecuencias e IC 95% de Wilson · ${f.etiquetaPosicion}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        freqs.forEachIndexed { idx, fr ->
                            FilterChip(selected = idx == safePos, onClick = { onSelectPos(idx) }, label = { Text(fr.etiquetaPosicion) })
                        }
                    }
                    SimpleBarChart(
                        valores = f.filas.map { it.proporcion * 100.0 },
                        referencia = 10.0,
                        etiquetas = (0..9).map { it.toString() }
                    )
                    Text("Cobertura IC 95%: ${String.format(Locale.US, "%.1f%%", f.coberturaIc95 * 100.0)} · p(χ²) = ${String.format(Locale.US, "%.4f", f.chi2P)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    f.filas.forEach { rw ->
                        Text(
                            text = "D${rw.digito}: ${rw.observado} (${String.format(Locale.US, "%.2f%%", rw.proporcion * 100.0)})  IC95 [${String.format(Locale.US, "%.2f", rw.icInferior * 100.0)}–${String.format(Locale.US, "%.2f", rw.icSuperior * 100.0)}%]  p=${String.format(Locale.US, "%.3f", rw.pValor)}",
                            style = NumericCellStyle,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            StatsSubtab.MONTE_CARLO -> {
                val mc = bundle.monteCarlo
                V12Card {
                    Text("Monte Carlo · ${mc.nSimulaciones} sorteos sintéticos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("TVD media", String.format(Locale.US, "%.5f", mc.tvdMedia), "menor = más similar", Modifier.weight(1f))
                        StatCard("KS p mínimo", String.format(Locale.US, "%.4f", mc.ksPMin), if (mc.consistenteAzar95) "Consistente 95%" else "Desvío detectado", Modifier.weight(1f))
                    }
                    mc.posiciones.forEach { p ->
                        Text(
                            text = "${p.etiqueta}: TVD=${String.format(Locale.US, "%.4f", p.tvd)} · KL=${String.format(Locale.US, "%.5f", p.kl)} · KS p=${String.format(Locale.US, "%.4f", p.ksP)} · ${p.dentroBanda95}/10 en banda 95%",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            StatsSubtab.PATRONES -> {
                val pat = bundle.patrones
                V12Card {
                    Text("Patrones descriptivos · ${bundle.nombre} (${pat.cifrasReales}D)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("Pares (unidad)", String.format(Locale.US, "%.2f%%", pat.proporcionPares * 100.0), String.format(Locale.US, "p = %.4f", pat.paridadP), Modifier.weight(1f))
                        StatCard("Suma media", String.format(Locale.US, "%.3f", pat.sumaMediaObs), String.format(Locale.US, "Esp: %.1f", pat.sumaMediaEsp), Modifier.weight(1f))
                    }
                    Text("Top 5 terminaciones:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Text(pat.terminacionesTop.take(5).joinToString("  ·  ") { "${it.valor} (${it.conteo})" }, style = NumericCellStyle, fontSize = 12.sp)
                    if (pat.triosTop.isNotEmpty()) {
                        Text("Top 5 tríos:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text(pat.triosTop.take(5).joinToString("  ·  ") { "${it.valor} (${it.conteo})" }, style = NumericCellStyle, fontSize = 12.sp)
                    }
                }
            }
            StatsSubtab.COMPARACION -> {
                val cg = reporte.comparacionGlobal
                V12Card {
                    Text("Homogeneidad χ² entre las ${cg.loterias.size} loterías", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    cg.posiciones.forEach { p ->
                        Text(
                            text = "${p.etiqueta} (${p.cantidadLoterias} lot.): χ²=${String.format(Locale.US, "%.2f", p.chi2)} · gl=${p.gl} · p=${String.format(Locale.US, "%.4f", p.pValor)} · ${if (p.homogeneas) "Homogéneas" else "Diferencia"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            StatsSubtab.EV -> {
                ExpectedValueStatsCard(maxCifras = bundle.validacion.cifrasReales, loteria = bundle.nombre)
            }
        }
    }
}

@Composable
private fun ExpectedValueStatsCard(maxCifras: Int, loteria: String) {
    var cifras by remember(maxCifras) { mutableIntStateOf(minOf(2, maxCifras)) }
    var alcance by remember { mutableIntStateOf(1) }
    var valorResTxt by remember { mutableStateOf("70") }
    var costoTxt by remember { mutableStateOf("1") }

    val res = OracleV12Math.calcularEV(
        cifras = cifras,
        alcance = alcance,
        valorResultado = valorResTxt.toDoubleOrNull() ?: 0.0,
        costoUnitario = costoTxt.toDoubleOrNull() ?: 0.0
    )

    V12Card {
        Text(stringResource(R.string.v12_ev_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.v12_ev_formula), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Lotería: $loteria (máx $maxCifras cifras reales). Cálculo estadístico independiente, sin vínculo con el Oráculo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..maxCifras).forEach { c ->
                FilterChip(selected = cifras == c, onClick = { cifras = c }, label = { Text("${c}C") })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1, 5, 10, 20).forEach { a ->
                FilterChip(selected = alcance == a, onClick = { alcance = a }, label = { Text("A los $a") })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = valorResTxt,
                onValueChange = { valorResTxt = it },
                label = { Text("Valor resultado") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = costoTxt,
                onValueChange = { costoTxt = it },
                label = { Text("Costo unitario") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        if (res != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Probabilidad", String.format(Locale.US, "%.4f%%", res.probabilidad * 100.0), "", Modifier.weight(1f))
                StatCard("EV", String.format(Locale.US, "%.4f", res.valorEsperado), String.format(Locale.US, "Equil: %.1f", res.valorEquilibrio), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun WatchlistContent(repo: OracleRepository, state: MainUiState) {
    var items by remember { mutableStateOf(repo.cargarWatchlist()) }
    var nuevoNum by remember { mutableStateOf("") }
    var lotTxt by remember { mutableStateOf("PROVINCIA") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        V12Card {
            Text(stringResource(R.string.v12_watchlist_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LOTERIAS_V12_ORDEN.filter { it != "QUINIELA PLUS" }.forEach { l ->
                    FilterChip(selected = lotTxt == l, onClick = { lotTxt = l }, label = { Text(l.lowercase().replaceFirstChar { it.uppercase() }) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = nuevoNum,
                    onValueChange = { nuevoNum = it.filter(Char::isDigit).take(4) },
                    label = { Text("Número (2–4 cifras)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (nuevoNum.length in 2..4) {
                        val upd = (listOf(WatchlistItemV12(nuevoNum, lotTxt)) + items).distinct()
                        items = upd
                        repo.guardarWatchlist(upd)
                        nuevoNum = ""
                    }
                }) { Text("Agregar") }
            }
        }
        items.forEach { it ->
            val coincidencias = state.allDraws
                .filter { d -> d.loteria.dbValue == it.loteria && d.numeros.any { n -> n.endsWith(it.numero) } }
                .take(3)
            V12Card {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${it.numero} · ${it.loteria}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (coincidencias.isEmpty()) "Sin apariciones recientes registradas."
                            else "Última: ${formatFechaAr(coincidencias.first().fechaIso)} (${coincidencias.first().turno.label})",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (coincidencias.isNotEmpty()) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        val upd = items.filterNot { x -> x == it }
                        items = upd
                        repo.guardarWatchlist(upd)
                    }) { Text("Quitar") }
                }
            }
        }
    }
}

@Composable
private fun NotesContent(repo: OracleRepository) {
    var notas by remember { mutableStateOf(repo.cargarNotas()) }
    var busqueda by remember { mutableStateOf("") }
    var titulo by remember { mutableStateOf("") }
    var cuerpo by remember { mutableStateOf("") }
    var etiqueta by remember { mutableStateOf("") }

    val filtradas = remember(notas, busqueda) {
        val q = busqueda.trim().lowercase()
        if (q.isEmpty()) notas
        else notas.filter { it.titulo.lowercase().contains(q) || it.cuerpo.lowercase().contains(q) || it.etiqueta.lowercase().contains(q) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        V12Card {
            Text(stringResource(R.string.v12_notes_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = titulo, onValueChange = { titulo = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = cuerpo, onValueChange = { cuerpo = it }, label = { Text("Observación") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = etiqueta, onValueChange = { etiqueta = it }, label = { Text("Etiqueta") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                if (titulo.isNotBlank() || cuerpo.isNotBlank()) {
                    val nueva = NotaPersonalV12(
                        id = UUID.randomUUID().toString(),
                        titulo = titulo.ifBlank { "Nota" },
                        cuerpo = cuerpo,
                        etiqueta = etiqueta.ifBlank { "General" },
                        fechaAr = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).toFechaAr()
                    )
                    val upd = listOf(nueva) + notas
                    notas = upd
                    repo.guardarNotas(upd)
                    titulo = ""
                    cuerpo = ""
                    etiqueta = ""
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Guardar nota") }
        }
        OutlinedTextField(value = busqueda, onValueChange = { busqueda = it }, label = { Text("Buscar por texto o etiqueta") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        filtradas.forEach { n ->
            V12Card {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(n.titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${n.fechaAr} · #${n.etiqueta}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = {
                        val upd = notas.filterNot { x -> x.id == n.id }
                        notas = upd
                        repo.guardarNotas(upd)
                    }) { Text("Borrar") }
                }
                if (n.cuerpo.isNotBlank()) {
                    Text(n.cuerpo, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun MethodologyContent(bundle: LoteriaV12Bundle) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        V12Card {
            Text(stringResource(R.string.v12_methodology_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.v12_methodology_intro), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.v12_methodology_confidence), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.v12_methodology_ev), style = MaterialTheme.typography.bodySmall)
        }
        V12Card {
            Text("Los 8 métodos de scoring", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            bundle.recomendacion.posiciones.firstOrNull()?.detalleMetodos.orEmpty().forEach { m ->
                Text("• ${m.nombre}: ${m.descripcion}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun MetricsContent(reporte: ReporteV12Completo) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        V12Card {
            Text(stringResource(R.string.v12_metrics_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Sorteos reales", "${reporte.totalSorteosReales}", "5 loterías + Plus", Modifier.weight(1f))
                StatCard("Motor Python", String.format(Locale.US, "%.2fs", reporte.tiempoTotalSeg), "v${reporte.versionMotor}", Modifier.weight(1f))
            }
        }
        reporte.loterias.values.forEach { b ->
            val mediaTop1 = if (b.historialCausal.pctPorPosicion.isNotEmpty()) b.historialCausal.pctPorPosicion.values.average() else 0.0
            val cobIc = if (b.frecuencias.isNotEmpty()) b.frecuencias.map { it.coberturaIc95 }.average() * 100.0 else 0.0
            V12Card {
                Text("${b.nombre} (${b.validacion.cifrasReales} cifras · ${b.validacion.totalFilas} sorteos)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("χ² global p = ${String.format(Locale.US, "%.4f", b.aleatoriedad.chi2GlobalP)} · Entropía = ${String.format(Locale.US, "%.4f", b.aleatoriedad.entropiaMediaBits)} bits · IC95 = ${String.format(Locale.US, "%.1f%%", cobIc)}", style = MaterialTheme.typography.bodySmall)
                Text("Walk-forward: Top1 ${String.format(Locale.US, "%.2f%%", mediaTop1)} (azar 10%) · Top5 ${String.format(Locale.US, "%.2f%%", b.historialCausal.pctTop5Digito)} (azar 50%) · ensemble ${String.format(Locale.US, "%.1f", b.tiempoEnsembleMs)} ms", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
