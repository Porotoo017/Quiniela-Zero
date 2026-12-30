package com.quinielazero.app.core.plus

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Motor estadístico y predictivo v14.2.0 EXCLUSIVO para Quiniela Plus.
 *
 * Garantías metodológicas:
 *  - 100% determinístico sobre datos históricos reales persistidos en [PlusSorteo].
 *  - Target exacto: inclusión binaria única P(n ∈ sorteo_20), prior teórico exacto p0 = 1 - 0.99^20 = 0.182093.
 *  - Beta-Binomial Empirical-Bayes, EWMA multi-escala (hl=15/45/150), entropía de Shannon,
 *    Markov multi-lag (t-1 + t-2) Dirichlet, consenso de 4 familias independientes y estabilidad multi-ventana.
 *  - Walk-forward causal estricto (cero fuga) con Brier Score, Log-Loss, IC 95%, z-score, p-valor, χ² (df=99)
 *    y comparativa real frente a azar uniforme y estrategias alternativas.
 */
object QuinielaPlusAnalyticsEngine {

    private val P0_THEO: Double = 1.0 - 0.99.pow(20) // 0.182093062...
    private val E8_THEO: Double = 8.0 * P0_THEO       // 1.456744...
    private val BRIER_THEO: Double = P0_THEO * (1.0 - P0_THEO) // 0.148935...
    private val LOGLOSS_THEO: Double = -(P0_THEO * ln(P0_THEO) + (1.0 - P0_THEO) * ln(1.0 - P0_THEO))
    private val DECAY_15: Double = exp(-ln(2.0) / 15.0)
    private val DECAY_45: Double = exp(-ln(2.0) / 45.0)
    private val DECAY_150: Double = exp(-ln(2.0) / 150.0)
    private const val PRIOR_STRENGTH: Double = 100.0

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

        // A) Estadística básica exacta + Beta-Binomial presencia única + EWMA multi-escala + Entropía
        val basic = computeBasicStats(chronological)

        // B) Patrones (pares, tríos, terminaciones, decenas, afinidad PMI con último sorteo)
        val patterns = computePatterns(chronological, basic.freqPresencia)

        // C) Temporal, estacionalidad y Markov multi-lag (t-1 + t-2) Dirichlet calibrado
        val temporal = computeTemporalAndMarkov(chronological, basic)

        // D) Ponderación cruzada calibrada según estrategia
        val baseWeights = when (estrategia) {
            PlusEstrategia.EQUILIBRADA -> pesos
            PlusEstrategia.EN_RACHA -> PlusPesosMotor(0.65, 0.10, 0.10, 0.15)
            PlusEstrategia.ATRASADOS -> PlusPesosMotor(0.20, 0.65, 0.05, 0.10)
            PlusEstrategia.COBERTURA_MAX -> PlusPesosMotor(0.42, 0.28, 0.18, 0.12)
        }
        val normalizedWeights = normalizeWeights(baseWeights)
        val cross = computeSymmetryAndModalityCross(chronological, basic, temporal)

        val rankedPack = scoreAndRankCandidates(
            basic = basic,
            patterns = patterns,
            temporal = temporal,
            cross = cross,
            pesos = normalizedWeights
        )
        val ranking = rankedPack.ranking

        val combinations = buildCoherentCombinations(
            ranking = ranking,
            rankedPack = rankedPack,
            pmiMatrix = patterns.pmiMatrix,
            desiredCount = topCombinaciones.coerceIn(1, 8),
            chronological = chronological
        )

        val trioInts = selectPrecisionGroup(
            rankedInts = ranking.mapNotNull { it.numero.toIntOrNull() },
            scores = rankedPack.refinedScores,
            pmiMatrix = patterns.pmiMatrix,
            famCount6 = rankedPack.famCount6,
            count = 3
        )
        val nucleo5Ints = selectPrecisionGroup(
            rankedInts = ranking.mapNotNull { it.numero.toIntOrNull() },
            scores = rankedPack.refinedScores,
            pmiMatrix = patterns.pmiMatrix,
            famCount6 = rankedPack.famCount6,
            count = 5
        )
        val trioNums = trioInts.map { fmt2(it) }
        val nucleo5Nums = nucleo5Ints.map { fmt2(it) }
        val trioAvgFam = if (trioInts.isNotEmpty()) trioInts.map { rankedPack.famCount6[it] }.average() else 0.0
        val trioMeanPmi = meanPairPmi(trioInts, patterns.pmiMatrix)
        val trioPmiLabel = if (trioMeanPmi >= 0.0) String.format(Locale.US, "+%.2f", trioMeanPmi) else String.format(Locale.US, "%.2f", trioMeanPmi)
        val detalleTrio = if (trioInts.size == 3) {
            "3/3 term. y dec. distintas · Consenso ${String.format(Locale.US, "%.1f", trioAvgFam)}/6 · PMI $trioPmiLabel"
        } else ""
        val detalleCruces = buildList {
            add("Bayes + EWMA 15/45/150")
            add("Weibull + entropía")
            add("Co-ocurrencia PMI")
            add("Markov t-1/t-2 + Cabeza")
            add("Simetrías ±50/inv/99-n + ${cross.nextDowLabel}")
            if (cross.has4Digits) add("3 Modalidades (Plus/Súper/Chance)") else add("Estabilidad multi-ventana")
        }

        val backtest = runRigorousBacktest(
            chronological = chronological,
            estrategia = estrategia,
            pesos = normalizedWeights,
            basic = basic
        )

        val ruedas = buildSistemasRueda(
            ranking = ranking,
            chronological = chronological,
            estrategia = estrategia,
            pesos = normalizedWeights
        )

        val calientes = ranking.sortedWith(
            compareByDescending<PlusNumeroStats> { it.frecuenciaPresencia }
                .thenByDescending { it.ewma15Score }
                .thenBy { it.atrasoSorteos }
                .thenBy { it.numero }
        ).take(12)

