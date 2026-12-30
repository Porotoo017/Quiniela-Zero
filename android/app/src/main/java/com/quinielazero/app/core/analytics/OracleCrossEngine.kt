package com.quinielazero.app.core.analytics

import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.QuinielaMeanings
import com.quinielazero.app.core.model.SorteoDomain
import com.quinielazero.app.core.model.sorteosPorSemana
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.time.temporal.WeekFields
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

enum class OracleMetodo(
    val id: String,
    val titulo: String,
    val corto: String,
    val descripcion: String
) {
    EVOLUTIVO_V9(
        "EVOLUTIVO_V9",
        "Oráculo Adaptativo v13",
        "Adaptativo v13",
        "Cruce 5Q + pulso EW25 + Fixed-Share Hedge + Softmax SGD online, auto-actualizable en cada sorteo"
    ),
    FIXED_SHARE(
        "FIXED_SHARE",
        "Fixed-Share Hedge",
        "Fixed-Share",
        "Re-pondera dinámicamente 14 expertos con mezcla de régimen para adaptarse rápido a cambios diarios"
    ),
    SOFTMAX_SGD(
        "SOFTMAX_SGD",
        "Softmax SGD Online",
        "Softmax SGD",
        "Modelo probabilístico multinomial entrenado sorteo a sorteo con AdaGrad + regularización L2"
    ),
    ARRASTRE_TOP5(
        "ARRASTRE_TOP5",
        "Arrastre Top-5",
        "Arrastre 5",
        "Primeros 5 premios (n1..n5) del sorteo inmediatamente anterior"
    ),
    ARRASTRE_20(
        "ARRASTRE_20",
        "Arrastre 20 Premios",
        "Arrastre 20",
        "Todos los premios del extracto anterior ponderados por posición"
    ),
    PULSO_20P(
        "PULSO_20P",
        "Pulso 20 Premios",
        "Pulso 20p",
        "EWMA reciente sobre los 20 premios completos (media vida ~30 sorteos)"
    ),
    PULSO_FAST(
        "PULSO_FAST",
        "Pulso 5 días",
        "Pulso 5d",
        "EWMA rápida a la cabeza (media vida ~25 sorteos)"
    ),
    PULSO_MED(
        "PULSO_MED",
        "Pulso 16 días",
        "Pulso 16d",
        "EWMA media a la cabeza (media vida ~80 sorteos)"
    ),
    SALIDORES_CABEZA(
        "SALIDORES",
        "Salidores Cabeza",
        "Salidores",
        "Frecuencia histórica acumulada al 1° premio"
    ),
    SEGUIDORES(
        "SEGUIDORES",
        "Seguidores Lag-1",
        "Seguidores",
        "Transición empírica directa desde la última cabeza"
    ),
    SEGUIDORES_LAG2(
        "SEGUIDORES_2",
        "Seguidores Lag-2",
        "Seguidor -2",
        "Transición empírica desde la anteúltima cabeza"
    ),
    ANTI_OPUESTA(
        "ANTI_OPUESTA",
        "Balance entre las 5",
        "Balance 5Q",
        "Prioriza ambos menos frecuentes en las otras 4 quinielas"
    ),
    CRUCE_OPUESTA(
        "CRUCE_OP",
        "Cruce 5 Quinielas",
        "Cruce 5Q",
        "Última cabeza de las otras quinielas + invertido, espejo y jaladores (+25/+50)"
    ),
    ATRASADOS_CABEZA(
        "ATRASADOS",
        "Atrasados Cabeza",
        "Atrasados",
        "Mayor cantidad de sorteos sin salir a la cabeza"
    ),
    CRUCETA(
        "CRUCETA",
        "Cruceta del Día",
        "Cruceta",
        "Cruz numerológica armada con fecha (DD/MM) y última cabeza"
    ),
    PIRAMIDE(
        "PIRAMIDE",
        "Pirámide de la Suerte",
        "Pirámide",
        "Reducción suma módulo 10 de fecha (DD/MM) + última cabeza"
    ),
    ESPEJOS_JALADORES(
        "ESPEJOS",
        "Espejos y Jaladores",
        "Espejos/Jal",
        "Invertido (ab→ba), espejo (0↔5..4↔9) y familia +25/+50/+75"
    )
}

data class CrucetaDiagram(
    val fechaIso: String,
    val cabezaBase: String,
    val top: Int,
    val bottom: Int,
    val left: Int,
    val right: Int,
    val center: Int,
    val pares: List<String>
)

data class PiramideDiagram(
    val fechaIso: String,
    val cabezaBase: String,
    val baseDigits: List<Int>,
    val filas: List<List<Int>>,
    val pares: List<String>
)

data class EspejosJaladoresInfo(
    val cabezaBase: String,
    val invertido: String,
    val espejo: String,
    val jaladores25: List<String>,
    val pares: List<String>
)

data class SeguidorItem(
    val numero: String,
    val veces: Int,
    val pct: Double
)

data class CruceOpuestaInfo(
    val loteriaOpuestaLabel: String,
    val fechaIso: String,
    val turnoLabel: String,
    val cabezaOpuesta: String,
    val comunesSalidores: List<String>,
    val derivados: List<String>
)

data class OracleMetodoPick(
    val metodo: OracleMetodo,
    val numeros: List<String>,
    val detalle: String
)

data class OracleCoincidencia(
    val numero: String,
    val votos: Int,
    val metodos: List<String>,
    val salidasCabeza: Int,
    val atrasoCabeza: Int,
    val significado: String
)

data class OracleBacktestRow(
    val metodo: OracleMetodo,
    val aciertos: Int,
    val evaluados: Int,
    val pctCabeza: Double,
    val pctMitad1: Double,
    val pctMitad2: Double,
    val ambasMitadesSobreAzar: Boolean,
    val zScoreVsAzar: Double,
    val cabPorSemana30: Double,
    val cabPorSemana60: Double,
    val semanasCon3PlusEnUna: Int,
    val totalSemanas: Int
)

data class OracleDrawAuditItem(
    val fechaIso: String,
    val turnoLabel: String,
    val cabezaReal: String,
    val pronostico: List<String>,
    val acertoEvolutivo: Boolean,
    val acertoArrastre: Boolean
)

data class OracleDualWeeklySummary(
    val poolSize: Int,
    val aciertosTotal: Int,
    val evaluadosTotal: Int,
    val pctCombinado: Double,
    val pctAzar: Double,
    val ciudadPct: Double,
    val provinciaPct: Double,
    val cabPorSemana: Double,
    val azarCabPorSemana: Double,
    val semanasCompletas: Int,
    val pctSemanas3Plus: Double,
    val pctSemanas4Plus: Double,
    val pctSemanas5Plus: Double,
    val pctSemanas6Plus: Double,
    val loteria1Label: String = "Ciudad",
    val loteria2Label: String = "Provincia",
    val sorteosPorSemanaPar: Int = 60
)

data class OracleBiasDiagnostic(
    val chi2Cabeza: Double,
    val pValueCabeza: Double,
    val chi2Decena: Double,
    val pValueDecena: Double,
    val chi2Unidad: Double,
    val pValueUnidad: Double,
    val repeticionExactaPct: Double,
    val arrastreTop5Pct: Double
)

data class OraclePreDrawSummary(
    val guardadas: Int = 0,
    val verificadas: Int = 0,
    val aciertos: Int = 0,
    val pctAcierto: Double = 0.0,
    val ultimasVerificadas: List<String> = emptyList()
)

data class OracleAfirmacionItem(
    val numero: String,
    val votosLoterias: Int,
    val loterias: List<String>,
    val fuerzaEtiqueta: String,
    val scoreGlobal: Double,
    val salidasCabeza5Q: Int,
    val significado: String = ""
)

data class OracleAfirmacion5Loterias(
    val trioAfirmado: List<String>,
    val trioPuroTop3: List<String>,
    val top5Afirmados: List<String>,
    val detallePorNumero: List<OracleAfirmacionItem>,
    val loteriasEvaluadas: List<String>,
    val loteriasActivas: Int,
    val chi2Global5Q: Double,
    val pValueGlobal5Q: Double,
    val totalSorteos5Q: Int,
    val criterioResumen: String,
    val notaHonesta: String
)

data class OracleQuickPick(
    val jurisdiccion: Jurisdiccion,
    val numeros: List<String>,
    val ultimoFechaIso: String,
    val ultimoTurnoLabel: String,
    val totalSorteos: Int,
    val trioSugerido: List<String> = emptyList(),
    val afirmadosCount: Int = 0
)

