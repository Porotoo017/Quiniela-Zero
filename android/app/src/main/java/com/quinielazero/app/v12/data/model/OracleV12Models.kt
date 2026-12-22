package com.quinielazero.app.v12.data.model

/** Score normalizado [0, 1] y ranking de un método individual del Oracle Engine. */
data class MetodoScoreV12(
    val nombre: String,
    val descripcion: String,
    val pesoNormalizado: Double,
    val scores: List<Double>, // índice 0..9
    val ranking: List<Int>
)

/** Resultado del ensemble ponderado para una lotería y posición real. */
data class EnsembleResultV12(
    val loteria: String,
    val posicion: Int,
    val etiquetaPosicion: String,
    val cifrasReales: Int,
    val scoresFinales: List<Double>, // índice 0..9 en [0, 1]
    val ranking: List<Int>,
    val agreementTop3: List<Double>, // índice 0..9 en [0, 1]
    val confianzaPorDigito: List<String>, // "Alta" / "Media" / "Baja"
    val metodosRespaldo: List<List<String>>,
    val detalleMetodos: List<MetodoScoreV12>
)

data class NumeroSugeridoV12(
    val digito: Int,
    val score100: Double,
    val agreement: Double,
    val confianza: String,
    val metodosRespaldo: List<String>
)

data class CombinacionSugeridaV12(
    val numero: String,
    val score100: Double,
    val agreementMedio: Double,
    val confianza: String,
    val metodosRespaldo: List<String>
)

data class OracleRecommendationV12(
    val loteria: String,
    val cifrasReales: Int,
    val totalSorteos: Int,
    val fechaUltimoSorteoIso: String,
    val posiciones: List<EnsembleResultV12>,
    val combinaciones: List<CombinacionSugeridaV12>,
    val pares: List<CombinacionSugeridaV12>,
    val trios: List<CombinacionSugeridaV12>
)

data class RegistroEvalV12(
    val fechaIso: String,
    val sugerido: String,
    val real: String,
    val coincidenciasPosicion: List<Boolean>,
    val aciertoExacto: Boolean
)

data class EvaluacionMetodoV12(
    val metodo: String,
    val pctTop1: Double,
    val pctTop3: Double,
    val pctTop5: Double,
    val diffTop1: Double,
    val diffTop5: Double,
    val evaluacionesDigito: Int
)

data class OracleHistoryReportV12(
    val loteria: String,
    val cifrasReales: Int,
    val totalSugerencias: Int,
    val aciertosExactos: Int,
    val pctExacto: Double,
    val pctExactoAzar: Double,
    val pctPorPosicion: Map<String, Double>,
    val pctAzarPosicion: Double,
    val pctTop3Digito: Double,
    val pctTop5Digito: Double,
    val registrosRecientes: List<RegistroEvalV12>,
    val evaluacionMetodos: List<EvaluacionMetodoV12>
)

data class PosRandomnessV12(
    val etiqueta: String,
    val chi2: Double,
    val pValor: Double,
    val rachasZ: Double,
    val rachasP: Double,
    val entropiaBits: Double,
    val ksStat: Double,
    val ksP: Double
)

data class RandomnessReportV12(
    val cifrasReales: Int,
    val totalSorteos: Int,
    val chi2Global: Double,
    val chi2GlobalP: Double,
    val entropiaMediaBits: Double,
    val paresP: Double,
    val triosP: Double?,
    val posiciones: List<PosRandomnessV12>
)

data class FilaFrecuenciaV12(
    val digito: Int,
    val observado: Int,
    val esperado: Double,
    val proporcion: Double,
    val icInferior: Double,
    val icSuperior: Double,
    val pValor: Double,
    val significativo05: Boolean
)

data class FrequencyReportV12(
    val etiquetaPosicion: String,
    val totalSorteos: Int,
    val chi2P: Double,
    val coberturaIc95: Double,
    val filas: List<FilaFrecuenciaV12>
)

data class MonteCarloPosV12(
    val etiqueta: String,
    val reales: List<Double>,
    val simuladas: List<Double>,
    val tvd: Double,
    val kl: Double,
    val ksP: Double,
    val dentroBanda95: Int
)

data class MonteCarloReportV12(
    val nSimulaciones: Int,
    val tvdMedia: Double,
    val ksPMin: Double,
    val consistenteAzar95: Boolean,
    val posiciones: List<MonteCarloPosV12>
)

data class ItemConteoV12(val valor: String, val conteo: Int, val frecuencia: Double)

data class AtrasoV12(val digito: Int, val actual: Int, val maximo: Int, val apariciones: Int)

data class PatternReportV12(
    val cifrasReales: Int,
    val proporcionPares: Double,
    val paridadP: Double,
    val sumaMediaObs: Double,
    val sumaMediaEsp: Double,
    val terminacionesTop: List<ItemConteoV12>,
    val triosTop: List<ItemConteoV12>,
    val atrasosPorPosicion: Map<String, List<AtrasoV12>>
)

data class ComparacionPosV12(
    val etiqueta: String,
    val cantidadLoterias: Int,
    val chi2: Double,
    val gl: Int,
    val pValor: Double,
    val homogeneas: Boolean
)

data class ComparisonReportV12(
    val loterias: List<String>,
    val posiciones: List<ComparacionPosV12>
)

data class ValidacionV12(
    val loteria: String,
    val totalFilas: Int,
    val cifrasReales: Int,
    val fechaInicioAr: String,
    val fechaFinAr: String,
    val duplicados: Int,
    val domingos: Int,
    val esValido: Boolean
)

data class LoteriaV12Bundle(
    val nombre: String,
    val validacion: ValidacionV12,
    val aleatoriedad: RandomnessReportV12,
    val frecuencias: List<FrequencyReportV12>,
    val monteCarlo: MonteCarloReportV12,
    val patrones: PatternReportV12,
    val recomendacion: OracleRecommendationV12,
    val historialCausal: OracleHistoryReportV12,
    val tiempoEnsembleMs: Double
)

data class ReporteV12Completo(
    val versionMotor: String,
    val generadoUtc: String,
    val totalSorteosReales: Int,
    val tiempoTotalSeg: Double,
    val comparacionGlobal: ComparisonReportV12,
    val loterias: Map<String, LoteriaV12Bundle>
)

data class WatchlistItemV12(
    val numero: String,
    val loteria: String
)

data class NotaPersonalV12(
    val id: String,
    val titulo: String,
    val cuerpo: String,
    val etiqueta: String,
    val fechaAr: String
)

data class ResultadoEVV12(
    val cifras: Int,
    val alcance: Int,
    val probabilidad: Double,
    val valorEsperado: Double,
    val valorEsperadoRelativo: Double,
    val valorEquilibrio: Double
)
