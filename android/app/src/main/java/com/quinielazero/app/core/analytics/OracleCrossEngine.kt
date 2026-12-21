package com.quinielazero.app.core.analytics

import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.QuinielaMeanings
import com.quinielazero.app.core.model.SorteoDomain
import java.time.LocalDate
import java.time.temporal.WeekFields
import kotlin.math.sqrt

enum class OracleMetodo(
    val id: String,
    val titulo: String,
    val corto: String,
    val descripcion: String
) {
    CONSENSO(
        "CONSENSO",
        "Consenso Oráculo",
        "Consenso",
        "Cruce ponderado de salidores, seguidores, atrasados, cruceta, espejos y cruce C↔P"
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
    CRUCE_OPUESTA(
        "CRUCE_OP",
        "Cruce Ciudad ↔ Provincia",
        "Cruce C↔P",
        "Última cabeza de la otra lotería + invertido, espejo y jaladores (+25/+50/+75)"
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
    ),
    ATRASADOS_CABEZA(
        "ATRASADOS",
        "Atrasados Cabeza",
        "Atrasados",
        "Los que llevan más sorteos sin salir al 1° premio"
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
    val zScoreVsAzar: Double,
    val cabPorSemana30: Double,
    val cabPorSemana60: Double,
    val semanasCon3PlusEnUna: Int,
    val totalSemanas: Int
)

data class OracleReport(
    val jurisdiccion: Jurisdiccion,
    val fechaObjetivoIso: String,
    val ultimaCabeza: String,
    val ultimoFechaIso: String,
    val ultimoTurnoLabel: String,
    val totalSorteosAnalizados: Int,
    val totalSorteosOpuesta: Int,
    val consensoPicks: List<String>,
    val picksPorMetodo: List<OracleMetodoPick>,
    val coincidencias: List<OracleCoincidencia>,
    val topSalidoresCabeza: List<Pair<String, Int>>,
    val topAtrasadosCabeza: List<Pair<String, Int>>,
    val seguidoresUltimaCabeza: List<SeguidorItem>,
    val cruceta: CrucetaDiagram,
    val piramide: PiramideDiagram,
    val espejos: EspejosJaladoresInfo,
    val cruceOpuesta: CruceOpuestaInfo?,
    val backtest: List<OracleBacktestRow>,
    val azarCabPorSemana60: Double = 3.0,
    val notaHonesta: String = "Con 5 números al azar sobre 60 sorteos/semana (Ciudad + Provincia), el promedio matemático ya es 3,0 cabezas/semana (55% de las semanas con 3+). Este panel cruza todos los métodos clásicos sobre el historial real para que veas cuál rindió mejor sin exageraciones."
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
        return CrucetaDiagram(
            fechaIso = fecha.toString(),
            cabezaBase = fmt2(cab),
            top = top,
            bottom = bottom,
            left = left,
            right = right,
            center = center,
            pares = picks.map(::fmt2)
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
        return PiramideDiagram(
            fechaIso = fecha.toString(),
            cabezaBase = fmt2(cab),
            baseDigits = base,
            filas = rows,
            pares = picks.map(::fmt2)
        )
    }

    fun buildEspejosJaladores(prevCabeza: Int): EspejosJaladoresInfo {
        val cab = ((prevCabeza % 100) + 100) % 100
        val inv = invertAmbo(cab)
        val mir = mirrorAmbo(cab)
        val jal = jaladoresFamily(cab)
        val ordered = LinkedHashSet<Int>()
        ordered.add(inv)
        ordered.add(mir)
        for (j in jal) ordered.add(j)
        if (ordered.size < 5) ordered.add(invertAmbo(mir))
        if (ordered.size < 5) ordered.add(mirrorAmbo(inv))
        if (ordered.size < 5) ordered.add((cab + 10) % 100)
        val pares = ordered.take(5).map(::fmt2)
        return EspejosJaladoresInfo(
            cabezaBase = fmt2(cab),
            invertido = fmt2(inv),
            espejo = fmt2(mir),
            jaladores25 = jal.map(::fmt2),
            pares = pares
        )
    }

    private fun parseCabeza2(s: SorteoDomain): Int {
        val raw = s.cabezaDosCifras.filter { it.isDigit() }
        return raw.toIntOrNull()?.let { ((it % 100) + 100) % 100 } ?: 0
    }

    private fun parseDateSafe(iso: String, fallback: LocalDate): LocalDate =
        runCatching { LocalDate.parse(iso.take(10)) }.getOrElse { fallback }

    private fun weekKey(date: LocalDate): Int {
        val wf = WeekFields.ISO
        return date.get(wf.weekBasedYear()) * 100 + date.get(wf.weekOfWeekBasedYear())
    }

    private fun topKFromScores(scores: DoubleArray, k: Int, preferUniqueEnding: Boolean): IntArray {
        val chosen = BooleanArray(100)
        val endUsed = BooleanArray(10)
        val out = IntArray(k)
        var picked = 0
        if (preferUniqueEnding) {
            while (picked < k) {
                var best = -1
                var bestScore = -1e18
                for (n in 0 until 100) {
                    if (chosen[n]) continue
                    val bonus = if (!endUsed[n % 10]) 0.12 else 0.0
                    val sc = scores[n] + bonus
                    if (sc > bestScore) {
                        bestScore = sc
                        best = n
                    }
                }
                if (best < 0) break
                chosen[best] = true
                endUsed[best % 10] = true
                out[picked++] = best
            }
        } else {
            while (picked < k) {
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
                out[picked++] = best
            }
        }
        return out
    }

    private fun fillTop10Salidores(cabCount: IntArray, cabEwma: DoubleArray): IntArray {
        val scores = DoubleArray(100) { n -> cabCount[n].toDouble() + cabEwma[n] * 2.0 + (99 - n) * 1e-6 }
        return topKFromScores(scores, 10, false)
    }

    private fun fillTop10Atrasados(lastIdx: IntArray, currentIdx: Int, cabCount: IntArray): IntArray {
        val scores = DoubleArray(100) { n ->
            val gap = if (lastIdx[n] < 0) currentIdx + 50 else currentIdx - lastIdx[n]
            gap.toDouble() + cabCount[n] * 1e-4 + (99 - n) * 1e-6
        }
        return topKFromScores(scores, 10, false)
    }

    private fun fillTop10Seguidores(prevCab: Int, trans: Array<IntArray>, cabCount: IntArray): IntArray {
        val row = trans[prevCab]
        val scores = DoubleArray(100) { n ->
            row[n].toDouble() * 100.0 + cabCount[n].toDouble() * 0.5 + (99 - n) * 1e-6
        }
        return topKFromScores(scores, 10, false)
    }

    private fun buildCruceOpuestaPicks(
        oppCab: Int,
        jurCabCount: IntArray,
        oppCabCount: IntArray,
        count: Int = 5
    ): IntArray {
        val chosen = LinkedHashSet<Int>()
        chosen.add(oppCab)
        chosen.add(invertAmbo(oppCab))
        chosen.add(mirrorAmbo(oppCab))
        for (j in jaladoresFamily(oppCab)) {
            if (chosen.size >= count) break
            chosen.add(j)
        }
        if (chosen.size < count) {
            val scores = DoubleArray(100) { n ->
                (jurCabCount[n] + oppCabCount[n]).toDouble() + (99 - n) * 1e-6
            }
            for (n in topKFromScores(scores, 20, false)) {
                if (chosen.size >= count) break
                chosen.add(n)
            }
        }
        return chosen.take(count).toIntArray()
    }

    private fun buildConsensoPicks(
        salTop10: IntArray,
        segTop10: IntArray,
        atrTop10: IntArray,
        cruceta5: IntArray,
        espejos5: IntArray,
        cruceOp5: IntArray?
    ): IntArray {
        val votes = DoubleArray(100)
        for (i in salTop10.indices) votes[salTop10[i]] += 2.0 - i * 0.04
        for (i in segTop10.indices) votes[segTop10[i]] += 2.0 - i * 0.04
        for (i in atrTop10.indices) votes[atrTop10[i]] += 1.0 - i * 0.02
        for (i in cruceta5.indices) votes[cruceta5[i]] += 1.2 - i * 0.04
        for (i in espejos5.indices) votes[espejos5[i]] += 1.0 - i * 0.03
        if (cruceOp5 != null) {
            for (i in cruceOp5.indices) votes[cruceOp5[i]] += 1.2 - i * 0.04
        }
        return topKFromScores(votes, 5, preferUniqueEnding = true)
    }

    fun analyze(
        allDraws: List<SorteoDomain>,
        jurisdiccion: Jurisdiccion,
        today: LocalDate = LocalDate.now()
    ): OracleReport? {
        val oppJur = if (jurisdiccion == Jurisdiccion.PROVINCIA) Jurisdiccion.CIUDAD else Jurisdiccion.PROVINCIA

        val jurDraws = allDraws
            .filter { it.loteria == jurisdiccion }
            .sortedWith(compareBy({ it.fechaIso }, { it.turno.orden }))
        if (jurDraws.size < 3) return null

        val oppDraws = allDraws
            .filter { it.loteria == oppJur }
            .sortedWith(compareBy({ it.fechaIso }, { it.turno.orden }))

        val nJur = jurDraws.size
        val jurCabs = IntArray(nJur) { parseCabeza2(jurDraws[it]) }
        val jurDates = Array(nJur) { parseDateSafe(jurDraws[it].fechaIso, today) }
        val jurOrdKeys = Array(nJur) { jurDraws[it].fechaIso to jurDraws[it].turno.orden }

        val nOpp = oppDraws.size
        val oppCabs = IntArray(nOpp) { parseCabeza2(oppDraws[it]) }
        val oppOrdKeys = Array(nOpp) { oppDraws[it].fechaIso to oppDraws[it].turno.orden }

        val cabCount = IntArray(100)
        val cabEwma = DoubleArray(100)
        val lastIdx = IntArray(100) { -1 }
        val trans = Array(100) { IntArray(100) }
        val oppCabCount = IntArray(100)

        val metodos = OracleMetodo.entries
        val hits = IntArray(metodos.size)
        val evals = IntArray(metodos.size)
        val weeklyHits = Array(metodos.size) { HashMap<Int, Int>() }
        val allWeeks = HashSet<Int>()

        val warmup = when {
            nJur >= 400 -> 200
            nJur >= 40 -> nJur / 3
            else -> 2.coerceAtMost(nJur - 1)
        }

        val alpha = 0.015
        var oppPtr = 0
        var lastOppCab = -1

        for (i in 0 until nJur) {
            val curKey = jurOrdKeys[i]
            while (oppPtr < nOpp && (oppOrdKeys[oppPtr].first < curKey.first ||
                    (oppOrdKeys[oppPtr].first == curKey.first && oppOrdKeys[oppPtr].second < curKey.second))) {
                val oc = oppCabs[oppPtr]
                oppCabCount[oc]++
                lastOppCab = oc
                oppPtr++
            }

            val actualCab = jurCabs[i]
            if (i >= warmup) {
                val prevCab = jurCabs[i - 1]
                val d = jurDates[i]
                val wk = weekKey(d)
                allWeeks.add(wk)

                val sal10 = fillTop10Salidores(cabCount, cabEwma)
                val seg10 = fillTop10Seguidores(prevCab, trans, cabCount)
                val atr10 = fillTop10Atrasados(lastIdx, i, cabCount)

                val cruceta5 = buildCruceta(d, prevCab, 5).pares.map { it.toInt() }.toIntArray()
                val piramide5 = buildPiramide(d, prevCab, 5).pares.map { it.toInt() }.toIntArray()
                val espejos5 = buildEspejosJaladores(prevCab).pares.map { it.toInt() }.toIntArray()
                val cruceOp5 = if (lastOppCab >= 0) buildCruceOpuestaPicks(lastOppCab, cabCount, oppCabCount, 5) else null
                val consenso5 = buildConsensoPicks(sal10, seg10, atr10, cruceta5, espejos5, cruceOp5)

                fun check(m: OracleMetodo, arr: IntArray) {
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
                        weeklyHits[idx][wk] = (weeklyHits[idx][wk] ?: 0) + 1
                    } else if (!weeklyHits[idx].containsKey(wk)) {
                        weeklyHits[idx][wk] = 0
                    }
                }

                check(OracleMetodo.CONSENSO, consenso5)
                check(OracleMetodo.SALIDORES_CABEZA, sal10.copyOf(5))
                check(OracleMetodo.SEGUIDORES, seg10.copyOf(5))
                if (cruceOp5 != null) check(OracleMetodo.CRUCE_OPUESTA, cruceOp5)
                check(OracleMetodo.CRUCETA, cruceta5)
                check(OracleMetodo.PIRAMIDE, piramide5)
                check(OracleMetodo.ESPEJOS_JALADORES, espejos5)
                check(OracleMetodo.ATRASADOS_CABEZA, atr10.copyOf(5))
            }

            // Update empirical state strictly AFTER evaluation
            for (n in 0 until 100) cabEwma[n] *= (1.0 - alpha)
            cabEwma[actualCab] += alpha
            if (i > 0) {
                trans[jurCabs[i - 1]][actualCab]++
            }
            cabCount[actualCab]++
            lastIdx[actualCab] = i
        }

        // Advance remaining opposite lottery draws for live forecast
        while (oppPtr < nOpp) {
            val oc = oppCabs[oppPtr]
            oppCabCount[oc]++
            lastOppCab = oc
            oppPtr++
        }

        // Build LIVE forecast for next draw
        val lastDraw = jurDraws.last()
        val lastCab = jurCabs.last()
        val lastDrawDate = jurDates.last()
        val targetDate = if (today.isAfter(lastDrawDate)) today else lastDrawDate.plusDays(1)

        val liveSal10 = fillTop10Salidores(cabCount, cabEwma)
        val liveSeg10 = fillTop10Seguidores(lastCab, trans, cabCount)
        val liveAtr10 = fillTop10Atrasados(lastIdx, nJur, cabCount)
        val liveCruceta = buildCruceta(targetDate, lastCab, 5)
        val livePiramide = buildPiramide(targetDate, lastCab, 5)
        val liveEspejos = buildEspejosJaladores(lastCab)
        val liveCruceOpArr = if (lastOppCab >= 0) buildCruceOpuestaPicks(lastOppCab, cabCount, oppCabCount, 5) else null

        val liveCrucetaArr = liveCruceta.pares.map { it.toInt() }.toIntArray()
        val livePiramideArr = livePiramide.pares.map { it.toInt() }.toIntArray()
        val liveEspejosArr = liveEspejos.pares.map { it.toInt() }.toIntArray()
        val liveConsensoArr = buildConsensoPicks(
            liveSal10, liveSeg10, liveAtr10, liveCrucetaArr, liveEspejosArr, liveCruceOpArr
        )

        val lastOppDraw = oppDraws.lastOrNull()
        val cruceOpInfo = if (lastOppDraw != null && lastOppCab >= 0) {
            val shared = (0 until 100)
                .sortedByDescending { jurCabCountPair(cabCount[it], oppCabCount[it]) }
                .take(5)
                .map(::fmt2)
            CruceOpuestaInfo(
                loteriaOpuestaLabel = oppJur.label,
                fechaIso = lastOppDraw.fechaIso,
                turnoLabel = lastOppDraw.turno.label,
                cabezaOpuesta = fmt2(lastOppCab),
                comunesSalidores = shared,
                derivados = (liveCruceOpArr ?: intArrayOf()).map(::fmt2)
            )
        } else null

        val picksPorMetodo = listOf(
            OracleMetodoPick(OracleMetodo.CONSENSO, liveConsensoArr.map(::fmt2), "Cruce ponderado de 6 señales"),
            OracleMetodoPick(OracleMetodo.SALIDORES_CABEZA, liveSal10.copyOf(5).map(::fmt2), "Top 5 históricos al 1° premio"),
            OracleMetodoPick(OracleMetodo.SEGUIDORES, liveSeg10.copyOf(5).map(::fmt2), "Después del ${fmt2(lastCab)}"),
            OracleMetodoPick(
                OracleMetodo.CRUCE_OPUESTA,
                (liveCruceOpArr ?: intArrayOf()).map(::fmt2),
                if (cruceOpInfo != null) "Desde ${cruceOpInfo.loteriaOpuestaLabel} ${cruceOpInfo.cabezaOpuesta}" else "Sin datos de otra lotería"
            ),
            OracleMetodoPick(OracleMetodo.CRUCETA, liveCruceta.pares, "Base ${targetDate.dayOfMonth}/${targetDate.monthValue} + ${fmt2(lastCab)}"),
            OracleMetodoPick(OracleMetodo.PIRAMIDE, livePiramide.pares, "Cúspide ${livePiramide.filas.last().first()}"),
            OracleMetodoPick(OracleMetodo.ESPEJOS_JALADORES, liveEspejos.pares, "De ${fmt2(lastCab)} (inv/esp/+25)"),
            OracleMetodoPick(OracleMetodo.ATRASADOS_CABEZA, liveAtr10.copyOf(5).map(::fmt2), "Mayor demora a la cabeza")
        ).filter { it.numeros.isNotEmpty() }

        // Cross-method agreement matrix ("Números en coincidencia")
        val voteMap = Array(100) { mutableListOf<String>() }
        for (p in picksPorMetodo) {
            if (p.metodo == OracleMetodo.CONSENSO) continue
            for (numStr in p.numeros) {
                val idx = numStr.toIntOrNull() ?: continue
                if (idx in 0..99) voteMap[idx].add(p.metodo.corto)
            }
        }
        val coincidencias = (0 until 100)
            .filter { voteMap[it].size >= 2 }
            .sortedWith(compareByDescending<Int> { voteMap[it].size }.thenByDescending { cabCount[it] })
            .take(10)
            .map { n ->
                val fmt = fmt2(n)
                OracleCoincidencia(
                    numero = fmt,
                    votos = voteMap[n].size,
                    metodos = voteMap[n].toList(),
                    salidasCabeza = cabCount[n],
                    atrasoCabeza = if (lastIdx[n] < 0) nJur else nJur - lastIdx[n],
                    significado = QuinielaMeanings.buscarPorNumero(fmt)?.significado.orEmpty()
                )
            }

        // Followers of latest Cabeza
        val segRow = trans[lastCab]
        val segTotal = segRow.sum().coerceAtLeast(1)
        val seguidoresList = (0 until 100)
            .filter { segRow[it] > 0 }
            .sortedWith(compareByDescending<Int> { segRow[it] }.thenByDescending { cabCount[it] })
            .take(6)
            .map { n ->
                SeguidorItem(
                    numero = fmt2(n),
                    veces = segRow[n],
                    pct = segRow[n] * 100.0 / segTotal
                )
            }

        val topSalidores = liveSal10.take(8).map { fmt2(it) to cabCount[it] }
        val topAtrasados = liveAtr10.take(8).map { n ->
            fmt2(n) to (if (lastIdx[n] < 0) nJur else nJur - lastIdx[n])
        }

        val totalWeeksCount = allWeeks.size.coerceAtLeast(1)
        val backtestRows = metodos.mapNotNull { m ->
            val ev = evals[m.ordinal]
            if (ev <= 0) return@mapNotNull null
            val h = hits[m.ordinal]
            val p = h.toDouble() / ev.toDouble()
            val se = sqrt((0.05 * 0.95) / ev.toDouble())
            val z = if (se > 0.0) (p - 0.05) / se else 0.0
            val wk3Plus = weeklyHits[m.ordinal].values.count { it >= 3 }
            OracleBacktestRow(
                metodo = m,
                aciertos = h,
                evaluados = ev,
                pctCabeza = p * 100.0,
                zScoreVsAzar = z,
                cabPorSemana30 = p * 30.0,
                cabPorSemana60 = p * 60.0,
                semanasCon3PlusEnUna = wk3Plus,
                totalSemanas = totalWeeksCount
            )
        }.sortedByDescending { it.pctCabeza }

        return OracleReport(
            jurisdiccion = jurisdiccion,
            fechaObjetivoIso = targetDate.toString(),
            ultimaCabeza = fmt2(lastCab),
            ultimoFechaIso = lastDraw.fechaIso,
            ultimoTurnoLabel = lastDraw.turno.label,
            totalSorteosAnalizados = nJur,
            totalSorteosOpuesta = nOpp,
            consensoPicks = liveConsensoArr.map(::fmt2),
            picksPorMetodo = picksPorMetodo,
            coincidencias = coincidencias,
            topSalidoresCabeza = topSalidores,
            topAtrasadosCabeza = topAtrasados,
            seguidoresUltimaCabeza = seguidoresList,
            cruceta = liveCruceta,
            piramide = livePiramide,
            espejos = liveEspejos,
            cruceOpuesta = cruceOpInfo,
            backtest = backtestRows
        )
    }

    private fun jurCabCountPair(a: Int, b: Int): Double =
        sqrt(a.toDouble().coerceAtLeast(0.0) * b.toDouble().coerceAtLeast(0.0)) + (a + b) * 0.01
}