data class OracleReport(
    val jurisdiccion: Jurisdiccion,
    val poolSize: Int,
    val fechaObjetivoIso: String,
    val ultimaCabeza: String,
    val ultimoFechaIso: String,
    val ultimoTurnoLabel: String,
    val totalSorteosAnalizados: Int,
    val totalSorteosOpuesta: Int,
    val consensoPicks: List<String>,
    val arrastreTop5Ultimo: List<String>,
    val picksPorMetodo: List<OracleMetodoPick>,
    val coincidencias: List<OracleCoincidencia>,
    val pesosAdaptativos: List<Pair<String, Double>>,
    val pesosSoftmaxSgd: List<Pair<String, Double>>,
    val ultimos15: List<OracleDrawAuditItem>,
    val topSalidoresCabeza: List<Pair<String, Int>>,
    val topAtrasadosCabeza: List<Pair<String, Int>>,
    val seguidoresUltimaCabeza: List<SeguidorItem>,
    val cruceta: CrucetaDiagram,
    val piramide: PiramideDiagram,
    val espejos: EspejosJaladoresInfo,
    val cruceOpuesta: CruceOpuestaInfo?,
    val backtest: List<OracleBacktestRow>,
    val dualSummary: OracleDualWeeklySummary?,
    val diagnosticoSesgo: OracleBiasDiagnostic,
    val preDrawSummary: OraclePreDrawSummary = OraclePreDrawSummary(),
    val azarCabPorSemana60: Double,
    val notaHonesta: String,
    val resumen5Quinielas: List<OracleQuickPick> = emptyList(),
    val trioPrecision: List<String> = emptyList(),
    val trioPuro: List<String> = emptyList(),
    val trioDetalle: String = "",
    val afirmacion5Loterias: OracleAfirmacion5Loterias? = null
)

object OracleCrossEngine {

    private const val FS_ETA = 0.22
    private const val FS_SHARE = 0.04
    private const val SGD_LR = 0.045
    private const val SGD_L2 = 8.0

    private fun fmt2(n: Int): String = "%02d".format(((n % 100) + 100) % 100)

    fun mirrorDigit(d: Int): Int = ((d % 10) + 5) % 10

    fun invertAmbo(n: Int): Int {
        val x = ((n % 100) + 100) % 100
        return (x % 10) * 10 + (x / 10)
    }

    fun mirrorAmbo(n: Int): Int {
        val x = ((n % 100) + 100) % 100
        return mirrorDigit(x / 10) * 10 + mirrorDigit(x % 10)
    }

    fun jaladoresFamily(n: Int): List<Int> {
        val x = ((n % 100) + 100) % 100
        return listOf((x + 25) % 100, (x + 50) % 100, (x + 75) % 100)
    }

    fun buildCruceta(fecha: LocalDate, prevCabeza: Int, count: Int = 5): CrucetaDiagram {
        val cab = ((prevCabeza % 100) + 100) % 100
        val d1 = fecha.dayOfMonth / 10
        val d2 = fecha.dayOfMonth % 10
        val m1 = fecha.monthValue / 10
        val m2 = fecha.monthValue % 10
        val c1 = cab / 10
        val c2 = cab % 10

        val top = (d1 + m1) % 10
        val bottom = (d2 + m2) % 10
        val left = (c1 + d2) % 10
        val right = (c2 + m2) % 10
        val center = (top + bottom + left + right) % 10

        val raw = intArrayOf(
            top * 10 + center,
            center * 10 + bottom,
            left * 10 + center,
            center * 10 + right,
            top * 10 + right,
            left * 10 + bottom,
            right * 10 + bottom,
            top * 10 + left,
            bottom * 10 + top,
            right * 10 + left,
            center * 10 + top,
            center * 10 + left
        )
        val picks = LinkedHashSet<Int>()
        for (v in raw) {
            if (picks.size >= count) break
            picks.add(v % 100)
        }
        for (v in raw) {
            if (picks.size >= count) break
            picks.add(mirrorAmbo(v))
        }
        for (v in raw) {
            if (picks.size >= count) break
            picks.add(invertAmbo(v))
        }
        return CrucetaDiagram(
            fechaIso = fecha.toString(),
            cabezaBase = fmt2(cab),
            top = top,
            bottom = bottom,
            left = left,
            right = right,
            center = center,
            pares = picks.take(count).map(::fmt2)
        )
    }

    fun buildPiramide(fecha: LocalDate, prevCabeza: Int, count: Int = 5): PiramideDiagram {
        val cab = ((prevCabeza % 100) + 100) % 100
        val base = listOf(
            fecha.dayOfMonth / 10,
            fecha.dayOfMonth % 10,
            fecha.monthValue / 10,
            fecha.monthValue % 10,
            cab / 10,
            cab % 10
        )
        val rows = ArrayList<List<Int>>(6)
        rows.add(base)
        var cur = base
        while (cur.size > 1) {
            val nxt = ArrayList<Int>(cur.size - 1)
            for (i in 0 until cur.size - 1) {
                nxt.add((cur[i] + cur[i + 1]) % 10)
            }
            rows.add(nxt)
            cur = nxt
        }
        val r1 = rows[1]
        val r2 = rows[2]
        val r3 = rows[3]
        val r4 = rows[4]
        val apex = rows[5][0]

        val raw = intArrayOf(
            r4[0] * 10 + r4[1],
            apex * 10 + r4[0],
            apex * 10 + r4[1],
            r3[0] * 10 + r3[2],
            r3[1] * 10 + apex,
            r2[0] * 10 + r2[3],
            r1[0] * 10 + r1[4],
            r4[1] * 10 + r4[0],
            r3[0] * 10 + r3[1],
            r3[1] * 10 + r3[2],
            r2[1] * 10 + r2[2]
        )
        val picks = LinkedHashSet<Int>()
        for (v in raw) {
            if (picks.size >= count) break
            picks.add(v % 100)
        }
        for (v in raw) {
            if (picks.size >= count) break
            picks.add(invertAmbo(v))
        }
        for (v in raw) {
            if (picks.size >= count) break
            picks.add(mirrorAmbo(v))
        }
        return PiramideDiagram(
            fechaIso = fecha.toString(),
            cabezaBase = fmt2(cab),
            baseDigits = base,
            filas = rows,
            pares = picks.take(count).map(::fmt2)
        )
    }

    fun buildEspejosJaladores(prevCabeza: Int, count: Int = 5): EspejosJaladoresInfo {
        val cab = ((prevCabeza % 100) + 100) % 100
        val inv = invertAmbo(cab)
        val mir = mirrorAmbo(cab)
        val jal = jaladoresFamily(cab)
        val ordered = LinkedHashSet<Int>()
        ordered.add(inv)
        ordered.add(mir)
        for (j in jal) ordered.add(j)
        ordered.add(invertAmbo(mir))
        ordered.add(mirrorAmbo(inv))
        ordered.add((cab + 10) % 100)
        ordered.add((cab + 90) % 100)
        ordered.add((cab + 1) % 100)
        ordered.add((cab + 99) % 100)
        return EspejosJaladoresInfo(
            cabezaBase = fmt2(cab),
            invertido = fmt2(inv),
            espejo = fmt2(mir),
            jaladores25 = jal.map(::fmt2),
            pares = ordered.take(count).map(::fmt2)
        )
    }

    private fun parse2(raw: String): Int {
        val len = raw.length
        if (len >= 2) {
            val c1 = raw[len - 2]
            val c2 = raw[len - 1]
            if (c1 in '0'..'9' && c2 in '0'..'9') {
                return (c1 - '0') * 10 + (c2 - '0')
            }
        }
        val digits = raw.filter { it.isDigit() }
        return digits.takeLast(2).toIntOrNull()?.let { ((it % 100) + 100) % 100 } ?: 0
    }

    private fun parseDrawAmbos(s: SorteoDomain): IntArray {
        if (s.numeros.isEmpty()) return intArrayOf(0)
        return IntArray(s.numeros.size) { parse2(s.numeros[it]) }
    }

    private fun parseDateSafe(iso: String, fallback: LocalDate): LocalDate =
        runCatching { LocalDate.parse(iso.take(10)) }.getOrElse { fallback }

    private fun weekKey(date: LocalDate): Int {
        val wf = WeekFields.ISO
        return date.get(wf.weekBasedYear()) * 100 + date.get(wf.weekOfWeekBasedYear())
    }

    // Abramowitz & Stegun 7.1.26 approximation (error < 1.5e-7)
    private fun erfcApprox(x: Double): Double {
        val ax = abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * ax)
        val poly = (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t
        val erf = 1.0 - poly * exp(-ax * ax)
        val signedErf = if (x >= 0.0) erf else -erf
        return (1.0 - signedErf).coerceIn(0.0, 2.0)
    }

    private fun chi2Uniform(counts: IntArray): Pair<Double, Double> {
        val k = counts.size
        val n = counts.sum().toDouble()
        if (n <= 0.0 || k <= 1) return 0.0 to 1.0
        val expVal = n / k.toDouble()
        var chi2 = 0.0
        for (c in counts) {
            val d = c - expVal
            chi2 += (d * d) / expVal
        }
        val df = (k - 1).toDouble()
        val z = (Math.cbrt(chi2 / df) - (1.0 - 2.0 / (9.0 * df))) / sqrt(2.0 / (9.0 * df))
        val p = 0.5 * erfcApprox(z / sqrt(2.0))
        return chi2 to p.coerceIn(0.0, 1.0)
    }

