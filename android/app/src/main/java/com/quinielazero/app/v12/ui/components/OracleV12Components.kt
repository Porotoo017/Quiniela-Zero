package com.quinielazero.app.v12.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quinielazero.app.ui.theme.CyanNeon
import com.quinielazero.app.ui.theme.NumericDisplayStyle
import com.quinielazero.app.ui.theme.PendingAmber
import com.quinielazero.app.ui.theme.VerifiedGreen
import java.util.Locale

@Composable
fun ConfidenceBadge(confianza: String, modifier: Modifier = Modifier) {
    val color = when (confianza) {
        "Alta" -> VerifiedGreen
        "Media" -> PendingAmber
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = modifier.semantics { contentDescription = "Confianza $confianza" }
    ) {
        Text(
            text = "Confianza: $confianza",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ScoreBar(score100: Double, modifier: Modifier = Modifier) {
    val frac = (score100 / 100.0).toFloat().coerceIn(0f, 1f)
    val fill = when {
        frac >= 0.70f -> VerifiedGreen
        frac >= 0.45f -> CyanNeon
        else -> PendingAmber
    }
    Row(
        modifier = modifier.semantics {
            contentDescription = String.format(Locale.US, "Score %.1f de 100", score100)
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(fill)
            )
        }
        Text(
            text = String.format(Locale.US, "%.1f", score100),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(38.dp)
        )
    }
}

@Composable
fun MethodChip(
    nombre: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val bgColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    ) {
        Text(
            text = nombre,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RankingCard(
    etiquetaNumero: String,
    score100: Double,
    confianza: String,
    metodos: List<String>,
    onMetodoClick: ((String) -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = etiquetaNumero,
                    style = NumericDisplayStyle,
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                ConfidenceBadge(confianza)
            }
            ScoreBar(score100, modifier = Modifier.fillMaxWidth())
            if (metodos.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    metodos.forEach { m ->
                        MethodChip(nombre = m, onClick = onMetodoClick?.let { cb -> { cb(m) } })
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    titulo: String,
    valor: String,
    subtitulo: String = "",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            if (subtitulo.isNotBlank()) {
                Text(subtitulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun SimpleBarChart(
    valores: List<Double>,
    referencia: Double? = null,
    etiquetas: List<String> = emptyList(),
    colorBarra: Color = MaterialTheme.colorScheme.primary,
    colorRef: Color = PendingAmber,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(140.dp)
) {
    val maxVal = ((valores + listOfNotNull(referencia)).maxOrNull() ?: 1.0).coerceAtLeast(1e-6)
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (valores.isEmpty()) return@Canvas
            val n = valores.size
            val slot = size.width / n
            val barW = (slot * 0.62f).coerceAtLeast(4f)
            valores.forEachIndexed { i, v ->
                val h = ((v / maxVal).toFloat().coerceIn(0f, 1f)) * (size.height - 6f)
                val x = i * slot + (slot - barW) / 2f
                drawRect(
                    color = colorBarra,
                    topLeft = Offset(x, size.height - h),
                    size = Size(barW, h)
                )
            }
            if (referencia != null) {
                val yRef = size.height - ((referencia / maxVal).toFloat().coerceIn(0f, 1f)) * (size.height - 6f)
                drawLine(
                    color = colorRef,
                    start = Offset(0f, yRef),
                    end = Offset(size.width, yRef),
                    strokeWidth = 2.5f
                )
            }
        }
        if (etiquetas.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                etiquetas.forEach { et ->
                    Text(et, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun SimpleLineChart(
    serie: List<Double>,
    referencia: Double? = null,
    colorLinea: Color = CyanNeon,
    colorRef: Color = PendingAmber,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(120.dp)
) {
    val minV = 0.0
    val maxV = ((serie + listOfNotNull(referencia)).maxOrNull() ?: 100.0).coerceAtLeast(1.0)
    Canvas(modifier = modifier) {
        if (serie.size < 2) return@Canvas
        if (referencia != null) {
            val yRef = size.height - (((referencia - minV) / (maxV - minV)).toFloat().coerceIn(0f, 1f)) * size.height
            drawLine(color = colorRef, start = Offset(0f, yRef), end = Offset(size.width, yRef), strokeWidth = 2f)
        }
        val path = Path()
        serie.forEachIndexed { i, v ->
            val x = (i.toFloat() / (serie.size - 1)) * size.width
            val y = size.height - (((v - minV) / (maxV - minV)).toFloat().coerceIn(0f, 1f)) * (size.height - 8f) - 4f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path = path, color = colorLinea, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
    }
}
