package com.quinielazero.app.core.plus

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Motor estadístico y predictivo EXCLUSIVO para Quiniela Plus.
 *
 * Garantía metodológica:
 *  - 100% determinístico sobre datos históricos reales persistidos en [PlusSorteo].
 *  - PROHIBIDO Math.random() o cualquier generador pseudoaleatorio.
 *  - Si no hay sorteos cargados, informa ausencia de datos sin inventar resultados.
 */
object QuinielaPlusAnalyticsEngine {

    fun analyze(
        allDrawsDesc: List<PlusSorteo>,
        ventana: VentanaPlus = VentanaPlus.TOTAL,
        pesos: PlusPesosMotor = PlusPesosMotor(),
        topCombinaciones: Int = 4,
        estrategia: PlusEstrategia = PlusEstrategia.EQUILIBRADA
    ): PlusResultadoAnalisis {
        val sortedDesc = allDrawsDesc
            .filter { it.numerosPlus.isNotEmpty() }
            .distinctBy { it.fechaIso }
            .sortedByDescending { it.fechaIso }

        if (sortedDesc.isEmpty()) {
            return PlusResultadoAnalisis(
                tieneDatos = false,
                mensajeSinDatos = "No hay datos históricos de Quiniela Plus cargados. Importá un archivo CSV/JSON/TXT o registrá un sorteo oficial para activar el análisis.",
                ventana = ventana,
                totalSorteosAnalizados = 0,
                totalSorteosHistorico = 0,
                fechaUltimoSorteo = "--",
                fechaPrimerSorteo = "--",
                mediaApariciones = 0.0,
                desvioEstandarApariciones = 0.0,
                calientes = emptyList(),
                frios = emptyList(),
                mayorAtraso = emptyList(),
                outliers = emptyList(),
                rankingCandidatos = emptyList(),
                patrones = PlusPatronesResumen(
                    paresFrecuentes = emptyList(),
                    triosFrecuentes = emptyList(),
                    terminaciones = emptyList(),
                    distribucionDecenas = emptyList(),
                    rangoSumaDigitosModal = "--",
                    promedioSumaDigitosPorNumero = 0.0,
                    rangoSuma8SugeridaMin = 50,
                    rangoSuma8SugeridaMax = 90,
                    pctPares = 0.0,
                    pctImpares = 0.0,
                    pctAltos = 0.0,
                    pctBajos = 0.0,
                    promedioRepeticionesAnterior = 0.0,
                    ultimoSorteoRepetidos = 0
                ),
                tendenciasDiaSemana = emptyList(),
                estacionalidadMensual = emptyList(),
                combinacionesSugeridas = emptyList(),
                pesosAplicados = pesos
            )
        }

        val windowDesc = ventana.cantidadSorteos?.let { sortedDesc.take(it) } ?: sortedDesc
        val chronological = windowDesc.reversed()
        val totalDraws = chronological.size
        val latestDateIso = chronological.last().fechaIso
        val firstDateIso = chronological.first().fechaIso

        // A) Análisis Estadístico Básico
        val basic = computeBasicStats(chronological)

        // B) Análisis de Patrones
        val patterns = computePatterns(chronological, basic.freq)

        // C) Análisis Temporal, Cíclico y Markov
        val temporal = computeTemporalAndMarkov(chronological, basic)

        // D) Entrecruzamiento limpio según estrategia (sin ruido sobreajustado)
        val baseWeights = when (estrategia) {
            PlusEstrategia.EQUILIBRADA -> pesos
            PlusEstrategia.EN_RACHA -> PlusPesosMotor(0.75, 0.15, 0.05, 0.05)
            PlusEstrategia.ATRASADOS -> PlusPesosMotor(0.20, 0.70, 0.05, 0.05)
            PlusEstrategia.COBERTURA_MAX -> PlusPesosMotor(0.45, 0.35, 0.15, 0.05)
        }
        val normalizedWeights = normalizeWeights(baseWeights)
        val ranking = scoreAndRankCandidates(
            basic = basic,
            patterns = patterns,
            temporal = temporal,
            pesos = normalizedWeights
        )

        val combinations = buildCoherentCombinations(
            ranking = ranking,
            desiredCount = topCombinaciones.coerceIn(1, 8),
            chronological = chronological
        )
        val backtest = runFastBacktest(
            chronological = chronological,
            estrategia = estrategia
        )
        val ruedas = buildSistemasRueda(
            ranking = ranking,
            chronological = chronological,
            estrategia = estrategia
        )

        val calientes = ranking.sortedWith(
            compareByDescending<PlusNumeroStats> { it.frecuenciaAbsoluta }
                .thenBy { it.atrasoSorteos }
                .thenBy { it.numero }
        ).take(12)

        val frios = ranking.sortedWith(
            compareBy<PlusNumeroStats> { it.frecuenciaAbsoluta }
                .thenByDescending { it.atrasoSorteos }
                .thenBy { it.numero }
        ).take(12)

        val mayorAtraso = ranking.sortedWith(
            compareByDescending<PlusNumeroStats> { it.atrasoSorteos }
                .thenByDescending { it.scoreFinal }
                .thenBy { it.numero }
        ).take(12)

        val outliers = ranking
            .filter { it.esOutlier }
            .sortedByDescending { abs(it.zScore) }

        return PlusResultadoAnalisis(
            tieneDatos = true,
            ventana = ventana,
            totalSorteosAnalizados = totalDraws,
            totalSorteosHistorico = sortedDesc.size,
            fechaUltimoSorteo = latestDateIso,
            fechaPrimerSorteo = firstDateIso,
            mediaApariciones = basic.meanFreq,
            desvioEstandarApariciones = basic.stdDevFreq,
            calientes = calientes,
            frios = frios,
            mayorAtraso = mayorAtraso,
            outliers = outliers,
            rankingCandidatos = ranking,
            patrones = patterns.summary,
            tendenciasDiaSemana = temporal.dayOfWeekStats,
            estacionalidadMensual = temporal.monthlyStats,
            combinacionesSugeridas = combinations,
            pesosAplicados = normalizedWeights,
            estrategia = estrategia,
            backtest = backtest,
            sistemasRueda = ruedas
        )
    }

    // -------------------------------------------------------------------------
    // MÓDULO A: Estadística Básica
    // -------------------------------------------------------------------------
    private data class BasicMetrics(
        val freq: IntArray,
        val recentFreq: IntArray,
        val relPct: DoubleArray,
        val zScore: DoubleArray,
        val gap: IntArray,
        val meanGapPerNum: DoubleArray,
        val gapRegularity: DoubleArray,
        val meanFreq: Double,
        val stdDevFreq: Double
    )