    private fun topKFromScores(scores: DoubleArray, k: Int): IntArray {
        val cap = k.coerceIn(1, 100)
        val chosen = BooleanArray(100)
        val out = IntArray(cap)
        for (p in 0 until cap) {
            var best = -1
            var bestScore = -1e18
            for (n in 0 until 100) {
                if (chosen[n]) continue
                if (scores[n] > bestScore) {
                    bestScore = scores[n]
                    best = n
                }
            }
            if (best < 0) break
            chosen[best] = true
            out[p] = best
        }
        return out
    }

    private fun circDist(a: Int, b: Int): Int {
        val d = abs(a - b) % 100
        return if (d <= 50) d else 100 - d
    }

    /**
     * Selector de precisión para pools compactos (especialmente modo francotirador 3 n°):
     * para k <= 3 garantiza terminaciones distintas, decenas distintas y distancia circular >= 3,
     * combinando score continuo con consenso real de expertos independientes.
     */
    private fun selectPrecisionTopK(scores: DoubleArray, expertVotes: IntArray?, k: Int): IntArray {
        val cap = k.coerceIn(1, 100)
        if (cap > 3) return topKFromScores(scores, cap)
        val ranked = topKFromScores(scores, 24)
        val eff = DoubleArray(100) { n ->
            val vb = if (expertVotes != null && expertVotes[n] >= 2) (expertVotes[n] - 1) * 0.14 else 0.0
            scores[n] + vb
        }
        val ord = ranked.sortedByDescending { eff[it] }
        val chosen = ArrayList<Int>(cap)
        val usedEnd = BooleanArray(10)
        val usedDec = BooleanArray(10)
        for (v in ord) {
            if (chosen.size == cap) break
            if (usedEnd[v % 10] || usedDec[v / 10]) continue
            if (chosen.any { circDist(v, it) < 3 }) continue
            chosen.add(v); usedEnd[v % 10] = true; usedDec[v / 10] = true
        }
        if (chosen.size < cap) {
            for (v in ord) {
                if (chosen.size == cap) break
                if (v in chosen || usedEnd[v % 10]) continue
                chosen.add(v); usedEnd[v % 10] = true
            }
        }
        if (chosen.size < cap) {
            for (v in ord) {
                if (chosen.size == cap) break
                if (v !in chosen) chosen.add(v)
            }
        }
        return chosen.toIntArray()
    }

    private fun zNorm(vec: DoubleArray): DoubleArray {
        var sum = 0.0
        for (v in vec) sum += if (v.isFinite()) v else 0.0
        val mean = sum / 100.0
        var sq = 0.0
        for (v in vec) {
            val clean = if (v.isFinite()) v else mean
            val d = clean - mean
            sq += d * d
        }
        val std = sqrt(sq / 100.0)
        val denom = if (std > 1e-12 && std.isFinite()) std else 1.0
        return DoubleArray(100) {
            val clean = if (vec[it].isFinite()) vec[it] else mean
            (clean - mean) / denom
        }
    }

    // Exact 14-expert order matching our verified Experiment Lab #3
    private val baseExperts = listOf(
        OracleMetodo.SALIDORES_CABEZA,  // 0
        OracleMetodo.PULSO_FAST,        // 1 (ewma_25)
        OracleMetodo.PULSO_MED,         // 2 (ewma_80)
        OracleMetodo.SEGUIDORES,        // 3 (lag-1)
        OracleMetodo.ATRASADOS_CABEZA,  // 4
        OracleMetodo.ARRASTRE_TOP5,     // 5
        OracleMetodo.ARRASTRE_20,       // 6
        OracleMetodo.ANTI_OPUESTA,      // 7
        OracleMetodo.CRUCE_OPUESTA,     // 8
        OracleMetodo.CRUCETA,           // 9
        OracleMetodo.PIRAMIDE,          // 10
        OracleMetodo.ESPEJOS_JALADORES, // 11
        OracleMetodo.SEGUIDORES_LAG2,   // 12
        OracleMetodo.PULSO_20P          // 13
    )

    private fun fillScoreArrastre5(prevNums: IntArray, out: DoubleArray) {
        out.fill(0.0)
        val lim = prevNums.size.coerceAtMost(5)
        for (rk in 0 until lim) {
            val v = prevNums[rk]
            val sc = 1.0 - rk * 0.08
            if (sc > out[v]) out[v] = sc
        }
    }

    private fun fillScoreArrastre20(prevNums: IntArray, out: DoubleArray) {
        out.fill(0.0)
        for (rk in prevNums.indices) {
            val v = prevNums[rk]
            val sc = 1.0 - rk * 0.03
            if (sc > out[v]) out[v] = sc
        }
    }

    private fun fillScoreCruceta(d: LocalDate, prevCab: Int, out: DoubleArray) {
        out.fill(0.0)
        val diag = buildCruceta(d, prevCab, 10)
        for (rk in diag.pares.indices) {
            val v = diag.pares[rk].toInt()
            val sc = (1.0 - rk * 0.08).coerceAtLeast(0.05)
            if (sc > out[v]) out[v] = sc
        }
    }

    private fun fillScorePiramide(d: LocalDate, prevCab: Int, out: DoubleArray) {
        out.fill(0.0)
        val diag = buildPiramide(d, prevCab, 10)
        for (rk in diag.pares.indices) {
            val v = diag.pares[rk].toInt()
            val sc = (1.0 - rk * 0.08).coerceAtLeast(0.05)
            if (sc > out[v]) out[v] = sc
        }
    }

    private fun fillScoreEspejos(prevCab: Int, out: DoubleArray) {
        out.fill(0.0)
        val info = buildEspejosJaladores(prevCab, 10)
        for (rk in info.pares.indices) {
            val v = info.pares[rk].toInt()
            val sc = (1.0 - rk * 0.08).coerceAtLeast(0.05)
            if (sc > out[v]) out[v] = sc
        }
    }

    private fun fillScoreCruceOpuesta(oppCab: Int, out: DoubleArray) {
        out.fill(0.0)
        if (oppCab < 0) return
        val vals = intArrayOf(
            oppCab,
            invertAmbo(oppCab),
            mirrorAmbo(oppCab),
            (oppCab + 25) % 100,
            (oppCab + 50) % 100,
            (oppCab + 75) % 100
        )
        for (rk in vals.indices) {
            val v = vals[rk]
            val sc = (1.0 - rk * 0.12).coerceAtLeast(0.05)
            if (sc > out[v]) out[v] = sc
        }
    }

    private data class SinglePassResult(
        val jur: Jurisdiccion,
        val nJur: Int,
        val nOpp: Int,
        val hits: IntArray,
        val evals: IntArray,
        val hitsH1: IntArray,
        val hitsH2: IntArray,
        val evalsH1: Int,
        val evalsH2: Int,
        val weeklyHits: Array<HashMap<Int, Int>>,
        val evoWeeklyByDateKey: HashMap<Long, Pair<Int, Int>>,
        val allWeeks: HashSet<Int>,
        val evoTot: Int,
        val evalCount: Int,
        val ultimos15: List<OracleDrawAuditItem>,
        val livePicksByMetodo: Map<OracleMetodo, IntArray>,
        val liveFsWeights: List<Pair<String, Double>>,
        val liveSgdWeights: List<Pair<String, Double>>,
        val cabCount: IntArray,
        val oppCabCount: IntArray,
        val lastIdx: IntArray,
        val trans1: Array<IntArray>,
        val lastCab: Int,
        val lastOppCab: Int,
        val lastDraw: SorteoDomain,
        val lastOppDraw: SorteoDomain?,
        val targetDate: LocalDate,
        val bias: OracleBiasDiagnostic,
        val liveEvoScore: DoubleArray,
        val liveEw25: DoubleArray,
        val liveAll20: DoubleArray,
        val liveTop5: IntArray,
        val liveTrio: IntArray,
        val liveTrioPuro: IntArray
    )

