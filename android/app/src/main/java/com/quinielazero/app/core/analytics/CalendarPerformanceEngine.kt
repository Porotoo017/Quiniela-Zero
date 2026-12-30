package com.quinielazero.app.core.analytics

import com.quinielazero.app.core.model.CabezaCheckItem
import com.quinielazero.app.core.model.EstrategiaSeleccion
import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.SorteoDomain
import com.quinielazero.app.core.model.TurnoSorteo
import com.quinielazero.app.core.plus.PlusEstrategia
import com.quinielazero.app.core.plus.PlusSorteo
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

private val NUM_2D = Array(100) { it.toString().padStart(2, '0') }
private val DAY_MONTH_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val MONTH_NAMES_ES = arrayOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

data class LotteryCalendarStats(
    val jurisdiccion: Jurisdiccion,
    val semanaAciertos: Int,
    val semanaEvaluados: Int,
    val mesAciertos: Int,
    val mesEvaluados: Int,
    val semanaUltimos: List<CabezaCheckItem>,
    val mesUltimos: List<CabezaCheckItem>
)

data class QuinielaCalendarSummary(
    val semanaLabel: String,
    val mesLabel: String,
    val porLoteria: List<LotteryCalendarStats>,
    val totalSemanaAciertos: Int,
    val totalSemanaEvaluados: Int,
    val totalMesAciertos: Int,
    val totalMesEvaluados: Int,
    val estrategiaUsada: EstrategiaSeleccion,
    val topCount: Int
)

data class PlusBoletaCalendarStats(
    val boletaNumero: Int,
    val semanaPremios5Plus: Int,
    val semanaPremios3Mod5Plus: Int,
    val semana4Aciertos: Int,
    val semanaCabezas: Int,
    val semanaTotalAciertos: Int,
    val semanaSorteos: Int,
    val mesPremios5Plus: Int,
    val mesPremios3Mod5Plus: Int,
    val mes4Aciertos: Int,
    val mesCabezas: Int,
    val mesTotalAciertos: Int,
    val mesSorteos: Int,
    val esMejorSemana: Boolean,
    val esMejorMes: Boolean
)

data class PlusCalendarioSorteoRow(
    val fechaIso: String,
    val cabezaReal: String,
    val enSemanaActual: Boolean,
    val enMesActual: Boolean,
    val aciertosPorBoleta: List<Int>,
    val mejorMod3PorBoleta: List<Int>,
    val premios5PlusPorBoleta: List<Boolean>,
    val numerosPorBoleta: List<List<String>>
)

data class PlusCalendarSummary(
    val semanaLabel: String,
    val mesLabel: String,
    val semanaSorteos: Int,
    val mesSorteos: Int,
    val boletas: List<PlusBoletaCalendarStats>,
    val mejorBoletaSemana: Int?,
    val mejorBoletaMes: Int?,
    val resumenGanadoraSemana: String,
    val resumenGanadoraMes: String,
    val ultimosSorteos: List<PlusCalendarioSorteoRow>,
    val estrategiaUsada: PlusEstrategia
)

object CalendarPerformanceEngine {

    private fun parseLastTwoDigits(raw: String): Int {
        val digits = raw.filter(Char::isDigit)
        if (digits.isEmpty()) return -1
        return digits.takeLast(2).toIntOrNull() ?: -1
    }

    private fun circularDist(a: Int, b: Int): Int {
        val d = abs(a - b)
        return min(d, 100 - d)
    }

    private fun parseIsoDateSafe(iso: String): LocalDate? =
        runCatching { LocalDate.parse(iso.trim().take(10)) }.getOrNull()

    private fun weekBounds(today: LocalDate): Pair<LocalDate, LocalDate> {
        val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val end = start.plusDays(6)
        return start to end
    }

    private fun monthBounds(today: LocalDate): Pair<LocalDate, LocalDate> {
        val ym = YearMonth.from(today)
        return ym.atDay(1) to ym.atEndOfMonth()
    }

    private fun formatWeekLabel(start: LocalDate, end: LocalDate): String =
        "${start.format(DAY_MONTH_FMT)} – ${end.format(DAY_MONTH_FMT)}"

