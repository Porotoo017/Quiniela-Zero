package com.quinielazero.app.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FECHA_AR_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val FECHA_AR_CORTA_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

/**
 * Formatea una fecha ISO (yyyy-MM-dd) al formato argentino DD/MM/AAAA (ej: 21/12/2026).
 * Si el texto ya está en otro formato o es "--", lo devuelve sin romper.
 */
fun formatFechaAr(raw: String): String {
    val clean = raw.trim().substringBefore("T").substringBefore(" ")
    if (clean.length < 8) return raw
    return runCatching { LocalDate.parse(clean).format(FECHA_AR_FORMATTER) }
        .getOrElse {
            if (clean.length >= 10 && clean[4] == '-' && clean[7] == '-') {
                "${clean.substring(8, 10)}/${clean.substring(5, 7)}/${clean.substring(0, 4)}"
            } else {
                raw
            }
        }
}

/** Formatea una fecha ISO (yyyy-MM-dd) a formato corto DD/MM (ej: 21/12). */
fun formatFechaCortaAr(raw: String): String {
    val clean = raw.trim().substringBefore("T").substringBefore(" ")
    if (clean.length < 8) return raw
    return runCatching { LocalDate.parse(clean).format(FECHA_AR_CORTA_FORMATTER) }
        .getOrElse {
            if (clean.length >= 10 && clean[4] == '-' && clean[7] == '-') {
                "${clean.substring(8, 10)}/${clean.substring(5, 7)}"
            } else {
                raw
            }
        }
}

fun LocalDate.toFechaAr(): String = this.format(FECHA_AR_FORMATTER)

/**
 * Normaliza un extracto de Montevideo (Uruguay, 3 cifras oficiales 000..999) cuando una fuente
 * secundaria antepone un único dígito de millar constante a los 20 premios.
 */
fun normalizeMontevideoNumbers(nums: List<String>): List<String> {
    if (nums.size != 20) return nums
    val padded = nums.map { it.trim().padStart(4, '0') }
    if (!padded.all { it.length == 4 && it.all(Char::isDigit) }) return nums
    val prefs = padded.mapTo(HashSet()) { it[0] }
    return if (prefs.size == 1 && !prefs.contains('0')) {
        padded.map { "0" + it.substring(1) }
    } else {
        padded
    }
}

enum class Jurisdiccion(val label: String, val dbValue: String) {
    PROVINCIA("Provincia", "PROVINCIA"),
    CIUDAD("Ciudad", "CIUDAD"),
    SANTA_FE("Santa Fe", "SANTA FE"),
    CORDOBA("Córdoba", "CORDOBA"),
    MONTEVIDEO("Montevideo", "MONTEVIDEO");

    companion object {
        fun fromString(raw: String): Jurisdiccion {
            val up = raw.uppercase().trim()
            return when {
                "SANTA" in up -> SANTA_FE
                "CORD" in up || "CÓRD" in up -> CORDOBA
                "MONTE" in up || "URUG" in up -> MONTEVIDEO
                "CIUD" in up || "NACION" in up || "LOTBA" in up -> CIUDAD
                else -> PROVINCIA
            }
        }
    }
}

enum class TurnoSorteo(val dbValue: String, val label: String, val horaAprox: String, val orden: Int) {
    LA_PREVIA("LA PREVIA", "La Previa", "10:15", 0),
    PRIMERA("PRIMERA", "Primera", "12:00", 1),
    MATUTINA("MATUTINA", "Matutina", "15:00", 2),
    VESPERTINA("VESPERTINA", "Vespertina", "18:00", 3),
    NOCTURNA("NOCTURNA", "Nocturna", "21:00", 4);

    companion object {
        fun normalizar(raw: String): TurnoSorteo? {
            val up = raw.uppercase().trim()
            return when {
                "PREVIA" in up || up == "PREV" -> LA_PREVIA
                "PRIM" in up -> PRIMERA
                "MAT" in up -> MATUTINA
                "VESP" in up -> VESPERTINA
                "NOCT" in up -> NOCTURNA
                else -> null
            }
        }
    }
}