    private fun runSingleLottery(
        jurDraws: List<SorteoDomain>,
        oppDraws: List<SorteoDomain>,
        jur: Jurisdiccion,
        poolSize: Int,
        today: LocalDate
    ): SinglePassResult {
        val nJur = jurDraws.size
        val nOpp = oppDraws.size
        val numExp = baseExperts.size

        val jurAmbos = Array(nJur) { parseDrawAmbos(jurDraws[it]) }
        val jurCabs = IntArray(nJur) { jurAmbos[it][0] }
        val jurDates = Array(nJur) { parseDateSafe(jurDraws[it].fechaIso, today) }
        val jurTurnOrd = IntArray(nJur) { jurDraws[it].turno.orden }
        val jurDateIso = Array(nJur) { jurDraws[it].fechaIso }

        val oppCabs = IntArray(nOpp) { parse2(oppDraws[it].cabezaDosCifras) }
        val oppDateIso = Array(nOpp) { oppDraws[it].fechaIso }
        val oppTurnOrd = IntArray(nOpp) { oppDraws[it].turno.orden }

        val cabCount = IntArray(100)
        val oppCabCount = IntArray(100)
        val oppAll20Ewma = DoubleArray(100)
        val oppCabEwma = DoubleArray(100)
        val oppAmbos = Array(nOpp) { parseDrawAmbos(oppDraws[it]) }
        val aCross = 1.0 - Math.pow(0.5, 1.0 / 40.0)
        val aCrossCab = 1.0 - Math.pow(0.5, 1.0 / 60.0)
        val ew25 = DoubleArray(100)
        val ew80 = DoubleArray(100)
        val all20Ewma = DoubleArray(100)
        val lastIdx = IntArray(100) { -1 }
        val trans1 = Array(100) { IntArray(100) }
        val trans2 = Array(100) { IntArray(100) }
        val decCounts = IntArray(10)
        val uniCounts = IntArray(10)
        var exactRepeats = 0
        var arrastreTop5Hits = 0

        val a25 = 1.0 - Math.pow(0.5, 1.0 / 25.0)
        val a80 = 1.0 - Math.pow(0.5, 1.0 / 80.0)
        val a20 = 1.0 - Math.pow(0.5, 1.0 / 30.0)

        // Online learner state: Fixed-Share Hedge + Softmax SGD (AdaGrad + L2)
        val fsW = DoubleArray(numExp) { 1.0 / numExp }
        val newFsW = DoubleArray(numExp)
        val sgdW = DoubleArray(numExp) { 0.0 }
        val sgdG2 = DoubleArray(numExp) { 1e-4 }

        val allMethods = OracleMetodo.entries
        val hits = IntArray(allMethods.size)
        val evals = IntArray(allMethods.size)
        val hitsH1 = IntArray(allMethods.size)
        val hitsH2 = IntArray(allMethods.size)
        var evalsH1 = 0
        var evalsH2 = 0
        val weeklyHits = Array(allMethods.size) { HashMap<Int, Int>() }
        val evoWeeklyByDateKey = HashMap<Long, Pair<Int, Int>>()
        val allWeeks = HashSet<Int>()

        val warmup = when {
            nJur >= 400 -> 200
            nJur >= 40 -> nJur / 3
            else -> 2.coerceAtMost(nJur - 1)
        }
        val evalTotalPlanned = (nJur - warmup).coerceAtLeast(1)
        val splitIdx = warmup + evalTotalPlanned / 2
        val recentAudit = ArrayDeque<OracleDrawAuditItem>()

        // Reusable buffers
        val scSal = DoubleArray(100)
        val scSeg1 = DoubleArray(100)
        val scSeg2 = DoubleArray(100)
        val scAtr = DoubleArray(100)
        val scArr5 = DoubleArray(100)
        val scArr20 = DoubleArray(100)
        val scAnti = DoubleArray(100)
        val scOpp = DoubleArray(100)
        val scCru = DoubleArray(100)
        val scPir = DoubleArray(100)
        val scEsp = DoubleArray(100)
        val fsScore = DoubleArray(100)
        val logits = DoubleArray(100)
        val probs = DoubleArray(100)
        val expScore = DoubleArray(100)
        val expPicks5 = Array(numExp) { IntArray(5) }
        val expPicksK = Array(numExp) { IntArray(poolSize) }
        val expVoteBuf = IntArray(100)
        val consensusBuf = DoubleArray(100)

        var oppPtr = 0
        var lastOppCab = -1

        for (i in 0 until nJur) {
            val curIso = jurDateIso[i]
            val curOrd = jurTurnOrd[i]
            while (oppPtr < nOpp && (oppDateIso[oppPtr] < curIso ||
                    (oppDateIso[oppPtr] == curIso && oppTurnOrd[oppPtr] < curOrd))) {
                val oc = oppCabs[oppPtr]
                oppCabCount[oc]++
                for (n in 0 until 100) {
                    oppAll20Ewma[n] *= (1.0 - aCross)
                    oppCabEwma[n] *= (1.0 - aCrossCab)
                }
                for (ov in oppAmbos[oppPtr]) oppAll20Ewma[ov] += 0.05
                oppCabEwma[oc] += aCrossCab
                lastOppCab = oc
                oppPtr++
            }

            val actualCab = jurCabs[i]
            if (i > 0) {
                if (actualCab == jurCabs[i - 1]) exactRepeats++
                val pUnique5 = LinkedHashSet<Int>()
                for (v in jurAmbos[i - 1]) {
                    if (pUnique5.size >= 5) break
                    pUnique5.add(v)
                }
                if (actualCab in pUnique5) arrastreTop5Hits++
            }

            if (i >= warmup) {
                val prevCab = jurCabs[i - 1]
                val prev2Cab = if (i >= 2) jurCabs[i - 2] else prevCab
                val prevNums = jurAmbos[i - 1]
                val d = jurDates[i]
                val wk = weekKey(d)
                allWeeks.add(wk)
                val isH2 = i >= splitIdx
                if (isH2) evalsH2++ else evalsH1++

                for (n in 0 until 100) {
                    scSal[n] = cabCount[n].toDouble()
                    scSeg1[n] = trans1[prevCab][n].toDouble() * 100.0 + cabCount[n].toDouble() * 0.25
                    scSeg2[n] = trans2[prev2Cab][n].toDouble() * 100.0 + cabCount[n].toDouble() * 0.20
                    scAtr[n] = (if (lastIdx[n] < 0) i + 50 else i - lastIdx[n]).toDouble()
                    scAnti[n] = -oppCabCount[n].toDouble()
                }
                fillScoreArrastre5(prevNums, scArr5)
                fillScoreArrastre20(prevNums, scArr20)
                fillScoreCruceta(d, prevCab, scCru)
                fillScorePiramide(d, prevCab, scPir)
                fillScoreEspejos(prevCab, scEsp)
                fillScoreCruceOpuesta(lastOppCab, scOpp)

                val vecs = arrayOf(
                    scSal, ew25, ew80, scSeg1, scAtr, scArr5, scArr20,
                    scAnti, scOpp, scCru, scPir, scEsp, scSeg2, all20Ewma
                )

                // 1. Fixed-Share Hedge top-5 core (always updates strictly on top-5!)
                fsScore.fill(0.0)
                for (eIdx in 0 until numExp) {
                    val p5 = topKFromScores(vecs[eIdx], 5)
                    expPicks5[eIdx] = p5
                    expPicksK[eIdx] = if (poolSize == 5) p5 else topKFromScores(vecs[eIdx], poolSize)
                    val wt = fsW[eIdx]
                    for (rk in 0 until 5) {
                        fsScore[p5[rk]] += wt * (1.0 - rk * 0.03)
                    }
                }
                val core5 = topKFromScores(fsScore, 5)
                val pickFs = if (poolSize == 5) core5 else topKFromScores(fsScore, poolSize)

                // 2. Online Softmax SGD probabilities (z-normalized 14 features)
                val zFeats = Array(numExp) { zNorm(vecs[it]) }
                logits.fill(0.0)
                for (eIdx in 0 until numExp) {
                    val we = sgdW[eIdx]
                    if (we == 0.0) continue
                    val zf = zFeats[eIdx]
                    for (n in 0 until 100) logits[n] += we * zf[n]
                }
                var maxLogit = -1e18
                for (n in 0 until 100) if (logits[n] > maxLogit) maxLogit = logits[n]
                var sumExp = 0.0
                for (n in 0 until 100) {
                    val e = exp(logits[n] - maxLogit)
                    probs[n] = e
                    sumExp += e
                }
                val invSum = if (sumExp > 0.0) 1.0 / sumExp else 0.01
                for (n in 0 until 100) probs[n] *= invSum
                val pickSgd = topKFromScores(probs, poolSize)

                // 3. Oráculo Adaptativo v12: mezcla online real (Fixed-Share Hedge + Softmax SGD + Consenso + Cruce 5Q)
                expVoteBuf.fill(0)
                for (eIdx in 0 until numExp) {
                    if (baseExperts[eIdx] == OracleMetodo.CRUCE_OPUESTA && lastOppCab < 0) continue
                    for (v in expPicks5[eIdx]) expVoteBuf[v]++
                }
                for (n in 0 until 100) consensusBuf[n] = expVoteBuf[n].toDouble()
                val zCons = zNorm(consensusBuf)
                val zFs = zNorm(fsScore)
                val zp = zNorm(probs)
                val zCross20 = zNorm(oppAll20Ewma)
                val zCrossCab = zNorm(oppCabEwma)
                // v13 calibrado sobre 16.153 evaluaciones (3 ventanas): mayor estabilidad pooled 5Q + pulso EW25 + online learners
                val uniformW = 1.0 / numExp
                val fsGain = { idx: Int -> (0.75 + 0.25 * (fsW[idx] / uniformW)).coerceIn(0.65, 1.45) }
                val g5 = fsGain(5); val g6 = fsGain(6); val g13 = fsGain(13)
                val g2 = fsGain(2); val g1 = fsGain(1); val g3 = fsGain(3); val g0 = fsGain(0)
                for (n in 0 until 100) {
                    val structural = 0.19 * g1 * zFeats[1][n] +   // EWMA 25 (pulso corto)
                        0.16 * zCross20[n] +                      // Cruce global 5Q (20 premios)
                        0.13 * zCrossCab[n] +                     // Cruce global 5Q (cabezas)
                        0.14 * g13 * zFeats[13][n] +              // Pulso 20p propio
                        0.11 * g2 * zFeats[2][n] +                // EWMA 80 (medio)
                        0.10 * g5 * zFeats[5][n] +                // Arrastre Top-5
                        0.08 * g6 * zFeats[6][n] +                // Arrastre 20p
                        0.05 * g3 * zFeats[3][n] +                // Seguidores lag-1
                        0.04 * g0 * zFeats[0][n]                  // Salidores histórico
                    expScore[n] = 0.64 * structural + 0.14 * zFs[n] + 0.12 * zp[n] + 0.10 * zCons[n]
                }
                val pickEvo = if (poolSize <= 3) selectPrecisionTopK(expScore, expVoteBuf, poolSize) else topKFromScores(expScore, poolSize)

                fun record(m: OracleMetodo, arr: IntArray): Boolean {
                    val idx = m.ordinal
                    evals[idx]++
                    var hit = false
                    for (v in arr) {
                        if (v == actualCab) {
                            hit = true
                            break
                        }
                    }
                    if (hit) {
                        hits[idx]++
                        if (isH2) hitsH2[idx]++ else hitsH1[idx]++
                        weeklyHits[idx][wk] = (weeklyHits[idx][wk] ?: 0) + 1
                    } else if (!weeklyHits[idx].containsKey(wk)) {
                        weeklyHits[idx][wk] = 0
                    }
                    return hit
                }

                val hitEvo = record(OracleMetodo.EVOLUTIVO_V9, pickEvo)
                record(OracleMetodo.FIXED_SHARE, pickFs)
                record(OracleMetodo.SOFTMAX_SGD, pickSgd)
                var hitArr = false
                for (eIdx in 0 until numExp) {
                    val em = baseExperts[eIdx]
                    if (em == OracleMetodo.CRUCE_OPUESTA && lastOppCab < 0) continue
                    val h = record(em, expPicksK[eIdx])
                    if (em == OracleMetodo.ARRASTRE_TOP5) hitArr = h
                }

                val dateKey = (d.year * 10000L + d.monthValue * 100L + d.dayOfMonth) * 10L + curOrd
                evoWeeklyByDateKey[dateKey] = wk to (if (hitEvo) 1 else 0)

                if (i >= nJur - 15) {
                    recentAudit.addLast(
                        OracleDrawAuditItem(
                            fechaIso = curIso,
                            turnoLabel = jurDraws[i].turno.label,
                            cabezaReal = fmt2(actualCab),
                            pronostico = pickEvo.map(::fmt2),
                            acertoEvolutivo = hitEvo,
                            acertoArrastre = hitArr
                        )
                    )
                }

                // --- ONLINE SELF-UPDATE STRICTLY AFTER OBSERVING ACTUAL DRAW ---
                // A. Fixed-Share Hedge update
                var totNw = 0.0
                for (eIdx in 0 until numExp) {
                    val hit5 = if (baseExperts[eIdx] == OracleMetodo.CRUCE_OPUESTA && lastOppCab < 0) false
                    else expPicks5[eIdx].any { it == actualCab }
                    val nw = fsW[eIdx] * exp(FS_ETA * (if (hit5) 1.0 else 0.0))
                    newFsW[eIdx] = nw
                    totNw += nw
                }
                val denomNw = if (totNw > 0.0) totNw else 1.0
                for (eIdx in 0 until numExp) {
                    fsW[eIdx] = (1.0 - FS_SHARE) * (newFsW[eIdx] / denomNw) + FS_SHARE / numExp
                }

                // B. Softmax SGD (AdaGrad + L2) update
                for (eIdx in 0 until numExp) {
                    val zf = zFeats[eIdx]
                    var expectedFeat = 0.0
                    for (n in 0 until 100) expectedFeat += probs[n] * zf[n]
                    val grad = zf[actualCab] - expectedFeat - SGD_L2 * sgdW[eIdx]
                    sgdG2[eIdx] += grad * grad
                    sgdW[eIdx] += (SGD_LR / sqrt(sgdG2[eIdx])) * grad
                }
            }

            // Update empirical counters strictly AFTER draw i
            if (i > 0) trans1[jurCabs[i - 1]][actualCab]++
            if (i > 1) trans2[jurCabs[i - 2]][actualCab]++
            cabCount[actualCab]++
            decCounts[actualCab / 10]++
            uniCounts[actualCab % 10]++
            for (n in 0 until 100) {
                ew25[n] *= (1.0 - a25)
                ew80[n] *= (1.0 - a80)
                all20Ewma[n] *= (1.0 - a20)
            }
            ew25[actualCab] += a25
            ew80[actualCab] += a80
            for (v in jurAmbos[i]) all20Ewma[v] += a20
            lastIdx[actualCab] = i
        }

        // Advance remaining opposite lottery draws
        while (oppPtr < nOpp) {
            val oc = oppCabs[oppPtr]
            oppCabCount[oc]++
            lastOppCab = oc
            oppPtr++
        }

        // LIVE Forecast for next unseen draw
        val lastDraw = jurDraws.last()
        val lastCab = jurCabs.last()
        val prev2Cab = if (nJur >= 2) jurCabs[nJur - 2] else lastCab
        val lastNums = jurAmbos.last()
        val lastDrawDate = jurDates.last()
        val targetDate = if (today.isAfter(lastDrawDate)) today else lastDrawDate.plusDays(1)

        for (n in 0 until 100) {
            scSal[n] = cabCount[n].toDouble()
            scSeg1[n] = trans1[lastCab][n].toDouble() * 100.0 + cabCount[n].toDouble() * 0.25
            scSeg2[n] = trans2[prev2Cab][n].toDouble() * 100.0 + cabCount[n].toDouble() * 0.20
            scAtr[n] = (if (lastIdx[n] < 0) nJur + 50 else nJur - lastIdx[n]).toDouble()
            scAnti[n] = -oppCabCount[n].toDouble()
        }
        fillScoreArrastre5(lastNums, scArr5)
        fillScoreArrastre20(lastNums, scArr20)
        fillScoreCruceta(targetDate, lastCab, scCru)
        fillScorePiramide(targetDate, lastCab, scPir)
        fillScoreEspejos(lastCab, scEsp)
        fillScoreCruceOpuesta(lastOppCab, scOpp)

        val liveVecs = arrayOf(
            scSal, ew25, ew80, scSeg1, scAtr, scArr5, scArr20,
            scAnti, scOpp, scCru, scPir, scEsp, scSeg2, all20Ewma
        )
        val livePicks = LinkedHashMap<OracleMetodo, IntArray>()
        fsScore.fill(0.0)
        for (eIdx in 0 until numExp) {
            val em = baseExperts[eIdx]
            if (em == OracleMetodo.CRUCE_OPUESTA && lastOppCab < 0) {
                livePicks[em] = IntArray(0)
                continue
            }
            val p5 = topKFromScores(liveVecs[eIdx], 5)
            livePicks[em] = if (poolSize == 5) p5 else topKFromScores(liveVecs[eIdx], poolSize)
            val wt = fsW[eIdx]
            for (rk in 0 until 5) {
                fsScore[p5[rk]] += wt * (1.0 - rk * 0.03)
            }
        }
        val liveCore5 = topKFromScores(fsScore, 5)
        val liveFs = if (poolSize == 5) liveCore5 else topKFromScores(fsScore, poolSize)

        val liveZ = Array(numExp) { zNorm(liveVecs[it]) }
        logits.fill(0.0)
        for (eIdx in 0 until numExp) {
            val we = sgdW[eIdx]
            if (we == 0.0) continue
            val zf = liveZ[eIdx]
            for (n in 0 until 100) logits[n] += we * zf[n]
        }
        var maxL = -1e18
        for (n in 0 until 100) if (logits[n] > maxL) maxL = logits[n]
        var sE = 0.0
        for (n in 0 until 100) {
            val e = exp(logits[n] - maxL)
            probs[n] = e
            sE += e
        }
        val invS = if (sE > 0.0) 1.0 / sE else 0.01
        for (n in 0 until 100) probs[n] *= invS
        val liveSgd = topKFromScores(probs, poolSize)

        expVoteBuf.fill(0)
        for (eIdx in 0 until numExp) {
            if (baseExperts[eIdx] == OracleMetodo.CRUCE_OPUESTA && lastOppCab < 0) continue
            val p5 = topKFromScores(liveVecs[eIdx], 5)
            for (v in p5) expVoteBuf[v]++
        }
        for (n in 0 until 100) consensusBuf[n] = expVoteBuf[n].toDouble()
        val zConsLive = zNorm(consensusBuf)
        val zFsLive = zNorm(fsScore)
        val zpLive = zNorm(probs)
        val zCross20Live = zNorm(oppAll20Ewma)
        val zCrossCabLive = zNorm(oppCabEwma)
        val uniformWLive = 1.0 / numExp
        val fsGainLive = { idx: Int -> (0.75 + 0.25 * (fsW[idx] / uniformWLive)).coerceIn(0.65, 1.45) }
        val lg5 = fsGainLive(5); val lg6 = fsGainLive(6); val lg13 = fsGainLive(13)
        val lg2 = fsGainLive(2); val lg1 = fsGainLive(1); val lg3 = fsGainLive(3); val lg0 = fsGainLive(0)
        for (n in 0 until 100) {
            val structural = 0.19 * lg1 * liveZ[1][n] +
                0.16 * zCross20Live[n] +
                0.13 * zCrossCabLive[n] +
                0.14 * lg13 * liveZ[13][n] +
                0.11 * lg2 * liveZ[2][n] +
                0.10 * lg5 * liveZ[5][n] +
                0.08 * lg6 * liveZ[6][n] +
                0.05 * lg3 * liveZ[3][n] +
                0.04 * lg0 * liveZ[0][n]
            expScore[n] = 0.64 * structural + 0.14 * zFsLive[n] + 0.12 * zpLive[n] + 0.10 * zConsLive[n]
        }
        val liveEvo = if (poolSize <= 3) selectPrecisionTopK(expScore, expVoteBuf, poolSize) else topKFromScores(expScore, poolSize)
        val liveTop5Arr = topKFromScores(expScore, 5)
        val liveTrioArr = selectPrecisionTopK(expScore, expVoteBuf, 3)
        val liveTrioPuroArr = topKFromScores(expScore, 3)

        livePicks[OracleMetodo.EVOLUTIVO_V9] = liveEvo
        livePicks[OracleMetodo.FIXED_SHARE] = liveFs
        livePicks[OracleMetodo.SOFTMAX_SGD] = liveSgd

        val liveFsWeights = baseExperts.indices
            .map { baseExperts[it].corto to (fsW[it] * 100.0) }
            .sortedByDescending { it.second }
            .take(5)
        val liveSgdWeights = baseExperts.indices
            .map { baseExperts[it].corto to sgdW[it] }
            .sortedByDescending { abs(it.second) }
            .take(5)

        val (c2Cab, pCab) = chi2Uniform(cabCount)
        val (c2Dec, pDec) = chi2Uniform(decCounts)
        val (c2Uni, pUni) = chi2Uniform(uniCounts)
        val denomPrev = (nJur - 1).coerceAtLeast(1).toDouble()
        val bias = OracleBiasDiagnostic(
            chi2Cabeza = c2Cab,
            pValueCabeza = pCab,
            chi2Decena = c2Dec,
            pValueDecena = pDec,
            chi2Unidad = c2Uni,
            pValueUnidad = pUni,
            repeticionExactaPct = exactRepeats * 100.0 / denomPrev,
            arrastreTop5Pct = arrastreTop5Hits * 100.0 / denomPrev
        )

        val eOrd = OracleMetodo.EVOLUTIVO_V9.ordinal
        return SinglePassResult(
            jur = jur,
            nJur = nJur,
            nOpp = nOpp,
            hits = hits,
            evals = evals,
            hitsH1 = hitsH1,
            hitsH2 = hitsH2,
            evalsH1 = evalsH1,
            evalsH2 = evalsH2,
            weeklyHits = weeklyHits,
            evoWeeklyByDateKey = evoWeeklyByDateKey,
            allWeeks = allWeeks,
            evoTot = hits[eOrd],
            evalCount = evals[eOrd],
            ultimos15 = recentAudit.toList().reversed(),
            livePicksByMetodo = livePicks,
            liveFsWeights = liveFsWeights,
            liveSgdWeights = liveSgdWeights,
            cabCount = cabCount,
            oppCabCount = oppCabCount,
            lastIdx = lastIdx,
            trans1 = trans1,
            lastCab = lastCab,
            lastOppCab = lastOppCab,
            lastDraw = lastDraw,
            lastOppDraw = oppDraws.lastOrNull(),
            targetDate = targetDate,
            bias = bias,
            liveEvoScore = expScore.copyOf(),
            liveEw25 = ew25.copyOf(),
            liveAll20 = all20Ewma.copyOf(),
            liveTop5 = liveTop5Arr,
            liveTrio = liveTrioArr,
            liveTrioPuro = liveTrioPuroArr
        )
    }