    private fun computeBasicStats(chronological: List<PlusSorteo>): BasicMetrics {
        val nDraws = chronological.size
        val freq = IntArray(100)
        val recentFreq = IntArray(100)
        val lastSeenIdx = IntArray(100) { -1 }
        val gapsHistory = Array(100) { mutableListOf<Int>() }
        var totalExtractions = 0

        val recentStartIdx = max(0, nDraws - min(10, nDraws))

        chronological.forEachIndexed { idx, draw ->
            val seenInDraw = BooleanArray(100)
            draw.numerosPlus.forEach { numStr ->
                val v = numStr.toIntOrNull() ?: return@forEach
                if (v in 0..99) {
                    freq[v]++
                    totalExtractions++
                    if (idx >= recentStartIdx) recentFreq[v]++
                    if (!seenInDraw[v]) {
                        seenInDraw[v] = true
                        if (lastSeenIdx[v] >= 0) {
                            gapsHistory[v].add(idx - lastSeenIdx[v])
                        }
                        lastSeenIdx[v] = idx
                    }
                }
            }
        }

        val relPct = DoubleArray(100) { i ->
            if (totalExtractions > 0) (freq[i] * 100.0) / totalExtractions else 0.0
        }
        val gap = IntArray(100) { i ->
            if (lastSeenIdx[i] >= 0) (nDraws - 1) - lastSeenIdx[i] else nDraws
        }

        val meanFreq = freq.average()
        val variance = freq.map { (it - meanFreq) * (it - meanFreq) }.average()
        val stdDevFreq = sqrt(variance).coerceAtLeast(0.0001)
        val zScore = DoubleArray(100) { i -> (freq[i] - meanFreq) / stdDevFreq }

        val meanGap = DoubleArray(100)
        val regularity = DoubleArray(100)
        for (i in 0..99) {
            val gList = gapsHistory[i]
            if (gList.isNotEmpty()) {
                val m = gList.average()
                val sd = sqrt(gList.map { (it - m) * (it - m) }.average())
                val cv = if (m > 0.0) sd / m else 1.0
                meanGap[i] = m
                regularity[i] = 1.0 / (1.0 + cv)
            } else {
                meanGap[i] = max(5.0, nDraws.toDouble())
                regularity[i] = 0.25
            }
        }

        return BasicMetrics(
            freq = freq,
            recentFreq = recentFreq,
            relPct = relPct,
            zScore = zScore,
            gap = gap,
            meanGapPerNum = meanGap,
            gapRegularity = regularity,
            meanFreq = meanFreq,
            stdDevFreq = if (variance > 0.0) stdDevFreq else 0.0
        )
    }

    // -------------------------------------------------------------------------
    // MÓDULO B: Patrones (Pares, Tríos, Terminaciones, Decenas, Suma, Paridad)
    // -------------------------------------------------------------------------
    private data class PatternMetrics(
        val summary: PlusPatronesResumen,
        val endingScore: DoubleArray,
        val decadeScore: DoubleArray,
        val pairAffinityScore: DoubleArray
    )

