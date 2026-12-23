package com.quinielazero.app.core.calendar

import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.SorteoDomain
import com.quinielazero.app.core.model.TurnoSorteo
import com.quinielazero.app.core.model.horaOficial
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class CalendarDayStatus(
    val date: LocalDate,
    val isSunday: Boolean,
    val isHoliday: Boolean,
    val hasDraws: Boolean,
    val turnsProvincia: List<TurnoSorteo>,
    val turnsCiudad: List<TurnoSorteo>,
    val summaryLabel: String,
    val turnsByJur: Map<Jurisdiccion, List<TurnoSorteo>> = emptyMap()
)

class SorteoCalendarProvider(
    private val zoneId: ZoneId = ZoneId.of("America/Argentina/Buenos_Aires")
) {
    private val weekdayTurns: MutableMap<Jurisdiccion, List<TurnoSorteo>> = mutableMapOf(
        Jurisdiccion.PROVINCIA to TurnoSorteo.entries.toList(),
        Jurisdiccion.CIUDAD to TurnoSorteo.entries.toList(),
        Jurisdiccion.SANTA_FE to TurnoSorteo.entries.toList(),
        Jurisdiccion.CORDOBA to TurnoSorteo.entries.toList(),
        Jurisdiccion.MONTEVIDEO to listOf(TurnoSorteo.VESPERTINA, TurnoSorteo.NOCTURNA)
    )
    private val saturdayTurns: MutableMap<Jurisdiccion, List<TurnoSorteo>> = mutableMapOf(
        Jurisdiccion.PROVINCIA to TurnoSorteo.entries.toList(),
        Jurisdiccion.CIUDAD to TurnoSorteo.entries.toList(),
        Jurisdiccion.SANTA_FE to TurnoSorteo.entries.toList(),
        Jurisdiccion.CORDOBA to TurnoSorteo.entries.toList(),
        Jurisdiccion.MONTEVIDEO to listOf(TurnoSorteo.NOCTURNA)
    )

    @Volatile
    var holidayModeEnabled: Boolean = false
        private set

    @Volatile
    private var customHolidays: Set<LocalDate> = emptySet()

    fun nowArgentina(): ZonedDateTime = ZonedDateTime.now(zoneId)
    fun todayArgentina(): LocalDate = nowArgentina().toLocalDate()

    fun updateHolidayConfig(enabled: Boolean, holidayDatesIso: Set<String>) {
        holidayModeEnabled = enabled
        customHolidays = holidayDatesIso.mapNotNull {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }.toSet()
    }

    /**
     * Deduce dinámicamente desde el historial real cargado qué turnos se sortean
     * de lunes a viernes y cuáles los sábados, sin inventar horarios ni datos.
     */
    fun calibrateFromHistory(history: List<SorteoDomain>) {
        if (history.isEmpty()) return
        val jurCount = Jurisdiccion.entries.size
        val weekdayMask = IntArray(jurCount)
        val saturdayMask = IntArray(jurCount)
        val dayCache = HashMap<String, DayOfWeek>(4096)

        for (draw in history) {
            val iso = draw.fechaIso
            val dow = dayCache[iso] ?: runCatching { LocalDate.parse(iso).dayOfWeek }.getOrNull()?.also { dayCache[iso] = it } ?: continue
            val jIdx = draw.loteria.ordinal
            val bit = 1 shl draw.turno.ordinal
            when (dow) {
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY -> weekdayMask[jIdx] = weekdayMask[jIdx] or bit
                DayOfWeek.SATURDAY -> saturdayMask[jIdx] = saturdayMask[jIdx] or bit
                DayOfWeek.SUNDAY -> Unit // Nunca hay sorteos los domingos
            }
        }

        for (jur in Jurisdiccion.entries) {
            val jIdx = jur.ordinal
            val wm = weekdayMask[jIdx]
            val sm = saturdayMask[jIdx]
            if (wm != 0) {
                weekdayTurns[jur] = TurnoSorteo.entries.filter { (wm and (1 shl it.ordinal)) != 0 }
            }
            if (sm != 0) {
                saturdayTurns[jur] = TurnoSorteo.entries.filter { (sm and (1 shl it.ordinal)) != 0 }
            }
        }
    }

    fun isHoliday(date: LocalDate): Boolean = holidayModeEnabled || (date in customHolidays)

    fun getTurnsForDate(jurisdiccion: Jurisdiccion, date: LocalDate): List<TurnoSorteo> {
        if (date.dayOfWeek == DayOfWeek.SUNDAY || isHoliday(date)) return emptyList()
        return when (date.dayOfWeek) {
            DayOfWeek.SATURDAY -> saturdayTurns[jurisdiccion].orEmpty()
            else -> weekdayTurns[jurisdiccion].orEmpty()
        }
    }

    /**
     * Evita aceptar sorteos futuros o turnos del día que todavía no se jugaron
     * según el horario oficial de Argentina (margen de 5 minutos para publicación en vivo).
     */
    fun isTurnPublishedWindow(
        jurisdiccion: Jurisdiccion,
        date: LocalDate,
        turno: TurnoSorteo,
        now: ZonedDateTime = nowArgentina()
    ): Boolean {
        val today = now.toLocalDate()
        if (date.isAfter(today)) return false
        if (date.isBefore(today)) return true
        val horaTxt = jurisdiccion.horaOficial(turno)
        val horaOficial = runCatching { LocalTime.parse(horaTxt) }.getOrNull() ?: return true
        return !now.toLocalTime().isBefore(horaOficial.minusMinutes(5))
    }

    fun isTurnAllowed(jurisdiccion: Jurisdiccion, date: LocalDate, turno: TurnoSorteo): Boolean {
        if (date.dayOfWeek == DayOfWeek.SUNDAY) return false
        val allowed = when (date.dayOfWeek) {
            DayOfWeek.SATURDAY -> saturdayTurns[jurisdiccion].orEmpty()
            else -> weekdayTurns[jurisdiccion].orEmpty()
        }
        return turno in allowed
    }

    fun summaryLabelFor(jurisdiccion: Jurisdiccion, date: LocalDate = todayArgentina()): String {
        val isSun = date.dayOfWeek == DayOfWeek.SUNDAY
        val isHol = isHoliday(date)
        val turns = getTurnsForDate(jurisdiccion, date)
        return when {
            isSun -> "Domingo sin sorteos oficiales · Modo planificación semanal"
            isHol -> "Modo Feriado activo · Sin sorteos programados hoy"
            jurisdiccion == Jurisdiccion.MONTEVIDEO && date.dayOfWeek == DayOfWeek.SATURDAY -> {
                val tList = turns.joinToString(" · ") { "${it.label} ${jurisdiccion.horaOficial(it)}" }
                "Sábado · ${turns.size} sorteo ($tList)"
            }
            jurisdiccion == Jurisdiccion.MONTEVIDEO -> {
                val tList = turns.joinToString(" · ") { "${it.label} ${jurisdiccion.horaOficial(it)}" }
                "Lun–Vie · ${turns.size} sorteos ($tList)"
            }
            date.dayOfWeek == DayOfWeek.SATURDAY -> "Sábado · ${turns.size} sorteos diarios"
            else -> "Lun–Vie · ${turns.size} sorteos diarios"
        }
    }

    fun getDayStatus(date: LocalDate = todayArgentina()): CalendarDayStatus {
        val isSun = date.dayOfWeek == DayOfWeek.SUNDAY
        val isHol = isHoliday(date)
        val byJur = Jurisdiccion.entries.associateWith { getTurnsForDate(it, date) }
        val provTurns = byJur[Jurisdiccion.PROVINCIA].orEmpty()
        val ciuTurns = byJur[Jurisdiccion.CIUDAD].orEmpty()
        val mvTurns = byJur[Jurisdiccion.MONTEVIDEO].orEmpty()
        val hasDraws = !isSun && !isHol && byJur.values.any { it.isNotEmpty() }

        val label = when {
            isSun -> "Domingo sin sorteos oficiales · Modo planificación semanal"
            isHol -> "Modo Feriado activo · Sin sorteos programados hoy"
            date.dayOfWeek == DayOfWeek.SATURDAY ->
                "Sábado · 4 loterías AR (${provTurns.size} sorteos) · Montevideo (${mvTurns.size} sorteo)"
            else -> "Día hábil · 4 loterías AR (${provTurns.size} sorteos) · Montevideo (${mvTurns.size} sorteos)"
        }

        return CalendarDayStatus(
            date = date,
            isSunday = isSun,
            isHoliday = isHol,
            hasDraws = hasDraws,
            turnsProvincia = provTurns,
            turnsCiudad = ciuTurns,
            summaryLabel = label,
            turnsByJur = byJur
        )
    }
}
