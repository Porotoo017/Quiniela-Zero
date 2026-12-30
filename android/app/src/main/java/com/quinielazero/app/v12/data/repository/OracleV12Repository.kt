package com.quinielazero.app.v12.data.repository

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import com.quinielazero.app.v12.data.model.AtrasoV12
import com.quinielazero.app.v12.data.model.CombinacionSugeridaV12
import com.quinielazero.app.v12.data.model.ComparacionPosV12
import com.quinielazero.app.v12.data.model.ComparisonReportV12
import com.quinielazero.app.v12.data.model.EnsembleResultV12
import com.quinielazero.app.v12.data.model.EvaluacionMetodoV12
import com.quinielazero.app.v12.data.model.FilaFrecuenciaV12
import com.quinielazero.app.v12.data.model.FrequencyReportV12
import com.quinielazero.app.v12.data.model.ItemConteoV12
import com.quinielazero.app.v12.data.model.LoteriaV12Bundle
import com.quinielazero.app.v12.data.model.MetodoScoreV12
import com.quinielazero.app.v12.data.model.MonteCarloPosV12
import com.quinielazero.app.v12.data.model.MonteCarloReportV12
import com.quinielazero.app.v12.data.model.NotaPersonalV12
import com.quinielazero.app.v12.data.model.OracleHistoryReportV12
import com.quinielazero.app.v12.data.model.OracleRecommendationV12
import com.quinielazero.app.v12.data.model.PatternReportV12
import com.quinielazero.app.v12.data.model.PosRandomnessV12
import com.quinielazero.app.v12.data.model.RandomnessReportV12
import com.quinielazero.app.v12.data.model.RegistroEvalV12
import com.quinielazero.app.v12.data.model.ReporteV12Completo
import com.quinielazero.app.v12.data.model.ResultadoEVV12
import com.quinielazero.app.v12.data.model.ValidacionV12
import com.quinielazero.app.v12.data.model.WatchlistItemV12
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.pow

/** Nombres canónicos de las 6 loterías en el reporte v12. */
val LOTERIAS_V12_ORDEN = listOf(
    "PROVINCIA", "CIUDAD", "CORDOBA", "SANTA FE", "MONTEVIDEO", "QUINIELA PLUS"
)

const val ORACLE_REPORT_REMOTE_URL =
    "https://raw.githubusercontent.com/Porotoo017/Quiniela-Zero/main/android/app/src/main/assets/oracle_v12_report.json"

/** Lógica pura para seleccionar el reporte más reciente y formatear fechas UTC en DD/MM/AAAA. */
object OracleV12CacheLogic {
    fun elegirMasReciente(
        local: ReporteV12Completo?,
        remoto: ReporteV12Completo?
    ): ReporteV12Completo? {
        if (local == null) return remoto
        if (remoto == null) return local
        return when {
            remoto.totalSorteosReales > local.totalSorteosReales -> remoto
            remoto.totalSorteosReales < local.totalSorteosReales -> local
            remoto.generadoUtc > local.generadoUtc -> remoto
            else -> local
        }
    }

    fun formatearFechaUtcAr(utcIso: String): String {
        val datePart = utcIso.trim().substringBefore("T")
        val parts = datePart.split("-")
        return if (parts.size == 3 && parts[0].length == 4) {
            "${parts[2]}/${parts[1]}/${parts[0]}"
        } else {
            utcIso
        }
    }
}

/** Motor matemático puro para recalcular ensemble ponderado y EV parametrizado. */
object OracleV12Math {

    fun etiquetaConfianza(agreement: Double): String = when {
        agreement >= 0.50 -> "Alta"
        agreement >= 0.25 -> "Media"
        else -> "Baja"
    }