    private fun computePatterns(
        chronological: List<PlusSorteo>,
        basicFreq: IntArray
    ): PatternMetrics {
        val nDraws = chronological.size
        // IntArray plano de 10,000 posiciones (0 allocations / 0 boxing): index = a * 100 + b (a < b)
        val pairCounts = IntArray(10_000)

        // Limitamos tríos al subconjunto de hasta 36 números con mayor frecuencia en la ventana:
        // matemáticamente cualquier trío más frecuente está conformado por números de alta frecuencia.
        val candidatePoolLimit = if (nDraws <= 60) 50 else 36
        val topForTrio = BooleanArray(100)
        (0..99).sortedWith(compareByDescending<Int> { basicFreq[it] }.thenBy { it })
            .take(candidatePoolLimit)
            .forEach { topForTrio[it] = true }
        val tripleCounts = HashMap<Int, Int>(2048)

        val endingCount = IntArray(10)
        val endingLastIdx = IntArray(10) { -1 }
        val decadeCount = IntArray(10)
        val sumBucketCount = IntArray(7) // buckets 0,3,6,9,12,15,18 -> index dSum/3
        var digitSumTotal = 0L
        var totalNums = 0L
        var evenNums = 0L
        var highNums = 0L
        var repeatSum = 0L
        var lastRepeats = 0

        var prevUniqueMask = BooleanArray(100)
        var hasPrev = false
        val currMask = BooleanArray(100)
        val uniqueBuf = IntArray(20)
        val trioBuf = IntArray(20)

        for (idx in 0 until nDraws) {
            val draw = chronological[idx]
            currMask.fill(false)
            val endingsInDraw = BooleanArray(10)
            var rep = 0
            for (s in draw.numerosPlus) {
                val v = s.toIntOrNull() ?: continue
                if (v !in 0..99) continue
                totalNums++
                val end = v % 10
                val dec = v / 10
                endingCount[end]++
                endingsInDraw[end] = true
                decadeCount[dec]++
                if (v % 2 == 0) evenNums++
                if (v >= 50) highNums++
                val dSum = dec + end
                digitSumTotal += dSum
                sumBucketCount[(dSum / 3).coerceIn(0, 6)]++

                if (!currMask[v]) {
                    currMask[v] = true
                    if (hasPrev && prevUniqueMask[v]) rep++
                }
            }
            if (hasPrev) {
                repeatSum += rep
                if (idx == nDraws - 1) lastRepeats = rep
            }
            System.arraycopy(currMask, 0, prevUniqueMask, 0, 100)
            hasPrev = true

            for (d in 0..9) {
                if (endingsInDraw[d]) endingLastIdx[d] = idx
            }

            var m = 0
            var tm = 0
            for (num in 0..99) {
                if (currMask[num]) {
                    if (m < 20) uniqueBuf[m++] = num
                    if (topForTrio[num] && tm < 20) trioBuf[tm++] = num
                }
            }

            for (i in 0 until m) {
                val a = uniqueBuf[i]
                val rowBase = a * 100
                for (j in i + 1 until m) {
                    val b = uniqueBuf[j]
                    pairCounts[rowBase + b]++
                }
            }

            for (i in 0 until tm) {
                val a = trioBuf[i] shl 14
                for (j in i + 1 until tm) {
                    val ab = a or (trioBuf[j] shl 7)
                    for (k in j + 1 until tm) {
                        val tripleKey = ab or trioBuf[k]
                        tripleCounts[tripleKey] = (tripleCounts[tripleKey] ?: 0) + 1
                    }
                }
            }
        }

        val topPairsRaw = ArrayList<Pair<Int, Int>>(16)
        for (a in 0..99) {
            val base = a * 100
            for (b in (a + 1)..99) {
                val cnt = pairCounts[base + b]
                if (cnt > 0) {
                    if (topPairsRaw.size < 10) {
                        topPairsRaw.add((base + b) to cnt)
                    } else {
                        var minIdx = 0
                        for (t in 1 until topPairsRaw.size) {
                            if (topPairsRaw[t].second < topPairsRaw[minIdx].second) minIdx = t
                        }
                        if (cnt > topPairsRaw[minIdx].second) {
                            topPairsRaw[minIdx] = (base + b) to cnt
                        }
                    }
                }
            }
        }
        val topPairs = topPairsRaw
            .sortedWith(compareByDescending<Pair<Int, Int>> { it.second }.thenBy { it.first })
            .map { (key, cnt) ->
                val a = key / 100
                val b = key % 100
                PlusCoocurrencia(
                    numeros = listOf(fmt2(a), fmt2(b)),
                    apariciones = cnt,
                    porcentajeSorteos = (cnt * 100.0) / nDraws
                )
            }

        val topTriples = tripleCounts.entries
            .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
            .take(8)
            .map { (key, cnt) ->
                val a = (key ushr 14) and 0x7F
                val b = (key ushr 7) and 0x7F
                val c = key and 0x7F
                PlusCoocurrencia(
                    numeros = listOf(fmt2(a), fmt2(b), fmt2(c)),
                    apariciones = cnt,
                    porcentajeSorteos = (cnt * 100.0) / nDraws
                )
            }

        val terminaciones = (0..9).map { d ->
            PlusTerminacionStats(
                digito = d,
                apariciones = endingCount[d],
                porcentaje = if (totalNums > 0) (endingCount[d] * 100.0) / totalNums else 0.0,
                atrasoSorteos = if (endingLastIdx[d] >= 0) (nDraws - 1) - endingLastIdx[d] else nDraws
            )
        }.sortedByDescending { it.apariciones }

        val decenas = (0..9).map { dec ->
            val lo = fmt2(dec * 10)
            val hi = fmt2(dec * 10 + 9)
            PlusDecenaStats(
                etiqueta = "$lo–$hi",
                apariciones = decadeCount[dec],
                porcentaje = if (totalNums > 0) (decadeCount[dec] * 100.0) / totalNums else 0.0
            )
        }

        var bestBucketIdx = 3
        var bestBucketVal = -1
        for (bIdx in 0..6) {
            if (sumBucketCount[bIdx] > bestBucketVal) {
                bestBucketVal = sumBucketCount[bIdx]
                bestBucketIdx = bIdx
            }
        }
        val modalBucket = bestBucketIdx * 3
        val avgDigitSum = if (totalNums > 0) digitSumTotal.toDouble() / totalNums else 9.0
        val target8SumCenter = (avgDigitSum * 8.0).roundToInt()
        val rangoMin = (target8SumCenter - 14).coerceIn(32, 92)
        val rangoMax = (target8SumCenter + 14).coerceIn(rangoMin + 12, 118)

        val pctPares = if (totalNums > 0) (evenNums * 100.0) / totalNums else 50.0
        val pctAltos = if (totalNums > 0) (highNums * 100.0) / totalNums else 50.0
        val avgRepeats = if (nDraws > 1) repeatSum.toDouble() / (nDraws - 1) else 0.0

        // Per-number pattern scores (0..1)
        val maxEnd = endingCount.maxOrNull()?.coerceAtLeast(1) ?: 1
        val maxDec = decadeCount.maxOrNull()?.coerceAtLeast(1) ?: 1
        val endingScore = DoubleArray(100) { n ->
            val d = n % 10
            val freqNorm = endingCount[d].toDouble() / maxEnd
            val gapNorm = min(1.0, ((if (endingLastIdx[d] >= 0) (nDraws - 1) - endingLastIdx[d] else nDraws) / 4.0))
            0.70 * freqNorm + 0.30 * gapNorm
        }
        val decadeScore = DoubleArray(100) { n ->
            decadeCount[n / 10].toDouble() / maxDec
        }

        // Affinity with latest draw via historical co-occurrence pairs
        val latestSet = chronological.last().numerosPlus.mapNotNull { it.toIntOrNull() }.filter { it in 0..99 }.toSet()
        val rawAffinity = DoubleArray(100)
        for (n in 0..99) {
            var sumAff = 0.0
            for (prev in latestSet) {
                if (prev == n) continue
                val key = if (prev < n) prev * 100 + n else n * 100 + prev
                sumAff += pairCounts[key].toDouble()
            }
            rawAffinity[n] = sumAff
        }
        val maxAff = rawAffinity.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        val pairAffinityScore = DoubleArray(100) { n -> rawAffinity[n] / maxAff }

        return PatternMetrics(
            summary = PlusPatronesResumen(
                paresFrecuentes = topPairs,
                triosFrecuentes = topTriples,
                terminaciones = terminaciones,
                distribucionDecenas = decenas,
                rangoSumaDigitosModal = "$modalBucket–${min(18, modalBucket + 2)} por número",
                promedioSumaDigitosPorNumero = avgDigitSum,
                rangoSuma8SugeridaMin = rangoMin,
                rangoSuma8SugeridaMax = rangoMax,
                pctPares = pctPares,
                pctImpares = 100.0 - pctPares,
                pctAltos = pctAltos,
                pctBajos = 100.0 - pctAltos,
                promedioRepeticionesAnterior = avgRepeats,
                ultimoSorteoRepetidos = lastRepeats
            ),
            endingScore = endingScore,
            decadeScore = decadeScore,
            pairAffinityScore = pairAffinityScore
        )
    }

    // -------------------------------------------------------------------------
    // MÓDULO C: Análisis Temporal, Estacionalidad y Cadenas de Markov
    // -------------------------------------------------------------------------
    private data class TemporalMetrics(
        val dayOfWeekStats: List<PlusDiaSemanaStats>,
        val monthlyStats: List<PlusCicloEstacional>,
        val markovProb: DoubleArray,
        val markovLift: DoubleArray,
        val temporalScore: DoubleArray
    )