enum class EstadoVerificacion(val dbValue: String, val label: String) {
    VERIFICADO("VERIFICADO", "Verificado"),
    NO_VERIFICADO("NO VERIFICADO", "No verificado"),
    PENDIENTE("PENDIENTE", "Pendiente"),
    HISTORIAL("HISTORIAL", "Histórico");

    companion object {
        fun fromString(raw: String): EstadoVerificacion = when (raw.uppercase().trim()) {
            "VERIFICADO" -> VERIFICADO
            "NO VERIFICADO" -> NO_VERIFICADO
            "PENDIENTE" -> PENDIENTE
            else -> HISTORIAL
        }
    }
}

enum class VentanaAnalisis(val label: String, val dias: Int?) {
    DIAS_30("30 días", 30),
    DIAS_60("60 días", 60),
    DIAS_90("90 días", 90),
    TODO("Todo", null)
}

enum class EstrategiaSeleccion(val label: String, val resumen: String) {
    SOLO_CABEZA("Solo Cabeza", "Foco 100% en el 1° premio"),
    EQUILIBRADO("Equilibrado", "Pulso reciente + atraso suave"),
    EN_RACHA("En racha", "Prioriza salidas recientes"),
    ATRASADOS("Atrasados", "Mayor tiempo sin salir"),
    COBERTURA_APROX("Cobertura ±1", "Máxima separación en el tablero")
}

data class CabezaCheckItem(
    val fechaIso: String,
    val turnoLabel: String,
    val cabezaReal: String,
    val pronostico: List<String>,
    val acertoCabeza: Boolean
)

enum class ThemeMode(val label: String) {
    AUTO("Automático"),
    DARK("Oscuro"),
    LIGHT("Claro")
}

data class SorteoDomain(
    val id: Long = 0,
    val loteria: Jurisdiccion,
    val fechaIso: String,
    val turno: TurnoSorteo,
    val numeros: List<String>,
    val estado: EstadoVerificacion,
    val fuentePrimaria: String = "",
    val fuenteSecundaria: String = "",
    val nroSorteo: String = ""
) {
    val cabeza: String get() = numeros.firstOrNull() ?: "----"
    val cabezaDosCifras: String get() = cabeza.takeLast(2)
}

data class CandidatoEstadistico(
    val numero: String,
    val score: Double,
    val puntajeCuantitativo: Int, // 0..100
    val frecuenciaPct: Double,
    val margenErrorPct: Double,
    val zScoreFrecuencia: Double,
    val zScoreAtraso: Double,
    val markovLift: Double,
    val ewmaMomentum: Double,
    val tasaSupervivenciaPct: Double,
    val apariciones: Int,
    val atrasoSorteos: Int,
    val rachaCaliente: Boolean,
    val cruceCoincidente: Boolean,
    val confianza: String,
    val significado: String,
    val resumen: String
)

data class PuntoEvolucion(
    val etiquetaPeriodo: String,
    val frecuenciaPct: Double,
    val conteo: Int
)

data class NumeroConStats(
    val significado: NumeroSignificado,
    val apariciones: Int,
    val atrasoSorteos: Int,
    val ultimaFecha: String,
    val enTopMotor: Boolean
)

data class ResultadoEstadistico(
    val jurisdiccion: Jurisdiccion,
    val ventana: VentanaAnalisis,
    val totalSorteos: Int,
    val esDiaDeSorteo: Boolean,
    val esDomingo: Boolean,
    val esFeriado: Boolean,
    val tituloModo: String,
    val subtituloCalendario: String,
    val candidatos: List<CandidatoEstadistico>,
    val evolucionTop: List<PuntoEvolucion>,
    val numerosCalientes: List<CandidatoEstadistico>,
    val numerosFrios: List<CandidatoEstadistico>,
    val efectividadWalkForwardPct: Double,
    val entropiaShannonBits: Double,
    val chiCuadradoTerminaciones: Double,
    val ultimoActualizado: String,
    val turnoFiltro: TurnoSorteo? = null,
    val estrategia: EstrategiaSeleccion = EstrategiaSeleccion.EQUILIBRADO,
    val terminacionesUnicas: Int = 0,
    val decenasUnicas: Int = 0,
    val coberturaAprox: Int = 0,
    val efectividadCabezaPct: Double = 0.0,
    val azarTeoricoEn20Pct: Double = 64.2,
    val azarTeoricoCabezaPct: Double = 5.0,
    val cabezaAciertos: Int = 0,
    val cabezaEvaluados: Int = 0,
    val ultimosCabeza: List<CabezaCheckItem> = emptyList()
)

