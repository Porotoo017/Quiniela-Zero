package com.quinielazero.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quinielazero.app.core.analytics.PlusCalendarSummary
import com.quinielazero.app.core.analytics.QuinielaCalendarSummary
import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.formatFechaCortaAr
import com.quinielazero.app.ui.theme.EmeraldNeon
import com.quinielazero.app.ui.theme.GoldBright
import com.quinielazero.app.ui.theme.NumericCellStyle
import com.quinielazero.app.ui.theme.NumericDisplayStyle
import com.quinielazero.app.ui.theme.VerifiedGreen

@Composable
fun QuinielaCalendarCard(
    summary: QuinielaCalendarSummary,
    selectedJurisdiccion: Jurisdiccion,
    onSelectLottery: (Jurisdiccion) -> Unit,
    modifier: Modifier = Modifier
) {
    var verMes by rememberSaveable { mutableStateOf(false) }

    val totalHits = if (verMes) summary.totalMesAciertos else summary.totalSemanaAciertos
    val totalEval = if (verMes) summary.totalMesEvaluados else summary.totalSemanaEvaluados
    val periodLabel = if (verMes) summary.mesLabel else "Semana ${summary.semanaLabel}"

    GlassCard(modifier = modifier, highlightBorder = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Cabezas acertadas · Calendario",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Solo 1° premio · sugerencia previa a cada sorteo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$totalHits/$totalEval",
                    style = NumericDisplayStyle,
                    fontSize = 20.sp,
                    color = if (totalHits > 0) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "5 loterías",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !verMes,
                onClick = { verMes = false },
                label = { Text("Semana (${summary.semanaLabel})", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GoldBright.copy(alpha = 0.20f),
                    selectedLabelColor = GoldBright
                )
            )
            FilterChip(
                selected = verMes,
                onClick = { verMes = true },
                label = { Text(summary.mesLabel, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GoldBright.copy(alpha = 0.20f),
                    selectedLabelColor = GoldBright
                )
            )
        }

        Spacer(Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            summary.porLoteria.forEach { row ->
                val hits = if (verMes) row.mesAciertos else row.semanaAciertos
                val evals = if (verMes) row.mesEvaluados else row.semanaEvaluados
                val ratio = if (evals > 0) (hits.toFloat() / evals.toFloat()).coerceIn(0f, 1f) else 0f
                val isSelected = row.jurisdiccion == selectedJurisdiccion
                val aciertosDetalle = (if (verMes) row.mesUltimos else row.semanaUltimos)
                    .filter { it.acertoCabeza }
                    .take(4)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (hits > 0) GoldBright.copy(alpha = 0.10f)
                            else if (isSelected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
                        )
                        .border(
                            1.dp,
                            when {
                                isSelected -> GoldBright.copy(alpha = 0.70f)
                                hits > 0 -> GoldBright.copy(alpha = 0.40f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
                            },
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectLottery(row.jurisdiccion) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.jurisdiccion.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) GoldBright else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$hits cabeza${if (hits == 1) "" else "s"} / $evals",
                            style = NumericCellStyle,
                            fontWeight = FontWeight.Bold,
                            color = if (hits > 0) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    ) {
                        if (ratio > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio.coerceAtLeast(0.06f))
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(VerifiedGreen)
                            )
                        }
                    }
                    if (aciertosDetalle.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        val chipsText = aciertosDetalle.joinToString(" · ") {
                            "${formatFechaCortaAr(it.fechaIso)} (${it.cabezaReal})"
                        }
                        Text(
                            text = "Aciertos: $chipsText",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = GoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "$periodLabel · Estrategia: ${summary.estrategiaUsada.label} (${summary.topCount} números) · Tocá una lotería para ver su detalle.",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun Plus3BoletasCalendarCard(
    summary: PlusCalendarSummary,
    modifier: Modifier = Modifier
) {
    var verMes by rememberSaveable { mutableStateOf(false) }

    val drawsCount = if (verMes) summary.mesSorteos else summary.semanaSorteos
    val winnerText = if (verMes) summary.resumenGanadoraMes else summary.resumenGanadoraSemana
    val rowsToShow = summary.ultimosSorteos
        .filter { if (verMes) it.enMesActual else it.enSemanaActual }
        .take(8)

    GlassCard(modifier = modifier, highlightBorder = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "3 Boletas Plus · Calendario",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Compara las 3 boletas diarias sin repetir (premio oficial 5+)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$drawsCount sort.",
                style = NumericCellStyle,
                fontWeight = FontWeight.Bold,
                color = EmeraldNeon
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !verMes,
                onClick = { verMes = false },
                label = { Text("Semana (${summary.semanaLabel})", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldNeon.copy(alpha = 0.20f),
                    selectedLabelColor = EmeraldNeon
                )
            )
            FilterChip(
                selected = verMes,
                onClick = { verMes = true },
                label = { Text(summary.mesLabel, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldNeon.copy(alpha = 0.20f),
                    selectedLabelColor = EmeraldNeon
                )
            )
        }

        Spacer(Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = GoldBright.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = winnerText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = GoldBright,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            summary.boletas.forEach { b ->
                val isBest = if (verMes) b.esMejorMes else b.esMejorSemana
                val p5 = if (verMes) b.mesPremios5Plus else b.semanaPremios5Plus
                val m3p5 = if (verMes) b.mesPremios3Mod5Plus else b.semanaPremios3Mod5Plus
                val h4 = if (verMes) b.mes4Aciertos else b.semana4Aciertos
                val cab = if (verMes) b.mesCabezas else b.semanaCabezas
                val sum = if (verMes) b.mesTotalAciertos else b.semanaTotalAciertos

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isBest) EmeraldNeon.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        )
                        .border(
                            1.dp,
                            if (isBest) EmeraldNeon.copy(alpha = 0.70f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.32f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Boleta #${b.boletaNumero}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isBest) EmeraldNeon else MaterialTheme.colorScheme.onSurface
                            )
                            if (isBest) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (p5 > 0) GoldBright else EmeraldNeon
                                ) {
                                    Text(
                                        text = if (p5 > 0) "MÁS PREMIOS" else "LÍDER",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF06150E),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "$p5 premio${if (p5 == 1) "" else "s"} 5+",
                            style = NumericCellStyle,
                            fontWeight = FontWeight.Bold,
                            color = if (p5 > 0) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniMetric("3 mod. 5+", "$m3p5", if (m3p5 > 0) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                        MiniMetric("4 aciert.", "$h4", if (h4 > 0) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant)
                        MiniMetric("Cabezas", "$cab", if (cab > 0) EmeraldNeon else MaterialTheme.colorScheme.onSurfaceVariant)
                        MiniMetric("Total", "$sum", MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        if (rowsToShow.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Detalle por sorteo (aciertos en Plus)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(5.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rowsToShow.forEach { r ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatFechaCortaAr(r.fechaIso)} · Cab ${r.cabezaReal}",
                            style = NumericCellStyle,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            r.aciertosPorBoleta.forEachIndexed { idx, hits ->
                                val isPrize = r.premios5PlusPorBoleta.getOrElse(idx) { false }
                                Text(
                                    text = "B${idx + 1}:$hits${if (isPrize) "★" else ""}",
                                    style = NumericCellStyle,
                                    fontSize = 11.sp,
                                    fontWeight = if (isPrize || hits >= 4) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isPrize -> GoldBright
                                        hits >= 4 -> VerifiedGreen
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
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
private fun MiniMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = NumericCellStyle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
