package com.quinielazero.app.core.analytics

import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.QuinielaMeanings
import com.quinielazero.app.core.model.SorteoDomain
import java.time.LocalDate
import java.time.temporal.WeekFields
import kotlin.math.exp
import kotlin.math.sqrt

enum class OracleMetodo(
    val id: String,
    val titulo: String,
    val corto: String,
    val descripcion: String
) {
    MAESTRO_V8(
        "MAESTRO_V8",
        "Oráculo Maestro v8",
        "Maestro v8",
        "Fusión continua de Hedge Adaptativo + Arrastre Top-5 + Pulso 24d + Seguidores + Balance C↔P"
    ),
    HEDGE_V8(
        "HEDGE_V8",
        "Hedge Adaptativo",
        "Hedge v8",
        "Re-pondera dinámicamente los 11 expertos según su acierto real pasado (sin datos futuros)"
    ),
    ARRASTRE_TOP5(
        "ARRASTRE_TOP5",
        "Arrastre Top-5",
        "Arrastre 5",
        "Los primeros 5 premios (n1..n5) del sorteo anterior reforzados por pulso reciente"
    ),
    PULSO_MED(
        "PULSO_MED",
        "Pulso 24 días",
        "Pulso 24d",
        "EWMA de media vida ~120 sorteos (24 días) capturando rachas de mediano plazo"
    ),
    PULSO_FAST(
        "PULSO_FAST",
        "Pulso 5 días",
        "Pulso 5d",
        "EWMA rápida de media vida ~25 sorteos (5 días) para rachas cortas"
    ),
    SALIDORES_CABEZA(
        "SALIDORES",
        "Salidores Cabeza",
        "Salidores",
        "Los que más veces salieron al 1° premio con desempate por pulso reciente"
    ),
    SEGUIDORES(
        "SEGUIDORES",
        "Seguidores de Cabeza",
        "Seguidores",
        "Números que históricamente salieron después de la última cabeza"
    ),
    ANTI_OPUESTA(
        "ANTI_OPUESTA",
        "Balance Ciudad ↔ Prov.",
        "Balance C↔P",
        "Prioriza ambos con menor frecuencia acumulada en la lotería opuesta"
    ),
    CRUCE_OPUESTA(
        "CRUCE_OP",
        "Cruce Ciudad ↔ Provincia",
        "Cruce C↔P",
        "Última cabeza de la otra lotería + invertido, espejo y jaladores (+25/+50/+75)"
    ),
    ATRASADOS_CABEZA(
        "ATRASADOS",
        "Atrasados Cabeza",
        "Atrasados",
        "Los que llevan más sorteos sin salir al 1° premio"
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
    val acertoMaestro: Boolean,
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
    val pctSemanas5Plus: Double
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
    val azarCabPorSemana60: Double,
    val notaHonesta: String
)

object OracleCrossEngine {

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
        val ax = kotlin.math.abs(x)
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
        val exp = n / k.toDouble()
        var chi2 = 0.0
        for (c in counts) {
            val d = c - exp
            chi2 += (d * d) / exp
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

    private fun zNorm(vec: DoubleArray): DoubleArray {
        var sum = 0.0
        for (v in vec) sum += v
        val mean = sum / 100.0
        var sq = 0.0
        for (v in vec) {
            val d = v - mean
            sq += d * d
        }
        val std = sqrt(sq / 100.0)
        val denom = if (std > 1e-12) std else 1.0
        return DoubleArray(100) { (vec[it] - mean) / denom }
    }

    private fun fillScoreArrastre(prevNums: IntArray, ewmaMed: DoubleArray, out: DoubleArray) {
        out.fill(0.0)
        for (rk in prevNums.indices) {
            val v = prevNums[rk]
            val sc = (22.0 - rk) + ewmaMed[v] * 6.0
            if (sc > out[v]) out[v] = sc
        }
    }

    private fun fillScoreCruceta(d: LocalDate, prevCab: Int, out: DoubleArray) {
        out.fill(0.0)
        val diag = buildCruceta(d, prevCab, 10)
        for (rk in diag.pares.indices) {
            val v = diag.pares[rk].toInt()
            val sc = 12.0 - rk
            if (sc > out[v]) out[v] = sc
        }
    }

    private fun fillScorePiramide(d: LocalDate, prevCab: Int, out: DoubleArray) {
        out.fill(0.0)
        val diag = buildPiramide(d, prevCab, 10)
        for (rk in diag.pares.indices) {
            val v = diag.pares[rk].toInt()
            val sc = 12.0 - rk
            if (sc > out[v]) out[v] = sc
        }
    }

    private fun fillScoreEspejos(prevCab: Int, out: DoubleArray) {
        out.fill(0.0)
        val info = buildEspejosJaladores(prevCab, 10)
        for (rk in info.pares.indices) {
            val v = info.pares[rk].toInt()
            val sc = 12.0 - rk
            if (sc > out[v]) out[v] = sc
        }
    }

    private fun fillScoreCruceOpuesta(oppCab: Int, jurCabCount: IntArray, oppCabCount: IntArray, out: DoubleArray) {
        out.fill(0.0)
        if (oppCab < 0) return
        val base = LinkedHashSet<Int>()
        base.add(oppCab)
        base.add(invertAmbo(oppCab))
        base.add(mirrorAmbo(oppCab))
        for (j in jaladoresFamily(oppCab)) base.add(j)
        var rk = 0
        for (v in base) {
            out[v] = (12.0 - rk).coerceAtLeast(1.0)
            rk++
        }
        for (n in 0 until 100) {
            out[n] += (jurCabCount[n] + oppCabCount[n]) * 1e-3
        }
    }

    private val baseExperts = listOf(
        OracleMetodo.SALIDORES_CABEZA,
        OracleMetodo.PULSO_MED,
        OracleMetodo.PULSO_FAST,
        OracleMetodo.SEGUIDORES,
        OracleMetodo.ATRASADOS_CABEZA,
        OracleMetodo.ARRASTRE_TOP5,
        OracleMetodo.ANTI_OPUESTA,
        OracleMetodo.CRUCE_OPUESTA,
        OracleMetodo.CRUCETA,
        OracleMetodo.PIRAMIDE,
        OracleMetodo.ESPEJOS_JALADORES
    )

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
        val maestroWeeklyByDateKey: HashMap<Long, Pair<Int, Int>>,
        val allWeeks: HashSet<Int>,
        val maestroH1: Int,
        val maestroH2: Int,
        val maestroTot: Int,
        val evalCount: Int,
        val ultimos15: List<OracleDrawAuditItem>,
        val livePicksByMetodo: Map<OracleMetodo, IntArray>,
        val liveWeights: List<Pair<String, Double>>,
        val cabCount: IntArray,
        val oppCabCount: IntArray,
        val lastIdx: IntArray,
        val trans: Array<IntArray>,
        val lastCab: Int,
        val lastOppCab: Int,
        val lastDraw: SorteoDomain,
        val lastOppDraw: SorteoDomain?,
        val targetDate: LocalDate,
        val bias: OracleBiasDiagnostic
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
        val ewmaFast = DoubleArray(100)
        val ewmaMed = DoubleArray(100)
        val lastIdx = IntArray(100) { -1 }
        val trans = Array(100) { IntArray(100) }
        val decCounts = IntArray(10)
        val uniCounts = IntArray(10)
        var exactRepeats = 0
        var arrastreTop5Hits = 0

        val aFast = 1.0 - Math.pow(0.5, 1.0 / 25.0)
        val aMed = 1.0 - Math.pow(0.5, 1.0 / 120.0)
        val emaHit = DoubleArray(baseExperts.size) { 0.05 }

        val allMethods = OracleMetodo.entries
        val hits = IntArray(allMethods.size)
        val evals = IntArray(allMethods.size)
        val hitsH1 = IntArray(allMethods.size)
        val hitsH2 = IntArray(allMethods.size)
        var evalsH1 = 0
        var evalsH2 = 0
        val weeklyHits = Array(allMethods.size) { HashMap<Int, Int>() }
        val maestroWeeklyByDateKey = HashMap<Long, Pair<Int, Int>>()
        val allWeeks = HashSet<Int>()

        val warmup = when {
            nJur >= 400 -> 200
            nJur >= 40 -> nJur / 3
            else -> 2.coerceAtMost(nJur - 1)
        }
        val evalTotalPlanned = (nJur - warmup).coerceAtLeast(1)
        val splitIdx = warmup + evalTotalPlanned / 2

        val recentAudit = ArrayDeque<OracleDrawAuditItem>()

        // Reusable score arrays
        val scSal = DoubleArray(100)
        val scSeg = DoubleArray(100)
        val scAtr = DoubleArray(100)
        val scArr = DoubleArray(100)
        val scAnti = DoubleArray(100)
        val scCru = DoubleArray(100)
        val scPir = DoubleArray(100)
        val scEsp = DoubleArray(100)
        val scOpp = DoubleArray(100)
        val hedgeW = DoubleArray(100)
        val maestroSc = DoubleArray(100)
        val expPicks = Array(baseExperts.size) { IntArray(poolSize) }
        val expPicks5 = Array(baseExperts.size) { IntArray(5) }

        var oppPtr = 0
        var lastOppCab = -1

        for (i in 0 until nJur) {
            val curIso = jurDateIso[i]
            val curOrd = jurTurnOrd[i]
            while (oppPtr < nOpp && (oppDateIso[oppPtr] < curIso ||
                    (oppDateIso[oppPtr] == curIso && oppTurnOrd[oppPtr] < curOrd))) {
                val oc = oppCabs[oppPtr]
                oppCabCount[oc]++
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
                val prevNums = jurAmbos[i - 1]
                val d = jurDates[i]
                val wk = weekKey(d)
                allWeeks.add(wk)
                val isH2 = i >= splitIdx
                if (isH2) evalsH2++ else evalsH1++

                for (n in 0 until 100) {
                    scSal[n] = cabCount[n].toDouble() + ewmaMed[n] * 2.0
                    scSeg[n] = trans[prevCab][n].toDouble() * 100.0 + cabCount[n].toDouble() * 0.25
                    scAtr[n] = (if (lastIdx[n] < 0) i + 50 else i - lastIdx[n]).toDouble()
                    scAnti[n] = -oppCabCount[n].toDouble()
                }
                fillScoreArrastre(prevNums, ewmaMed, scArr)
                fillScoreCruceta(d, prevCab, scCru)
                fillScorePiramide(d, prevCab, scPir)
                fillScoreEspejos(prevCab, scEsp)
                fillScoreCruceOpuesta(lastOppCab, cabCount, oppCabCount, scOpp)

                val vecs = arrayOf(scSal, ewmaMed, ewmaFast, scSeg, scAtr, scArr, scAnti, scOpp, scCru, scPir, scEsp)
                hedgeW.fill(0.0)
                for (eIdx in baseExperts.indices) {
                    val pk = topKFromScores(vecs[eIdx], poolSize)
                    expPicks[eIdx] = pk
                    expPicks5[eIdx] = if (poolSize == 5) pk else topKFromScores(vecs[eIdx], 5)
                    val w = exp(35.0 * (emaHit[eIdx] - 0.05))
                    for (rk in pk.indices) {
                        hedgeW[pk[rk]] += w * (1.0 - rk * 0.04)
                    }
                }
                val pickHedge = topKFromScores(hedgeW, poolSize)

                val zh = zNorm(hedgeW)
                val za = zNorm(scArr)
                val zm = zNorm(ewmaMed)
                val zs = zNorm(scSeg)
                val zo = zNorm(scAnti)
                for (n in 0 until 100) {
                    maestroSc[n] = 0.40 * zh[n] + 0.25 * za[n] + 0.15 * zm[n] + 0.10 * zs[n] + 0.10 * zo[n]
                }
                val pickMaestro = topKFromScores(maestroSc, poolSize)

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

                val hitMaestro = record(OracleMetodo.MAESTRO_V8, pickMaestro)
                record(OracleMetodo.HEDGE_V8, pickHedge)
                var hitArr = false
                for (eIdx in baseExperts.indices) {
                    val em = baseExperts[eIdx]
                    if (em == OracleMetodo.CRUCE_OPUESTA && lastOppCab < 0) continue
                    val h = record(em, expPicks[eIdx])
                    if (em == OracleMetodo.ARRASTRE_TOP5) hitArr = h
                }

                val dateKey = (d.year * 10000L + d.monthValue * 100L + d.dayOfMonth) * 10L + curOrd
                maestroWeeklyByDateKey[dateKey] = wk to (if (hitMaestro) 1 else 0)

                if (i >= nJur - 15) {
                    recentAudit.addLast(
                        OracleDrawAuditItem(
                            fechaIso = curIso,
                            turnoLabel = jurDraws[i].turno.label,
                            cabezaReal = fmt2(actualCab),
                            pronostico = pickMaestro.map(::fmt2),
                            acertoMaestro = hitMaestro,
                            acertoArrastre = hitArr
                        )
                    )
                }

                // Online Hedge weight update STRICTLY after evaluation
                for (eIdx in baseExperts.indices) {
                    if (baseExperts[eIdx] == OracleMetodo.CRUCE_OPUESTA && lastOppCab < 0) continue
                    var hit5 = false
                    for (v in expPicks5[eIdx]) {
                        if (v == actualCab) {
                            hit5 = true
                            break
                        }
                    }
                    emaHit[eIdx] = 0.992 * emaHit[eIdx] + 0.008 * (if (hit5) 1.0 else 0.0)
                }
            }

            // Update empirical stats strictly AFTER draw i
            if (i > 0) trans[jurCabs[i - 1]][actualCab]++
            cabCount[actualCab]++
            decCounts[actualCab / 10]++
            uniCounts[actualCab % 10]++
            for (n in 0 until 100) {
                ewmaFast[n] *= (1.0 - aFast)
                ewmaMed[n] *= (1.0 - aMed)
            }
            ewmaFast[actualCab] += aFast
            ewmaMed[actualCab] += aMed
            lastIdx[actualCab] = i
        }

        // Advance remaining opposite lottery draws
        while (oppPtr < nOpp) {
            val oc = oppCabs[oppPtr]
            oppCabCount[oc]++
            lastOppCab = oc
            oppPtr++
        }

        // LIVE Forecast for next draw
        val lastDraw = jurDraws.last()
        val lastCab = jurCabs.last()
        val lastNums = jurAmbos.last()
        val lastDrawDate = jurDates.last()
        val targetDate = if (today.isAfter(lastDrawDate)) today else lastDrawDate.plusDays(1)

        for (n in 0 until 100) {
            scSal[n] = cabCount[n].toDouble() + ewmaMed[n] * 2.0
            scSeg[n] = trans[lastCab][n].toDouble() * 100.0 + cabCount[n].toDouble() * 0.25
            scAtr[n] = (if (lastIdx[n] < 0) nJur + 50 else nJur - lastIdx[n]).toDouble()
            scAnti[n] = -oppCabCount[n].toDouble()
        }
        fillScoreArrastre(lastNums, ewmaMed, scArr)
        fillScoreCruceta(targetDate, lastCab, scCru)
        fillScorePiramide(targetDate, lastCab, scPir)
        fillScoreEspejos(lastCab, scEsp)
        fillScoreCruceOpuesta(lastOppCab, cabCount, oppCabCount, scOpp)

        val liveVecs = arrayOf(scSal, ewmaMed, ewmaFast, scSeg, scAtr, scArr, scAnti, scOpp, scCru, scPir, scEsp)
        val livePicks = LinkedHashMap<OracleMetodo, IntArray>()
        hedgeW.fill(0.0)
        for (eIdx in baseExperts.indices) {
            val em = baseExperts[eIdx]
            if (em == OracleMetodo.CRUCE_OPUESTA && lastOppCab < 0) {
                livePicks[em] = IntArray(0)
                continue
            }
            val pk = topKFromScores(liveVecs[eIdx], poolSize)
            livePicks[em] = pk
            val w = exp(35.0 * (emaHit[eIdx] - 0.05))
            for (rk in pk.indices) {
                hedgeW[pk[rk]] += w * (1.0 - rk * 0.04)
            }
        }
        val liveHedge = topKFromScores(hedgeW, poolSize)
        val zh = zNorm(hedgeW)
        val za = zNorm(scArr)
        val zm = zNorm(ewmaMed)
        val zs = zNorm(scSeg)
        val zo = zNorm(scAnti)
        for (n in 0 until 100) {
            maestroSc[n] = 0.40 * zh[n] + 0.25 * za[n] + 0.15 * zm[n] + 0.10 * zs[n] + 0.10 * zo[n]
        }
        val liveMaestro = topKFromScores(maestroSc, poolSize)
        livePicks[OracleMetodo.MAESTRO_V8] = liveMaestro
        livePicks[OracleMetodo.HEDGE_V8] = liveHedge

        val totalW = baseExperts.indices.sumOf { exp(35.0 * (emaHit[it] - 0.05)) }.coerceAtLeast(1e-9)
        val liveWeights = baseExperts.indices
            .map { eIdx -> baseExperts[eIdx].corto to (exp(35.0 * (emaHit[eIdx] - 0.05)) * 100.0 / totalW) }
            .sortedByDescending { it.second }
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

        val mOrd = OracleMetodo.MAESTRO_V8.ordinal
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
            maestroWeeklyByDateKey = maestroWeeklyByDateKey,
            allWeeks = allWeeks,
            maestroH1 = hitsH1[mOrd],
            maestroH2 = hitsH2[mOrd],
            maestroTot = hits[mOrd],
            evalCount = evals[mOrd],
            ultimos15 = recentAudit.toList().reversed(),
            livePicksByMetodo = livePicks,
            liveWeights = liveWeights,
            cabCount = cabCount,
            oppCabCount = oppCabCount,
            lastIdx = lastIdx,
            trans = trans,
            lastCab = lastCab,
            lastOppCab = lastOppCab,
            lastDraw = lastDraw,
            lastOppDraw = oppDraws.lastOrNull(),
            targetDate = targetDate,
            bias = bias
        )
    }

    fun analyze(
        allDraws: List<SorteoDomain>,
        jurisdiccion: Jurisdiccion,
        today: LocalDate = LocalDate.now(),
        poolSize: Int = 5
    ): OracleReport? {
        val k = poolSize.coerceIn(5, 10)
        val oppJur = if (jurisdiccion == Jurisdiccion.PROVINCIA) Jurisdiccion.CIUDAD else Jurisdiccion.PROVINCIA

        val jurDraws = allDraws
            .filter { it.loteria == jurisdiccion }
            .sortedWith(compareBy({ it.fechaIso }, { it.turno.orden }))
        if (jurDraws.size < 3) return null

        val oppDraws = allDraws
            .filter { it.loteria == oppJur }
            .sortedWith(compareBy({ it.fechaIso }, { it.turno.orden }))

        val main = runSingleLottery(jurDraws, oppDraws, jurisdiccion, k, today)
        val oppRes = if (oppDraws.size >= 3) runSingleLottery(oppDraws, jurDraws, oppJur, k, today) else null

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

        val cruceOpInfo = if (main.lastOppDraw != null && main.lastOppCab >= 0) {
            val shared = (0 until 100)
                .sortedByDescending { sqrt(main.cabCount[it].toDouble() * main.oppCabCount[it].toDouble()) }
                .take(5)
                .map(::fmt2)
            CruceOpuestaInfo(
                loteriaOpuestaLabel = oppJur.label,
                fechaIso = main.lastOppDraw.fechaIso,
                turnoLabel = main.lastOppDraw.turno.label,
                cabezaOpuesta = fmt2(main.lastOppCab),
                comunesSalidores = shared,
                derivados = (main.livePicksByMetodo[OracleMetodo.CRUCE_OPUESTA] ?: IntArray(0)).take(5).map(::fmt2)
            )
        } else null

        val orderedMetodos = listOf(
            OracleMetodo.MAESTRO_V8,
            OracleMetodo.HEDGE_V8,
            OracleMetodo.ARRASTRE_TOP5,
            OracleMetodo.PULSO_MED,
            OracleMetodo.PULSO_FAST,
            OracleMetodo.SALIDORES_CABEZA,
            OracleMetodo.SEGUIDORES,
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
                OracleMetodo.MAESTRO_V8 -> "Fusión adaptativa + arrastre + pulso"
                OracleMetodo.HEDGE_V8 -> "Peso real online de 11 expertos"
                OracleMetodo.ARRASTRE_TOP5 -> "Top 5 premios (${arrastreTop5.joinToString(",")})"
                OracleMetodo.PULSO_MED -> "Media vida ~24 días"
                OracleMetodo.PULSO_FAST -> "Media vida ~5 días"
                OracleMetodo.SALIDORES_CABEZA -> "Histórico total + pulso"
                OracleMetodo.SEGUIDORES -> "Después del ${fmt2(lastCab)}"
                OracleMetodo.ANTI_OPUESTA -> "Rezagados en ${oppJur.label}"
                OracleMetodo.CRUCE_OPUESTA -> if (cruceOpInfo != null) "Desde ${cruceOpInfo.loteriaOpuestaLabel} ${cruceOpInfo.cabezaOpuesta}" else "Sin otra lotería"
                OracleMetodo.ATRASADOS_CABEZA -> "Mayor demora a la cabeza"
                OracleMetodo.CRUCETA -> "Base ${targetDate.dayOfMonth}/${targetDate.monthValue} + ${fmt2(lastCab)}"
                OracleMetodo.PIRAMIDE -> "Cúspide ${livePiramide.filas.last().first()}"
                OracleMetodo.ESPEJOS_JALADORES -> "De ${fmt2(lastCab)} (inv/esp/+25)"
            }
            OracleMetodoPick(m, arr.map(::fmt2), detalle)
        }

        // Cross-method agreement matrix across base experts (excluding Maestro & Hedge meta)
        val voteMap = Array(100) { mutableListOf<String>() }
        for (p in picksPorMetodo) {
            if (p.metodo == OracleMetodo.MAESTRO_V8 || p.metodo == OracleMetodo.HEDGE_V8) continue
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

        val segRow = main.trans[lastCab]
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

        val topSalidores = (0 until 100)
            .sortedByDescending { main.cabCount[it] }
            .take(8)
            .map { fmt2(it) to main.cabCount[it] }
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
                cabPorSemana30 = p * 30.0,
                cabPorSemana60 = p * 60.0,
                semanasCon3PlusEnUna = wk3Plus,
                totalSemanas = totalWeeksCount
            )
        }.sortedByDescending { it.pctCabeza }

        // Combined dual-lottery weekly summary for Maestro v8
        val dualSummary = if (oppRes != null) {
            val wkHits = HashMap<Int, Int>()
            val wkCnt = HashMap<Int, Int>()
            for ((_, pair) in main.maestroWeeklyByDateKey) {
                wkHits[pair.first] = (wkHits[pair.first] ?: 0) + pair.second
                wkCnt[pair.first] = (wkCnt[pair.first] ?: 0) + 1
            }
            for ((_, pair) in oppRes.maestroWeeklyByDateKey) {
                wkHits[pair.first] = (wkHits[pair.first] ?: 0) + pair.second
                wkCnt[pair.first] = (wkCnt[pair.first] ?: 0) + 1
            }
            val fullWeeks = wkCnt.entries.filter { it.value >= 50 }.map { it.key }
            val evalWks = if (fullWeeks.isNotEmpty()) fullWeeks else wkCnt.keys.toList()
            val wDenom = evalWks.size.coerceAtLeast(1).toDouble()
            val avgWk = evalWks.sumOf { wkHits[it] ?: 0 } / wDenom
            val p3 = evalWks.count { (wkHits[it] ?: 0) >= 3 } * 100.0 / wDenom
            val p4 = evalWks.count { (wkHits[it] ?: 0) >= 4 } * 100.0 / wDenom
            val p5 = evalWks.count { (wkHits[it] ?: 0) >= 5 } * 100.0 / wDenom

            val mainC = if (jurisdiccion == Jurisdiccion.CIUDAD) main else oppRes
            val mainP = if (jurisdiccion == Jurisdiccion.PROVINCIA) main else oppRes
            val totH = mainC.maestroTot + mainP.maestroTot
            val totE = (mainC.evalCount + mainP.evalCount).coerceAtLeast(1)

            OracleDualWeeklySummary(
                poolSize = k,
                aciertosTotal = totH,
                evaluadosTotal = totE,
                pctCombinado = totH * 100.0 / totE,
                pctAzar = k.toDouble(),
                ciudadPct = if (mainC.evalCount > 0) mainC.maestroTot * 100.0 / mainC.evalCount else 0.0,
                provinciaPct = if (mainP.evalCount > 0) mainP.maestroTot * 100.0 / mainP.evalCount else 0.0,
                cabPorSemana = avgWk,
                azarCabPorSemana = k * 0.6,
                semanasCompletas = evalWks.size,
                pctSemanas3Plus = p3,
                pctSemanas4Plus = p4,
                pctSemanas5Plus = p5
            )
        } else null

        val azarCab60 = k * 0.6
        val consensoPicks = (main.livePicksByMetodo[OracleMetodo.MAESTRO_V8] ?: IntArray(0)).map(::fmt2)

        return OracleReport(
            jurisdiccion = jurisdiccion,
            poolSize = k,
            fechaObjetivoIso = targetDate.toString(),
            ultimaCabeza = fmt2(lastCab),
            ultimoFechaIso = lastDraw.fechaIso,
            ultimoTurnoLabel = lastDraw.turno.label,
            totalSorteosAnalizados = main.nJur,
            totalSorteosOpuesta = main.nOpp,
            consensoPicks = consensoPicks,
            arrastreTop5Ultimo = arrastreTop5.toList(),
            picksPorMetodo = picksPorMetodo,
            coincidencias = coincidencias,
            pesosAdaptativos = main.liveWeights,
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
            azarCabPorSemana60 = azarCab60,
            notaHonesta = "Optimización sin trampa ni datos futuros: Maestro v8 combina Hedge Adaptativo + Arrastre Top-5 + Pulso 24d + Seguidores + Balance C↔P. Con $k números al azar sobre 60 sorteos/sem ya se promedian ${String.format(java.util.Locale.US, "%.1f", azarCab60)} cab/sem. El ranking separa 1ª y 2ª mitad para que veas si un método sostiene ventaja o fue racha."
        )
    }
}
