package com.quinielazero.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quinielazero.app.core.analytics.CrucetaDiagram
import com.quinielazero.app.core.analytics.PiramideDiagram
import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.formatFechaAr
import com.quinielazero.app.core.model.formatFechaCortaAr
import com.quinielazero.app.ui.MainUiState
import com.quinielazero.app.ui.QuinielaViewModel
import com.quinielazero.app.ui.components.GlassCard
import com.quinielazero.app.ui.components.GoldNumberPill
import com.quinielazero.app.ui.components.ResponsibleGamingFooter
import com.quinielazero.app.ui.theme.NumericCellStyle
import com.quinielazero.app.ui.theme.NumericDisplayStyle
import com.quinielazero.app.ui.theme.VerifiedGreen
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OracleCrossScreen(
    state: MainUiState,
    viewModel: QuinielaViewModel,
    snackbarHostState: SnackbarHostState,
    onNavigateToTab: (AppTab) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val report = state.oracleReport
    var showAnalisis by remember { mutableStateOf(false) }
    var showMetodosDetalle by remember { mutableStateOf(false) }
    var showAudit15 by remember { mutableStateOf(false) }
    var showSesgo by remember { mutableStateOf(false) }

    fun copyText(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        scope.launch { snackbarHostState.showSnackbar("Copiado: $text") }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
        selectedLabelColor = MaterialTheme.colorScheme.primary
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + 5-Lottery Switcher + Pool Size Switcher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Oráculo",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "5 quinielas · Solo números",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        listOf(3, 5, 8, 10).forEach { sz ->
                            val selected = (report?.poolSize ?: 3) == sz
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectOraclePoolSize(sz) },
                                label = { Text("$sz n°", fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                                colors = chipColors
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Jurisdiccion.entries.forEach { jur ->
                        val selected = state.selectedJurisdiccion == jur
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectJurisdiccion(jur) },
                            label = { Text(jur.label, fontSize = 12.sp, maxLines = 1, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                            colors = chipColors
                        )
                    }
                }
            }
        }

        if (report == null) {
            item {
                GlassCard {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "Entrenando Oráculo Adaptativo v13 sorteo a sorteo...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            return@LazyColumn
        }

        // 1. HERO: Oráculo Evolutivo v9
        item {
            GlassCard(highlightBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${report.jurisdiccion.label.uppercase(Locale.US)} · ${report.poolSize} NÚMEROS" + if (report.poolSize == 3) " · PRECISIÓN 3/3" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Último: ${formatFechaAr(report.ultimoFechaIso)} · ${report.ultimoTurnoLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            text = "Para ${formatFechaAr(report.fechaObjetivoIso)}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (report.consensoPicks.size <= 5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        report.consensoPicks.forEach { n -> GoldNumberPill(number = n, size = 50.dp) }
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        report.consensoPicks.forEach { n -> GoldNumberPill(number = n, size = 44.dp) }
                    }
                }

                if (report.poolSize != 3 && report.trioPrecision.size == 3) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Trío fino (3 n°) · ${report.jurisdiccion.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    report.trioPrecision.forEach { n -> GoldNumberPill(number = n, size = 34.dp) }
                                }
                                if (report.trioPuro.size == 3 && report.trioPuro != report.trioPrecision) {
                                    Text(
                                        text = "Puro Top-3: ${report.trioPuro.joinToString(" - ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            TextButton(onClick = { copyText("Trío ${report.jurisdiccion.label}", report.trioPrecision.joinToString(" - ")) }) {
                                Text("Copiar 3 n°", fontSize = 12.sp)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { copyText("Oráculo ${report.jurisdiccion.label}", report.consensoPicks.joinToString(" - ")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            val pool = LinkedHashSet<String>()
                            pool.addAll(report.consensoPicks)
                            report.coincidencias.forEach { if (pool.size < 8) pool.add(it.numero) }
                            report.seguidoresUltimaCabeza.forEach { if (pool.size < 8) pool.add(it.numero) }
                            report.topSalidoresCabeza.forEach { if (pool.size < 8) pool.add(it.first) }
                            viewModel.cargarCombinacionEnControl(pool.take(8))
                            onNavigateToTab(AppTab.PLUS)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Llevar a Plus", maxLines = 1)
                    }
                }
            }
        }

        // 1a. Afirmación multi-lotería en las 5 quinielas (Trío afinado 3/3)
        report.afirmacion5Loterias?.let { af ->
            item {
                GlassCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Afirmación en las ${af.loteriasActivas} loterías",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = af.criterioResumen,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { copyText("Trío 5Q", af.trioAfirmado.joinToString(" - ")) }) {
                            Text("Copiar 3 n°", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        af.trioAfirmado.forEach { n -> GoldNumberPill(number = n, size = 48.dp) }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (af.trioPuroTop3.size == 3 && af.trioPuroTop3 != af.trioAfirmado) {
                        Text(
                            text = "Top-3 puro (sin filtro 3/3): ${af.trioPuroTop3.joinToString(" - ")} · Top-5: ${af.top5Afirmados.joinToString(" - ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Top-5 afirmados 5Q: ${af.top5Afirmados.joinToString(" - ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (af.detallePorNumero.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            af.detallePorNumero.take(5).forEach { it5 ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        GoldNumberPill(number = it5.numero, size = 30.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = it5.loterias.joinToString(" · "),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                            if (it5.significado.isNotBlank()) {
                                                Text(
                                                    text = it5.significado,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Text(
                                            text = it5.fuerzaEtiqueta,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (it5.votosLoterias >= 3) VerifiedGreen else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = af.notaHonesta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // 1b. Resumen compacto: SOLO los números de las 5 quinielas
        if (report.resumen5Quinielas.isNotEmpty()) {
            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Las 5 quinielas",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${report.poolSize} números c/u",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        report.resumen5Quinielas.forEach { qp ->
                            val isActive = qp.jurisdiccion == state.selectedJurisdiccion
                            Surface(
                                onClick = { viewModel.selectJurisdiccion(qp.jurisdiccion) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = qp.jurisdiccion.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        val metaRight = buildString {
                                            append(qp.ultimoTurnoLabel)
                                            if (qp.afirmadosCount > 0) append(" · ${qp.afirmadosCount} afirm.")
                                        }
                                        Text(
                                            text = metaRight,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (qp.afirmadosCount >= 2) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        qp.numeros.forEach { num ->
                                            GoldNumberPill(number = num, size = 34.dp)
                                        }
                                    }
                                    if (report.poolSize != 3 && qp.trioSugerido.size == 3) {
                                        Text(
                                            text = "Trío 3 n°: ${qp.trioSugerido.joinToString(" - ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Toggle discreto: oculta todos los cálculos y auditorías por defecto
        item {
            OutlinedButton(
                onClick = { showAnalisis = !showAnalisis },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (showAnalisis) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (showAnalisis) "Ocultar análisis y auditoría" else "Ver análisis y auditoría")
            }
        }

        if (showAnalisis) {
        // 2. Dual-Lottery Summary (Ciudad + Provincia)
        report.dualSummary?.let { dual ->
            item {
                GlassCard {
                    Text(
                        text = "Aciertos reales · ${dual.loteria1Label} + ${dual.loteria2Label} (${dual.poolSize} n°)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${dual.aciertosTotal} cabezas en ${dual.evaluadosTotal} sorteos (${dual.semanasCompletas} semanas completas).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DualStatTile(
                            label = "Combinado",
                            value = String.format(Locale.US, "%.2f%%", dual.pctCombinado),
                            sub = "Azar ${String.format(Locale.US, "%.2f%%", dual.pctAzar)}",
                            highlight = dual.pctCombinado > dual.pctAzar,
                            modifier = Modifier.weight(1f)
                        )
                        DualStatTile(
                            label = "Ac./sem",
                            value = String.format(Locale.US, "%.2f", dual.cabPorSemana),
                            sub = "Azar ${String.format(Locale.US, "%.2f", dual.azarCabPorSemana)}",
                            highlight = dual.cabPorSemana > dual.azarCabPorSemana,
                            modifier = Modifier.weight(1f)
                        )
                        DualStatTile(
                            label = "Ciu / Prov",
                            value = "${String.format(Locale.US, "%.1f", dual.ciudadPct)}%",
                            sub = "${dual.loteria2Label.take(4)} ${String.format(Locale.US, "%.1f", dual.provinciaPct)}%",
                            highlight = dual.ciudadPct > dual.pctAzar && dual.provinciaPct > dual.pctAzar,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        WeeklyHitPill("3+ /sem", dual.pctSemanas3Plus)
                        WeeklyHitPill("4+ /sem", dual.pctSemanas4Plus)
                        WeeklyHitPill("5+ /sem", dual.pctSemanas5Plus)
                        WeeklyHitPill("6+ /sem", dual.pctSemanas6Plus)
                    }
                }
            }
        }

        // 3. Registro Pre-Sorteo en Vivo (auto-verifies real forecasts saved before each draw!)
        item {
            val pre = report.preDrawSummary
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Seguimiento diario pre-sorteo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (pre.verificadas > 0)
                                "${pre.aciertos}/${pre.verificadas} verificados (${String.format(Locale.US, "%.1f%%", pre.pctAcierto)}) · ${pre.guardadas} guardados"
                            else
                                "Pronóstico actual guardado (${pre.guardadas}). Se verifica solo al ingresar el próximo sorteo.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (pre.verificadas > 0) {
                        Text(
                            text = "${pre.aciertos}/${pre.verificadas}",
                            style = NumericDisplayStyle,
                            fontSize = 15.sp,
                            color = if (pre.pctAcierto > report.poolSize.toDouble()) VerifiedGreen else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (pre.ultimasVerificadas.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        pre.ultimasVerificadas.forEach { txt ->
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)) {
                                Text(
                                    text = txt,
                                    style = NumericCellStyle,
                                    fontSize = 10.sp,
                                    color = if (txt.endsWith("✓")) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Auto-aprendizaje activo hoy (Fixed-Share Hedge + Softmax SGD)
        item {
            GlassCard {
                Text("Auto-aprendizaje activo hoy", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Expertos con más peso en Fixed-Share Hedge (se ajustan solos con cada sorteo):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val maxW = report.pesosAdaptativos.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
                    report.pesosAdaptativos.forEach { (nombre, pct) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(nombre, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(88.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            LinearProgressIndicator(
                                progress = { (pct / maxW).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(String.format(Locale.US, "%.1f%%", pct), style = NumericCellStyle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(42.dp), textAlign = TextAlign.End)
                        }
                    }
                }
                if (report.pesosSoftmaxSgd.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                    Text("Señales aprendidas por Softmax SGD:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(5.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        report.pesosSoftmaxSgd.forEach { (nm, wt) ->
                            val pos = wt >= 0.0
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (pos) VerifiedGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "$nm ${String.format(Locale.US, "%+.2f", wt)}",
                                    style = NumericCellStyle,
                                    fontSize = 10.sp,
                                    color = if (pos) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Números en Coincidencia
        item {
            GlassCard {
                Text("Cruce de datos · Números en coincidencia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Elegidos a la vez por 2 o más expertos base (${report.totalSorteosAnalizados} sorteos).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                if (report.coincidencias.isEmpty()) {
                    Text("Hoy los métodos quedaron dispersos; usá Adaptativo v13 arriba.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        report.coincidencias.take(7).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (item.votos >= 3) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f))
                                        .border(1.dp, if (item.votos >= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(item.numero, style = NumericCellStyle, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = if (item.significado.isNotBlank()) item.significado else "Ambo ${item.numero}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (item.votos >= 3) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                        ) {
                                            Text(
                                                text = "${item.votos}x",
                                                style = NumericCellStyle,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (item.votos >= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(item.metodos.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${item.salidasCabeza} cab.", style = NumericCellStyle, fontSize = 11.sp)
                                    Text("at. ${item.atrasoCabeza}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Ranking Real con Doble Verificación (17 métodos!)
        item {
            GlassCard {
                Text("Ranking real · Doble verificación (${report.poolSize} n°)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "Azar = ${report.poolSize},00% (${String.format(Locale.US, "%.1f", report.azarCabPorSemana60)}/sem). Marca ✓2/2 si superó al azar en AMBAS mitades.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp)) {
                    Text("Método", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.7f))
                    Text("Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                    Text("1ª / 2ª", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
                    Text("/sem", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.7f))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                report.backtest.forEachIndexed { idx, row ->
                    val above = row.pctCabeza >= report.poolSize.toDouble()
                    val pctColor = if (row.ambasMitadesSobreAzar) VerifiedGreen
                    else if (above) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant

                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1.7f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${idx + 1}. ${row.metodo.corto}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (idx <= 2) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (row.ambasMitadesSobreAzar) {
                                    Text("✓2/2", style = MaterialTheme.typography.labelSmall, color = VerifiedGreen, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                }
                            }
                            Text(
                                text = "${row.aciertos}/${row.evaluados} · z ${String.format(Locale.US, "%+.2f", row.zScoreVsAzar)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp
                            )
                        }
                        Text(String.format(Locale.US, "%.2f%%", row.pctCabeza), style = NumericCellStyle, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pctColor, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                        Text("${String.format(Locale.US, "%.1f", row.pctMitad1)} / ${String.format(Locale.US, "%.1f", row.pctMitad2)}", style = NumericCellStyle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
                        Text(String.format(Locale.US, "%.2f", row.cabPorSemana60), style = NumericCellStyle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (row.cabPorSemana60 > report.azarCabPorSemana60) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.7f))
                    }
                    if (idx < report.backtest.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                    Text(report.notaHonesta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(10.dp))
                }
            }
        }

        // 7. Collapsible Live Audit: Últimos 15 sorteos
        item {
            GlassCard {
                val hits15 = report.ultimos15.count { it.acertoEvolutivo }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showAudit15 = !showAudit15 },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Control en vivo · Últimos 15 sorteos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Adaptativo v13 acertó $hits15 de ${report.ultimos15.size} cabezas recientes",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hits15 > 0) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(if (showAudit15) "Ocultar" else "Ver", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                }
                AnimatedVisibility(visible = showAudit15) {
                    Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        report.ultimos15.forEach { au ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${formatFechaCortaAr(au.fechaIso)} ${au.turnoLabel.take(4)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(74.dp))
                                Text("Cab. ${au.cabezaReal}", style = NumericCellStyle, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (au.acertoEvolutivo) VerifiedGreen else MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(64.dp))
                                Text(au.pronostico.take(5).joinToString("·"), style = NumericCellStyle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                                Text(if (au.acertoEvolutivo) " ✓" else if (au.acertoArrastre) " •" else "  ", color = if (au.acertoEvolutivo) VerifiedGreen else MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        // 8. Visual Cruceta & Pirámide
        item { CrucetaCard(report.cruceta) }
        item { PiramideCard(report.piramide) }

        // 9. Arrastre Top-5 + Seguidores + Espejos/Jaladores
        item {
            GlassCard {
                Text("Arrastre Top-5 del último sorteo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Primeros 5 premios (n1..n5) de ${report.ultimoTurnoLabel} · tasa histórica real: ${String.format(Locale.US, "%.2f%%", report.diagnosticoSesgo.arrastreTop5Pct)}.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.arrastreTop5Ultimo.forEach { n ->
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape)) {
                            Text(n, style = NumericCellStyle, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                Text("Seguidores de la última cabeza (${report.ultimaCabeza})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.seguidoresUltimaCabeza.forEach { seg ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(seg.numero, style = NumericDisplayStyle, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                Text("${seg.veces}x (${String.format(Locale.US, "%.0f%%", seg.pct)})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                Text("Espejos y Jaladores de ${report.espejos.cabezaBase}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OracleMiniChip("Invertido", report.espejos.invertido)
                    OracleMiniChip("Espejo", report.espejos.espejo)
                    OracleMiniChip("+25", report.espejos.jaladores25.getOrElse(0) { "--" })
                    OracleMiniChip("+50", report.espejos.jaladores25.getOrElse(1) { "--" })
                    OracleMiniChip("+75", report.espejos.jaladores25.getOrElse(2) { "--" })
                }
            }
        }

        // 10. Cruce Ciudad ↔ Provincia
        report.cruceOpuesta?.let { cruce ->
            item {
                GlassCard {
                    Text("Cruce Ciudad ↔ Provincia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Última de ${cruce.loteriaOpuestaLabel}: ${cruce.cabezaOpuesta} (${cruce.turnoLabel} · ${formatFechaAr(cruce.fechaIso)})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text("Derivados directos (base / inv / espejo / +25):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        cruce.derivados.forEach { d ->
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f), modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), CircleShape)) {
                                Text(d, style = NumericCellStyle, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Salidores compartidos en ambas loterías:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        cruce.comunesSalidores.forEach { d ->
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(d, style = NumericCellStyle, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        // 11. Salidores & Atrasados
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(modifier = Modifier.weight(1f)) {
                    Text("Salidores Cab.", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    report.topSalidoresCabeza.take(6).forEach { (num, cnt) ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(num, style = NumericCellStyle, fontWeight = FontWeight.Bold)
                            Text("$cnt veces", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                GlassCard(modifier = Modifier.weight(1f)) {
                    Text("Atrasados Cab.", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(6.dp))
                    report.topAtrasadosCabeza.take(6).forEach { (num, gap) ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(num, style = NumericCellStyle, fontWeight = FontWeight.Bold)
                            Text("$gap sort.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // 12. Collapsible Bias Diagnostic (Chi²)
        item {
            GlassCard {
                val b = report.diagnosticoSesgo
                Row(modifier = Modifier.fillMaxWidth().clickable { showSesgo = !showSesgo }, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Diagnóstico estadístico (Chi²)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Detecta desviaciones reales en ${report.jurisdiccion.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(if (showSesgo) "Ocultar" else "Abrir", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                }
                AnimatedVisibility(visible = showSesgo) {
                    Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        BiasRow("Cabeza 00–99 (esp. 99)", String.format(Locale.US, "χ² %.1f  (p=%.3f)", b.chi2Cabeza, b.pValueCabeza), b.pValueCabeza < 0.05)
                        BiasRow("Decenas 0–9 (esp. 9)", String.format(Locale.US, "χ² %.1f  (p=%.3f)", b.chi2Decena, b.pValueDecena), b.pValueDecena < 0.05)
                        BiasRow("Unidades 0–9 (esp. 9)", String.format(Locale.US, "χ² %.1f  (p=%.3f)", b.chi2Unidad, b.pValueUnidad), b.pValueUnidad < 0.05)
                        BiasRow("Repetición exacta (azar 1,00%)", String.format(Locale.US, "%.2f%%", b.repeticionExactaPct), b.repeticionExactaPct > 1.15)
                        BiasRow("Arrastre Top-5 (azar 4,90%)", String.format(Locale.US, "%.2f%%", b.arrastreTop5Pct), b.arrastreTop5Pct > 5.3)
                    }
                }
            }
        }

        // 13. Collapsible all 17 methods
        item {
            GlassCard {
                Row(modifier = Modifier.fillMaxWidth().clickable { showMetodosDetalle = !showMetodosDetalle }, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ver los ${report.picksPorMetodo.size} métodos completos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(if (showMetodosDetalle) "Tocar para ocultar" else "Lista exacta de los ${report.poolSize} números de cada método", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(if (showMetodosDetalle) "Ocultar" else "Abrir", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                }
                AnimatedVisibility(visible = showMetodosDetalle) {
                    Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        report.picksPorMetodo.forEach { mp ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(mp.metodo.corto, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(mp.detalle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(mp.numeros.joinToString(" · "), style = NumericCellStyle, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        }

        item { ResponsibleGamingFooter() }
    }
}

@Composable
private fun DualStatTile(label: String, value: String, sub: String, highlight: Boolean, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            Text(value, style = NumericDisplayStyle, fontSize = 17.sp, color = if (highlight) VerifiedGreen else MaterialTheme.colorScheme.onSurface)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
    }
}

@Composable
private fun WeeklyHitPill(label: String, pct: Double) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        Text(String.format(Locale.US, "%.1f%%", pct), style = NumericCellStyle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun BiasRow(label: String, value: String, notable: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = NumericCellStyle, fontSize = 11.sp, fontWeight = if (notable) FontWeight.Bold else FontWeight.Normal, color = if (notable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun OracleMiniChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        Spacer(Modifier.height(2.dp))
        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text(value, style = NumericDisplayStyle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun CrucetaCard(cruceta: CrucetaDiagram) {
    GlassCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Cruceta del Día", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Fecha ${formatFechaCortaAr(cruceta.fechaIso)} + cabeza ${cruceta.cabezaBase}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(cruceta.pares.take(5).joinToString(" · "), style = NumericCellStyle, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(10.dp))
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { CrossEmptyCell(); CrossDigitCell(cruceta.top, false); CrossEmptyCell() }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { CrossDigitCell(cruceta.left, false); CrossDigitCell(cruceta.center, true); CrossDigitCell(cruceta.right, false) }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { CrossEmptyCell(); CrossDigitCell(cruceta.bottom, false); CrossEmptyCell() }
        }
    }
}

@Composable
private fun CrossEmptyCell() { Box(modifier = Modifier.size(34.dp)) }

@Composable
private fun CrossDigitCell(digit: Int, highlight: Boolean) {
    Box(
        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
            .background(if (highlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
            .border(1.dp, if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(digit.toString(), style = NumericDisplayStyle, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun PiramideCard(piramide: PiramideDiagram) {
    GlassCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Pirámide de la Suerte", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Reducción suma mod 10 · base ${piramide.baseDigits.joinToString("")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(piramide.pares.take(5).joinToString(" · "), style = NumericCellStyle, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
        }
        Spacer(Modifier.height(10.dp))
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            piramide.filas.forEachIndexed { rowIdx, row ->
                val isApex = rowIdx == piramide.filas.lastIndex
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    row.forEach { d ->
                        Box(
                            modifier = Modifier.size(if (isApex) 28.dp else 24.dp).clip(RoundedCornerShape(6.dp))
                                .background(if (isApex) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .border(if (isApex) 1.dp else 0.5.dp, if (isApex) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(d.toString(), style = NumericCellStyle, fontSize = if (isApex) 14.sp else 12.sp, fontWeight = if (isApex || rowIdx >= 4) FontWeight.Bold else FontWeight.Medium, color = if (isApex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}