    private fun formatMonthLabel(today: LocalDate): String =
        "${MONTH_NAMES_ES[(today.monthValue - 1).coerceIn(0, 11)]} ${today.year}"

    private fun isValidDraw(draw: SorteoDomain): Boolean {
        val nums = draw.numeros
        if (nums.size != 20) return false
        var zeros = 0
        var distinct = 0
        val seen = IntArray(6)
        for (i in 0 until 20) {
            val s = nums[i]
            if (s.length != 4) return false
            val c0 = s[0]; val c1 = s[1]; val c2 = s[2]; val c3 = s[3]
            if (c0 < '0' || c0 > '9' || c1 < '0' || c1 > '9' || c2 < '0' || c2 > '9' || c3 < '0' || c3 > '9') return false
            val v = (c0 - '0') * 1000 + (c1 - '0') * 100 + (c2 - '0') * 10 + (c3 - '0')
            if (v == 0) {
                zeros++
                if (zeros >= 10) return false
            }
            if (distinct < 6) {
                var found = false
                for (j in 0 until distinct) {
                    if (seen[j] == v) { found = true; break }
                }
                if (!found) seen[distinct++] = v
            }
        }
        return distinct >= 6
    }

    private fun parseLastTwoDigitsFast(raw: String): Int {
        val len = raw.length
        if (len >= 2) {
            val c1 = raw[len - 2]
            val c2 = raw[len - 1]
            if (c1 in '0'..'9' && c2 in '0'..'9') {
                return (c1 - '0') * 10 + (c2 - '0')
            }
        }
        return parseLastTwoDigits(raw)
    }

    private fun selectDisjointWheel3(rankedInts: List<Int>): List<List<Int>> {
        val usedGlobal = BooleanArray(100)
        val tickets = ArrayList<List<Int>>(3)
        for (b in 0 until 3) {
            val chosen = ArrayList<Int>(8)
            val ue = BooleanArray(10)
            val ud = BooleanArray(10)
            for (v in rankedInts) {
                if (chosen.size == 8) break
                if (usedGlobal[v] || ue[v % 10] || ud[v / 10]) continue
                if (chosen.any { circularDist(v, it) < 3 }) continue
                chosen.add(v); ue[v % 10] = true; ud[v / 10] = true
            }
            if (chosen.size < 8) {
                for (v in rankedInts) {
                    if (chosen.size == 8) break
                    if (usedGlobal[v] || v in chosen || ue[v % 10]) continue
                    if (chosen.any { circularDist(v, it) < 2 }) continue
                    chosen.add(v); ue[v % 10] = true
                }
            }
            if (chosen.size < 8) {
                for (v in rankedInts) {
                    if (chosen.size == 8) break
                    if (usedGlobal[v] || v in chosen) continue
                    chosen.add(v)
                }
            }
            for (v in chosen) usedGlobal[v] = true
            tickets.add(chosen.sorted())
        }
        return tickets
    }