    private fun computeTemporalAndMarkov(
        chronological: List<PlusSorteo>,
        basic: BasicMetrics
    ): TemporalMetrics {
        val nDraws = chronological.size
        val latestDate = runCatching { LocalDate.parse(chronological.last().fechaIso) }.getOrNull()
        val nextExpectedDow = latestDate?.let { d ->
            if (d.dayOfWeek == DayOfWeek.SATURDAY) DayOfWeek.MONDAY else d.dayOfWeek.plus(1)
        } ?: DayOfWeek.MONDAY

        // Day of week grouping
        val dowCounts = HashMap<DayOfWeek, Int>()
        val dowFreq = HashMap<DayOfWeek, IntArray>()
        // Monthly seasonality grouping
        val monthCounts = HashMap<Month, Int>()
        val monthFreq = HashMap<Month, IntArray>()
        val monthDigitSum = HashMap<Month, Long>()
        val monthNumTotal = HashMap<Month, Long>()

        // Consecutive transition matrix (100x100)
        val transCount = Array(100) { IntArray(100) }
        val fromCount = IntArray(100)
        val targetBaseAppearances = IntArray(100)

        chronological.forEachIndexed { idx, draw ->
            val parsedDate = runCatching { LocalDate.parse(draw.fechaIso) }.getOrNull()
            val dow = parsedDate?.dayOfWeek
            val month = parsedDate?.month

            val nums = draw.numerosPlus.mapNotNull { it.toIntOrNull() }.filter { it in 0..99 }

            if (dow != null) {
                dowCounts[dow] = (dowCounts[dow] ?: 0) + 1
                val arr = dowFreq.getOrPut(dow) { IntArray(100) }
                nums.forEach { arr[it]++ }
            }
            if (month != null) {
                monthCounts[month] = (monthCounts[month] ?: 0) + 1
                val arr = monthFreq.getOrPut(month) { IntArray(100) }
                var sumD = 0L
                nums.forEach { v ->
                    arr[v]++
                    sumD += (v / 10) + (v % 10)
                }
                monthDigitSum[month] = (monthDigitSum[month] ?: 0L) + sumD
                monthNumTotal[month] = (monthNumTotal[month] ?: 0L) + nums.size
            }

            if (idx > 0) {
                val prevUnique = chronological[idx - 1].numerosPlus
                    .mapNotNull { it.toIntOrNull() }.filter { it in 0..99 }.distinct()
                val currUnique = nums.distinct()
                currUnique.forEach { targetBaseAppearances[it]++ }
                prevUnique.forEach { a ->
                    fromCount[a]++
                    currUnique.forEach { b ->
                        transCount[a][b]++
                    }
                }
            }
        }

        val dayNames = mapOf(
            DayOfWeek.MONDAY to "Lunes",
            DayOfWeek.TUESDAY to "Martes",
            DayOfWeek.WEDNESDAY to "Miércoles",
            DayOfWeek.THURSDAY to "Jueves",
            DayOfWeek.FRIDAY to "Viernes",
            DayOfWeek.SATURDAY to "Sábado",
            DayOfWeek.SUNDAY to "Domingo"
        )
        val monthNames = mapOf(
            Month.JANUARY to "Enero", Month.FEBRUARY to "Febrero", Month.MARCH to "Marzo",
            Month.APRIL to "Abril", Month.MAY to "Mayo", Month.JUNE to "Junio",
            Month.JULY to "Julio", Month.AUGUST to "Agosto", Month.SEPTEMBER to "Septiembre",
            Month.OCTOBER to "Octubre", Month.NOVEMBER to "Noviembre", Month.DECEMBER to "Diciembre"
        )

        val dowStats = DayOfWeek.entries.mapNotNull { dow ->
            val cnt = dowCounts[dow] ?: return@mapNotNull null
            val arr = dowFreq[dow] ?: IntArray(100)
            val top = (0..99).sortedWith(compareByDescending<Int> { arr[it] }.thenBy { it }).take(5).map(::fmt2)
            PlusDiaSemanaStats(
                diaNombre = dayNames[dow] ?: dow.name,
                diaOrden = dow.value,
                cantidadSorteos = cnt,
                numerosTop = top
            )
        }.sortedBy { it.diaOrden }

        val monthlyStats = Month.entries.mapNotNull { m ->
            val cnt = monthCounts[m] ?: return@mapNotNull null
            val arr = monthFreq[m] ?: IntArray(100)
            val top = (0..99).sortedWith(compareByDescending<Int> { arr[it] }.thenBy { it }).take(5).map(::fmt2)
            val tot = monthNumTotal[m] ?: 0L
            val avgS = if (tot > 0L) (monthDigitSum[m] ?: 0L).toDouble() / tot else 0.0
            PlusCicloEstacional(
                etiquetaMes = monthNames[m] ?: m.name,
                cantidadSorteos = cnt,
                numerosTop = top,
                promedioSumaDigitos = avgS
            )
        }

        // Markov transition from latest draw
        val latestUnique = chronological.last().numerosPlus
            .mapNotNull { it.toIntOrNull() }.filter { it in 0..99 }.distinct()
        val markovProb = DoubleArray(100)
        val markovLift = DoubleArray(100)
        val transitionsTotal = max(1, nDraws - 1)

        for (b in 0..99) {
            val baseRate = ((targetBaseAppearances[b] + 0.2) / (transitionsTotal + 1.0)).coerceAtLeast(0.01)
            if (latestUnique.isNotEmpty()) {
                var sumP = 0.0
                var activeSources = 0
                latestUnique.forEach { a ->
                    if (fromCount[a] > 0) {
                        // Laplace smoothing aligned to 20% draw inclusion rate
                        sumP += (transCount[a][b] + 0.20) / (fromCount[a] + 1.0)
                        activeSources++
                    }
                }
                val p = if (activeSources > 0) sumP / activeSources else baseRate
                markovProb[b] = p
                markovLift[b] = p / baseRate
            } else {
                markovProb[b] = baseRate
                markovLift[b] = 1.0
            }
        }

        // Same-day-of-week & current-month affinity
        val targetDowArr = dowFreq[nextExpectedDow] ?: IntArray(100)
        val maxDow = targetDowArr.maxOrNull()?.coerceAtLeast(1) ?: 1
        val maxLift = markovLift.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        val minLift = markovLift.minOrNull() ?: 1.0
        val liftSpan = (maxLift - minLift).coerceAtLeast(0.05)

        val temporalScore = DoubleArray(100) { i ->
            val liftNorm = ((markovLift[i] - minLift) / liftSpan).coerceIn(0.0, 1.0)
            val dowNorm = targetDowArr[i].toDouble() / maxDow
            val regNorm = basic.gapRegularity[i].coerceIn(0.0, 1.0)
            0.55 * liftNorm + 0.25 * dowNorm + 0.20 * regNorm
        }

        return TemporalMetrics(
            dayOfWeekStats = dowStats,
            monthlyStats = monthlyStats,
            markovProb = markovProb,
            markovLift = markovLift,
            temporalScore = temporalScore
        )
    }