    /** Recalcula el ensemble en tiempo real al ajustar los sliders de pesos. */
    fun recalcularEnsemble(base: EnsembleResultV12, pesosUsuario: Map<String, Double>): EnsembleResultV12 {
        val metodos = base.detalleMetodos
        if (metodos.isEmpty()) return base
        val brutos = metodos.map { m -> (pesosUsuario[m.nombre] ?: 1.0).coerceAtLeast(0.0) }
        val suma = brutos.sum()
        val norm = if (suma <= 1e-9) List(metodos.size) { 1.0 / metodos.size } else brutos.map { it / suma }

        val crudo = DoubleArray(10)
        val conteoTop3 = IntArray(10)
        val respaldo = List(10) { mutableListOf<String>() }

        metodos.forEachIndexed { idx, m ->
            val w = norm[idx]
            for (d in 0 until 10) {
                crudo[d] += w * m.scores.getOrElse(d) { 0.0 }
            }
            m.ranking.take(3).forEach { d ->
                if (d in 0..9) {
                    conteoTop3[d]++
                    respaldo[d].add(m.nombre)
                }
            }
        }

        val minV = crudo.minOrNull() ?: 0.0
        val maxV = crudo.maxOrNull() ?: 0.0
        val rango = maxV - minV
        val finales = (0 until 10).map { d ->
            if (rango <= 1e-12) 0.5 else ((crudo[d] - minV) / rango).coerceIn(0.0, 1.0)
        }
        val ranking = (0 until 10).sortedWith(compareByDescending<Int> { finales[it] }.thenBy { it })
        val agree = (0 until 10).map { conteoTop3[it].toDouble() / metodos.size.toDouble() }
        val conf = agree.map(::etiquetaConfianza)
        val updatedMetodos = metodos.mapIndexed { idx, m -> m.copy(pesoNormalizado = norm[idx]) }

        return base.copy(
            scoresFinales = finales,
            ranking = ranking,
            agreementTop3 = agree,
            confianzaPorDigito = conf,
            metodosRespaldo = respaldo.map { it.toList() },
            detalleMetodos = updatedMetodos
        )
    }

    /** Reconstruye combinaciones del ancho real de la lotería (4 AR, 3 MV, 2 Plus). */
    fun recalcularCombinaciones(
        posiciones: List<EnsembleResultV12>,
        indices: List<Int>,
        topN: Int = 5
    ): List<CombinacionSugeridaV12> {
        if (indices.isEmpty() || indices.any { it !in posiciones.indices }) return emptyList()
        var acc = listOf(Pair(emptyList<Int>(), 0))
        for (idx in indices) {
            val top3 = posiciones[idx].ranking.take(3)
            val next = mutableListOf<Pair<List<Int>, Int>>()
            for ((prefix, _) in acc) {
                for (d in top3) next.add(Pair(prefix + d, idx))
            }
            acc = next
        }
        return acc.map { (digits, _) ->
            val num = digits.joinToString("")
            val score = digits.indices.map { i ->
                posiciones[indices[i]].scoresFinales.getOrElse(digits[i]) { 0.0 }
            }.average() * 100.0
            val agr = digits.indices.map { i ->
                posiciones[indices[i]].agreementTop3.getOrElse(digits[i]) { 0.0 }
            }.average()
            val mets = digits.indices.flatMap { i ->
                posiciones[indices[i]].metodosRespaldo.getOrElse(digits[i]) { emptyList() }
            }.distinct().sorted()
            CombinacionSugeridaV12(
                numero = num,
                score100 = (score * 10.0).toInt() / 10.0,
                agreementMedio = agr,
                confianza = etiquetaConfianza(agr),
                metodosRespaldo = mets
            )
        }.sortedWith(compareByDescending<CombinacionSugeridaV12> { it.score100 }.thenBy { it.numero })
            .take(topN)
    }

    /** Fórmula estadística pura de Valor Esperado (solo para Stats / ExpectedValueScreen). */
    fun calcularEV(cifras: Int, alcance: Int, valorResultado: Double, costoUnitario: Double): ResultadoEVV12? {
        if (cifras !in 1..4 || alcance !in listOf(1, 5, 10, 20)) return null
        if (costoUnitario <= 0.0 || valorResultado < 0.0) return null
        val pUnica = 1.0 / 10.0.pow(cifras)
        val p = 1.0 - (1.0 - pUnica).pow(alcance)
        val ev = (p * valorResultado) - costoUnitario
        return ResultadoEVV12(
            cifras = cifras,
            alcance = alcance,
            probabilidad = p,
            valorEsperado = ev,
            valorEsperadoRelativo = ev / costoUnitario,
            valorEquilibrio = costoUnitario / p
        )
    }
}

/** Parser JSON puro (compatible con JVM tests sin mock de Android). */
object OracleV12Parser {
    private fun JSONObject.toDoubleList10(key: String): List<Double> {
        val o = optJSONObject(key) ?: return List(10) { 0.0 }
        return (0 until 10).map { o.optDouble(it.toString(), 0.0) }
    }

    private fun JSONArray.toStringList(): List<String> = (0 until length()).map { optString(it) }
    private fun JSONArray.toIntList(): List<Int> = (0 until length()).map { optInt(it) }
    private fun JSONArray.toDoubleList(): List<Double> = (0 until length()).map { optDouble(it) }
    private fun JSONArray.toBoolList(): List<Boolean> = (0 until length()).map { optBoolean(it) }