data class BoletaJugada(
    val id: String,
    val fechaIso: String,
    val jurisdiccion: Jurisdiccion,
    val turno: TurnoSorteo,
    val numeros: List<String>,
    val montoArs: Double,
    val aciertos: List<String> = emptyList(),
    val controlado: Boolean = false,
    val codigoBarras: String = ""
)

data class PlusEvaluacion(
    val numeros8: List<String>,
    val esValida: Boolean,
    val motivo: String,
    val costoArs: Double,
    val aciertosPlus: Int = 0,
    val aciertosSuperPlus: Int = 0,
    val aciertosChancePlus: Int = 0,
    val premioTier: String = "Sin controlar"
)

data class FuenteSaludInfo(
    val nombre: String,
    val jurisdiccion: String,
    val estado: String,
    val httpStatus: Int,
    val latenciaMs: Int,
    val detalle: String,
    val checkedAt: String
)

data class ConfiguracionApp(
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val holidayMode: Boolean = false,
    val holidayDates: Set<String> = emptySet(),
    val morningHour: Int = 9,
    val morningMinute: Int = 0,
    val nightHour: Int = 23,
    val nightMinute: Int = 0,
    val mutedDays: Set<Int> = emptySet(),
    val dailyLimitArs: Double = 5000.0,
    val weeklyLimitArs: Double = 20000.0,
    val avoidImmediateRepeat: Boolean = false,
    val topCount: Int = 3,
    val includeCrossJurisdiction: Boolean = true,
    val turnoFiltro: TurnoSorteo? = null,
    val estrategia: EstrategiaSeleccion = EstrategiaSeleccion.SOLO_CABEZA,
    val oraclePoolSize: Int = 3
)

/**
 * Turnos oficiales reales por lotería:
 * - Montevideo (DNLQ Uruguay): Lun–Vie 2 sorteos (Vespertina 15:00 y Nocturna 21:00);
 *   Sábado 1 sorteo (Nocturna 21:00); Domingo 0 sorteos. (11/semana)
 * - Provincia, Ciudad, Santa Fe y Córdoba: Lun–Sáb 5 sorteos diarios; Domingo 0. (30/semana)
 */
fun Jurisdiccion.turnosOficiales(dayOfWeek: DayOfWeek? = null): List<TurnoSorteo> {
    if (dayOfWeek == DayOfWeek.SUNDAY) return emptyList()
    return when (this) {
        Jurisdiccion.MONTEVIDEO -> if (dayOfWeek == DayOfWeek.SATURDAY) {
            listOf(TurnoSorteo.NOCTURNA)
        } else {
            listOf(TurnoSorteo.VESPERTINA, TurnoSorteo.NOCTURNA)
        }
        else -> TurnoSorteo.entries.toList()
    }
}

/** Horario oficial aproximado en hora Argentina (ART / UYT) según lotería y turno. */
fun Jurisdiccion.horaOficial(turno: TurnoSorteo): String = when (this) {
    Jurisdiccion.MONTEVIDEO -> when (turno) {
        TurnoSorteo.VESPERTINA -> "15:00"
        TurnoSorteo.NOCTURNA -> "21:00"
        else -> turno.horaAprox
    }
    else -> turno.horaAprox
}

/** Cantidad oficial de sorteos semanales (sin feriados). */
fun Jurisdiccion.sorteosPorSemana(): Int = when (this) {
    Jurisdiccion.MONTEVIDEO -> 11
    else -> 30
}