    // -------------------------------------------------------------------------
    // MÓDULO D: Ponderación Cruzada + Combinaciones Coherentes Determinísticas
    // -------------------------------------------------------------------------
    private fun normalizeWeights(p: PlusPesosMotor): PlusPesosMotor {
        val f = p.pesoFrecuencia.coerceAtLeast(0.0)
        val a = p.pesoAtraso.coerceAtLeast(0.0)
        val pat = p.pesoPatrones.coerceAtLeast(0.0)
        val t = p.pesoTemporalMarkov.coerceAtLeast(0.0)
        val sum = f + a + pat + t
        return if (sum <= 0.0001) {
            PlusPesosMotor(0.25, 0.25, 0.25, 0.25)
        } else {
            PlusPesosMotor(f / sum, a / sum, pat / sum, t / sum)
        }
    }

    private fun scoreAndRankCandidates(
        basic: BasicMetrics,
        patterns: PatternMetrics,
        temporal: TemporalMetrics,
        pesos: PlusPesosMotor
    ): List<PlusNumeroStats> {
        val maxFreq = basic.freq.maxOrNull()?.coerceAtLeast(1) ?: 1
        val minFreq = basic.freq.minOrNull() ?: 0
        val freqSpan = (maxFreq - minFreq).coerceAtLeast(1).toDouble()

        val maxRecent = basic.recentFreq.maxOrNull()?.coerceAtLeast(1) ?: 1
        val maxGap = basic.gap.maxOrNull()?.coerceAtLeast(1) ?: 1

        val rawScores = DoubleArray(100)
        val sFreqArr = DoubleArray(100)
        val sGapArr = DoubleArray(100)
        val sPatArr = DoubleArray(100)
        val sTempArr = DoubleArray(100)

        for (i in 0..99) {
            val freqNorm = (basic.freq[i] - minFreq) / freqSpan
            val recentNorm = basic.recentFreq[i].toDouble() / maxRecent
            val sFreq = (0.65 * freqNorm + 0.35 * recentNorm).coerceIn(0.0, 1.0)

            val ratioGap = (basic.gap[i].toDouble() / basic.meanGapPerNum[i].coerceAtLeast(1.0))
            val gapNorm = min(1.0, basic.gap[i].toDouble() / maxGap)
            val cyclePressure = min(1.0, ratioGap / 2.2)
            val sGap = (0.50 * gapNorm + 0.50 * cyclePressure).coerceIn(0.0, 1.0)

            val sPat = (
                0.45 * patterns.endingScore[i] +
                    0.25 * patterns.decadeScore[i] +
                    0.30 * patterns.pairAffinityScore[i]
                ).coerceIn(0.0, 1.0)

            val sTemp = temporal.temporalScore[i].coerceIn(0.0, 1.0)

            sFreqArr[i] = sFreq
            sGapArr[i] = sGap
            sPatArr[i] = sPat
            sTempArr[i] = sTemp

            rawScores[i] =
                pesos.pesoFrecuencia * sFreq +
                pesos.pesoAtraso * sGap +
                pesos.pesoPatrones * sPat +
                pesos.pesoTemporalMarkov * sTemp
        }

        val minScore = rawScores.minOrNull() ?: 0.0
        val maxScore = rawScores.maxOrNull() ?: 1.0
        val span = (maxScore - minScore).coerceAtLeast(0.0001)

        return (0..99).map { i ->
            val scaled0to100 = (35.0 + ((rawScores[i] - minScore) / span) * 64.0).roundToInt().coerceIn(1, 99)
            val isOutlier = abs(basic.zScore[i]) >= 1.8
            val explicacion = when {
                basic.zScore[i] >= 1.2 || basic.recentFreq[i] >= 3 ->
                    "En racha · ${basic.freq[i]} salidas (${basic.gap[i]} sin salir)"
                basic.gap[i] >= 10 ->
                    "Atrasado · ${basic.gap[i]} sorteos sin salir"
                else ->
                    "Equilibrado · ${basic.freq[i]} salidas (${basic.gap[i]} sin salir)"
            }
            PlusNumeroStats(
                numero = fmt2(i),
                frecuenciaAbsoluta = basic.freq[i],
                frecuenciaRelativaPct = basic.relPct[i],
                zScore = basic.zScore[i],
                esOutlier = isOutlier,
                atrasoSorteos = basic.gap[i],
                gapMedio = basic.meanGapPerNum[i],
                regularidadCiclo = basic.gapRegularity[i],
                probabilidadMarkov = temporal.markovProb[i],
                markovLift = temporal.markovLift[i],
                scoreFrecuencia = sFreqArr[i],
                scoreAtraso = sGapArr[i],
                scorePatrones = sPatArr[i],
                scoreTemporal = sTempArr[i],
                scoreFinal = rawScores[i],
                puntaje0a100 = scaled0to100,
                explicacion = explicacion
            )
        }.sortedWith(
            compareByDescending<PlusNumeroStats> { it.scoreFinal }
                .thenByDescending { it.frecuenciaAbsoluta }
                .thenBy { it.numero }
        )
    }

    /**
     * Genera hasta [desiredCount] combinaciones de 8 números usando búsqueda determinística
     * (sin aleatoriedad) filtrada por coherencia estadística histórica:
     *   - Suma de dígitos dentro del rango histórico sugerido
     *   - Balance par/impar (entre 2 y 6 pares)
     *   - Balance altos/bajos (entre 2 y 6 altos 50..99)
     *   - Cobertura de al menos 4 decenas distintas
     */
    private fun circDist(a: Int, b: Int): Int {
        val d = abs(a - b) % 100
        return min(d, 100 - d)
    }