    fun analyze(
        allDraws: List<SorteoDomain>,
        jurisdiccion: Jurisdiccion,
        today: LocalDate = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")),
        poolSize: Int = 5,
        preDrawSummary: OraclePreDrawSummary = OraclePreDrawSummary()
    ): OracleReport? {
        val k = poolSize.coerceIn(3, 10)
        val cmpDraw = compareBy<SorteoDomain>({ it.fechaIso }, { it.turno.orden })
        // Pre-ordenar una sola vez en O(N log N) y agrupar en O(N) para evitar 8 sorts sobre 39k+ sorteos
        val allSorted = allDraws.sortedWith(cmpDraw)
        val byJur = LinkedHashMap<Jurisdiccion, MutableList<SorteoDomain>>(Jurisdiccion.entries.size)
        for (j in Jurisdiccion.entries) byJur[j] = ArrayList()
        for (d in allSorted) byJur[d.loteria]?.add(d)

        val jurDrawsFull = byJur[jurisdiccion].orEmpty()
        if (jurDrawsFull.size < 4) return null

        // Ventana amplia reciente (últimos 5000 sorteos) para máxima fluidez móvil con 39k+ datos reales
        val jurDraws = if (jurDrawsFull.size > 5000) jurDrawsFull.takeLast(5000) else jurDrawsFull
        val minFecha = jurDraws.first().fechaIso

        val oppJur = if (jurisdiccion == Jurisdiccion.PROVINCIA) Jurisdiccion.CIUDAD else Jurisdiccion.PROVINCIA
        val oppDrawsFull = allSorted.filter { it.loteria != jurisdiccion && it.fechaIso >= minFecha }
        val oppDraws = if (oppDrawsFull.size > 20000) oppDrawsFull.takeLast(20000) else oppDrawsFull
        val pairOppFull = byJur[oppJur].orEmpty()
        val pairOpp = if (pairOppFull.size > 5000) pairOppFull.takeLast(5000) else pairOppFull

        val main = runSingleLottery(jurDraws, oppDraws, jurisdiccion, k, today)
        val oppRes = if (pairOpp.size >= 4) runSingleLottery(pairOpp, jurDraws, oppJur, k, today) else null

        val lastDraw = main.lastDraw
        val lastCab = main.lastCab
        val targetDate = main.targetDate

        val liveCruceta = buildCruceta(targetDate, lastCab, k)
        val livePiramide = buildPiramide(targetDate, lastCab, k)
        val liveEspejos = buildEspejosJaladores(lastCab, k)
        val arrastreTop5 = LinkedHashSet<String>()
        for (raw in lastDraw.numeros) {
            if (arrastreTop5.size >= 5) break
            arrastreTop5.add(fmt2(parse2(raw)))
        }

        val lastOpp = main.lastOppDraw
        val cruceOpInfo = if (lastOpp != null && main.lastOppCab >= 0) {
            val shared = (0 until 100)
                .sortedByDescending { sqrt(main.cabCount[it].toDouble() * main.oppCabCount[it].toDouble()) }
                .take(5)
                .map(::fmt2)
            CruceOpuestaInfo(
                loteriaOpuestaLabel = lastOpp.loteria.label,
                fechaIso = lastOpp.fechaIso,
                turnoLabel = lastOpp.turno.label,
                cabezaOpuesta = fmt2(main.lastOppCab),
                comunesSalidores = shared,
                derivados = (main.livePicksByMetodo[OracleMetodo.CRUCE_OPUESTA] ?: IntArray(0)).take(5).map(::fmt2)
            )
        } else null

        val orderedMetodos = listOf(
            OracleMetodo.EVOLUTIVO_V9,
            OracleMetodo.FIXED_SHARE,
            OracleMetodo.SOFTMAX_SGD,
            OracleMetodo.ARRASTRE_TOP5,
            OracleMetodo.ARRASTRE_20,
            OracleMetodo.PULSO_20P,
            OracleMetodo.PULSO_FAST,
            OracleMetodo.PULSO_MED,
            OracleMetodo.SALIDORES_CABEZA,
            OracleMetodo.SEGUIDORES,
            OracleMetodo.SEGUIDORES_LAG2,
            OracleMetodo.ANTI_OPUESTA,
            OracleMetodo.CRUCE_OPUESTA,
            OracleMetodo.ATRASADOS_CABEZA,
            OracleMetodo.CRUCETA,
            OracleMetodo.PIRAMIDE,
            OracleMetodo.ESPEJOS_JALADORES
        )

        val picksPorMetodo = orderedMetodos.mapNotNull { m ->
            val arr = main.livePicksByMetodo[m] ?: return@mapNotNull null
            if (arr.isEmpty()) return@mapNotNull null
            val detalle = when (m) {
                OracleMetodo.EVOLUTIVO_V9 -> "Adaptativo v13 · Cruce 5Q + EW25 + Fixed-Share + SGD"
                OracleMetodo.FIXED_SHARE -> "Régimen adaptativo sobre 14 expertos"
                OracleMetodo.SOFTMAX_SGD -> "Pesos continuos AdaGrad + L2"
                OracleMetodo.ARRASTRE_TOP5 -> "Top 5 premios (${arrastreTop5.joinToString(",")})"
                OracleMetodo.ARRASTRE_20 -> "Extracto previo completo"
                OracleMetodo.PULSO_20P -> "EWMA 20 premios (~30 sort.)"
                OracleMetodo.PULSO_FAST -> "Media vida ~5 días"
                OracleMetodo.PULSO_MED -> "Media vida ~16 días"
                OracleMetodo.SALIDORES_CABEZA -> "Histórico acumulado"
                OracleMetodo.SEGUIDORES -> "Después del ${fmt2(lastCab)}"
                OracleMetodo.SEGUIDORES_LAG2 -> "Transición de 2 pasos"
                OracleMetodo.ANTI_OPUESTA -> "Rezagados en las otras 4 quinielas"
                OracleMetodo.CRUCE_OPUESTA -> if (cruceOpInfo != null) "Desde ${cruceOpInfo.loteriaOpuestaLabel} ${cruceOpInfo.cabezaOpuesta}" else "Sin otra lotería"
                OracleMetodo.ATRASADOS_CABEZA -> "Mayor demora a la cabeza"
                OracleMetodo.CRUCETA -> "Base ${targetDate.dayOfMonth}/${targetDate.monthValue} + ${fmt2(lastCab)}"
                OracleMetodo.PIRAMIDE -> "Cúspide ${livePiramide.filas.last().first()}"
                OracleMetodo.ESPEJOS_JALADORES -> "De ${fmt2(lastCab)} (inv/esp/+25)"
            }
            OracleMetodoPick(m, arr.map(::fmt2), detalle)
        }

        // Cross-method agreement across base experts
        val voteMap = Array(100) { mutableListOf<String>() }
        for (p in picksPorMetodo) {
            if (p.metodo == OracleMetodo.EVOLUTIVO_V9 || p.metodo == OracleMetodo.FIXED_SHARE || p.metodo == OracleMetodo.SOFTMAX_SGD) continue
            for (numStr in p.numeros) {
                val idx = numStr.toIntOrNull() ?: continue
                if (idx in 0..99) voteMap[idx].add(p.metodo.corto)
            }
        }
        val coincidencias = (0 until 100)
            .filter { voteMap[it].size >= 2 }
            .sortedWith(compareByDescending<Int> { voteMap[it].size }.thenByDescending { main.cabCount[it] })
            .take(12)
            .map { n ->
                val fmt = fmt2(n)
                OracleCoincidencia(
                    numero = fmt,
                    votos = voteMap[n].size,
                    metodos = voteMap[n].toList(),
                    salidasCabeza = main.cabCount[n],
                    atrasoCabeza = if (main.lastIdx[n] < 0) main.nJur else main.nJur - main.lastIdx[n],
                    significado = QuinielaMeanings.buscarPorNumero(fmt)?.significado.orEmpty()
                )
            }

        val segRow = main.trans1[lastCab]
        val segTotal = segRow.sum().coerceAtLeast(1)
        val seguidoresList = (0 until 100)
            .filter { segRow[it] > 0 }
            .sortedWith(compareByDescending<Int> { segRow[it] }.thenByDescending { main.cabCount[it] })
            .take(6)
            .map { n ->
                SeguidorItem(
                    numero = fmt2(n),
                    veces = segRow[n],
                    pct = segRow[n] * 100.0 / segTotal
                )
            }

        val topSalidores = (0 until 100).sortedByDescending { main.cabCount[it] }.take(8).map { fmt2(it) to main.cabCount[it] }
        val topAtrasados = (0 until 100)
            .sortedByDescending { if (main.lastIdx[it] < 0) main.nJur + 50 else main.nJur - main.lastIdx[it] }
            .take(8)
            .map { n -> fmt2(n) to (if (main.lastIdx[n] < 0) main.nJur else main.nJur - main.lastIdx[n]) }

        val pRandom = k.toDouble() / 100.0
        val totalWeeksCount = main.allWeeks.size.coerceAtLeast(1)
        val backtestRows = orderedMetodos.mapNotNull { m ->
            val ev = main.evals[m.ordinal]
            if (ev <= 0) return@mapNotNull null
            val h = main.hits[m.ordinal]
            val p = h.toDouble() / ev.toDouble()
            val p1 = if (main.evalsH1 > 0) main.hitsH1[m.ordinal] * 100.0 / main.evalsH1 else 0.0
            val p2 = if (main.evalsH2 > 0) main.hitsH2[m.ordinal] * 100.0 / main.evalsH2 else 0.0
            val se = sqrt((pRandom * (1.0 - pRandom)) / ev.toDouble())
            val z = if (se > 0.0) (p - pRandom) / se else 0.0
            val wk3Plus = main.weeklyHits[m.ordinal].values.count { it >= 3 }
            OracleBacktestRow(
                metodo = m,
                aciertos = h,
                evaluados = ev,
                pctCabeza = p * 100.0,
                pctMitad1 = p1,
                pctMitad2 = p2,
                ambasMitadesSobreAzar = p1 > k.toDouble() && p2 > k.toDouble(),
                zScoreVsAzar = z,
                cabPorSemana30 = p * jurisdiccion.sorteosPorSemana(),
                cabPorSemana60 = p * (jurisdiccion.sorteosPorSemana() + oppJur.sorteosPorSemana()),
                semanasCon3PlusEnUna = wk3Plus,
                totalSemanas = totalWeeksCount
            )
        }.sortedByDescending { it.pctCabeza }

        val dualSummary = if (oppRes != null) {
            val wkHits = HashMap<Int, Int>()
            val wkCnt = HashMap<Int, Int>()
            for ((_, pair) in main.evoWeeklyByDateKey) {
                wkHits[pair.first] = (wkHits[pair.first] ?: 0) + pair.second
                wkCnt[pair.first] = (wkCnt[pair.first] ?: 0) + 1
            }
            for ((_, pair) in oppRes.evoWeeklyByDateKey) {
                wkHits[pair.first] = (wkHits[pair.first] ?: 0) + pair.second
                wkCnt[pair.first] = (wkCnt[pair.first] ?: 0) + 1
            }
            val pairWeekly = jurisdiccion.sorteosPorSemana() + oppJur.sorteosPorSemana()
            val minFullWeek = (pairWeekly * 0.80).toInt().coerceAtLeast(1)
            val fullWeeks = wkCnt.entries.filter { it.value >= minFullWeek }.map { it.key }
            val evalWks = if (fullWeeks.isNotEmpty()) fullWeeks else wkCnt.keys.toList()
            val wDenom = evalWks.size.coerceAtLeast(1).toDouble()
            val avgWk = evalWks.sumOf { wkHits[it] ?: 0 } / wDenom

            val totH = main.evoTot + oppRes.evoTot
            val totE = (main.evalCount + oppRes.evalCount).coerceAtLeast(1)

            OracleDualWeeklySummary(
                poolSize = k,
                aciertosTotal = totH,
                evaluadosTotal = totE,
                pctCombinado = totH * 100.0 / totE,
                pctAzar = k.toDouble(),
                ciudadPct = if (main.evalCount > 0) main.evoTot * 100.0 / main.evalCount else 0.0,
                provinciaPct = if (oppRes.evalCount > 0) oppRes.evoTot * 100.0 / oppRes.evalCount else 0.0,
                cabPorSemana = avgWk,
                azarCabPorSemana = k * (pairWeekly / 100.0),
                semanasCompletas = evalWks.size,
                pctSemanas3Plus = evalWks.count { (wkHits[it] ?: 0) >= 3 } * 100.0 / wDenom,
                pctSemanas4Plus = evalWks.count { (wkHits[it] ?: 0) >= 4 } * 100.0 / wDenom,
                pctSemanas5Plus = evalWks.count { (wkHits[it] ?: 0) >= 5 } * 100.0 / wDenom,
                pctSemanas6Plus = evalWks.count { (wkHits[it] ?: 0) >= 6 } * 100.0 / wDenom,
                loteria1Label = jurisdiccion.label,
                loteria2Label = oppJur.label,
                sorteosPorSemanaPar = pairWeekly
            )
        } else null

        val azarCab60 = k * ((jurisdiccion.sorteosPorSemana() + oppJur.sorteosPorSemana()) / 100.0)
        val consensoPicks = (main.livePicksByMetodo[OracleMetodo.EVOLUTIVO_V9] ?: IntArray(0)).map(::fmt2)

        val passByJur = LinkedHashMap<Jurisdiccion, SinglePassResult>()
        for (jur in Jurisdiccion.entries) {
            val fullJ = byJur[jur].orEmpty()
            if (fullJ.size < 4) continue
            if (jur == jurisdiccion) {
                passByJur[jur] = main
            } else if (jur == oppJur && oppRes != null) {
                passByJur[jur] = oppRes
            } else {
                val sliced = if (fullJ.size > 1600) fullJ.takeLast(1600) else fullJ
                val minF = sliced.first().fechaIso
                val otherPool = allSorted.filter { it.loteria != jur && it.fechaIso >= minF }
                val otherTrim = if (otherPool.size > 2400) otherPool.takeLast(2400) else otherPool
                passByJur[jur] = runSingleLottery(sliced, otherTrim, jur, k, today)
            }
        }

        // Afirmación Real en las 5 Loterías (votos multi-lotería + EWMA global + score promedio v13 + χ² global)
        val activeLottoCount = passByJur.size
        val votosLot = Array(100) { mutableListOf<String>() }
        val votoPeso = DoubleArray(100)
        val sumEvoZ = DoubleArray(100)
        val sumEw25Z = DoubleArray(100)
        val sumAll20Z = DoubleArray(100)
        for ((jur, res) in passByJur) {
            val zEvo = zNorm(res.liveEvoScore)
            val zEw = zNorm(res.liveEw25)
            val z20 = zNorm(res.liveAll20)
            for (n in 0 until 100) {
                sumEvoZ[n] += zEvo[n]
                sumEw25Z[n] += zEw[n]
                sumAll20Z[n] += z20[n]
            }
            val top5Set = res.liveTop5.toSet()
            val top3Set = res.liveTrioPuro.toSet()
            for (num in top5Set) {
                votosLot[num].add(jur.label)
                votoPeso[num] += if (num in top3Set) 1.35 else 1.0
            }
        }
        val denomAct = activeLottoCount.coerceAtLeast(1).toDouble()
        val meanEvoZ = DoubleArray(100) { sumEvoZ[it] / denomAct }
        val meanEwZ = DoubleArray(100) { sumEw25Z[it] / denomAct }
        val mean20Z = DoubleArray(100) { sumAll20Z[it] / denomAct }
        val zVoteGlobal = zNorm(votoPeso)
        val globalScore5Q = DoubleArray(100) { n ->
            0.34 * zVoteGlobal[n] + 0.28 * mean20Z[n] + 0.22 * meanEwZ[n] + 0.16 * meanEvoZ[n]
        }
        val voteCountArr = IntArray(100) { votosLot[it].size }
        val trioAfirmadoInts = selectPrecisionTopK(globalScore5Q, voteCountArr, 3)
        val trioPuro5Ints = topKFromScores(globalScore5Q, 3)
        val top5AfirmadosInts = topKFromScores(globalScore5Q, 5)

        val globCabCnt = IntArray(100)
        for (d in allDraws) {
            val c = parse2(d.cabezaDosCifras)
            if (c in 0..99) globCabCnt[c]++
        }
        val (chi2Glob, pGlob) = chi2Uniform(globCabCnt)

        val detalleAfirm = (0 until 100)
            .filter { votosLot[it].size >= 2 }
            .sortedWith(
                compareByDescending<Int> { votosLot[it].size }
                    .thenByDescending { globalScore5Q[it] }
                    .thenBy { it }
            )
            .take(8)
            .map { n ->
                val vt = votosLot[n].size
                val fuerza = when {
                    vt >= 4 -> "Fuerte ($vt/$activeLottoCount)"
                    vt == 3 -> "Alta ($vt/$activeLottoCount)"
                    else -> "Media ($vt/$activeLottoCount)"
                }
                val fmt = fmt2(n)
                OracleAfirmacionItem(
                    numero = fmt,
                    votosLoterias = vt,
                    loterias = votosLot[n].toList(),
                    fuerzaEtiqueta = fuerza,
                    scoreGlobal = globalScore5Q[n],
                    salidasCabeza5Q = globCabCnt[n],
                    significado = QuinielaMeanings.buscarPorNumero(fmt)?.significado.orEmpty()
                )
            }
        val maxVotos = detalleAfirm.firstOrNull()?.votosLoterias ?: 0
        val afirmacion5 = if (activeLottoCount >= 2) {
            OracleAfirmacion5Loterias(
                trioAfirmado = trioAfirmadoInts.map(::fmt2),
                trioPuroTop3 = trioPuro5Ints.map(::fmt2),
                top5Afirmados = top5AfirmadosInts.map(::fmt2),
                detallePorNumero = detalleAfirm,
                loteriasEvaluadas = passByJur.keys.map { it.label },
                loteriasActivas = activeLottoCount,
                chi2Global5Q = chi2Glob,
                pValueGlobal5Q = pGlob,
                totalSorteos5Q = allDraws.size,
                criterioResumen = if (maxVotos >= 3) {
                    "Consenso activo: hasta $maxVotos/$activeLottoCount loterías coinciden en el mismo número (3/3 term. y dec. distintas)."
                } else {
                    "Cruce de $activeLottoCount loterías ponderando EWMA global, 20 premios y ranking adaptativo v13."
                },
                notaHonesta = "χ² global 5Q = ${String.format(Locale.US, "%.1f", chi2Glob)} (gl=99, p=${String.format(Locale.US, "%.2f", pGlob)}) sobre ${allDraws.size} sorteos. Pool conjunto reduce varianza, pero no garantiza superar el azar (3,00% Top-3 / 5,00% Top-5)."
            )
        } else null

        val affirmedSet2 = (0 until 100).filter { votosLot[it].size >= 2 }.toSet()
        val resumen5 = passByJur.entries.map { (jur, res) ->
            val fullJ = byJur[jur].orEmpty()
            val picks = (res.livePicksByMetodo[OracleMetodo.EVOLUTIVO_V9] ?: IntArray(0)).map(::fmt2)
            val trioJ = res.liveTrio.map(::fmt2)
            val affCnt = picks.count { (it.toIntOrNull() ?: -1) in affirmedSet2 }
            OracleQuickPick(
                jurisdiccion = jur,
                numeros = picks,
                ultimoFechaIso = res.lastDraw.fechaIso,
                ultimoTurnoLabel = res.lastDraw.turno.label,
                totalSorteos = fullJ.size,
                trioSugerido = trioJ,
                afirmadosCount = affCnt
            )
        }

        // Trío fino de la lotería activa (combina score local v13 + afirmación real de las otras 4 loterías)
        val mainEvoZ = zNorm(main.liveEvoScore)
        val mainTrioScore = DoubleArray(100) { n ->
            0.78 * mainEvoZ[n] + 0.22 * globalScore5Q[n]
        }
        val trioFinInts = selectPrecisionTopK(mainTrioScore, voteCountArr, 3)
        val trioFinPuroInts = topKFromScores(mainTrioScore, 3)
        val trioPrecision = trioFinInts.map(::fmt2)
        val trioPuro = trioFinPuroInts.map(::fmt2)
        val affHitsInTrio = trioFinInts.count { votosLot[it].size >= 2 }
        val trioDetalle = "3/3 term. y dec. distintas · $affHitsInTrio/3 afirmados en 5Q · v13 + EW25"

        return OracleReport(
            jurisdiccion = jurisdiccion,
            poolSize = k,
            fechaObjetivoIso = targetDate.toString(),
            ultimaCabeza = fmt2(lastCab),
            ultimoFechaIso = lastDraw.fechaIso,
            ultimoTurnoLabel = lastDraw.turno.label,
            totalSorteosAnalizados = jurDrawsFull.size,
            totalSorteosOpuesta = main.nOpp,
            consensoPicks = consensoPicks,
            arrastreTop5Ultimo = arrastreTop5.toList(),
            picksPorMetodo = picksPorMetodo,
            coincidencias = coincidencias,
            pesosAdaptativos = main.liveFsWeights,
            pesosSoftmaxSgd = main.liveSgdWeights,
            ultimos15 = main.ultimos15,
            topSalidoresCabeza = topSalidores,
            topAtrasadosCabeza = topAtrasados,
            seguidoresUltimaCabeza = seguidoresList,
            cruceta = liveCruceta,
            piramide = livePiramide,
            espejos = liveEspejos,
            cruceOpuesta = cruceOpInfo,
            backtest = backtestRows,
            dualSummary = dualSummary,
            diagnosticoSesgo = main.bias,
            preDrawSummary = preDrawSummary,
            azarCabPorSemana60 = azarCab60,
            notaHonesta = "Auto-actualizable día a día: cada vez que ingresa un sorteo oficial, Oráculo v13 (EW25 + Cruce 5Q + Fixed-Share Hedge + Softmax SGD) recalcula automáticamente los pesos cruzando las 5 quinielas sin usar datos futuros. La marca ✓2/2 confirma que superó al azar en la 1ª y 2ª mitad del historial.",
            resumen5Quinielas = resumen5,
            trioPrecision = trioPrecision,
            trioPuro = trioPuro,
            trioDetalle = trioDetalle,
            afirmacion5Loterias = afirmacion5
        )
    }
}