    /**
     * Evalúa estrictamente en forma causal (antes de cada sorteo, sin fuga de datos)
     * cuántas CABEZAS (1° premio) acertó la sugerencia en la semana calendario (Lun–Dom)
     * y en el mes calendario actual, separado para cada una de las 5 loterías.
     */
    fun evaluarQuinielasCalendario(
        allDraws: List<SorteoDomain>,
        today: LocalDate,
        estrategia: EstrategiaSeleccion = EstrategiaSeleccion.SOLO_CABEZA,
        topCount: Int = 5,
        avoidImmediateRepeat: Boolean = false,
        turnoFiltro: TurnoSorteo? = null
    ): QuinielaCalendarSummary {
        val safeTop = topCount.coerceIn(1, 10)
        val rawWeekStart = weekBounds(today).first
        var latestIso = ""
        for (d in allDraws) {
            if ((turnoFiltro == null || d.turno == turnoFiltro) && d.fechaIso > latestIso) {
                latestIso = d.fechaIso
            }
        }
        val latestDrawDate = if (latestIso.length == 10) parseIsoDateSafe(latestIso) else null
        val effectiveToday = if (latestDrawDate != null && latestDrawDate.isBefore(rawWeekStart)) latestDrawDate else today
        val (weekStart, weekEnd) = weekBounds(effectiveToday)
        val (monthStart, monthEnd) = monthBounds(effectiveToday)
        val earliestEvalDate = minOf(weekStart, monthStart)
        val weekStartIso = weekStart.toString()
        val weekEndIso = weekEnd.toString()
        val monthStartIso = monthStart.toString()
        val monthEndIso = monthEnd.toString()
        val earliestIso = earliestEvalDate.toString()
        // Margen de calentamiento amplio en ISO string para evitar parsear/ordenar los ~39.500 sorteos completos
        val warmupCutoffIso = earliestEvalDate.minusDays(if (turnoFiltro == null) 140L else 420L).toString()

        val dS = exp(-0.04)
        val dL = exp(-0.008)
        val dcS = exp(-0.03)
        val dcL = exp(-0.005)

        val jurCount = Jurisdiccion.entries.size
        val buckets = Array(jurCount) { ArrayList<SorteoDomain>() }
        val priorBeforeCutoff = IntArray(jurCount)
        for (d in allDraws) {
            if (turnoFiltro != null && d.turno != turnoFiltro) continue
            val jIdx = d.loteria.ordinal
            if (d.fechaIso < warmupCutoffIso) {
                priorBeforeCutoff[jIdx]++
                continue
            }
            if (isValidDraw(d)) {
                buckets[jIdx].add(d)
            }
        }

        val statsList = ArrayList<LotteryCalendarStats>(jurCount)

        var totalWeekHits = 0
        var totalWeekEval = 0
        var totalMonthHits = 0
        var totalMonthEval = 0

        for (jur in Jurisdiccion.entries) {
            val jIdx = jur.ordinal
            val rawJur = buckets[jIdx]
            if (rawJur.isEmpty()) {
                statsList.add(LotteryCalendarStats(jur, 0, 0, 0, 0, emptyList(), emptyList()))
                continue
            }
            rawJur.sortWith(compareBy<SorteoDomain> { it.fechaIso }.thenBy { it.turno.orden })

            // Tomar hasta 300 sorteos previos como calentamiento antes del período calendario
            val firstInRange = rawJur.indexOfFirst { d -> d.fechaIso >= earliestIso }
            val startWarmup = if (firstInRange < 0) {
                rawJur.size
            } else {
                (firstInRange - 300).coerceAtLeast(0)
            }
            val slice = if (startWarmup < rawJur.size) rawJur.subList(startWarmup, rawJur.size) else emptyList()

            val ewmaS = DoubleArray(100)
            val ewmaL = DoubleArray(100)
            val cabS = DoubleArray(100)
            val cabL = DoubleArray(100)
            val lastSeen = IntArray(100) { -1 }
            val lastCab = IntArray(100) { -1 }

            var weekHits = 0; var weekEval = 0
            var monthHits = 0; var monthEval = 0
            val weekLog = ArrayList<CabezaCheckItem>()
            val monthLog = ArrayList<CabezaCheckItem>()

            for (idx in slice.indices) {
                val draw = slice[idx]
                val iso = draw.fechaIso
                val inWeek = iso >= weekStartIso && iso <= weekEndIso
                val inMonth = iso >= monthStartIso && iso <= monthEndIso

                // Evaluar únicamente si hay historial previo suficiente (causal, cero fuga)
                val globalPriorCount = priorBeforeCutoff[jIdx] + startWarmup + idx
                if ((inWeek || inMonth) && globalPriorCount >= 5) {
                    var maxES = 1e-6; var maxEL = 1e-6; var maxCS = 1e-6; var maxCL = 1e-6
                    for (v in 0..99) {
                        if (ewmaS[v] > maxES) maxES = ewmaS[v]
                        if (ewmaL[v] > maxEL) maxEL = ewmaL[v]
                        if (cabS[v] > maxCS) maxCS = cabS[v]
                        if (cabL[v] > maxCL) maxCL = cabL[v]
                    }
                    val scores = DoubleArray(100) { v ->
                        val g = if (lastSeen[v] >= 0) (idx - 1) - lastSeen[v] else idx
                        val gc = if (lastCab[v] >= 0) (idx - 1) - lastCab[v] else idx
                        val nES = ewmaS[v] / maxES
                        val nEL = ewmaL[v] / maxEL
                        val nCS = cabS[v] / maxCS
                        val nCL = cabL[v] / maxCL
                        when (estrategia) {
                            EstrategiaSeleccion.SOLO_CABEZA ->
                                0.50 * nCL + 0.35 * nCS + 0.15 * min(1.0, gc / 100.0)
                            EstrategiaSeleccion.EN_RACHA ->
                                0.70 * nES + 0.30 * nEL
                            EstrategiaSeleccion.ATRASADOS ->
                                0.75 * min(1.0, g / 18.0) + 0.25 * nEL
                            EstrategiaSeleccion.COBERTURA_APROX ->
                                0.40 * nES + 0.30 * nEL + 0.30 * min(1.0, g / 18.0)
                            EstrategiaSeleccion.EQUILIBRADO ->
                                0.45 * nES + 0.30 * nEL + 0.25 * min(1.0, g / 18.0)
                        }
                    }
                    val ranked = (0..99).sortedWith(compareByDescending<Int> { scores[it] }.thenBy { it })
                    val picked = ArrayList<Int>(safeTop)
                    val ue = BooleanArray(10)
                    val ud = BooleanArray(10)
                    for (v in ranked) {
                        if (picked.size >= safeTop) break
                        if (avoidImmediateRepeat && idx > 0 && lastSeen[v] == idx - 1) continue
                        if (ue[v % 10] || ud[v / 10]) continue
                        if (picked.any { circularDist(v, it) < 3 }) continue
                        picked.add(v); ue[v % 10] = true; ud[v / 10] = true
                    }
                    if (picked.size < safeTop) {
                        for (v in ranked) {
                            if (picked.size >= safeTop) break
                            if (v !in picked) picked.add(v)
                        }
                    }

                    val cabInt = parseLastTwoDigitsFast(draw.cabeza)
                    val hitCab = cabInt in picked
                    val item = CabezaCheckItem(
                        fechaIso = iso,
                        turnoLabel = draw.turno.label,
                        cabezaReal = if (cabInt in 0..99) NUM_2D[cabInt] else "--",
                        pronostico = picked.map { NUM_2D[it] },
                        acertoCabeza = hitCab
                    )
                    if (inWeek) {
                        weekEval++
                        if (hitCab) weekHits++
                        weekLog.add(item)
                    }
                    if (inMonth) {
                        monthEval++
                        if (hitCab) monthHits++
                        monthLog.add(item)
                    }
                }

                // Actualizar estado estrictamente DESPUÉS del sorteo
                for (v in 0..99) {
                    ewmaS[v] *= dS; ewmaL[v] *= dL
                    cabS[v] *= dcS; cabL[v] *= dcL
                }
                for (pos in draw.numeros.indices) {
                    val v = parseLastTwoDigitsFast(draw.numeros[pos])
                    if (v !in 0..99) continue
                    val pw = if (pos == 0) 1.60 else if (pos < 5) 1.20 else 1.0
                    ewmaS[v] += pw; ewmaL[v] += pw
                    lastSeen[v] = idx
                    if (pos == 0) {
                        cabS[v] += 1.0; cabL[v] += 1.0
                        lastCab[v] = idx
                    }
                }
            }

            totalWeekHits += weekHits
            totalWeekEval += weekEval
            totalMonthHits += monthHits
            totalMonthEval += monthEval

            statsList.add(
                LotteryCalendarStats(
                    jurisdiccion = jur,
                    semanaAciertos = weekHits,
                    semanaEvaluados = weekEval,
                    mesAciertos = monthHits,
                    mesEvaluados = monthEval,
                    semanaUltimos = weekLog.asReversed(),
                    mesUltimos = monthLog.asReversed()
                )
            )
        }

        return QuinielaCalendarSummary(
            semanaLabel = formatWeekLabel(weekStart, weekEnd),
            mesLabel = formatMonthLabel(effectiveToday),
            porLoteria = statsList,
            totalSemanaAciertos = totalWeekHits,
            totalSemanaEvaluados = totalWeekEval,
            totalMesAciertos = totalMonthHits,
            totalMesEvaluados = totalMonthEval,
            estrategiaUsada = estrategia,
            topCount = safeTop
        )
    }