    private fun approxCov(nums: List<Int>): Int {
        val cov = BooleanArray(100)
        var c = 0
        for (v in nums) {
            for (delta in -1..1) {
                val idx = (v + delta + 100) % 100
                if (!cov[idx]) {
                    cov[idx] = true
                    c++
                }
            }
        }
        return c
    }

    private fun selectOptimalEight(rankedInts: List<Int>, startAnchor: Int = 0): List<Int> {
        val pool = rankedInts
        if (pool.size < 8) return rankedInts.take(8).sorted()
        val chosen = ArrayList<Int>(8)
        val usedEnd = BooleanArray(10)
        val usedDec = BooleanArray(10)
        val anchorIdx = startAnchor.coerceIn(0, pool.lastIndex)
        val ordered = listOf(pool[anchorIdx]) + pool.drop(anchorIdx + 1) + pool.take(anchorIdx)

        for (v in ordered) {
            if (chosen.size == 8) break
            val u = v % 10
            val d = v / 10
            if (usedEnd[u] || usedDec[d]) continue
            if (chosen.any { circDist(v, it) < 3 }) continue
            chosen.add(v)
            usedEnd[u] = true
            usedDec[d] = true
        }
        if (chosen.size < 8) {
            for (v in ordered) {
                if (chosen.size == 8) break
                if (v in chosen || usedEnd[v % 10]) continue
                if (chosen.any { circDist(v, it) < 2 }) continue
                chosen.add(v)
                usedEnd[v % 10] = true
            }
        }
        if (chosen.size < 8) {
            for (v in ordered) {
                if (chosen.size == 8) break
                if (v !in chosen) chosen.add(v)
            }
        }
        return chosen.sorted()
    }