    fun parse(rawJson: String): ReporteV12Completo {
        val root = JSONObject(rawJson)
        val compObj = root.getJSONObject("comparacion_global")
        val compPosArr = compObj.getJSONArray("homogeneidad_por_posicion")
        val compPositions = (0 until compPosArr.length()).map { i ->
            val o = compPosArr.getJSONObject(i)
            ComparacionPosV12(
                etiqueta = o.optString("etiqueta"),
                cantidadLoterias = o.optJSONArray("loterias_incluidas")?.length() ?: 0,
                chi2 = o.optDouble("chi2_estadistico"),
                gl = o.optInt("grados_libertad"),
                pValor = o.optDouble("p_valor"),
                homogeneas = o.optBoolean("homogeneas_05")
            )
        }
        val compGlobal = ComparisonReportV12(
            loterias = compObj.getJSONArray("loterias").toStringList(),
            posiciones = compPositions
        )

        val lotsObj = root.getJSONObject("loterias")
        val bundles = linkedMapOf<String, LoteriaV12Bundle>()
        for (nombre in LOTERIAS_V12_ORDEN) {
            if (!lotsObj.has(nombre)) continue
            val lo = lotsObj.getJSONObject(nombre)

            val vo = lo.getJSONObject("validacion")
            val validacion = ValidacionV12(
                loteria = vo.optString("loteria", nombre),
                totalFilas = vo.optInt("total_filas"),
                cifrasReales = vo.optInt("cifras_reales"),
                fechaInicioAr = vo.optString("fecha_inicio_ar"),
                fechaFinAr = vo.optString("fecha_fin_ar"),
                duplicados = vo.optInt("duplicados"),
                domingos = vo.optInt("domingos"),
                esValido = vo.optBoolean("es_valido")
            )

            val ro = lo.getJSONObject("aleatoriedad")
            val rPosArr = ro.getJSONArray("posiciones")
            val rPositions = (0 until rPosArr.length()).map { i ->
                val p = rPosArr.getJSONObject(i)
                val chi = p.getJSONObject("chi_cuadrado")
                val rachas = p.getJSONObject("rachas")
                val ent = p.getJSONObject("entropia")
                val ks = p.getJSONObject("ks")
                PosRandomnessV12(
                    etiqueta = p.optString("etiqueta"),
                    chi2 = chi.optDouble("estadistico"),
                    pValor = chi.optDouble("p_valor"),
                    rachasZ = rachas.optDouble("z_score"),
                    rachasP = rachas.optDouble("p_valor"),
                    entropiaBits = ent.optDouble("entropia_bits"),
                    ksStat = ks.optDouble("estadistico"),
                    ksP = ks.optDouble("p_valor")
                )
            }
            val pt = ro.getJSONObject("pares_trios")
            val aleat = RandomnessReportV12(
                cifrasReales = ro.optInt("cifras_reales"),
                totalSorteos = ro.optInt("total_sorteos"),
                chi2Global = ro.optDouble("chi2_global_estadistico"),
                chi2GlobalP = ro.optDouble("chi2_global_p_valor"),
                entropiaMediaBits = ro.optDouble("entropia_media_bits"),
                paresP = pt.optDouble("pares_p_valor"),
                triosP = if (pt.isNull("trios_p_valor")) null else pt.optDouble("trios_p_valor"),
                posiciones = rPositions
            )

            val fArr = lo.getJSONArray("frecuencias")
            val freqs = (0 until fArr.length()).map { i ->
                val fo = fArr.getJSONObject(i)
                val rowsArr = fo.getJSONArray("filas")
                val rows = (0 until rowsArr.length()).map { j ->
                    val rw = rowsArr.getJSONObject(j)
                    FilaFrecuenciaV12(
                        digito = rw.optInt("digito"),
                        observado = rw.optInt("observado"),
                        esperado = rw.optDouble("esperado"),
                        proporcion = rw.optDouble("proporcion"),
                        icInferior = rw.optDouble("ic_inferior"),
                        icSuperior = rw.optDouble("ic_superior"),
                        pValor = rw.optDouble("p_valor"),
                        significativo05 = rw.optBoolean("significativo_05")
                    )
                }
                FrequencyReportV12(
                    etiquetaPosicion = fo.optString("etiqueta_posicion"),
                    totalSorteos = fo.optInt("total_sorteos"),
                    chi2P = fo.optDouble("chi2_p_valor"),
                    coberturaIc95 = fo.optDouble("cobertura_ic95"),
                    filas = rows
                )
            }

            val mco = lo.getJSONObject("monte_carlo")
            val mcArr = mco.getJSONArray("posiciones")
            val mcPositions = (0 until mcArr.length()).map { i ->
                val p = mcArr.getJSONObject(i)
                MonteCarloPosV12(
                    etiqueta = p.optString("etiqueta"),
                    reales = p.getJSONArray("frecuencias_reales").toDoubleList(),
                    simuladas = p.getJSONArray("frecuencias_simuladas").toDoubleList(),
                    tvd = p.optDouble("distancia_variacion_total"),
                    kl = p.optDouble("divergencia_kl"),
                    ksP = p.optDouble("ks_p_valor"),
                    dentroBanda95 = p.optInt("digitos_dentro_banda_95")
                )
            }
            val mc = MonteCarloReportV12(
                nSimulaciones = mco.optInt("n_simulaciones"),
                tvdMedia = mco.optDouble("distancia_vt_media"),
                ksPMin = mco.optDouble("ks_p_valor_minimo"),
                consistenteAzar95 = mco.optBoolean("consistente_con_azar_95"),
                posiciones = mcPositions
            )

            val po = lo.getJSONObject("patrones")
            val parObj = po.getJSONObject("paridad")
            val sumObj = po.getJSONObject("suma_digitos")
            fun parseItems(arr: JSONArray?): List<ItemConteoV12> = if (arr == null) emptyList() else
                (0 until arr.length()).map { idx ->
                    val it = arr.getJSONObject(idx)
                    ItemConteoV12(it.optString("valor"), it.optInt("conteo"), it.optDouble("frecuencia"))
                }
            val atrMap = linkedMapOf<String, List<AtrasoV12>>()
            val atrObj = po.getJSONObject("atrasos_por_posicion")
            val keysIt = atrObj.keys()
            while (keysIt.hasNext()) {
                val k = keysIt.next()
                val arr = atrObj.getJSONArray(k)
                atrMap[k] = (0 until arr.length()).map { idx ->
                    val a = arr.getJSONObject(idx)
                    AtrasoV12(a.optInt("digito"), a.optInt("atraso_actual"), a.optInt("atraso_maximo"), a.optInt("apariciones"))
                }
            }
            val patrones = PatternReportV12(
                cifrasReales = po.optInt("cifras_reales"),
                proporcionPares = parObj.optDouble("proporcion_pares"),
                paridadP = parObj.optDouble("p_valor"),
                sumaMediaObs = sumObj.optDouble("media_observada"),
                sumaMediaEsp = sumObj.optDouble("media_esperada"),
                terminacionesTop = parseItems(po.optJSONArray("terminaciones_top")),
                triosTop = parseItems(po.optJSONArray("trios_top")),
                atrasosPorPosicion = atrMap
            )

            val recObj = lo.getJSONObject("recomendacion")
            val ensArr = recObj.getJSONArray("resultados_por_posicion")
            val ensPositions = (0 until ensArr.length()).map { i ->
                val eo = ensArr.getJSONObject(i)
                val metArr = eo.getJSONArray("detalle_metodos")
                val mets = (0 until metArr.length()).map { j ->
                    val mo = metArr.getJSONObject(j)
                    MetodoScoreV12(
                        nombre = mo.optString("nombre"),
                        descripcion = mo.optString("descripcion"),
                        pesoNormalizado = mo.optDouble("peso_normalizado"),
                        scores = mo.toDoubleList10("scores"),
                        ranking = mo.getJSONArray("ranking").toIntList()
                    )
                }
                val confObj = eo.getJSONObject("confianza_por_digito")
                val respObj = eo.getJSONObject("metodos_respaldo_top3")
                EnsembleResultV12(
                    loteria = eo.optString("loteria", nombre),
                    posicion = eo.optInt("posicion"),
                    etiquetaPosicion = eo.optString("etiqueta_posicion"),
                    cifrasReales = eo.optInt("cifras_reales"),
                    scoresFinales = eo.toDoubleList10("scores_finales"),
                    ranking = eo.getJSONArray("ranking").toIntList(),
                    agreementTop3 = eo.toDoubleList10("agreement_top3"),
                    confianzaPorDigito = (0 until 10).map { confObj.optString(it.toString(), "Baja") },
                    metodosRespaldo = (0 until 10).map {
                        respObj.optJSONArray(it.toString())?.toStringList().orEmpty()
                    },
                    detalleMetodos = mets
                )
            }
            fun parseCombos(arr: JSONArray?): List<CombinacionSugeridaV12> = if (arr == null) emptyList() else
                (0 until arr.length()).map { idx ->
                    val c = arr.getJSONObject(idx)
                    CombinacionSugeridaV12(
                        numero = c.optString("numero"),
                        score100 = c.optDouble("score_100"),
                        agreementMedio = c.optDouble("agreement_medio", 0.0),
                        confianza = c.optString("confianza", "Baja"),
                        metodosRespaldo = c.optJSONArray("metodos_respaldo")?.toStringList().orEmpty()
                    )
                }
            val rec = OracleRecommendationV12(
                loteria = recObj.optString("loteria", nombre),
                cifrasReales = recObj.optInt("cifras_reales"),
                totalSorteos = recObj.optInt("total_sorteos"),
                fechaUltimoSorteoIso = recObj.optString("fecha_ultimo_sorteo"),
                posiciones = ensPositions,
                combinaciones = parseCombos(recObj.optJSONArray("combinaciones")),
                pares = parseCombos(recObj.optJSONArray("pares_sugeridos")),
                trios = parseCombos(recObj.optJSONArray("trios_sugeridos"))
            )

            val hObj = lo.getJSONObject("historial_causal")
            val pPosObj = hObj.getJSONObject("pct_por_posicion")
            val pPosMap = linkedMapOf<String, Double>()
            val pKeys = pPosObj.keys()
            while (pKeys.hasNext()) {
                val k = pKeys.next()
                pPosMap[k] = pPosObj.optDouble(k)
            }
            val regArr = hObj.optJSONArray("registros_recientes")
            val registros = if (regArr == null) emptyList() else (0 until regArr.length()).map { idx ->
                val r = regArr.getJSONObject(idx)
                RegistroEvalV12(
                    fechaIso = r.optString("fecha_iso"),
                    sugerido = r.optString("sugerido"),
                    real = r.optString("real"),
                    coincidenciasPosicion = r.getJSONArray("coincidencias_posicion").toBoolList(),
                    aciertoExacto = r.optBoolean("acierto_exacto")
                )
            }
            val emArr = hObj.optJSONArray("evaluacion_metodos")
            val evalMetodos = if (emArr == null) emptyList() else (0 until emArr.length()).map { idx ->
                val m = emArr.getJSONObject(idx)
                EvaluacionMetodoV12(
                    metodo = m.optString("metodo"),
                    pctTop1 = m.optDouble("pct_top1"),
                    pctTop3 = m.optDouble("pct_top3"),
                    pctTop5 = m.optDouble("pct_top5"),
                    diffTop1 = m.optDouble("diff_vs_azar_top1"),
                    diffTop5 = m.optDouble("diff_vs_azar_top5"),
                    evaluacionesDigito = m.optInt("evaluaciones_digito")
                )
            }
            val hist = OracleHistoryReportV12(
                loteria = hObj.optString("loteria", nombre),
                cifrasReales = hObj.optInt("cifras_reales"),
                totalSugerencias = hObj.optInt("total_sugerencias"),
                aciertosExactos = hObj.optInt("aciertos_exactos"),
                pctExacto = hObj.optDouble("pct_exacto"),
                pctExactoAzar = hObj.optDouble("pct_exacto_azar"),
                pctPorPosicion = pPosMap,
                pctAzarPosicion = hObj.optDouble("pct_esperado_azar_posicion", 10.0),
                pctTop3Digito = hObj.optDouble("pct_top3_digito"),
                pctTop5Digito = hObj.optDouble("pct_top5_digito"),
                registrosRecientes = registros,
                evaluacionMetodos = evalMetodos
            )

            bundles[nombre] = LoteriaV12Bundle(
                nombre = nombre,
                validacion = validacion,
                aleatoriedad = aleat,
                frecuencias = freqs,
                monteCarlo = mc,
                patrones = patrones,
                recomendacion = rec,
                historialCausal = hist,
                tiempoEnsembleMs = lo.optDouble("tiempo_ensemble_ms", 0.0)
            )
        }

        return ReporteV12Completo(
            versionMotor = root.optString("version_motor", "12.0.0"),
            generadoUtc = root.optString("generado_utc"),
            totalSorteosReales = root.optInt("total_sorteos_reales"),
            tiempoTotalSeg = root.optDouble("tiempo_total_seg"),
            comparacionGlobal = compGlobal,
            loterias = bundles
        )
    }
}