    /**
     * Evalúa causalmente las 3 boletas diarias disjuntas de Quiniela Plus (Boleta #1, #2 y #3)
     * durante la semana calendario actual y el mes calendario actual, contando premios oficiales
     * (5+ aciertos en Plus y 3 modalidades) y determinando cuál de las 3 tiene más premios.
     */
    fun evaluarPlus3BoletasCalendario(
        historial: List<PlusSorteo>,
        today: LocalDate,
        estrategia: PlusEstrategia = PlusEstrategia.EQUILIBRADA
    ): PlusCalendarSummary {
        val rawWeekStart = weekBounds(today).first
        val latestIso = historial.maxOfOrNull { it.fechaIso }?.takeIf { it.length == 10 }
        val latestDate = latestIso?.let { parseIsoDateSafe(it) }
        val effectiveToday = if (latestDate != null && latestDate.isBefore(rawWeekStart)) latestDate else today
        val (weekStart, weekEnd) = weekBounds(effectiveToday)
        val (monthStart, monthEnd) = monthBounds(effectiveToday)
        val earliestEvalDate = minOf(weekStart, monthStart)

        val weekStartIso = weekStart.toString()
        val weekEndIso = weekEnd.toString()
        val monthStartIso = monthStart.toString()
        val monthEndIso = monthEnd.toString()
        val earliestIso = earliestEvalDate.toString()
        val warmupIso = earliestEvalDate.minusDays(420L).toString()

        var priorBeforeCutoff = 0
        val validSorted = ArrayList<PlusSorteo>()
        for (s in historial) {
            if (s.fechaIso < warmupIso) {
                priorBeforeCutoff++
                continue
            }
            if (s.numerosPlus.size >= 20) {
                var distinct = 0
                val seen = IntArray(6)
                for (i in 0 until 20) {
                    val v = parseLastTwoDigitsFast(s.numerosPlus[i])
                    if (v !in 0..99) continue
                    if (distinct < 6) {
                        var found = false
                        for (j in 0 until distinct) {
                            if (seen[j] == v) { found = true; break }
                        }
                        if (!found) seen[distinct++] = v
                    }
                }
                if (distinct >= 6) validSorted.add(s)
            }
        }
        validSorted.sortBy { it.fechaIso }

        val firstInRange = validSorted.indexOfFirst { s -> s.fechaIso >= earliestIso }
        val startWarmup = if (firstInRange < 0) validSorted.size else (firstInRange - 300).coerceAtLeast(0)
        val slice = if (startWarmup < validSorted.size) validSorted.subList(startWarmup, validSorted.size) else emptyList()

        val wP5 = IntArray(3); val wM3P5 = IntArray(3); val w4 = IntArray(3); val wCab = IntArray(3); val wSum = IntArray(3)
        val mP5 = IntArray(3); val mM3P5 = IntArray(3); val m4 = IntArray(3); val mCab = IntArray(3); val mSum = IntArray(3)
        var weekDraws = 0
        var monthDraws = 0
        val rows = ArrayList<PlusCalendarioSorteoRow>()

        val presCnt = IntArray(100)
        val ewmaS = DoubleArray(100)
        val ewmaL = DoubleArray(100)
        val lastSeen = IntArray(100) { -1 }
        val decayS = exp(-kotlin.math.ln(2.0) / 15.0)
        val decayL = exp(-kotlin.math.ln(2.0) / 45.0)
        val p0 = 1.0 - Math.pow(0.99, 20.0)
        val alpha0 = 100.0 * p0
        val mPlus = BooleanArray(100)
        val mSup = BooleanArray(100)
        val mChn = BooleanArray(100)

        for (idx in slice.indices) {
            val draw = slice[idx]
            val iso = draw.fechaIso
            val inWeek = iso >= weekStartIso && iso <= weekEndIso
            val inMonth = iso >= monthStartIso && iso <= monthEndIso

            val plusInts = draw.numerosPlus.take(20).mapNotNull { it.trim().filter(Char::isDigit).takeLast(2).toIntOrNull()?.takeIf { v -> v in 0..99 } }
            val has4 = draw.numerosCompletos4.size >= 20 && draw.numerosCompletos4.all { it.filter(Char::isDigit).length >= 4 }
            val supInts = if (has4) draw.numerosCompletos4.take(20).map { it.filter(Char::isDigit).takeLast(4).take(2).toInt() } else emptyList()
            val chnInts = if (has4) draw.numerosCompletos4.take(20).map { it.filter(Char::isDigit).takeLast(4).substring(1, 3).toInt() } else emptyList()
            val cabInt = plusInts.firstOrNull() ?: -1

            val globalPriorCount = priorBeforeCutoff + startWarmup + idx
            if ((inWeek || inMonth) && globalPriorCount >= 5) {
                var maxS = 1e-6; var maxL = 1e-6
                for (v in 0..99) {
                    if (ewmaS[v] > maxS) maxS = ewmaS[v]
                    if (ewmaL[v] > maxL) maxL = ewmaL[v]
                }
                val sc = DoubleArray(100) { v ->
                    val ns = ewmaS[v] / maxS
                    val nl = ewmaL[v] / maxL
                    val pB = (presCnt[v] + alpha0) / (idx + 100.0)
                    val sB = ((pB - p0) * 6.0 + 0.5).coerceIn(0.0, 1.0)
                    val g = if (lastSeen[v] >= 0) (idx - 1) - lastSeen[v] else idx
                    val sg = min(1.0, g / 12.0)
                    when (estrategia) {
                        PlusEstrategia.EN_RACHA -> 0.55 * ns + 0.25 * nl + 0.20 * sB
                        PlusEstrategia.ATRASADOS -> 0.65 * sg + 0.20 * sB + 0.15 * nl
                        PlusEstrategia.COBERTURA_MAX -> 0.35 * sB + 0.30 * ns + 0.20 * nl + 0.15 * sg
                        PlusEstrategia.EQUILIBRADA -> 0.40 * sB + 0.30 * ns + 0.15 * nl + 0.15 * sg
                    }
                }
                val rnk = (0..99).sortedWith(compareByDescending<Int> { sc[it] }.thenBy { it })
                val tickets = selectDisjointWheel3(rnk)

                mPlus.fill(false); for (a in plusInts) mPlus[a] = true
                if (has4) {
                    mSup.fill(false); for (a in supInts) mSup[a] = true
                    mChn.fill(false); for (a in chnInts) mChn[a] = true
                }

                val rowHits = ArrayList<Int>(3)
                val rowBest3 = ArrayList<Int>(3)
                val rowPrize = ArrayList<Boolean>(3)
                val rowNums = ArrayList<List<String>>(3)

                for (b in 0 until 3) {
                    val t = tickets[b]
                    var hp = 0; var hs = 0; var hc = 0; var hitCab = false
                    for (p in t) {
                        if (p == cabInt) hitCab = true
                        if (mPlus[p]) hp++
                        if (has4) {
                            if (mSup[p]) hs++
                            if (mChn[p]) hc++
                        }
                    }
                    val best3 = if (has4) max(hp, max(hs, hc)) else hp
                    val isP5 = hp >= 5
                    val is3ModP5 = has4 && best3 >= 5
                    val is4 = hp == 4

                    if (inWeek) {
                        if (isP5) wP5[b]++
                        if (is3ModP5) wM3P5[b]++
                        if (is4) w4[b]++
                        if (hitCab) wCab[b]++
                        wSum[b] += hp
                    }
                    if (inMonth) {
                        if (isP5) mP5[b]++
                        if (is3ModP5) mM3P5[b]++
                        if (is4) m4[b]++
                        if (hitCab) mCab[b]++
                        mSum[b] += hp
                    }
                    rowHits.add(hp)
                    rowBest3.add(best3)
                    rowPrize.add(isP5)
                    rowNums.add(t.map { NUM_2D[it] })
                }
                if (inWeek) weekDraws++
                if (inMonth) monthDraws++
                rows.add(
                    PlusCalendarioSorteoRow(
                        fechaIso = draw.fechaIso,
                        cabezaReal = if (cabInt in 0..99) NUM_2D[cabInt] else "--",
                        enSemanaActual = inWeek,
                        enMesActual = inMonth,
                        aciertosPorBoleta = rowHits,
                        mejorMod3PorBoleta = rowBest3,
                        premios5PlusPorBoleta = rowPrize,
                        numerosPorBoleta = rowNums
                    )
                )
            }

            // Actualizar estado estrictamente DESPUÉS del sorteo
            for (v in 0..99) { ewmaS[v] *= decayS; ewmaL[v] *= decayL }
            mPlus.fill(false)
            for (v in plusInts) {
                if (!mPlus[v]) {
                    mPlus[v] = true
                    presCnt[v]++
                    ewmaS[v] += 1.0
                    ewmaL[v] += 1.0
                    lastSeen[v] = idx
                }
            }
        }

        fun pickWinner(
            drawsCount: Int,
            p5: IntArray,
            m3p5: IntArray,
            h4: IntArray,
            sum: IntArray,
            cab: IntArray,
            periodLabel: String
        ): Pair<Set<Int>, String> {
            if (drawsCount == 0) return emptySet<Int>() to "Sin sorteos Plus evaluados en $periodLabel todavía."
            val tuples = (0 until 3).map { b ->
                listOf(p5[b], m3p5[b], h4[b], sum[b], cab[b])
            }
            val bestTuple = tuples.maxWith(compareBy({ it[0] }, { it[1] }, { it[2] }, { it[3] }, { it[4] }))
            val winners = (0 until 3).filter { tuples[it] == bestTuple }.map { it + 1 }.toSet()
            val winnerLabel = winners.joinToString(" y ") { "Boleta #$it" }
            val text = when {
                bestTuple[0] > 0 && winners.size == 1 ->
                    "Ganadora: $winnerLabel (${bestTuple[0]} premio${if (bestTuple[0] == 1) "" else "s"} 5+ en Plus)"
                bestTuple[0] > 0 ->
                    "Empate en premios: $winnerLabel (${bestTuple[0]} premio${if (bestTuple[0] == 1) "" else "s"} 5+)"
                bestTuple[1] > 0 ->
                    "0 premios 5+ en Plus · Destaca $winnerLabel (${bestTuple[1]} en 3 mod.)"
                bestTuple[2] > 0 ->
                    "0 premios 5+ aún · Lidera $winnerLabel (${bestTuple[2]} de 4 aciertos, ${bestTuple[3]} totales)"
                else ->
                    "0 premios 5+ aún · Lidera $winnerLabel (${bestTuple[3]} aciertos totales)"
            }
            return winners to text
        }

        val (winWeekSet, winWeekTxt) = pickWinner(weekDraws, wP5, wM3P5, w4, wSum, wCab, "esta semana")
        val (winMonthSet, winMonthTxt) = pickWinner(monthDraws, mP5, mM3P5, m4, mSum, mCab, "este mes")

        val boletas = (0 until 3).map { b ->
            PlusBoletaCalendarStats(
                boletaNumero = b + 1,
                semanaPremios5Plus = wP5[b],
                semanaPremios3Mod5Plus = wM3P5[b],
                semana4Aciertos = w4[b],
                semanaCabezas = wCab[b],
                semanaTotalAciertos = wSum[b],
                semanaSorteos = weekDraws,
                mesPremios5Plus = mP5[b],
                mesPremios3Mod5Plus = mM3P5[b],
                mes4Aciertos = m4[b],
                mesCabezas = mCab[b],
                mesTotalAciertos = mSum[b],
                mesSorteos = monthDraws,
                esMejorSemana = (b + 1) in winWeekSet && weekDraws > 0,
                esMejorMes = (b + 1) in winMonthSet && monthDraws > 0
            )
        }

        return PlusCalendarSummary(
            semanaLabel = formatWeekLabel(weekStart, weekEnd),
            mesLabel = formatMonthLabel(effectiveToday),
            semanaSorteos = weekDraws,
            mesSorteos = monthDraws,
            boletas = boletas,
            mejorBoletaSemana = if (winWeekSet.size == 1) winWeekSet.first() else null,
            mejorBoletaMes = if (winMonthSet.size == 1) winMonthSet.first() else null,
            resumenGanadoraSemana = winWeekTxt,
            resumenGanadoraMes = winMonthTxt,
            ultimosSorteos = rows.asReversed(),
            estrategiaUsada = estrategia
        )
    }
}