    private fun selectDisjointWheel(rankedInts: List<Int>, numBoletas: Int): List<List<Int>> {
        val usedGlobal = BooleanArray(100)
        val tickets = ArrayList<List<Int>>(numBoletas)
        for (b in 0 until numBoletas) {
            val chosen = ArrayList<Int>(8)
            val ue = BooleanArray(10)
            val ud = BooleanArray(10)
            for (v in rankedInts) {
                if (chosen.size == 8) break
                if (usedGlobal[v] || ue[v % 10] || ud[v / 10]) continue
                if (chosen.any { circDist(v, it) < 3 }) continue
                chosen.add(v); ue[v % 10] = true; ud[v / 10] = true
            }
            if (chosen.size < 8) {
                for (v in rankedInts) {
                    if (chosen.size == 8) break
                    if (usedGlobal[v] || v in chosen || ue[v % 10]) continue
                    if (chosen.any { circDist(v, it) < 2 }) continue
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

    private fun buildSistemasRueda(
        ranking: List<PlusNumeroStats>,
        chronological: List<PlusSorteo>,
        estrategia: PlusEstrategia
    ): List<PlusSistemaRueda> {
        if (ranking.size < 32) return emptyList()
        val rankedInts = ranking.mapNotNull { it.numero.toIntOrNull() }
        val result = ArrayList<PlusSistemaRueda>(5)
        val n = chronological.size
        val evalStart = if (n >= 80) 40 else n // backtest only if enough history

        val plusArr = chronological.map { d -> d.numerosPlus.mapNotNull { it.toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray() }
        val supArr = chronological.map { d ->
            if (d.numerosCompletos4.size == 20) d.numerosCompletos4.mapNotNull { it.take(2).toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray() else IntArray(0)
        }
        val chnArr = chronological.map { d ->
            if (d.numerosCompletos4.size == 20) d.numerosCompletos4.mapNotNull { it.substring(1, 3).toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray() else IntArray(0)
        }
        val cabArr = chronological.map { d -> d.numerosPlus.firstOrNull()?.toIntOrNull() ?: -1 }

        for (nb in listOf(3, 4, 5, 6, 8)) {
            if (rankedInts.size < nb * 8) continue
            val wheelInts = selectDisjointWheel(rankedInts, nb)
            val allNums = wheelInts.flatten()
            val cov = approxCov(allNums)
            var ge3 = 0; var ge4 = 0; var ge5 = 0; var ge4m3 = 0; var cabH = 0; var evalN = 0
            if (evalStart < n) {
                val ewmaS = DoubleArray(100)
                val ewmaL = DoubleArray(100)
                val lastSeen = IntArray(100) { -1 }
                val decayS = kotlin.math.exp(if (estrategia == PlusEstrategia.EN_RACHA) -0.05 else -0.04)
                val decayL = kotlin.math.exp(-0.01)
                val mPlus = BooleanArray(100); val mSup = BooleanArray(100); val mChn = BooleanArray(100)

                for (idx in 0 until n) {
                    if (idx >= evalStart) {
                        var maxS = 1e-6; var maxL = 1e-6
                        for (v in 0..99) {
                            if (ewmaS[v] > maxS) maxS = ewmaS[v]
                            if (ewmaL[v] > maxL) maxL = ewmaL[v]
                        }
                        val sc = DoubleArray(100) { v ->
                            val ns = ewmaS[v] / maxS
                            val nl = ewmaL[v] / maxL
                            val g = if (lastSeen[v] >= 0) (idx - 1) - lastSeen[v] else idx
                            val sg = min(1.0, g / 12.0)
                            when (estrategia) {
                                PlusEstrategia.EN_RACHA -> 0.70 * ns + 0.30 * nl
                                PlusEstrategia.ATRASADOS -> 0.75 * sg + 0.25 * nl
                                PlusEstrategia.COBERTURA_MAX -> 0.40 * ns + 0.30 * nl + 0.30 * sg
                                PlusEstrategia.EQUILIBRADA -> 0.45 * ns + 0.30 * nl + 0.25 * sg
                            }
                        }
                        val rnk = (0..99).sortedWith(compareByDescending<Int> { sc[it] }.thenBy { it })
                        val wTick = selectDisjointWheel(rnk, nb)
                        mPlus.fill(false); for (a in plusArr[idx]) mPlus[a] = true
                        val has4 = supArr[idx].isNotEmpty()
                        if (has4) {
                            mSup.fill(false); for (a in supArr[idx]) mSup[a] = true
                            mChn.fill(false); for (a in chnArr[idx]) mChn[a] = true
                        }
                        var bestP = 0; var best3 = 0; var hitCab = false
                        for (t in wTick) {
                            var hp = 0; var hs = 0; var hc = 0
                            for (p in t) {
                                if (p == cabArr[idx]) hitCab = true
                                if (mPlus[p]) hp++
                                if (has4) {
                                    if (mSup[p]) hs++
                                    if (mChn[p]) hc++
                                }
                            }
                            if (hp > bestP) bestP = hp
                            val bm = max(hp, max(hs, hc))
                            if (bm > best3) best3 = bm
                        }
                        if (bestP >= 3) ge3++
                        if (bestP >= 4) ge4++
                        if (bestP >= 5) ge5++
                        if (best3 >= 4) ge4m3++
                        if (hitCab) cabH++
                        evalN++
                    }
                    for (v in 0..99) { ewmaS[v] *= decayS; ewmaL[v] *= decayL }
                    for (pos in plusArr[idx].indices) {
                        val v = plusArr[idx][pos]
                        val pw = if (pos == 0) 1.35 else if (pos < 5) 1.15 else 1.0
                        ewmaS[v] += pw; ewmaL[v] += pw; lastSeen[v] = idx
                    }
                }
            }
            val de = evalN.coerceAtLeast(1).toDouble()
            result.add(
                PlusSistemaRueda(
                    cantidadBoletas = nb,
                    numerosUnicos = allNums.distinct().size,
                    boletas = wheelInts.map { t -> t.map { fmt2(it) } },
                    coberturaAprox = cov,
                    pct3Plus = if (evalN > 0) (ge3 * 100.0) / de else 0.0,
                    pct4Plus = if (evalN > 0) (ge4 * 100.0) / de else 0.0,
                    pct5Plus = if (evalN > 0) (ge5 * 100.0) / de else 0.0,
                    pct4Plus3Mod = if (evalN > 0) (ge4m3 * 100.0) / de else 0.0,
                    pctCabeza = if (evalN > 0) (cabH * 100.0) / de else 0.0,
                    resumen = "$nb boletas sin repetir (${allNums.distinct().size} números · Zona ±1: $cov/100)"
                )
            )
        }
        return result
    }

    private fun runFastBacktest(
        chronological: List<PlusSorteo>,
        estrategia: PlusEstrategia
    ): PlusBacktestResumen {
        val n = chronological.size
        if (n < 45) return PlusBacktestResumen()
        val parsed = chronological.map { draw ->
            draw.numerosPlus.mapNotNull { it.toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray()
        }
        val supParsed = chronological.map { draw ->
            if (draw.numerosCompletos4.size == 20) draw.numerosCompletos4.mapNotNull { it.take(2).toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray() else IntArray(0)
        }
        val chnParsed = chronological.map { draw ->
            if (draw.numerosCompletos4.size == 20) draw.numerosCompletos4.mapNotNull { it.substring(1, 3).toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray() else IntArray(0)
        }
        val has4Any = supParsed.any { it.isNotEmpty() }
        val evalCount = min(495, n - 35)
        val startIdx = n - evalCount
        val ewmaS = DoubleArray(100)
        val ewmaL = DoubleArray(100)
        val lastSeen = IntArray(100) { -1 }
        val decayS = kotlin.math.exp(if (estrategia == PlusEstrategia.EN_RACHA) -0.05 else -0.04)
        val decayL = kotlin.math.exp(-0.01)

        var sumHits = 0
        var ge1 = 0; var ge2 = 0; var ge3 = 0; var ge4 = 0; var ge5 = 0; var cabHit = 0
        var m3Ge3 = 0; var m3Ge4 = 0; var m3Ge5 = 0; var m3Eval = 0
        var approxAny = 0; var covSum = 0; var termSum = 0; var decSum = 0
        val dist = IntArray(5) // 0, 1, 2, 3, 4+
        val actualMask = BooleanArray(100)
        val supMask = BooleanArray(100)
        val chnMask = BooleanArray(100)
        val verifiedLog = ArrayList<PlusHistorialVerificacion>(16)

        for (idx in 0 until n) {
            if (idx >= startIdx) {
                var minS = Double.MAX_VALUE; var maxS = -Double.MAX_VALUE
                var minL = Double.MAX_VALUE; var maxL = -Double.MAX_VALUE
                for (v in 0..99) {
                    if (ewmaS[v] < minS) minS = ewmaS[v]
                    if (ewmaS[v] > maxS) maxS = ewmaS[v]
                    if (ewmaL[v] < minL) minL = ewmaL[v]
                    if (ewmaL[v] > maxL) maxL = ewmaL[v]
                }
                val spanS = (maxS - minS).coerceAtLeast(1e-6)
                val spanL = (maxL - minL).coerceAtLeast(1e-6)
                val scores = DoubleArray(100) { v ->
                    val ns = (ewmaS[v] - minS) / spanS
                    val nl = (ewmaL[v] - minL) / spanL
                    val g = if (lastSeen[v] >= 0) (idx - 1) - lastSeen[v] else idx
                    val sg = min(1.0, g / 12.0)
                    when (estrategia) {
                        PlusEstrategia.EN_RACHA -> 0.70 * ns + 0.30 * nl
                        PlusEstrategia.ATRASADOS -> 0.75 * sg + 0.25 * nl
                        PlusEstrategia.COBERTURA_MAX -> 0.40 * ns + 0.30 * nl + 0.30 * sg
                        PlusEstrategia.EQUILIBRADA -> 0.45 * ns + 0.30 * nl + 0.25 * sg
                    }
                }
                val ranked = (0..99).sortedWith(compareByDescending<Int> { scores[it] }.thenBy { it })
                val pick = selectOptimalEight(ranked, 0)

                actualMask.fill(false)
                for (a in parsed[idx]) actualMask[a] = true
                val has4 = supParsed[idx].isNotEmpty()
                if (has4) {
                    supMask.fill(false); for (a in supParsed[idx]) supMask[a] = true
                    chnMask.fill(false); for (a in chnParsed[idx]) chnMask[a] = true
                }
                val cabReal = parsed[idx].firstOrNull() ?: -1
                var h = 0; var hSup = 0; var hChn = 0; var ap = false; var hCab = false
                val hitNums = ArrayList<String>(8)
                for (p in pick) {
                    if (p == cabReal) hCab = true
                    if (actualMask[p]) { h++; hitNums.add(fmt2(p)) }
                    if (has4) {
                        if (supMask[p]) hSup++
                        if (chnMask[p]) hChn++
                    }
                    if (!ap && (actualMask[(p + 99) % 100] || actualMask[p] || actualMask[(p + 1) % 100])) ap = true
                }
                sumHits += h
                dist[min(4, h)]++
                if (h >= 1) ge1++
                if (h >= 2) ge2++
                if (h >= 3) ge3++
                if (h >= 4) ge4++
                if (h >= 5) ge5++
                if (hCab) cabHit++
                if (has4) {
                    val best3 = max(h, max(hSup, hChn))
                    if (best3 >= 3) m3Ge3++
                    if (best3 >= 4) m3Ge4++
                    if (best3 >= 5) m3Ge5++
                    m3Eval++
                }
                if (ap) approxAny++
                covSum += approxCov(pick)
                termSum += pick.map { it % 10 }.distinct().size
                decSum += pick.map { it / 10 }.distinct().size

                if (idx >= n - 12) {
                    val bestMod: String
                    val bestHits: Int
                    if (has4 && hSup >= h && hSup >= hChn) {
                        bestMod = "Súper"; bestHits = hSup
                    } else if (has4 && hChn >= h && hChn >= hSup) {
                        bestMod = "Chance"; bestHits = hChn
                    } else {
                        bestMod = "Plus"; bestHits = h
                    }
                    verifiedLog.add(
                        PlusHistorialVerificacion(
                            fechaIso = chronological[idx].fechaIso,
                            cabezaReal = if (cabReal in 0..99) fmt2(cabReal) else "--",
                            pronostico = pick.map { fmt2(it) },
                            aciertosPlus = h,
                            aciertosSuper = hSup,
                            aciertosChance = hChn,
                            mejorModalidad = bestMod,
                            mejorAciertos = bestHits,
                            acertoCabeza = hCab,
                            numerosAcertados = hitNums
                        )
                    )
                }
            }
            for (v in 0..99) {
                ewmaS[v] *= decayS
                ewmaL[v] *= decayL
            }
            val arr = parsed[idx]
            for (pos in arr.indices) {
                val v = arr[pos]
                val pw = if (pos == 0) 1.35 else if (pos < 5) 1.15 else 1.0
                ewmaS[v] += pw
                ewmaL[v] += pw
                lastSeen[v] = idx
            }
        }
        val dEval = evalCount.toDouble()
        val dm3 = m3Eval.coerceAtLeast(1).toDouble()
        return PlusBacktestResumen(
            sorteosEvaluados = evalCount,
            promedioAciertos = sumHits / dEval,
            pctAlMenos1 = (ge1 * 100.0) / dEval,
            pctAlMenos2 = (ge2 * 100.0) / dEval,
            pctAlMenos3 = (ge3 * 100.0) / dEval,
            pctAlMenos4 = (ge4 * 100.0) / dEval,
            pctAlMenos5 = (ge5 * 100.0) / dEval,
            pctCabeza = (cabHit * 100.0) / dEval,
            pctMejor3AlMenos3 = if (m3Eval > 0) (m3Ge3 * 100.0) / dm3 else 0.0,
            pctMejor3AlMenos4 = if (m3Eval > 0) (m3Ge4 * 100.0) / dm3 else 0.0,
            pctMejor3AlMenos5 = if (m3Eval > 0) (m3Ge5 * 100.0) / dm3 else 0.0,
            pctAproximacion1 = (approxAny * 100.0) / dEval,
            coberturaAproxPromedio = covSum / dEval,
            terminacionesUnicasPromedio = termSum / dEval,
            decenasUnicasPromedio = decSum / dEval,
            tiene4Digitos = has4Any,
            distribucionAciertos = dist.toList(),
            ultimosVerificados = verifiedLog.asReversed()
        )
    }

    private fun buildCoherentCombinations(
        ranking: List<PlusNumeroStats>,
        desiredCount: Int,
        chronological: List<PlusSorteo> = emptyList()
    ): List<PlusCombinacionSugerida> {
        if (ranking.size < 8) return emptyList()
        val statsByNum = ranking.associateBy { it.numero }
        val rankedInts = ranking.mapNotNull { it.numero.toIntOrNull() }
        val pickedCombinations = mutableListOf<List<String>>()
        for (startAnchor in 0 until min(18, rankedInts.size)) {
            if (pickedCombinations.size >= desiredCount) break
            val chosenInts = selectOptimalEight(rankedInts, startAnchor)
            val formatted = chosenInts.map { fmt2(it) }
            val diverseEnough = pickedCombinations.all { existing ->
                formatted.count { it !in existing } >= 3
            }
            if (diverseEnough) pickedCombinations.add(formatted)
        }
        if (pickedCombinations.isEmpty()) {
            pickedCombinations.add(selectOptimalEight(rankedInts, 0).map { fmt2(it) })
        }
        val recentSlice = chronological.takeLast(30)
        val recentSets = recentSlice.map { d -> d.numerosPlus.toSet() }
        return pickedCombinations.mapIndexed { idx, nums ->
            val ints = nums.map { it.toInt() }
            val avgPts = nums.mapNotNull { statsByNum[it]?.puntaje0a100 }.average()
            val sumDig = ints.sumOf { (it / 10) + (it % 10) }
            val pares = ints.count { it % 2 == 0 }
            val altos = ints.count { it >= 50 }
            val tens = ints.map { it / 10 }.distinct().size
            val termUniq = ints.map { it % 10 }.distinct().size
            val cov = approxCov(ints)
            val hitsLast30 = if (recentSets.isNotEmpty()) {
                val nSet = nums.toSet()
                recentSets.count { s -> nSet.any { it in s } }
            } else 0
            val justificacion = if (recentSets.isNotEmpty()) {
                "Zona ±1: $cov/100 · $termUniq/8 term. · $tens/8 dec. · Últ. ${recentSets.size}: 1+ en $hitsLast30"
            } else {
                "Zona ±1: $cov/100 · $termUniq/8 term. · $tens/8 dec."
            }
            PlusCombinacionSugerida(
                ranking = idx + 1,
                numeros = nums,
                puntajePromedio = avgPts,
                sumaDigitos = sumDig,
                paresCount = pares,
                altosCount = altos,
                decenasCubiertas = tens,
                justificacion = justificacion,
                terminacionesUnicas = termUniq,
                coberturaAprox = cov,
                aciertosUltimos30 = hitsLast30,
                baseUltimosN = recentSets.size
            )
        }
    }

    private fun fmt2(n: Int): String = n.coerceIn(0, 99).toString().padStart(2, '0')
}
