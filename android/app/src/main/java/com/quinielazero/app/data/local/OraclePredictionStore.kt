package com.quinielazero.app.data.local

import android.content.Context
import com.quinielazero.app.core.analytics.OraclePreDrawSummary
import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.SorteoDomain
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class OraclePredictionStore(context: Context) {
    private val file = File(context.filesDir, "oracle_pred_log_v9.json")
    private val lock = Any()

    data class Entry(
        val key: String,
        val jurisdiccion: String,
        val baseFechaIso: String,
        val baseTurnoOrd: Int,
        val poolSize: Int,
        val picks: List<String>,
        val checked: Boolean = false,
        val hit: Boolean = false,
        val actualCabeza: String = "",
        val actualFechaIso: String = "",
        val actualTurno: String = ""
    )

    private fun readAll(): MutableList<Entry> {
        if (!file.exists()) return mutableListOf()
        return runCatching {
            val arr = JSONArray(file.readText())
            val out = mutableListOf<Entry>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val pArr = o.optJSONArray("picks") ?: JSONArray()
                val picks = List(pArr.length()) { idx -> pArr.getString(idx) }
                out.add(
                    Entry(
                        key = o.getString("key"),
                        jurisdiccion = o.getString("jurisdiccion"),
                        baseFechaIso = o.getString("baseFechaIso"),
                        baseTurnoOrd = o.getInt("baseTurnoOrd"),
                        poolSize = o.getInt("poolSize"),
                        picks = picks,
                        checked = o.optBoolean("checked", false),
                        hit = o.optBoolean("hit", false),
                        actualCabeza = o.optString("actualCabeza", ""),
                        actualFechaIso = o.optString("actualFechaIso", ""),
                        actualTurno = o.optString("actualTurno", "")
                    )
                )
            }
            out
        }.getOrElse { mutableListOf() }
    }

    private fun writeAll(entries: List<Entry>) {
        runCatching {
            val trimmed = if (entries.size > 400) entries.takeLast(400) else entries
            val arr = JSONArray()
            for (e in trimmed) {
                val o = JSONObject()
                o.put("key", e.key)
                o.put("jurisdiccion", e.jurisdiccion)
                o.put("baseFechaIso", e.baseFechaIso)
                o.put("baseTurnoOrd", e.baseTurnoOrd)
                o.put("poolSize", e.poolSize)
                val pArr = JSONArray()
                e.picks.forEach { pArr.put(it) }
                o.put("picks", pArr)
                o.put("checked", e.checked)
                o.put("hit", e.hit)
                o.put("actualCabeza", e.actualCabeza)
                o.put("actualFechaIso", e.actualFechaIso)
                o.put("actualTurno", e.actualTurno)
                arr.put(o)
            }
            file.writeText(arr.toString())
        }
    }

    data class BatchItem(
        val jurisdiccion: Jurisdiccion,
        val poolSize: Int,
        val baseFechaIso: String,
        val baseTurnoLabel: String,
        val picks: List<String>
    )

    private fun summaryFor(entries: List<Entry>, jurisdiccion: Jurisdiccion, poolSize: Int): OraclePreDrawSummary {
        val scoped = entries.filter { it.jurisdiccion == jurisdiccion.dbValue && it.poolSize == poolSize }
        val checked = scoped.filter { it.checked }
        val hits = checked.count { it.hit }
        val pct = if (checked.isNotEmpty()) hits * 100.0 / checked.size else 0.0
        val lastDesc = checked.takeLast(5).reversed().map { e ->
            val mark = if (e.hit) "✓" else "×"
            "${e.actualFechaIso.takeLast(5)} ${e.actualTurno.take(4)}: ${e.actualCabeza} $mark"
        }
        return OraclePreDrawSummary(
            guardadas = scoped.size,
            verificadas = checked.size,
            aciertos = hits,
            pctAcierto = pct,
            ultimasVerificadas = lastDesc
        )
    }

    fun recordAndEvaluateBatch(
        allDraws: List<SorteoDomain>,
        items: List<BatchItem>,
        targetJurisdiccion: Jurisdiccion,
        targetPoolSize: Int
    ): OraclePreDrawSummary = synchronized(lock) {
        if (items.isEmpty() || allDraws.isEmpty()) return OraclePreDrawSummary()
        val cmp = compareBy<SorteoDomain>({ it.fechaIso }, { it.turno.orden })
        val byJurDb = HashMap<String, MutableList<SorteoDomain>>(8)
        for (d in allDraws) {
            byJurDb.getOrPut(d.loteria.dbValue) { ArrayList() }.add(d)
        }
        for (list in byJurDb.values) list.sortWith(cmp)

        val entries = readAll()
        val existingKeys = entries.mapTo(HashSet(entries.size * 2 + 16)) { it.key }
        var added = false
        for (item in items) {
            if (item.picks.isEmpty()) continue
            val jurDraws = byJurDb[item.jurisdiccion.dbValue].orEmpty()
            val baseDraw = jurDraws.lastOrNull {
                it.fechaIso == item.baseFechaIso && it.turno.label == item.baseTurnoLabel
            } ?: jurDraws.lastOrNull() ?: continue
            val key = "${item.jurisdiccion.dbValue}|${baseDraw.fechaIso}|${baseDraw.turno.orden}|${item.poolSize}"
            if (existingKeys.add(key)) {
                entries.add(
                    Entry(
                        key = key,
                        jurisdiccion = item.jurisdiccion.dbValue,
                        baseFechaIso = baseDraw.fechaIso,
                        baseTurnoOrd = baseDraw.turno.orden,
                        poolSize = item.poolSize,
                        picks = item.picks
                    )
                )
                added = true
            }
        }

        // Verify any unchecked entries once using the pre-grouped, pre-sorted map
        var changed = false
        for (idx in entries.indices) {
            val e = entries[idx]
            if (e.checked) continue
            val eDraws = byJurDb[e.jurisdiccion] ?: continue
            val nextDraw = eDraws.firstOrNull {
                it.fechaIso > e.baseFechaIso ||
                    (it.fechaIso == e.baseFechaIso && it.turno.orden > e.baseTurnoOrd)
            }
            if (nextDraw != null) {
                val cab2 = nextDraw.cabezaDosCifras.filter { it.isDigit() }.padStart(2, '0').takeLast(2)
                entries[idx] = e.copy(
                    checked = true,
                    hit = cab2 in e.picks,
                    actualCabeza = cab2,
                    actualFechaIso = nextDraw.fechaIso,
                    actualTurno = nextDraw.turno.label
                )
                changed = true
            }
        }
        if (added || changed) writeAll(entries)
        summaryFor(entries, targetJurisdiccion, targetPoolSize)
    }

    fun recordAndEvaluate(
        allDraws: List<SorteoDomain>,
        jurisdiccion: Jurisdiccion,
        poolSize: Int,
        baseFechaIso: String,
        baseTurnoLabel: String,
        picks: List<String>
    ): OraclePreDrawSummary = recordAndEvaluateBatch(
        allDraws = allDraws,
        items = listOf(BatchItem(jurisdiccion, poolSize, baseFechaIso, baseTurnoLabel, picks)),
        targetJurisdiccion = jurisdiccion,
        targetPoolSize = poolSize
    )
}
