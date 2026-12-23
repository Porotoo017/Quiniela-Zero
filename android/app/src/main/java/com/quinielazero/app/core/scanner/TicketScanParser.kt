package com.quinielazero.app.core.scanner

import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.SorteoDomain
import com.quinielazero.app.core.model.TurnoSorteo
import com.quinielazero.app.core.model.turnosOficiales
import com.quinielazero.app.core.plus.PlusSorteo
import java.text.Normalizer
import java.time.LocalDate

data class ScannedTicketResult(
    val loteria: Jurisdiccion? = null,
    val esQuinielaPlus: Boolean = false,
    val fechaIso: String? = null,
    val turno: TurnoSorteo? = null,
    val numerosCandidatos: List<String> = emptyList(),
    val alcanceSugerido: Int? = null,
    val codigoBarras: String = "",
    val textoCrudo: String = ""
)

data class TicketHitDetail(
    val numeroJugado: String,
    val posicionPremio: Int, // 1..20 (1 = Cabeza)
    val extractoMatch: String
)

data class PlusTicketCheckSummary(
    val sorteoEncontrado: Boolean,
    val tiene4Cifras: Boolean = false,
    val cabezaReal: String = "--",
    val aciertosPlus: List<String> = emptyList(),
    val aciertosSuper: List<String> = emptyList(),
    val aciertosChance: List<String> = emptyList(),
    val mejorCantidad: Int = 0,
    val mejorModalidad: String = "Quiniela Plus",
    val premioTexto: String = "Sin extracto cargado"
)

data class TicketCheckSummary(
    val sorteoEncontrado: Boolean,
    val alcance: Int,
    val aciertos: List<TicketHitDetail> = emptyList(),
    val cabezaReal: String = ""
)

/**
 * Parser puro (sin dependencias Android) para interpretar el texto OCR y el código de barras
 * de boletas físicas de las 5 loterías (Provincia, Ciudad, Santa Fe, Córdoba, Montevideo)
 * y Quiniela Plus.
 */
object TicketScanParser {

    private val DATE_DMY4 = Regex("""\b(\d{2})[/\-.](\d{2})[/\-.](20\d{2})\b""")
    private val DATE_DMY2 = Regex("""\b(\d{2})[/\-.](\d{2})[/\-.](\d{2})\b""")
    private val DATE_ISO = Regex("""\b(20\d{2})-(\d{2})-(\d{2})\b""")
    private val TIME_RE = Regex("""\b\d{1,2}:\d{2}(:\d{2})?\b""")
    private val MONEY_RE = Regex("""\$\s*[\d.,]+""")
    private val LONG_CODE_RE = Regex("""\b\d{5,}\b""")
    private val NUM_2_4 = Regex("""\b(\d{2,4})\b""")

    private val IGNORE_LINE_KEYWORDS = listOf(
        "AGENCIA", "AGENCY", "CUIT", "TEL", "TELEFONO", "DIRECCION", "AV.", "CALLE",
        "HORA", "EMISION", "TICKET", "BOLETA", "COMPROBANTE", "SORTEO N", "TERMINAL",
        "CAJERO", "OPERADOR", "TOTAL", "IMPORTE", "APUESTA $", "VALOR", "PREMIO",
        "CONTROL", "VALIDO", "HASTA", "CADUCA", "SERIE", "NRO"
    )