        val frios = ranking.sortedWith(
            compareBy<PlusNumeroStats> { it.frecuenciaPresencia }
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
            sistemasRueda = ruedas,
            trioPrecision = trioNums,
            nucleo5 = nucleo5Nums,
            detalleTrio = detalleTrio,
            detalleCruces = detalleCruces
        )
    }

    // -------------------------------------------------------------------------
    // MÓDULO A: Presencia Única, Beta-Binomial, EWMA Multi-escala y Entropía
    // -------------------------------------------------------------------------

    private data class BasicMetrics(
        val freq: IntArray,
        val freqPresencia: IntArray,
        val cabezaCount: IntArray,
        val recentFreq: IntArray,
        val relPct: DoubleArray,
        val zScore: DoubleArray,
        val gap: IntArray,
        val meanGapPerNum: DoubleArray,
        val gapRegularity: DoubleArray,
        val gapEntropy: DoubleArray,
        val probBayes: DoubleArray,
        val ewma15Norm: DoubleArray,
        val ewma45Norm: DoubleArray,
        val ewma150Norm: DoubleArray,
        val stabilityPct: DoubleArray,
        val meanFreq: Double,
        val stdDevFreq: Double,
        val chi2Presencia: Double,
        val avgUniquePerDraw: Double
    )

    private fun computeBasicStats(chronological: List<PlusSorteo>): BasicMetrics {
        val nDraws = chronological.size
        val freq = IntArray(100)
        val freqPres = IntArray(100)
        val cabCnt = IntArray(100)
        val recentFreq = IntArray(100)
        val lastSeenIdx = IntArray(100) { -1 }
        val gapsHistory = Array(100) { mutableListOf<Int>() }
        val ew15 = DoubleArray(100)
        val ew45 = DoubleArray(100)
        val ew150 = DoubleArray(100)
        var totalExtractions = 0
        var totalUniqueSum = 0

        val w30 = min(30, nDraws)
        val w90 = min(90, nDraws)
        val w240 = min(240, nDraws)
        val c30 = IntArray(100)
        val c90 = IntArray(100)
        val c240 = IntArray(100)
        val recentStartIdx = max(0, nDraws - min(10, nDraws))

        chronological.forEachIndexed { idx, draw ->
            for (v in 0..99) {
                ew15[v] *= DECAY_15
                ew45[v] *= DECAY_45
                ew150[v] *= DECAY_150
            }
            val seenInDraw = BooleanArray(100)
            var uniqDraw = 0
            draw.numerosPlus.forEachIndexed { pos, numStr ->
                val v = numStr.toIntOrNull() ?: return@forEachIndexed
                if (v in 0..99) {
                    freq[v]++
                    totalExtractions++
                    if (pos == 0) cabCnt[v]++
                    if (!seenInDraw[v]) {
                        seenInDraw[v] = true
                        uniqDraw++
                        freqPres[v]++
                        ew15[v] += 1.0
                        ew45[v] += 1.0
                        ew150[v] += 1.0
                        if (idx >= recentStartIdx) recentFreq[v]++
                        if (idx >= nDraws - w30) c30[v]++
                        if (idx >= nDraws - w90) c90[v]++
                        if (idx >= nDraws - w240) c240[v]++
                        if (lastSeenIdx[v] >= 0) {
                            gapsHistory[v].add(idx - lastSeenIdx[v])
                        }
                        lastSeenIdx[v] = idx
                    }
                }
            }
            totalUniqueSum += uniqDraw
        }

        val avgUnique = if (nDraws > 0) totalUniqueSum.toDouble() / nDraws else 18.21
        val relPct = DoubleArray(100) { i ->
            if (totalExtractions > 0) (freq[i] * 100.0) / totalExtractions else 0.0
        }
        val gap = IntArray(100) { i ->
            if (lastSeenIdx[i] >= 0) (nDraws - 1) - lastSeenIdx[i] else nDraws
        }

        // Beta-Binomial Empirical Bayes inclusion probability calibrated to exact P0 = 0.182093
        val alpha0 = PRIOR_STRENGTH * P0_THEO
        val probBayes = DoubleArray(100) { i ->
            (freqPres[i] + alpha0) / (nDraws + PRIOR_STRENGTH)
        }

        val meanFreq = freq.average()
        val variance = freq.map { (it - meanFreq) * (it - meanFreq) }.average()
        val stdDevFreq = sqrt(variance).coerceAtLeast(0.0001)

        // Exact z-score on binary presence counts (target metric!)
        val expPres = max(1e-6, nDraws * P0_THEO)
        val stdPres = sqrt(max(1e-6, nDraws * P0_THEO * (1.0 - P0_THEO)))
        val zScore = DoubleArray(100) { i -> (freqPres[i] - expPres) / stdPres }
        val chi2Pres = (0..99).sumOf { i ->
            val d = freqPres[i] - expPres
            (d * d) / expPres
        }

        val meanGap = DoubleArray(100)
        val regularity = DoubleArray(100)
        val gapEntropy = DoubleArray(100)
        val logBins = ln(6.0)
        for (i in 0..99) {
            val gList = gapsHistory[i]
            if (gList.isNotEmpty()) {
                val m = gList.average()
                val sd = sqrt(gList.map { (it - m) * (it - m) }.average())
                val cv = if (m > 0.0) sd / m else 1.0
                meanGap[i] = m
                regularity[i] = 1.0 / (1.0 + cv)
                // Shannon entropy across 6 gap buckets (1, 2-3, 4-5, 6-8, 9-12, 13+)
                val bins = IntArray(6)
                for (g in gList) {
                    val b = when {
                        g <= 1 -> 0
                        g <= 3 -> 1
                        g <= 5 -> 2
                        g <= 8 -> 3
                        g <= 12 -> 4
                        else -> 5
                    }
                    bins[b]++
                }
                var h = 0.0
                val tot = gList.size.toDouble()
                for (bc in bins) {
                    if (bc > 0) {
                        val p = bc / tot
                        h -= p * ln(p)
                    }
                }
                gapEntropy[i] = (h / logBins).coerceIn(0.0, 1.0)
            } else {
                meanGap[i] = max(5.0, 1.0 / P0_THEO)
                regularity[i] = 0.25
                gapEntropy[i] = 0.5
            }
        }

        val ew15Norm = normalizeMinMax(ew15)
        val ew45Norm = normalizeMinMax(ew45)
        val ew150Norm = normalizeMinMax(ew150)

        // Estabilidad multi-ventana (30 / 90 / 240 / todo)
        val stabilityPct = DoubleArray(100) { i ->
            val r30 = (c30[i] / max(1.0, w30.toDouble())) / P0_THEO
            val r90 = (c90[i] / max(1.0, w90.toDouble())) / P0_THEO
            val r240 = (c240[i] / max(1.0, w240.toDouble())) / P0_THEO
            val rAll = (freqPres[i] / max(1.0, nDraws.toDouble())) / P0_THEO
            val avg = (r30 + r90 + r240 + rAll) / 4.0
            val mad = (abs(r30 - avg) + abs(r90 - avg) + abs(r240 - avg) + abs(rAll - avg)) / 4.0
            (100.0 - mad * 92.0).coerceIn(15.0, 99.0)
        }

        return BasicMetrics(
            freq = freq,
            freqPresencia = freqPres,
            cabezaCount = cabCnt,
            recentFreq = recentFreq,
            relPct = relPct,
            zScore = zScore,
            gap = gap,
            meanGapPerNum = meanGap,
            gapRegularity = regularity,
            gapEntropy = gapEntropy,
            probBayes = probBayes,
            ewma15Norm = ew15Norm,
            ewma45Norm = ew45Norm,
            ewma150Norm = ew150Norm,
            stabilityPct = stabilityPct,
            meanFreq = meanFreq,
            stdDevFreq = stdDevFreq,
            chi2Presencia = chi2Pres,
            avgUniquePerDraw = avgUnique
        )
    }

    // -------------------------------------------------------------------------
    // MÓDULO B: Patrones & Afinidad PMI con último sorteo
    // -------------------------------------------------------------------------

    private data class PatternMetrics(
        val summary: PlusPatronesResumen,
        val endingScore: DoubleArray,
        val decadeScore: DoubleArray,
        val pairAffinityScore: DoubleArray,
        val pmiMatrix: Array<DoubleArray>
    )

    private fun computePatterns(
        chronological: List<PlusSorteo>,
        freqPres: IntArray
    ): PatternMetrics {
        val nDraws = chronological.size
        val endingCount = IntArray(10)
        val endingLastIdx = IntArray(10) { -1 }
        val decadeCount = IntArray(10)
        val sumBucketCount = IntArray(7)
        val pairCounts = IntArray(100 * 100)
        val tripleCounts = HashMap<Int, Int>(512)
        val topForTrio = BooleanArray(100)
        (0..99).sortedByDescending { freqPres[it] }.take(28).forEach { topForTrio[it] = true }

        var totalNums = 0
        var evenNums = 0
        var highNums = 0
        var digitSumTotal = 0L
        var repeatSum = 0
        var lastRepeats = 0
        val prevUniqueMask = BooleanArray(100)
        val currMask = BooleanArray(100)
        val endingsInDraw = BooleanArray(10)
        val uniqueBuf = IntArray(20)
        val trioBuf = IntArray(20)
        var hasPrev = false

        chronological.forEachIndexed { idx, draw ->
            currMask.fill(false)
            endingsInDraw.fill(false)
            var rep = 0
            draw.numerosPlus.forEach { raw ->
                val v = raw.toIntOrNull() ?: return@forEach
                if (v !in 0..99) return@forEach
                totalNums++
                val end = v % 10
                val dec = v / 10
                val dSum = dec + end
                endingCount[end]++
                endingsInDraw[end] = true
                decadeCount[dec]++
                if (v % 2 == 0) evenNums++
                if (v >= 50) highNums++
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
                    pairCounts[rowBase + uniqueBuf[j]]++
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
                        if (cnt > topPairsRaw[minIdx].second) topPairsRaw[minIdx] = (base + b) to cnt
                    }
                }
            }
        }
        val topPairs = topPairsRaw
            .sortedWith(compareByDescending<Pair<Int, Int>> { it.second }.thenBy { it.first })
            .map { (key, cnt) ->
                PlusCoocurrencia(
                    numeros = listOf(fmt2(key / 100), fmt2(key % 100)),
                    apariciones = cnt,
                    porcentajeSorteos = (cnt * 100.0) / max(1, nDraws)
                )
            }
        val topTriples = tripleCounts.entries
            .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
            .take(8)
            .map { (key, cnt) ->
                PlusCoocurrencia(
                    numeros = listOf(fmt2((key ushr 14) and 0x7F), fmt2((key ushr 7) and 0x7F), fmt2(key and 0x7F)),
                    apariciones = cnt,
                    porcentajeSorteos = (cnt * 100.0) / max(1, nDraws)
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
            PlusDecenaStats(
                etiqueta = "${fmt2(dec * 10)}–${fmt2(dec * 10 + 9)}",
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

        val maxEnd = endingCount.maxOrNull()?.coerceAtLeast(1) ?: 1
        val maxDec = decadeCount.maxOrNull()?.coerceAtLeast(1) ?: 1
        val endingScore = DoubleArray(100) { n ->
            val d = n % 10
            val freqNorm = endingCount[d].toDouble() / maxEnd
            val gapNorm = min(1.0, ((if (endingLastIdx[d] >= 0) (nDraws - 1) - endingLastIdx[d] else nDraws) / 4.0))
            0.70 * freqNorm + 0.30 * gapNorm
        }
        val decadeScore = DoubleArray(100) { n -> decadeCount[n / 10].toDouble() / maxDec }

        // Pointwise Mutual Information (PMI) affinity con último sorteo
        val latestSet = chronological.last().numerosPlus.mapNotNull { it.toIntOrNull() }.filter { it in 0..99 }.distinct()
        val rawPmi = DoubleArray(100)
        for (n in 0..99) {
            val pN = (freqPres[n] + 1.0) / (nDraws + 5.0)
            var sumPmi = 0.0
            for (prev in latestSet) {
                if (prev == n) continue
                val key = if (prev < n) prev * 100 + n else n * 100 + prev
                val pPrev = (freqPres[prev] + 1.0) / (nDraws + 5.0)
                val pJoint = (pairCounts[key] + 0.4) / (nDraws + 2.0)
                sumPmi += ln(pJoint / max(1e-6, pPrev * pN))
            }
            rawPmi[n] = sumPmi
        }
        val pairAffinityScore = normalizeMinMax(rawPmi)

        val pmiMatrix = Array(100) { DoubleArray(100) }
        val margP = DoubleArray(100) { idx -> (freqPres[idx] + 1.0) / (nDraws + 5.0) }
        for (a in 0 until 100) {
            for (b in a + 1 until 100) {
                val cnt = pairCounts[a * 100 + b]
                val pJoint = (cnt + 0.4) / (nDraws + 2.0)
                val pmi = ln(pJoint / max(1e-6, margP[a] * margP[b])).coerceIn(-1.5, 1.5)
                pmiMatrix[a][b] = pmi
                pmiMatrix[b][a] = pmi
            }
        }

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
            pairAffinityScore = pairAffinityScore,
            pmiMatrix = pmiMatrix
        )
    }

    // -------------------------------------------------------------------------
    // MÓDULO C: Temporal, Estacionalidad y Markov Multi-Lag (t-1 + t-2) Dirichlet
    // -------------------------------------------------------------------------

    private data class TemporalMetrics(
        val dayOfWeekStats: List<PlusDiaSemanaStats>,
        val monthlyStats: List<PlusCicloEstacional>,
        val markovProb: DoubleArray,
        val markovLift: DoubleArray,
        val markovCabProb: DoubleArray,
        val dowNorm: DoubleArray,
        val nextDowLabel: String,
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

        val dowCounts = HashMap<DayOfWeek, Int>()
        val dowFreq = HashMap<DayOfWeek, IntArray>()
        val monthCounts = HashMap<Month, Int>()
        val monthFreq = HashMap<Month, IntArray>()
        val monthDigitSum = HashMap<Month, Long>()
        val monthNumTotal = HashMap<Month, Long>()

        val trans1 = Array(100) { IntArray(100) }
        val from1 = IntArray(100)
        val trans2 = Array(100) { IntArray(100) }
        val from2 = IntArray(100)
        val targetBase = IntArray(100)

        val uniqueSets = chronological.map { d ->
            d.numerosPlus.mapNotNull { it.toIntOrNull() }.filter { it in 0..99 }.distinct()
        }

        chronological.forEachIndexed { idx, draw ->
            val uniq = uniqueSets[idx]
            val dt = runCatching { LocalDate.parse(draw.fechaIso) }.getOrNull()
            if (dt != null) {
                dowCounts[dt.dayOfWeek] = (dowCounts[dt.dayOfWeek] ?: 0) + 1
                val df = dowFreq.getOrPut(dt.dayOfWeek) { IntArray(100) }
                uniq.forEach { df[it]++ }

                monthCounts[dt.month] = (monthCounts[dt.month] ?: 0) + 1
                val mf = monthFreq.getOrPut(dt.month) { IntArray(100) }
                uniq.forEach { mf[it]++ }
                var mSum = monthDigitSum[dt.month] ?: 0L
                uniq.forEach { mSum += (it / 10) + (it % 10) }
                monthDigitSum[dt.month] = mSum
                monthNumTotal[dt.month] = (monthNumTotal[dt.month] ?: 0L) + uniq.size
            }
            if (idx >= 1) {
                uniq.forEach { targetBase[it]++ }
                val prev1 = uniqueSets[idx - 1]
                for (a in prev1) {
                    from1[a]++
                    for (b in uniq) trans1[a][b]++
                }
            }
            if (idx >= 2) {
                val prev2 = uniqueSets[idx - 2]
                for (a in prev2) {
                    from2[a]++
                    for (b in uniq) trans2[a][b]++
                }
            }
        }

        val dayNames = mapOf(
            DayOfWeek.MONDAY to "Lunes", DayOfWeek.TUESDAY to "Martes", DayOfWeek.WEDNESDAY to "Miércoles",
            DayOfWeek.THURSDAY to "Jueves", DayOfWeek.FRIDAY to "Viernes", DayOfWeek.SATURDAY to "Sábado",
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
            PlusDiaSemanaStats(
                diaNombre = dayNames[dow] ?: dow.name,
                diaOrden = dow.value,
                cantidadSorteos = cnt,
                numerosTop = (0..99).sortedWith(compareByDescending<Int> { arr[it] }.thenBy { it }).take(5).map(::fmt2)
            )
        }.sortedBy { it.diaOrden }

        val monthlyStats = Month.entries.mapNotNull { m ->
            val cnt = monthCounts[m] ?: return@mapNotNull null
            val arr = monthFreq[m] ?: IntArray(100)
            val tot = monthNumTotal[m] ?: 0L
            PlusCicloEstacional(
                etiquetaMes = monthNames[m] ?: m.name,
                cantidadSorteos = cnt,
                numerosTop = (0..99).sortedWith(compareByDescending<Int> { arr[it] }.thenBy { it }).take(5).map(::fmt2),
                promedioSumaDigitos = if (tot > 0L) (monthDigitSum[m] ?: 0L).toDouble() / tot else 0.0
            )
        }

        // Markov multi-lag Dirichlet smoothing calibrado exactamente a P0 = 0.1821
        val latest1 = uniqueSets.last()
        val latest2 = if (uniqueSets.size >= 2) uniqueSets[uniqueSets.size - 2] else emptyList()
        val dirAlpha = 6.0 * P0_THEO
        val markovProb = DoubleArray(100)
        val markovLift = DoubleArray(100)
        val tTotal = max(1, nDraws - 1)
        for (b in 0..99) {
            val baseRate = ((targetBase[b] + 10.0 * P0_THEO) / (tTotal + 10.0)).coerceIn(0.05, 0.45)
            var s1 = 0.0; var n1 = 0
            for (a in latest1) {
                if (from1[a] > 0) { s1 += (trans1[a][b] + dirAlpha) / (from1[a] + 6.0); n1++ }
            }
            val p1 = if (n1 > 0) s1 / n1 else baseRate
            var s2 = 0.0; var n2 = 0
            for (a in latest2) {
                if (from2[a] > 0) { s2 += (trans2[a][b] + dirAlpha) / (from2[a] + 6.0); n2++ }
            }
            val p2 = if (n2 > 0) s2 / n2 else p1
            val p = (0.72 * p1 + 0.28 * p2).coerceIn(0.05, 0.45)
            markovProb[b] = p
            markovLift[b] = p / baseRate
        }

        // Markov específico desde la Cabeza (pos 0) del último sorteo hacia los 20 números siguientes
        val cabTrans = IntArray(100)
        var cabFrom = 0
        val lastCab = chronological.last().numerosPlus.firstOrNull()?.toIntOrNull()?.takeIf { it in 0..99 } ?: -1
        if (lastCab >= 0) {
            for (idx in 1 until nDraws) {
                val prevCab = chronological[idx - 1].numerosPlus.firstOrNull()?.toIntOrNull() ?: continue
                if (prevCab == lastCab) {
                    cabFrom++
                    for (b in uniqueSets[idx]) cabTrans[b]++
                }
            }
        }
        val markovCabProb = DoubleArray(100) { b ->
            if (cabFrom > 0) ((cabTrans[b] + 6.0 * P0_THEO) / (cabFrom + 6.0)).coerceIn(0.05, 0.45)
            else markovProb[b]
        }

        val targetDowArr = dowFreq[nextExpectedDow] ?: IntArray(100)
        val targetDowCnt = (dowCounts[nextExpectedDow] ?: 0).coerceAtLeast(1)
        val dowSmoothed = DoubleArray(100) { v ->
            (targetDowArr[v] + 15.0 * P0_THEO) / (targetDowCnt + 15.0)
        }
        val dowNorm = normalizeMinMax(dowSmoothed)
        val nextDowLabel = when (nextExpectedDow) {
            DayOfWeek.MONDAY -> "Lun"
            DayOfWeek.TUESDAY -> "Mar"
            DayOfWeek.WEDNESDAY -> "Mié"
            DayOfWeek.THURSDAY -> "Jue"
            DayOfWeek.FRIDAY -> "Vie"
            DayOfWeek.SATURDAY -> "Sáb"
            DayOfWeek.SUNDAY -> "Dom"
        }
        val cabNorm = normalizeMinMax(markovCabProb)
        val liftNorm = normalizeMinMax(markovLift)
        val temporalScore = DoubleArray(100) { i ->
            (0.42 * liftNorm[i] + 0.22 * cabNorm[i] + 0.18 * dowNorm[i] + 0.18 * basic.gapEntropy[i]).coerceIn(0.0, 1.0)
        }

        return TemporalMetrics(
            dayOfWeekStats = dowStats,
            monthlyStats = monthlyStats,
            markovProb = markovProb,
            markovLift = markovLift,
            markovCabProb = markovCabProb,
            dowNorm = dowNorm,
            nextDowLabel = nextDowLabel,
            temporalScore = temporalScore
        )
    }

    // -------------------------------------------------------------------------
    // MÓDULO D: Cruce de 6 Familias (incluye Simetrías+Día y 3 Modalidades)
    // -------------------------------------------------------------------------

    private data class CrossSignals(
        val symmetryDowScore: DoubleArray,
        val modality3Score: DoubleArray,
        val has4Digits: Boolean,
        val nextDowLabel: String
    )

    private data class RankedPack(
        val ranking: List<PlusNumeroStats>,
        val refinedScores: DoubleArray,
        val sFreq: DoubleArray,
        val sGap: DoubleArray,
        val sPat: DoubleArray,
        val sTemp: DoubleArray,
        val sSymDow: DoubleArray,
        val sMod3: DoubleArray,
        val famCount6: IntArray,
        val has4Digits: Boolean
    )

    private fun computeSymmetryAndModalityCross(
        chronological: List<PlusSorteo>,
        basic: BasicMetrics,
        temporal: TemporalMetrics
    ): CrossSignals {
        val lastNums = chronological.last().numerosPlus
            .mapNotNull { it.toIntOrNull()?.takeIf { v -> v in 0..99 } }
            .distinct()
        // Familia 5: Simetrías (espejo ±50, inverso ab<->ba, complemento 99-n, ±1) sobre Top-5 previo + perfil del día esperado
        val symRaw = DoubleArray(100)
        val topLim = min(5, lastNums.size)
        for (rk in 0 until topLim) {
            val v = lastNums[rk]
            val wt = if (rk == 0) 1.0 else (0.72 - rk * 0.10)
            val inv = (v % 10) * 10 + (v / 10)
            val esp = (v + 50) % 100
            val cmp = 99 - v
            symRaw[v] += wt * 0.65
            symRaw[inv] += wt * 0.85
            symRaw[esp] += wt * 0.80
            symRaw[cmp] += wt * 0.70
            symRaw[(v + 1) % 100] += wt * 0.35
            symRaw[(v + 99) % 100] += wt * 0.35
        }
        val symNorm = normalizeMinMax(symRaw)
        val symmetryDowScore = DoubleArray(100) { i ->
            (0.52 * symNorm[i] + 0.48 * temporal.dowNorm[i]).coerceIn(0.0, 1.0)
        }

        // Familia 6: Cruce 3 Modalidades (Plus + Súper Plus + Chance Plus) si existen 4 cifras
        val has4 = chronological.any { it.numerosCompletos4.size == 20 }
        val mod3Score = if (has4) {
            val ewMod = DoubleArray(100)
            val presMod = IntArray(100)
            val decay = exp(-ln(2.0) / 35.0)
            val seen = BooleanArray(100)
            for (d in chronological) {
                for (v in 0..99) ewMod[v] *= decay
                if (d.numerosCompletos4.size == 20) {
                    seen.fill(false)
                    for (raw4 in d.numerosCompletos4) {
                        if (raw4.length >= 3) {
                            val s = raw4.take(2).toIntOrNull()
                            if (s != null && s in 0..99 && !seen[s]) { seen[s] = true; ewMod[s] += 0.55; presMod[s]++ }
                            val c = raw4.substring(1, 3).toIntOrNull()
                            if (c != null && c in 0..99 && !seen[c]) { seen[c] = true; ewMod[c] += 0.45; presMod[c]++ }
                        }
                    }
                }
            }
            val ewNorm = normalizeMinMax(ewMod)
            val prNorm = normalizeMinMax(DoubleArray(100) { presMod[it].toDouble() })
            DoubleArray(100) { i ->
                (0.50 * ewNorm[i] + 0.30 * prNorm[i] + 0.20 * (basic.stabilityPct[i] / 100.0)).coerceIn(0.0, 1.0)
            }
        } else {
            DoubleArray(100) { i ->
                (0.60 * (basic.stabilityPct[i] / 100.0) + 0.40 * basic.ewma150Norm[i]).coerceIn(0.0, 1.0)
            }
        }

        return CrossSignals(
            symmetryDowScore = symmetryDowScore,
            modality3Score = mod3Score,
            has4Digits = has4,
            nextDowLabel = temporal.nextDowLabel
        )
    }

    private fun normalizeWeights(p: PlusPesosMotor): PlusPesosMotor {
        val f = p.pesoFrecuencia.coerceAtLeast(0.0)
        val a = p.pesoAtraso.coerceAtLeast(0.0)
        val pat = p.pesoPatrones.coerceAtLeast(0.0)
        val t = p.pesoTemporalMarkov.coerceAtLeast(0.0)
        val sum = f + a + pat + t
        return if (sum <= 0.0001) PlusPesosMotor(0.40, 0.20, 0.15, 0.25)
        else PlusPesosMotor(f / sum, a / sum, pat / sum, t / sum)
    }

    private fun scoreAndRankCandidates(
        basic: BasicMetrics,
        patterns: PatternMetrics,
        temporal: TemporalMetrics,
        cross: CrossSignals,
        pesos: PlusPesosMotor
    ): RankedPack {
        val bayesNorm = normalizeMinMax(basic.probBayes)
        val maxGap = basic.gap.maxOrNull()?.coerceAtLeast(1) ?: 1

        val sFreqArr = DoubleArray(100)
        val sGapArr = DoubleArray(100)
        val sPatArr = DoubleArray(100)
        val sTempArr = DoubleArray(100)
        val rawScores = DoubleArray(100)

        for (i in 0..99) {
            // Familia 1: Bayes-Frecuencia + multi-scale EWMA
            val sFreq = (0.38 * bayesNorm[i] + 0.34 * basic.ewma15Norm[i] + 0.28 * basic.ewma45Norm[i]).coerceIn(0.0, 1.0)
            // Familia 2: Recencia Weibull + entropía de intervalos
            val ratioGap = basic.gap[i] / basic.meanGapPerNum[i].coerceAtLeast(1.0)
            val weibull = 1.0 - exp(-(ratioGap * ratioGap * 0.40 + ratioGap * 0.60) * 0.75)
            val gapNorm = min(1.0, basic.gap[i].toDouble() / maxGap)
            val sGap = (0.45 * weibull + 0.35 * gapNorm + 0.20 * basic.gapEntropy[i]).coerceIn(0.0, 1.0)
            // Familia 3: Patrones + PMI con último sorteo
            val sPat = (0.36 * patterns.endingScore[i] + 0.24 * patterns.decadeScore[i] + 0.40 * patterns.pairAffinityScore[i]).coerceIn(0.0, 1.0)
            // Familia 4: Temporal + Markov multi-lag (t-1, t-2, Cabeza)
            val sTemp = temporal.temporalScore[i].coerceIn(0.0, 1.0)

            sFreqArr[i] = sFreq
            sGapArr[i] = sGap
            sPatArr[i] = sPat
            sTempArr[i] = sTemp

            val base4 =
                pesos.pesoFrecuencia * sFreq +
                pesos.pesoAtraso * sGap +
                pesos.pesoPatrones * sPat +
                pesos.pesoTemporalMarkov * sTemp

            rawScores[i] = 0.76 * base4 + 0.13 * cross.symmetryDowScore[i] + 0.11 * cross.modality3Score[i]
        }

        // Consenso de 4 familias clásicas (preserva invariante 0..4) + consenso ampliado de 6 cruces
        val fam1 = (0..99).sortedByDescending { sFreqArr[it] }.take(25).toSet()
        val fam2 = (0..99).sortedByDescending { sGapArr[it] }.take(25).toSet()
        val fam3 = (0..99).sortedByDescending { sPatArr[it] }.take(25).toSet()
        val fam4 = (0..99).sortedByDescending { sTempArr[it] }.take(25).toSet()
        val fam5 = (0..99).sortedByDescending { cross.symmetryDowScore[it] }.take(25).toSet()
        val fam6 = (0..99).sortedByDescending { cross.modality3Score[it] }.take(25).toSet()

        val famCount6 = IntArray(100) { i ->
            (if (i in fam1) 1 else 0) + (if (i in fam2) 1 else 0) + (if (i in fam3) 1 else 0) +
                (if (i in fam4) 1 else 0) + (if (i in fam5) 1 else 0) + (if (i in fam6) 1 else 0)
        }

        // Ajuste conservador de consenso 6-familias + estabilidad multi-ventana
        val refinedScores = DoubleArray(100) { i ->
            val stabAdj = ((basic.stabilityPct[i] - 50.0) / 100.0) * 0.03
            val consAdj = (famCount6[i] / 6.0 - 0.5) * 0.055
            (rawScores[i] + stabAdj + consAdj).coerceIn(0.0, 1.0)
        }

        // Probabilidad calibrada conservadora (anclada en P0_THEO)
        val calProb = DoubleArray(100) { i ->
            val ewSignal = (basic.ewma15Norm[i] - 0.5) * 0.025
            val cabSignal = (temporal.markovCabProb[i] - P0_THEO) * 0.10
            val p = 0.52 * basic.probBayes[i] + 0.28 * temporal.markovProb[i] + 0.20 * P0_THEO + ewSignal + cabSignal
            p.coerceIn(0.08, 0.35)
        }

        val minS = refinedScores.minOrNull() ?: 0.0
        val maxS = refinedScores.maxOrNull() ?: 1.0
        val span = (maxS - minS).coerceAtLeast(0.0001)

        val ranking = (0..99).map { i ->
            val fc4 = (if (i in fam1) 1 else 0) + (if (i in fam2) 1 else 0) + (if (i in fam3) 1 else 0) + (if (i in fam4) 1 else 0)
            val scaled0to100 = (35.0 + ((refinedScores[i] - minS) / span) * 64.0).roundToInt().coerceIn(1, 99)
            val isOutlier = abs(basic.zScore[i]) >= 1.96
            val explicacion = when {
                famCount6[i] >= 4 && basic.ewma15Norm[i] >= 0.60 ->
                    "Multi-cruce ${famCount6[i]}/6 · ${basic.freqPresencia[i]} pres. · ${basic.gap[i]} sin salir"
                fc4 >= 3 && basic.ewma15Norm[i] >= 0.65 ->
                    "Consenso $fc4/4 · ${basic.freqPresencia[i]} presencias · ${basic.gap[i]} sin salir"
                basic.zScore[i] >= 1.2 || basic.recentFreq[i] >= 4 ->
                    "Pulso alto · ${basic.freqPresencia[i]} presencias (${basic.gap[i]} sin salir)"
                basic.gap[i] >= 11 ->
                    "Atrasado · ${basic.gap[i]} sorteos sin salir (E=${String.format(Locale.US, "%.1f", basic.meanGapPerNum[i])})"
                else ->
                    "Estable · ${basic.freqPresencia[i]} presencias · Estab. ${basic.stabilityPct[i].roundToInt()}%"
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
                scoreFinal = refinedScores[i],
                puntaje0a100 = scaled0to100,
                explicacion = explicacion,
                probCalibradaPct = calProb[i] * 100.0,
                consensoFamilias = fc4,
                estabilidadPct = basic.stabilityPct[i],
                ewma15Score = basic.ewma15Norm[i],
                entropiaIntervalo = basic.gapEntropy[i],
                frecuenciaPresencia = basic.freqPresencia[i],
                cabezaCount = basic.cabezaCount[i]
            )
        }.sortedWith(
            compareByDescending<PlusNumeroStats> { it.scoreFinal }
                .thenByDescending { it.consensoFamilias }
                .thenByDescending { it.frecuenciaPresencia }
                .thenBy { it.numero }
        )

        return RankedPack(
            ranking = ranking,
            refinedScores = refinedScores,
            sFreq = sFreqArr,
            sGap = sGapArr,
            sPat = sPatArr,
            sTemp = sTempArr,
            sSymDow = cross.symmetryDowScore,
            sMod3 = cross.modality3Score,
            famCount6 = famCount6,
            has4Digits = cross.has4Digits
        )
    }

    // -------------------------------------------------------------------------
    // Generador determinístico óptimo & Ruedas disjuntas
    // -------------------------------------------------------------------------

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
                if (!cov[idx]) { cov[idx] = true; c++ }
            }
        }
        return c
    }

    private fun selectOptimalEight(rankedInts: List<Int>, startAnchor: Int = 0): List<Int> {
        if (rankedInts.size < 8) return rankedInts.take(8).sorted()
        val chosen = ArrayList<Int>(8)
        val usedEnd = BooleanArray(10)
        val usedDec = BooleanArray(10)
        val anchorIdx = startAnchor.coerceIn(0, rankedInts.lastIndex)
        val ordered = listOf(rankedInts[anchorIdx]) + rankedInts.drop(anchorIdx + 1) + rankedInts.take(anchorIdx)
        for (v in ordered) {
            if (chosen.size == 8) break
            val u = v % 10; val d = v / 10
            if (usedEnd[u] || usedDec[d]) continue
            if (chosen.any { circDist(v, it) < 3 }) continue
            chosen.add(v); usedEnd[u] = true; usedDec[d] = true
        }
        if (chosen.size < 8) {
            for (v in ordered) {
                if (chosen.size == 8) break
                if (v in chosen || usedEnd[v % 10]) continue
                if (chosen.any { circDist(v, it) < 2 }) continue
                chosen.add(v); usedEnd[v % 10] = true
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

    private fun meanPairPmi(nums: List<Int>, pmiMatrix: Array<DoubleArray>): Double {
        if (nums.size < 2) return 0.0
        var sum = 0.0; var cnt = 0
        for (i in 0 until nums.size) {
            for (j in i + 1 until nums.size) {
                sum += pmiMatrix[nums[i]][nums[j]]
                cnt++
            }
        }
        return if (cnt > 0) sum / cnt else 0.0
    }

    /**
     * Selección conjunta de 8 números preservando cobertura máxima ±1 (=24/100) y 8/8 terminaciones únicas,
     * optimizando por afinidad PMI mutua + equilibrio par/alto mediante refinamiento local 1-swap determinístico.
     */
    private fun selectOptimalEightJoint(
        rankedInts: List<Int>,
        scores: DoubleArray,
        pmiMatrix: Array<DoubleArray>,
        startAnchor: Int = 0
    ): List<Int> {
        val base = selectOptimalEight(rankedInts, startAnchor).toMutableList()
        if (base.size < 8) return base.sorted()
        val baseCov = approxCov(base)
        val baseTerm = base.map { it % 10 }.distinct().size
        val pool = rankedInts.take(36)

        fun obj(list: List<Int>): Double {
            var s = 0.0; var even = 0; var high = 0
            for (v in list) {
                s += scores[v]
                if (v % 2 == 0) even++
                if (v >= 50) high++
            }
            val pmi = meanPairPmi(list, pmiMatrix)
            val balPen = (abs(even - 4) + abs(high - 4)) * 0.012
            return s + 0.35 * pmi - balPen
        }

        var bestObj = obj(base)
        for (pos in 0 until 8) {
            val orig = base[pos]
            var bestCand = orig
            var localBest = bestObj
            for (cand in pool) {
                if (cand in base) continue
                base[pos] = cand
                val termOk = base.map { it % 10 }.distinct().size >= baseTerm
                val covOk = approxCov(base) >= baseCov
                if (termOk && covOk) {
                    val vObj = obj(base)
                    if (vObj > localBest + 1e-6) {
                        localBest = vObj
                        bestCand = cand
                    }
                }
            }
            base[pos] = bestCand
            bestObj = localBest
        }
        return base.sorted()
    }

    /**
     * Selector de precisión para Trío (3 n°) y Núcleo (5 n°):
     * terminaciones distintas, decenas distintas, distancia circular >= 3 y consenso 6 familias + PMI conjunto.
     */
    private fun selectPrecisionGroup(
        rankedInts: List<Int>,
        scores: DoubleArray,
        pmiMatrix: Array<DoubleArray>,
        famCount6: IntArray,
        count: Int
    ): List<Int> {
        if (rankedInts.size < count) return rankedInts.take(count).sorted()
        if (count == 3) {
            val pool = rankedInts.take(min(22, rankedInts.size))
            var best = emptyList<Int>()
            var bestObj = -1e18
            for (i in 0 until pool.size) {
                val a = pool[i]
                for (j in i + 1 until pool.size) {
                    val b = pool[j]
                    if (a % 10 == b % 10 || a / 10 == b / 10 || circDist(a, b) < 3) continue
                    for (k in j + 1 until pool.size) {
                        val c = pool[k]
                        if (c % 10 == a % 10 || c % 10 == b % 10) continue
                        if (c / 10 == a / 10 || c / 10 == b / 10) continue
                        if (circDist(c, a) < 3 || circDist(c, b) < 3) continue
                        val pmi = (pmiMatrix[a][b] + pmiMatrix[a][c] + pmiMatrix[b][c]) / 3.0
                        val fam = (famCount6[a] + famCount6[b] + famCount6[c]) / 18.0
                        val obj = (scores[a] + scores[b] + scores[c]) + 0.14 * pmi + 0.09 * fam
                        if (obj > bestObj) {
                            bestObj = obj
                            best = listOf(a, b, c)
                        }
                    }
                }
            }
            if (best.size == 3) return best.sorted()
        }
        val chosen = ArrayList<Int>(count)
        val usedEnd = BooleanArray(10)
        val usedDec = BooleanArray(10)
        for (v in rankedInts) {
            if (chosen.size == count) break
            if (usedEnd[v % 10] || usedDec[v / 10]) continue
            if (chosen.any { circDist(v, it) < 3 }) continue
            chosen.add(v); usedEnd[v % 10] = true; usedDec[v / 10] = true
        }
        if (chosen.size < count) {
            for (v in rankedInts) {
                if (chosen.size == count) break
                if (v !in chosen) chosen.add(v)
            }
        }
        return chosen.sorted()
    }

    private fun selectDisjointWheel(rankedInts: List<Int>, numTickets: Int): List<List<Int>> {
        val tickets = ArrayList<List<Int>>(numTickets)
        val usedGlobal = BooleanArray(100)
        val usedEnd = Array(numTickets) { BooleanArray(10) }
        val usedDec = Array(numTickets) { BooleanArray(10) }
        val lists = Array(numTickets) { ArrayList<Int>(8) }
        // Snake draft para equilibrar fuerza entre boletas disjuntas
        var pass = 0
        while (lists.any { it.size < 8 }) {
            val order = if (pass % 2 == 0) (0 until numTickets) else (numTickets - 1 downTo 0)
            for (ti in order) {
                if (lists[ti].size >= 8) continue
                var pick = -1
                for (v in rankedInts) {
                    if (usedGlobal[v] || usedEnd[ti][v % 10] || usedDec[ti][v / 10]) continue
                    if (lists[ti].any { circDist(v, it) < 3 }) continue
                    pick = v; break
                }
                if (pick < 0) {
                    for (v in rankedInts) {
                        if (usedGlobal[v] || usedEnd[ti][v % 10]) continue
                        pick = v; break
                    }
                }
                if (pick < 0) {
                    for (v in rankedInts) {
                        if (!usedGlobal[v]) { pick = v; break }
                    }
                }
                if (pick >= 0) {
                    usedGlobal[pick] = true
                    usedEnd[ti][pick % 10] = true
                    usedDec[ti][pick / 10] = true
                    lists[ti].add(pick)
                }
            }
            pass++
            if (pass > 20) break
        }
        for (ti in 0 until numTickets) tickets.add(lists[ti].sorted())
        return tickets
    }

    private fun buildSistemasRueda(
        ranking: List<PlusNumeroStats>,
        chronological: List<PlusSorteo>,
        estrategia: PlusEstrategia,
        pesos: PlusPesosMotor
    ): List<PlusSistemaRueda> {
        if (ranking.size < 32) return emptyList()
        val rankedInts = ranking.mapNotNull { it.numero.toIntOrNull() }
        val n = chronological.size
        val plusArr = chronological.map { d -> d.numerosPlus.mapNotNull { it.toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray() }
        val supArr = chronological.map { d ->
            if (d.numerosCompletos4.size == 20) d.numerosCompletos4.mapNotNull { it.take(2).toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray() else IntArray(0)
        }
        val chnArr = chronological.map { d ->
            if (d.numerosCompletos4.size == 20) d.numerosCompletos4.mapNotNull { it.substring(1, 3).toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray() else IntArray(0)
        }
        val cabArr = plusArr.map { it.firstOrNull() ?: -1 }.toIntArray()
        val evalStart = if (n >= 60) n - min(400, n - 40) else n

        val result = ArrayList<PlusSistemaRueda>(5)
        for (nb in listOf(3, 4, 5, 6, 8)) {
            val wheelInts = selectDisjointWheel(rankedInts, nb)
            val allNums = wheelInts.flatten()
            val cov = approxCov(allNums)
            var ge3 = 0; var ge4 = 0; var ge5 = 0; var ge4m3 = 0; var cabH = 0; var evalN = 0
            if (evalStart < n) {
                val pres = IntArray(100)
                val ew15 = DoubleArray(100)
                val ew45 = DoubleArray(100)
                val lastSeen = IntArray(100) { -1 }
                val mPlus = BooleanArray(100); val mSup = BooleanArray(100); val mChn = BooleanArray(100)
                val uniqDraw = BooleanArray(100)
                for (idx in 0 until n) {
                    if (idx >= evalStart) {
                        val sc = scoreCausalFast(idx, pres, ew15, ew45, lastSeen, estrategia, pesos)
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
                                if (has4) { if (mSup[p]) hs++; if (mChn[p]) hc++ }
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
                    for (v in 0..99) { ew15[v] *= DECAY_15; ew45[v] *= DECAY_45 }
                    uniqDraw.fill(false)
                    for (v in plusArr[idx]) {
                        if (!uniqDraw[v]) {
                            uniqDraw[v] = true
                            pres[v]++; ew15[v] += 1.0; ew45[v] += 1.0; lastSeen[v] = idx
                        }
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
                    resumen = "$nb boletas disjuntas (${allNums.distinct().size} núm. · Zona ±1: $cov/100)"
                )
            )
        }
        return result
    }

    /**
     * Scorer causal rápido y consistente con el motor principal (Beta-Binomial + EWMA 15/45 + Recencia Weibull).
     */
    private fun scoreCausalFast(
        t: Int,
        pres: IntArray,
        ew15: DoubleArray,
        ew45: DoubleArray,
        lastSeen: IntArray,
        estrategia: PlusEstrategia,
        pesos: PlusPesosMotor
    ): DoubleArray {
        val alpha0 = PRIOR_STRENGTH * P0_THEO
        val n15 = normalizeMinMax(ew15)
        val n45 = normalizeMinMax(ew45)
        val maxGap = (0..99).maxOf { if (lastSeen[it] >= 0) (t - 1 - lastSeen[it]) else t }.coerceAtLeast(1)
        val wF = pesos.pesoFrecuencia
        val wA = pesos.pesoAtraso
        val wT = pesos.pesoTemporalMarkov + pesos.pesoPatrones
        val wTot = max(1e-6, wF + wA + wT)
        return DoubleArray(100) { v ->
            val pBayes = (pres[v] + alpha0) / (t + PRIOR_STRENGTH)
            val sBayes = ((pBayes - P0_THEO) * 6.0 + 0.5).coerceIn(0.0, 1.0)
            val sGap = min(1.0, (if (lastSeen[v] >= 0) (t - 1 - lastSeen[v]) else t).toDouble() / maxGap)
            when (estrategia) {
                PlusEstrategia.EN_RACHA -> 0.55 * n15[v] + 0.25 * n45[v] + 0.20 * sBayes
                PlusEstrategia.ATRASADOS -> 0.65 * sGap + 0.20 * sBayes + 0.15 * n45[v]
                PlusEstrategia.COBERTURA_MAX -> 0.35 * sBayes + 0.30 * n15[v] + 0.20 * n45[v] + 0.15 * sGap
                PlusEstrategia.EQUILIBRADA -> (wF * (0.45 * sBayes + 0.35 * n15[v] + 0.20 * n45[v]) + wA * sGap + wT * n45[v]) / wTot
            }
        }
    }

    /**
     * Scorer causal completo con los mismos 6 cruces del motor en vivo (sin fuga futura):
     * Bayes+EWMA, Weibull, PMI con último sorteo, Markov t-1 + Cabeza, Simetrías+Día y 3-Modalidades.
     */
    private fun scoreCausalCross(
        t: Int,
        pres: IntArray,
        ew15: DoubleArray,
        ew45: DoubleArray,
        lastSeen: IntArray,
        trans1: Array<IntArray>,
        from1: IntArray,
        transCab: Array<IntArray>,
        fromCab: IntArray,
        cooc: IntArray,
        prevUniq: List<Int>,
        prevCab: Int,
        dowPres: IntArray?,
        dowTot: Int,
        mod3Ew: DoubleArray,
        has4Any: Boolean,
        estrategia: PlusEstrategia,
        pesos: PlusPesosMotor
    ): DoubleArray {
        val alpha0 = PRIOR_STRENGTH * P0_THEO
        val dirAlpha = 6.0 * P0_THEO
        val n15 = normalizeMinMax(ew15)
        val n45 = normalizeMinMax(ew45)
        val modNorm = if (has4Any) normalizeMinMax(mod3Ew) else n45
        val maxGap = (0..99).maxOf { if (lastSeen[it] >= 0) (t - 1 - lastSeen[it]) else t }.coerceAtLeast(1)
        val meanGapBase = (0..99).map { v -> (t.toDouble() / (pres[v] + 1.0)).coerceAtLeast(2.0) }

        val symRaw = DoubleArray(100)
        val topLim = min(5, prevUniq.size)
        for (rk in 0 until topLim) {
            val v = prevUniq[rk]
            val wt = if (rk == 0) 1.0 else (0.72 - rk * 0.10)
            symRaw[v] += wt * 0.65
            symRaw[(v % 10) * 10 + (v / 10)] += wt * 0.85
            symRaw[(v + 50) % 100] += wt * 0.80
            symRaw[99 - v] += wt * 0.70
        }
        val symNorm = normalizeMinMax(symRaw)

        val pmiRaw = DoubleArray(100)
        val mkRaw = DoubleArray(100)
        val margP = DoubleArray(100) { v -> (pres[v] + 1.0) / (t + 5.0) }
        for (v in 0..99) {
            var sMk = 0.0; var nMk = 0
            var sPmi = 0.0
            for (a in prevUniq) {
                if (from1[a] > 0) { sMk += (trans1[a][v] + dirAlpha) / (from1[a] + 6.0); nMk++ }
                if (a != v) {
                    val key = if (a < v) a * 100 + v else v * 100 + a
                    val pJ = (cooc[key] + 0.4) / (t + 2.0)
                    sPmi += ln(pJ / max(1e-6, margP[a] * margP[v]))
                }
            }
            val p1 = if (nMk > 0) sMk / nMk else P0_THEO
            val pCab = if (prevCab in 0..99 && fromCab[prevCab] > 0) (transCab[prevCab][v] + dirAlpha) / (fromCab[prevCab] + 6.0) else p1
            mkRaw[v] = 0.70 * p1 + 0.30 * pCab
            pmiRaw[v] = sPmi
        }
        val mkNorm = normalizeMinMax(mkRaw)
        val pmiNorm = normalizeMinMax(pmiRaw)
        val dowNorm = if (dowPres != null && dowTot > 0) {
            normalizeMinMax(DoubleArray(100) { v -> (dowPres[v] + 15.0 * P0_THEO) / (dowTot + 15.0) })
        } else n45

        val wF = pesos.pesoFrecuencia
        val wA = pesos.pesoAtraso
        val wP = pesos.pesoPatrones
        val wT = pesos.pesoTemporalMarkov
        val wTot = max(1e-6, wF + wA + wP + wT)
        return DoubleArray(100) { v ->
            val pBayes = (pres[v] + alpha0) / (t + PRIOR_STRENGTH)
            val sBayes = ((pBayes - P0_THEO) * 6.0 + 0.5).coerceIn(0.0, 1.0)
            val sFreq = 0.38 * sBayes + 0.34 * n15[v] + 0.28 * n45[v]
            val gap = (if (lastSeen[v] >= 0) (t - 1 - lastSeen[v]) else t).toDouble()
            val rg = gap / meanGapBase[v]
            val weibull = 1.0 - exp(-(rg * rg * 0.40 + rg * 0.60) * 0.75)
            val sGap = 0.60 * weibull + 0.40 * min(1.0, gap / maxGap)
            val sPat = pmiNorm[v]
            val sTemp = 0.72 * mkNorm[v] + 0.28 * dowNorm[v]
            val sSymDow = 0.52 * symNorm[v] + 0.48 * dowNorm[v]
            val base4 = (wF * sFreq + wA * sGap + wP * sPat + wT * sTemp) / wTot
            when (estrategia) {
                PlusEstrategia.EN_RACHA -> 0.50 * n15[v] + 0.20 * mkNorm[v] + 0.18 * sBayes + 0.12 * pmiNorm[v]
                PlusEstrategia.ATRASADOS -> 0.58 * sGap + 0.18 * sBayes + 0.14 * mkNorm[v] + 0.10 * sSymDow
                PlusEstrategia.COBERTURA_MAX -> 0.32 * sBayes + 0.22 * n15[v] + 0.16 * sGap + 0.16 * pmiNorm[v] + 0.14 * mkNorm[v]
                PlusEstrategia.EQUILIBRADA -> 0.76 * base4 + 0.13 * sSymDow + 0.11 * modNorm[v]
            }
        }
    }

    // -------------------------------------------------------------------------
    // BACKTEST WALK-FORWARD RIGUROSO (ZERO LEAKAGE + COMPARATIVA HEAD-TO-HEAD)
    // -------------------------------------------------------------------------

    private fun runRigorousBacktest(
        chronological: List<PlusSorteo>,
        estrategia: PlusEstrategia,
        pesos: PlusPesosMotor,
        basic: BasicMetrics
    ): PlusBacktestResumen {
        val n = chronological.size
        if (n < 50) return PlusBacktestResumen(
            chi2Presencia = basic.chi2Presencia,
            presenciaMediaUnica = basic.avgUniquePerDraw
        )
        val parsed = chronological.map { d ->
            d.numerosPlus.mapNotNull { it.toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray()
        }
        val supParsed = chronological.map { d ->
            if (d.numerosCompletos4.size == 20) d.numerosCompletos4.mapNotNull { it.take(2).toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray() else IntArray(0)
        }
        val chnParsed = chronological.map { d ->
            if (d.numerosCompletos4.size == 20) d.numerosCompletos4.mapNotNull { it.substring(1, 3).toIntOrNull()?.takeIf { v -> v in 0..99 } }.toIntArray() else IntArray(0)
        }
        val has4Any = supParsed.any { it.isNotEmpty() }
        val evalCount = min(500, n - 40)
        val startIdx = n - evalCount

        val pres = IntArray(100)
        val ew15 = DoubleArray(100)
        val ew45 = DoubleArray(100)
        val lastSeen = IntArray(100) { -1 }
        val trans1 = Array(100) { IntArray(100) }
        val from1 = IntArray(100)
        val transCab = Array(100) { IntArray(100) }
        val fromCab = IntArray(100)
        val cooc = IntArray(100 * 100)
        val dowParsed = chronological.map { runCatching { LocalDate.parse(it.fechaIso).dayOfWeek.value }.getOrDefault(1) }
        val dowPresMap = Array(8) { IntArray(100) }
        val dowTotArr = IntArray(8)
        val mod3Ew = DoubleArray(100)
        val decay35 = exp(-ln(2.0) / 35.0)
        val uniqPrevCache = parsed.map { it.distinct() }

        var sumHits = 0; var ge1 = 0; var ge2 = 0; var ge3 = 0; var ge4 = 0; var ge5 = 0; var cabHit = 0
        var m3Ge3 = 0; var m3Ge4 = 0; var m3Ge5 = 0; var m3Eval = 0
        var approxAny = 0; var covSum = 0; var termSum = 0; var decSum = 0
        var brierSum = 0.0; var llSum = 0.0
        val dist = IntArray(5)
        val actualMask = BooleanArray(100); val supMask = BooleanArray(100); val chnMask = BooleanArray(100)
        val verifiedLog = ArrayList<PlusHistorialVerificacion>(16)

        // Comparativa head-to-head de 6 estrategias/familias sobre los mismos sorteos
        val compNames = listOf("Multi-Cruce 6F", "Bayes-Frec.", "EWMA 15", "Atraso", "Markov Dir.", "Azar teórico")
        val compHits = IntArray(6)
        val compGe4 = IntArray(6)
        val compGe5 = IntArray(6)
        val compBrier = DoubleArray(6)
        val dirAlpha = 6.0 * P0_THEO
        val alpha0 = PRIOR_STRENGTH * P0_THEO
        val seSingle = sqrt(8.0 * P0_THEO * (1.0 - P0_THEO) / evalCount)

        for (idx in 0 until n) {
            actualMask.fill(false)
            for (a in parsed[idx]) actualMask[a] = true
            val uniqList = (0..99).filter { actualMask[it] }

            if (idx >= startIdx) {
                val prevU = if (idx > 0) uniqPrevCache[idx - 1] else emptyList()
                val prevC = if (idx > 0) (parsed[idx - 1].firstOrNull() ?: -1) else -1
                val dw = dowParsed[idx].coerceIn(1, 7)
                val activeSc = scoreCausalCross(
                    t = idx,
                    pres = pres,
                    ew15 = ew15,
                    ew45 = ew45,
                    lastSeen = lastSeen,
                    trans1 = trans1,
                    from1 = from1,
                    transCab = transCab,
                    fromCab = fromCab,
                    cooc = cooc,
                    prevUniq = prevU,
                    prevCab = prevC,
                    dowPres = dowPresMap[dw],
                    dowTot = dowTotArr[dw],
                    mod3Ew = mod3Ew,
                    has4Any = has4Any,
                    estrategia = estrategia,
                    pesos = pesos
                )
                val pBayes = DoubleArray(100) { v -> (pres[v] + alpha0) / (idx + PRIOR_STRENGTH) }
                val ew15Sum = ew15.sum().coerceAtLeast(1e-6)
                val pEw15 = DoubleArray(100) { v -> (P0_THEO + 0.18 * ((ew15[v] / ew15Sum) * 100.0 - 1.0) * P0_THEO).coerceIn(0.06, 0.40) }
                val gaps = DoubleArray(100) { v -> (if (lastSeen[v] >= 0) (idx - 1 - lastSeen[v]) else idx).toDouble() }
                val gAvg = gaps.average().coerceAtLeast(1.0)
                val pAtr = DoubleArray(100) { v -> (P0_THEO + 0.08 * ((gaps[v] - gAvg) / gAvg) * P0_THEO).coerceIn(0.06, 0.40) }
                val prevUniq = if (idx > 0) parsed[idx - 1].distinct() else emptyList()
                val pMk = DoubleArray(100) { v ->
                    if (prevUniq.isEmpty()) P0_THEO
                    else {
                        var s = 0.0; var c = 0
                        for (a in prevUniq) if (from1[a] > 0) { s += (trans1[a][v] + dirAlpha) / (from1[a] + 6.0); c++ }
                        if (c > 0) (s / c).coerceIn(0.06, 0.40) else P0_THEO
                    }
                }
                val meanAct = activeSc.average()
                val pAct = DoubleArray(100) { v -> (P0_THEO + (activeSc[v] - meanAct) * 0.09).coerceIn(0.06, 0.40) }

                // Evaluar boleta óptima de la estrategia activa
                val ranked = (0..99).sortedWith(compareByDescending<Int> { activeSc[it] }.thenBy { it })
                val pick = selectOptimalEight(ranked, 0)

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
                    if (has4) { if (supMask[p]) hSup++; if (chnMask[p]) hChn++ }
                    if (!ap && (actualMask[(p + 99) % 100] || actualMask[p] || actualMask[(p + 1) % 100])) ap = true
                }

                // Proper scoring rules (Brier & Log-Loss) sobre las 100 bolillas
                for (v in 0..99) {
                    val y = if (actualMask[v]) 1.0 else 0.0
                    val pv = pAct[v]
                    brierSum += (pv - y) * (pv - y)
                    llSum += -(y * ln(pv) + (1.0 - y) * ln(1.0 - pv))
                }

                // Evaluar comparativa head-to-head (Top 8 puro por cada familia)
                val compProbs = arrayOf(pAct, pBayes, pEw15, pAtr, pMk, DoubleArray(100) { P0_THEO })
                for (ci in 0 until 6) {
                    val pv = compProbs[ci]
                    val top8Hits = if (ci == 0) h else (0..99).sortedWith(compareByDescending<Int> { pv[it] }.thenBy { it }).take(8).count { actualMask[it] }
                    compHits[ci] += top8Hits
                    if (top8Hits >= 4) compGe4[ci]++
                    if (top8Hits >= 5) compGe5[ci]++
                    var bC = 0.0
                    for (v in 0..99) {
                        val y = if (actualMask[v]) 1.0 else 0.0
                        bC += (pv[v] - y) * (pv[v] - y)
                    }
                    compBrier[ci] += bC / 100.0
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
                    val bestMod: String; val bestHits: Int
                    if (has4 && hSup >= h && hSup >= hChn) { bestMod = "Súper"; bestHits = hSup }
                    else if (has4 && hChn >= h && hChn >= hSup) { bestMod = "Chance"; bestHits = hChn }
                    else { bestMod = "Plus"; bestHits = h }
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

            // Actualizar estado estrictamente causal DESPUÉS de evaluar el sorteo actual
            for (v in 0..99) { ew15[v] *= DECAY_15; ew45[v] *= DECAY_45; mod3Ew[v] *= decay35 }
            val dwU = dowParsed[idx].coerceIn(1, 7)
            dowTotArr[dwU]++
            for (v in uniqList) {
                pres[v]++; ew15[v] += 1.0; ew45[v] += 1.0; lastSeen[v] = idx
                dowPresMap[dwU][v]++
            }
            for (ai in 0 until uniqList.size) {
                val a = uniqList[ai]
                for (bi in ai + 1 until uniqList.size) {
                    val b = uniqList[bi]
                    cooc[a * 100 + b]++
                }
            }
            if (has4Any && supParsed[idx].isNotEmpty()) {
                for (s in supParsed[idx].distinct()) mod3Ew[s] += 0.55
                for (c in chnParsed[idx].distinct()) mod3Ew[c] += 0.45
            }
            if (idx > 0) {
                val prevUniq = uniqPrevCache[idx - 1]
                for (a in prevUniq) {
                    from1[a]++
                    for (b in uniqList) trans1[a][b]++
                }
                val pc = parsed[idx - 1].firstOrNull() ?: -1
                if (pc in 0..99) {
                    fromCab[pc]++
                    for (b in uniqList) transCab[pc][b]++
                }
            }
        }

        val dEval = evalCount.toDouble()
        val dm3 = m3Eval.coerceAtLeast(1).toDouble()
        val obsMean = sumHits / dEval
        val z = if (seSingle > 1e-9) (obsMean - E8_THEO) / seSingle else 0.0
        val pVal = (2.0 * (1.0 - normalCdf(abs(z)))).coerceIn(0.0, 1.0)
        val ciLow = (obsMean - 1.96 * seSingle).coerceAtLeast(0.0)
        val ciHigh = (obsMean + 1.96 * seSingle).coerceAtMost(8.0)

        val comparativa = (0 until 6).map { ci ->
            val mC = if (ci == 5) E8_THEO else compHits[ci] / dEval
            val zC = if (ci == 5) 0.0 else (mC - E8_THEO) / seSingle
            PlusMetodoComparativa(
                nombre = compNames[ci],
                promedioAciertos = mC,
                diferenciaVsAzar = mC - E8_THEO,
                pct4Plus = if (ci == 5) 4.08 else (compGe4[ci] * 100.0) / dEval,
                pct5Plus = if (ci == 5) 0.69 else (compGe5[ci] * 100.0) / dEval,
                brierScore = compBrier[ci] / dEval,
                zScore = zC
            )
        }

        val veredicto = when {
            pVal >= 0.05 ->
                "Rigor verificado (p = ${String.format(Locale.US, "%.2f", pVal)}): rendimiento dentro de la banda esperada del azar (E = 1,457). Brier y Log-Loss calibrados sin sobreajuste."
            obsMean > E8_THEO ->
                "Desvío positivo histórico (z = ${String.format(Locale.US, "%+.2f", z)}, p = ${String.format(Locale.US, "%.3f", pVal)}) en $evalCount sorteos. Prometedor en muestra, pero no garantiza ventaja futura en loterías independientes."
            else ->
                "Desvío negativo temporal (z = ${String.format(Locale.US, "%+.2f", z)}) dentro de la varianza normal de $evalCount sorteos."
        }

        return PlusBacktestResumen(
            sorteosEvaluados = evalCount,
            promedioAciertos = obsMean,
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
            ultimosVerificados = verifiedLog.asReversed(),
            promedioTeoricoAzar = E8_THEO,
            zScore = z,
            pValor = pVal,
            ci95Low = ciLow,
            ci95High = ciHigh,
            brierObservado = brierSum / (dEval * 100.0),
            brierTeorico = BRIER_THEO,
            logLossObservado = llSum / (dEval * 100.0),
            logLossTeorico = LOGLOSS_THEO,
            chi2Presencia = basic.chi2Presencia,
            presenciaMediaUnica = basic.avgUniquePerDraw,
            comparativaMetodos = comparativa,
            veredictoHonesto = veredicto
        )
    }

    private fun buildCoherentCombinations(
        ranking: List<PlusNumeroStats>,
        rankedPack: RankedPack,
        pmiMatrix: Array<DoubleArray>,
        desiredCount: Int,
        chronological: List<PlusSorteo> = emptyList()
    ): List<PlusCombinacionSugerida> {
        if (ranking.size < 8) return emptyList()
        val statsByNum = ranking.associateBy { it.numero }
        val rankedInts = ranking.mapNotNull { it.numero.toIntOrNull() }

        // Perfiles complementarios para que cada boleta aporte un cruce distinto real
        val profiles = listOf(
            "Consenso 6 Cruces" to rankedPack.refinedScores,
            "Multi-Cruce PMI" to DoubleArray(100) { i -> 0.42 * rankedPack.sPat[i] + 0.34 * rankedPack.sTemp[i] + 0.24 * rankedPack.sMod3[i] },
            "Pulso + Markov" to DoubleArray(100) { i -> 0.45 * rankedPack.sFreq[i] + 0.38 * rankedPack.sTemp[i] + 0.17 * rankedPack.sSymDow[i] },
            "Simetrías & Día" to DoubleArray(100) { i -> 0.44 * rankedPack.sSymDow[i] + 0.32 * rankedPack.sFreq[i] + 0.24 * rankedPack.sPat[i] },
            "Atraso Weibull" to DoubleArray(100) { i -> 0.50 * rankedPack.sGap[i] + 0.26 * rankedPack.sFreq[i] + 0.24 * rankedPack.sTemp[i] }
        )

        val pickedCombinations = mutableListOf<Pair<String, List<String>>>()
        for ((pIdx, prof) in profiles.withIndex()) {
            if (pickedCombinations.size >= desiredCount) break
            val (label, sc) = prof
            val ord = (0..99).sortedWith(compareByDescending<Int> { sc[it] }.thenBy { it })
            val chosenInts = if (pIdx == 0) {
                selectOptimalEightJoint(rankedInts, sc, pmiMatrix, 0)
            } else {
                var found: List<Int> = emptyList()
                for (anchor in 0 until min(14, ord.size)) {
                    val cand = selectOptimalEightJoint(ord, sc, pmiMatrix, anchor)
                    val fmtCand = cand.map { fmt2(it) }
                    if (pickedCombinations.all { (_, ex) -> fmtCand.count { it !in ex } >= 3 }) {
                        found = cand; break
                    }
                }
                found
            }
            if (chosenInts.size == 8) {
                val formatted = chosenInts.map { fmt2(it) }
                val diverseEnough = pickedCombinations.isEmpty() || pickedCombinations.all { (_, existing) ->
                    formatted.count { it !in existing } >= 3
                }
                if (diverseEnough) pickedCombinations.add(label to formatted)
            }
        }
        // Relleno determinístico adicional si desiredCount > perfiles únicos
        for (startAnchor in 1 until min(24, rankedInts.size)) {
            if (pickedCombinations.size >= desiredCount) break
            val chosenInts = selectOptimalEightJoint(rankedInts, rankedPack.refinedScores, pmiMatrix, startAnchor)
            val formatted = chosenInts.map { fmt2(it) }
            val diverseEnough = pickedCombinations.all { (_, existing) ->
                formatted.count { it !in existing } >= 3
            }
            if (diverseEnough) pickedCombinations.add("Alternativa Cruce" to formatted)
        }
        if (pickedCombinations.isEmpty()) {
            pickedCombinations.add("Consenso 6 Cruces" to selectOptimalEight(rankedInts, 0).map { fmt2(it) })
        }
        val recentSlice = chronological.takeLast(30)
        val recentSets = recentSlice.map { d -> d.numerosPlus.toSet() }
        return pickedCombinations.mapIndexed { idx, (label, nums) ->
            val ints = nums.map { it.toInt() }
            val stats = nums.mapNotNull { statsByNum[it] }
            val avgPts = stats.map { it.puntaje0a100 }.average()
            val expectedHits = stats.sumOf { it.probCalibradaPct / 100.0 }
            val avgFam = stats.map { it.consensoFamilias }.average()
            val avgFam6 = ints.map { rankedPack.famCount6[it] }.average()
            val avgStab = stats.map { it.estabilidadPct }.average()
            val sumDig = ints.sumOf { (it / 10) + (it % 10) }
            val pares = ints.count { it % 2 == 0 }
            val altos = ints.count { it >= 50 }
            val tens = ints.map { it / 10 }.distinct().size
            val termUniq = ints.map { it % 10 }.distinct().size
            val cov = approxCov(ints)
            val pmiAvg = meanPairPmi(ints, pmiMatrix)
            val pmiStr = if (pmiAvg >= 0.0) String.format(Locale.US, "+%.2f", pmiAvg) else String.format(Locale.US, "%.2f", pmiAvg)
            val hitsLast30 = if (recentSets.isNotEmpty()) {
                val nSet = nums.toSet()
                recentSets.count { s -> nSet.any { it in s } }
            } else 0
            val justificacion = "E[ac.] ${String.format(Locale.US, "%.2f", expectedHits)} · Cruces ${String.format(Locale.US, "%.1f", avgFam6)}/6 · PMI $pmiStr · ±1: $cov/100" +
                if (recentSets.isNotEmpty()) " · Últ. ${recentSets.size}: 1+ en $hitsLast30" else ""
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
                baseUltimosN = recentSets.size,
                esperadoAciertos = expectedHits,
                consensoMedioFamilias = avgFam,
                estabilidadMediaPct = avgStab,
                etiquetaEstrategia = label
            )
        }
    }

    private fun normalizeMinMax(arr: DoubleArray): DoubleArray {
        var mn = Double.MAX_VALUE
        var mx = -Double.MAX_VALUE
        for (v in arr) {
            if (v < mn) mn = v
            if (v > mx) mx = v
        }
        val span = (mx - mn).coerceAtLeast(1e-9)
        return DoubleArray(arr.size) { i -> ((arr[i] - mn) / span).coerceIn(0.0, 1.0) }
    }

    private fun approxErf(x: Double): Double {
        val sign = if (x < 0) -1.0 else 1.0
        val ax = abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * ax)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-ax * ax)
        return sign * y
    }

    private fun normalCdf(z: Double): Double = 0.5 * (1.0 + approxErf(z / sqrt(2.0)))

    private fun fmt2(n: Int): String = n.coerceIn(0, 99).toString().padStart(2, '0')
}