/** Repositorio con caché local + actualización remota en vivo del reporte estadístico. */
class OracleRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("oracle_v12_prefs", Context.MODE_PRIVATE)
    private val cacheFile = File(context.filesDir, "oracle_report_cache.json")
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cache: ReporteV12Completo? = null

    @Volatile
    private var usaRemoto: Boolean = false

    fun obtenerOrigenEsRemoto(): Boolean = usaRemoto

    fun cargarReporte(): ReporteV12Completo? {
        cache?.let { return it }
        val local = runCatching {
            val raw = context.assets.open("oracle_v12_report.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            OracleV12Parser.parse(raw)
        }.getOrNull()
        val remotoCache = runCatching {
            if (!cacheFile.exists()) return@runCatching null
            OracleV12Parser.parse(cacheFile.readText(Charsets.UTF_8))
        }.getOrNull()
        val elegido = OracleV12CacheLogic.elegirMasReciente(local, remotoCache)
        usaRemoto = (elegido != null && elegido === remotoCache)
        cache = elegido
        return elegido
    }

    /** Descarga el reporte JSON más reciente desde GitHub y lo persiste localmente si es más nuevo. */
    suspend fun actualizarDesdeRemoto(url: String = ORACLE_REPORT_REMOTE_URL): Result<Pair<ReporteV12Completo, Boolean>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .header("Cache-Control", "no-cache")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body?.string() ?: error("Respuesta vacía")
                    val parsed = OracleV12Parser.parse(body)
                    if (parsed.loterias.size < 6 || parsed.totalSorteosReales <= 0) {
                        error("Reporte remoto incompleto")
                    }
                    val actual = cargarReporte()
                    val elegido = OracleV12CacheLogic.elegirMasReciente(actual, parsed) ?: parsed
                    val huboCambio = (actual == null || elegido === parsed && (
                        parsed.totalSorteosReales != actual.totalSorteosReales ||
                            parsed.generadoUtc != actual.generadoUtc
                        ))
                    if (elegido === parsed) {
                        cacheFile.writeText(body, Charsets.UTF_8)
                        cache = parsed
                        usaRemoto = true
                        prefs.edit().putString("last_remote_sync_utc", parsed.generadoUtc).apply()
                    }
                    Pair(elegido, huboCambio)
                }
            }
        }

    fun cargarPesos(): Map<String, Double> {
        val raw = prefs.getString("ensemble_weights", null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val map = linkedMapOf<String, Double>()
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                map[k] = o.optDouble(k, 1.0)
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun guardarPesos(pesos: Map<String, Double>) {
        val o = JSONObject()
        pesos.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString("ensemble_weights", o.toString()).apply()
    }

    fun cargarWatchlist(): List<WatchlistItemV12> {
        val raw = prefs.getString("watchlist_v12", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                WatchlistItemV12(o.optString("numero"), o.optString("loteria", "PROVINCIA"))
            }
        }.getOrDefault(emptyList())
    }

    fun guardarWatchlist(items: List<WatchlistItemV12>) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("numero", it.numero).put("loteria", it.loteria)) }
        prefs.edit().putString("watchlist_v12", arr.toString()).apply()
    }

    fun cargarNotas(): List<NotaPersonalV12> {
        val raw = prefs.getString("notas_v12", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                NotaPersonalV12(
                    id = o.optString("id"),
                    titulo = o.optString("titulo"),
                    cuerpo = o.optString("cuerpo"),
                    etiqueta = o.optString("etiqueta"),
                    fechaAr = o.optString("fechaAr")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun guardarNotas(notas: List<NotaPersonalV12>) {
        val arr = JSONArray()
        notas.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("titulo", it.titulo)
                    .put("cuerpo", it.cuerpo)
                    .put("etiqueta", it.etiqueta)
                    .put("fechaAr", it.fechaAr)
            )
        }
        prefs.edit().putString("notas_v12", arr.toString()).apply()
    }
}

/** Fachada estadística de análisis sobre el reporte offline del motor Python. */
class AnalysisRepository(private val oracleRepository: OracleRepository) {
    fun obtenerComparacionGlobal(): ComparisonReportV12? = oracleRepository.cargarReporte()?.comparacionGlobal
    fun obtenerBundleLoteria(loteria: String): LoteriaV12Bundle? =
        oracleRepository.cargarReporte()?.loterias?.get(loteria.uppercase(Locale.US))
}