    private fun normalizarAscii(raw: String): String {
        val norm = Normalizer.normalize(raw, Normalizer.Form.NFD)
        return norm.replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "").uppercase()
    }

    fun parseDateIso(text: String): String? {
        DATE_ISO.find(text)?.let { m ->
            val iso = m.value
            if (esFechaValida(iso)) return iso
        }
        DATE_DMY4.find(text)?.let { m ->
            val (d, mo, y) = m.destructured
            val iso = "$y-$mo-$d"
            if (esFechaValida(iso)) return iso
        }
        DATE_DMY2.find(text)?.let { m ->
            val (d, mo, y) = m.destructured
            val year = y.toIntOrNull() ?: return@let
            if (year in 20..35) {
                val iso = "20$y-$mo-$d"
                if (esFechaValida(iso)) return iso
            }
        }
        return null
    }

    private fun esFechaValida(iso: String): Boolean =
        runCatching { LocalDate.parse(iso) }.isSuccess

    /** Convierte una fecha escrita como DD/MM/AAAA o ISO a formato ISO yyyy-MM-dd. */
    fun parseFechaUsuarioAIso(input: String): String? = parseDateIso(input.trim())

    fun detectarQuinielaPlus(upperAscii: String): Boolean =
        "QUINIELA PLUS" in upperAscii ||
            Regex("""\bQ\.?\s*PLUS\b""").containsMatchIn(upperAscii) ||
            Regex("""\bPLUS\b""").containsMatchIn(upperAscii)

    fun detectarLoteria(upperAscii: String, esPlus: Boolean): Jurisdiccion? {
        if (esPlus) return Jurisdiccion.PROVINCIA
        return when {
            "MONTEVIDEO" in upperAscii || "URUGUAY" in upperAscii || "TMB" in upperAscii -> Jurisdiccion.MONTEVIDEO
            "SANTA FE" in upperAscii || "SANTAFE" in upperAscii -> Jurisdiccion.SANTA_FE
            "CORDOBA" in upperAscii -> Jurisdiccion.CORDOBA
            "PROVINCIA" in upperAscii || "IPLYC" in upperAscii || "BUENOS AIRES" in upperAscii || "GBA" in upperAscii -> Jurisdiccion.PROVINCIA
            "CIUDAD" in upperAscii || "LOTBA" in upperAscii || "NACIONAL" in upperAscii || "CABA" in upperAscii -> Jurisdiccion.CIUDAD
            else -> null
        }
    }

    fun detectarTurno(upperAscii: String, loteria: Jurisdiccion?, esPlus: Boolean): TurnoSorteo? {
        if (esPlus) return TurnoSorteo.NOCTURNA
        val detected = when {
            "LA PREVIA" in upperAscii || "PREVIA" in upperAscii -> TurnoSorteo.LA_PREVIA
            "PRIMERA" in upperAscii || "EL PRIMERO" in upperAscii -> TurnoSorteo.PRIMERA
            "MATUTINA" in upperAscii || "MATU" in upperAscii -> TurnoSorteo.MATUTINA
            "VESPERTINA" in upperAscii || "VESP" in upperAscii -> TurnoSorteo.VESPERTINA
            "NOCTURNA" in upperAscii || "NOCT" in upperAscii -> TurnoSorteo.NOCTURNA
            else -> null
        }
        if (detected != null && loteria == Jurisdiccion.MONTEVIDEO && detected !in loteria.turnosOficiales()) {
            return null
        }
        return detected
    }

    fun detectarAlcance(upperAscii: String): Int? = when {
        Regex("""\bA\s*LOS\s*20\b|\bALCANCE\s*:?\s*20\b""").containsMatchIn(upperAscii) -> 20
        Regex("""\bA\s*LOS\s*10\b|\bALCANCE\s*:?\s*10\b""").containsMatchIn(upperAscii) -> 10
        Regex("""\bA\s*LOS\s*5\b|\bALCANCE\s*:?\s*5\b""").containsMatchIn(upperAscii) -> 5
        Regex("""\bCABEZA\b|\bA\s*LA\s*1\b|\bA\s*LA\s*CABEZA\b""").containsMatchIn(upperAscii) -> 1
        else -> null
    }

    fun parseTicketText(
        rawText: String,
        barcode: String = "",
        preferPlus: Boolean = false
    ): ScannedTicketResult {
        val cleanText = rawText.trim()
        val upper = normalizarAscii(cleanText)
        val esPlus = preferPlus || detectarQuinielaPlus(upper)
        val loteria = detectarLoteria(upper, esPlus)
        val fechaIso = parseDateIso(cleanText)
        val turno = detectarTurno(upper, loteria, esPlus)
        val alcance = if (esPlus) 20 else detectarAlcance(upper)

        val candidates = mutableListOf<String>()
        val lines = cleanText.lines()
        for (line in lines) {
            val lineUp = normalizarAscii(line).trim()
            if (lineUp.isEmpty()) continue
            if (IGNORE_LINE_KEYWORDS.any { kw -> kw in lineUp }) continue
            // Ignora montos, fechas, horas y códigos largos antes de extraer números jugados
            val stripped = line
                .replace(MONEY_RE, " ")
                .replace(DATE_ISO) { m -> if (esFechaValida(m.value)) " " else m.value }
                .replace(DATE_DMY4) { m -> if (parseDateIso(m.value) != null) " " else m.value }
                .replace(DATE_DMY2) { m ->
                    // Solo borrar fechas reales con barra '/' para no comer tiras de Quiniela Plus tipo 05-14-21
                    if ('/' in m.value && parseDateIso(m.value) != null) " " else m.value
                }
                .replace(TIME_RE, " ")
                .replace(LONG_CODE_RE, " ")
            for (m in NUM_2_4.findAll(stripped)) {
                val token = m.groupValues[1]
                if (token == "2020" || token == "2021" || token == "2022" || token == "2023" ||
                    token == "2024" || token == "2025" || token == "2026" || token == "2027"
                ) {
                    continue
                }
                if (esPlus) {
                    if (token.length == 2) candidates.add(token)
                } else if (loteria == Jurisdiccion.MONTEVIDEO) {
                    val trimmed = if (token.length == 4 && token.startsWith("0")) token.substring(1) else token
                    if (trimmed.length in 2..3) candidates.add(trimmed)
                } else {
                    candidates.add(token)
                }
            }
        }

        val dedup = candidates.distinct()
        val finalNums = if (esPlus) dedup.take(8) else dedup.take(20)
        return ScannedTicketResult(
            loteria = loteria,
            esQuinielaPlus = esPlus,
            fechaIso = fechaIso,
            turno = turno,
            numerosCandidatos = finalNums,
            alcanceSugerido = alcance,
            codigoBarras = barcode.trim(),
            textoCrudo = cleanText
        )
    }

    /** Verifica coincidencias por terminación exacta dentro del alcance (1, 5, 10 o 20 premios). */
    fun evaluarBoletaEnExtracto(
        numerosJugados: List<String>,
        alcance: Int,
        sorteo: SorteoDomain?
    ): TicketCheckSummary {
        val safeAlcance = alcance.coerceIn(1, 20)
        if (sorteo == null || sorteo.numeros.isEmpty()) {
            return TicketCheckSummary(sorteoEncontrado = false, alcance = safeAlcance)
        }
        val premios = sorteo.numeros.take(safeAlcance)
        val hits = mutableListOf<TicketHitDetail>()
        for (raw in numerosJugados) {
            val clean = raw.trim().filter(Char::isDigit)
            if (clean.length !in 1..4) continue
            premios.forEachIndexed { idx, ex ->
                val exClean = ex.trim().filter(Char::isDigit).padStart(4, '0')
                val matched = if (sorteo.loteria == Jurisdiccion.MONTEVIDEO) {
                    val mv3 = exClean.takeLast(3)
                    mv3.endsWith(clean) || exClean.endsWith(clean)
                } else {
                    exClean.endsWith(clean)
                }
                if (matched) {
                    val shown = if (sorteo.loteria == Jurisdiccion.MONTEVIDEO) exClean.takeLast(3) else exClean
                    hits.add(TicketHitDetail(numeroJugado = clean, posicionPremio = idx + 1, extractoMatch = shown))
                }
            }
        }
        val cabeza = sorteo.cabeza.let { c ->
            if (sorteo.loteria == Jurisdiccion.MONTEVIDEO) c.padStart(4, '0').takeLast(3) else c.padStart(4, '0')
        }
        return TicketCheckSummary(
            sorteoEncontrado = true,
            alcance = safeAlcance,
            aciertos = hits,
            cabezaReal = cabeza
        )
    }

    /** Verifica cuántas de las 8 decenas de Quiniela Plus coinciden con Nocturna Provincia. */
    fun evaluarPlusEnExtracto(
        numeros8: List<String>,
        sorteo: PlusSorteo?
    ): Pair<Boolean, List<String>> {
        if (sorteo == null) return false to emptyList()
        val setSorteo = sorteo.numerosPlus.map { it.padStart(2, '0').takeLast(2) }.toSet()
        val aciertos = numeros8
            .map { it.trim().filter(Char::isDigit).padStart(2, '0').takeLast(2) }
            .distinct()
            .filter { it in setSorteo }
        return true to aciertos
    }

    /** Verifica una boleta de Quiniela Plus en las 3 modalidades (Plus, Súper Plus y Chance Plus) + Cabeza. */
    fun evaluarPlusCompleto(
        numeros8: List<String>,
        sorteo: PlusSorteo?
    ): PlusTicketCheckSummary {
        if (sorteo == null || sorteo.numerosPlus.isEmpty()) {
            return PlusTicketCheckSummary(sorteoEncontrado = false)
        }
        val clean = numeros8
            .map { it.trim().filter(Char::isDigit) }
            .filter { it.isNotEmpty() }
            .map { it.padStart(2, '0').takeLast(2) }
            .distinct()
        val plusSet = sorteo.numerosPlus.map { it.trim().filter(Char::isDigit).padStart(2, '0').takeLast(2) }.toSet()
        val hitsPlus = clean.filter { it in plusSet }
        val norm4 = sorteo.numerosCompletos4
            .map { it.trim().filter(Char::isDigit) }
            .filter { it.length >= 4 }
            .map { it.takeLast(4) }
        val has4 = norm4.size >= 8
        val hitsSuper = if (has4) {
            val sSet = norm4.map { it.take(2) }.toSet()
            clean.filter { it in sSet }
        } else emptyList()
        val hitsChance = if (has4) {
            val cSet = norm4.map { it.substring(1, 3) }.toSet()
            clean.filter { it in cSet }
        } else emptyList()

        val ranked = listOf(
            "Quiniela Plus" to hitsPlus.size,
            "Súper Plus" to hitsSuper.size,
            "Chance Plus" to hitsChance.size
        ).maxBy { it.second }

        val premioTxt = when (ranked.second) {
            8 -> "Pozo Mayor (8 aciertos · ${ranked.first})"
            7 -> "2° Premio (7 aciertos · ${ranked.first})"
            6 -> "3° Premio (6 aciertos · ${ranked.first})"
            5 -> "Premio / Recupero (5 aciertos · ${ranked.first})"
            4 -> "Sin premio oficial · 4 aciertos en ${ranked.first}"
            else -> "Sin premio oficial (${ranked.second}/8 en ${ranked.first})"
        }
        val cab = sorteo.numerosPlus.firstOrNull()?.padStart(2, '0')?.takeLast(2) ?: "--"
        return PlusTicketCheckSummary(
            sorteoEncontrado = true,
            tiene4Cifras = has4,
            cabezaReal = cab,
            aciertosPlus = hitsPlus,
            aciertosSuper = hitsSuper,
            aciertosChance = hitsChance,
            mejorCantidad = ranked.second,
            mejorModalidad = ranked.first,
            premioTexto = premioTxt
        )
    }
}
