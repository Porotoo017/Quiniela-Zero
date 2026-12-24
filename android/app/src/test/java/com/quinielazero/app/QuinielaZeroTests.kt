package com.quinielazero.app

import com.quinielazero.app.core.analytics.CalendarPerformanceEngine
import com.quinielazero.app.core.analytics.OracleCrossEngine
import com.quinielazero.app.core.analytics.StatisticalEngine
import com.quinielazero.app.core.calendar.SorteoCalendarProvider
import com.quinielazero.app.core.model.BoletaJugada
import com.quinielazero.app.core.model.EstadoVerificacion
import com.quinielazero.app.core.model.EstrategiaSeleccion
import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.QuinielaMeanings
import com.quinielazero.app.core.model.SorteoDomain
import com.quinielazero.app.core.model.TurnoSorteo
import com.quinielazero.app.core.model.VentanaAnalisis
import com.quinielazero.app.core.model.formatFechaAr
import com.quinielazero.app.core.model.formatFechaCortaAr
import com.quinielazero.app.core.model.horaOficial
import com.quinielazero.app.core.model.normalizeMontevideoNumbers
import com.quinielazero.app.core.model.sorteosPorSemana
import com.quinielazero.app.core.model.turnosOficiales
import com.quinielazero.app.core.network.DataParsers
import com.quinielazero.app.core.network.DataSourcesManager
import com.quinielazero.app.core.network.ParsedDrawCandidate
import com.quinielazero.app.core.plus.EstadoJugada
import com.quinielazero.app.core.plus.ModalidadPlus
import com.quinielazero.app.core.plus.PlusCsvImportResult
import com.quinielazero.app.core.plus.PlusEstrategia
import com.quinielazero.app.core.plus.PlusJugada
import com.quinielazero.app.core.plus.PlusPesosMotor
import com.quinielazero.app.core.plus.PlusReglasPremios
import com.quinielazero.app.core.plus.PlusSorteo
import com.quinielazero.app.core.plus.QuinielaPlusAnalyticsEngine
import com.quinielazero.app.core.plus.QuinielaPlusCsvParser
import com.quinielazero.app.core.plus.QuinielaPlusEngine
import com.quinielazero.app.core.plus.VentanaPlus
import com.quinielazero.app.data.local.FuenteSaludDao
import com.quinielazero.app.data.local.FuenteSaludEntity
import com.quinielazero.app.data.local.SorteoDao
import com.quinielazero.app.data.local.SorteoEntity
import com.quinielazero.app.notifications.NotificationContentBuilder
import com.quinielazero.app.notifications.NotificationScheduler
import com.quinielazero.app.v12.data.repository.OracleV12Parser
import com.quinielazero.app.core.scanner.TicketScanParser
import com.quinielazero.app.v12.data.repository.OracleV12CacheLogic
import com.quinielazero.app.v12.data.repository.OracleV12Math
import com.quinielazero.app.v12.data.model.MetodoScoreV12
import com.quinielazero.app.v12.data.model.EnsembleResultV12
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class QuinielaZeroTests {

    private fun sample20(base: Int = 1000): List<String> =
        (0 until 20).map { (base + it).toString().padStart(4, '0') }

    @Test
    fun parsers_gba_ciudad_vivitusuerte_and_malformed() {
        val gbaHtml = buildString {
            append("""<div class="sorteo"><h3>La Previa</h3><span class="fechaSorteo">24/11/2026</span><span class="nSorteo">41200</span><div class="bolillas">""")
            sample20(300).forEachIndexed { idx, num ->
                append("""<div><span>${(idx + 1).toString().padStart(2, '0')}</span><span>$num</span></div>""")
            }
            append("""</div></div>""")
        }
        val parsedGba = DataParsers.parseGbaHtml(gbaHtml)
        assertEquals(1, parsedGba.size)
        assertEquals("2026-11-24", parsedGba[0].fechaIso)
        assertEquals(TurnoSorteo.LA_PREVIA, parsedGba[0].turno)
        assertEquals(20, parsedGba[0].numeros.size)

        val ciudadJs = """window.RESULTADOS_DATA = [{"sorteo":53211,"fecha":"24\/11\/2026","modalidad":"NOCT","jurisdicciones":{"51":{"numeros":[${
            (1..20).joinToString(",") { """{"pos":"${it.toString().padStart(2, '0')}","val":"${(5000 + it)}"}""" }
        }]},"53":{"numeros":[${
            (1..20).joinToString(",") { """{"pos":"${it.toString().padStart(2, '0')}","val":"${(6000 + it)}"}""" }
        }]}}}];window.POZO_ULTIMO_SORTEO = 0;"""
        val parsedCiudad = DataParsers.parseCiudadResultadosJs(ciudadJs)
        assertEquals(2, parsedCiudad.size)
        assertEquals(setOf(Jurisdiccion.CIUDAD, Jurisdiccion.PROVINCIA), parsedCiudad.map { it.loteria }.toSet())

        val viviHtml = buildString {
            append("""<div id="seccionPizarra" data-fecha-default="2026-11-24"><div class="card"><div class="card-header">Vespertina</div><table data-pizarra-momento="4">""")
            sample20(7000).forEachIndexed { i, n ->
                append("""<tr><td class="caja-slot">${i + 1}.</td><td class="caja-resultado">$n</td></tr>""")
            }
            append("""</table></div></div>""")
        }
        val parsedVivi = DataParsers.parseVivitusuerteHtml(viviHtml, Jurisdiccion.CIUDAD)
        assertEquals(1, parsedVivi.size)
        assertEquals("2026-11-24", parsedVivi[0].fechaIso)
        assertEquals(TurnoSorteo.VESPERTINA, parsedVivi[0].turno)

        assertTrue(DataParsers.parseGbaHtml("<html><div>corrupto</div></html>").isEmpty())
    }

    @Test
    fun calendar_deduces_saturday_from_history_and_blocks_sunday_and_holidays() {
        val cal = SorteoCalendarProvider()
        val nums = sample20(1100)
        // Historia donde los sábados sólo hubo La Previa y Matutina
        val history = listOf(
            SorteoDomain(1, Jurisdiccion.PROVINCIA, "2026-11-20", TurnoSorteo.LA_PREVIA, nums, EstadoVerificacion.HISTORIAL),
            SorteoDomain(2, Jurisdiccion.PROVINCIA, "2026-11-20", TurnoSorteo.NOCTURNA, nums, EstadoVerificacion.HISTORIAL),
            SorteoDomain(3, Jurisdiccion.PROVINCIA, "2026-11-21", TurnoSorteo.LA_PREVIA, nums, EstadoVerificacion.HISTORIAL),
            SorteoDomain(4, Jurisdiccion.PROVINCIA, "2026-11-21", TurnoSorteo.MATUTINA, nums, EstadoVerificacion.HISTORIAL)
        )
        cal.calibrateFromHistory(history)

        // Domingo 2026-11-22 -> 0 sorteos
        val sunday = LocalDate.of(2026, 11, 22)
        assertFalse(cal.getDayStatus(sunday).hasDraws)
        assertTrue(cal.getTurnsForDate(Jurisdiccion.PROVINCIA, sunday).isEmpty())

        // Sábado 2026-11-21 -> dedujo exactamente 2 turnos
        val saturday = LocalDate.of(2026, 11, 21)
        assertEquals(listOf(TurnoSorteo.LA_PREVIA, TurnoSorteo.MATUTINA), cal.getTurnsForDate(Jurisdiccion.PROVINCIA, saturday))

        // Modo feriado activo
        cal.updateHolidayConfig(true, emptySet())
        assertFalse(cal.getDayStatus(LocalDate.of(2026, 11, 23)).hasDraws)
    }

    @Test
    fun statistical_engine_computes_confidence_margin_and_sunday_mode() = runBlocking {
        val cal = SorteoCalendarProvider()
        val draws = (1..25).map { d ->
            val date = LocalDate.of(2026, 10, 25).plusDays(d.toLong())
            val safeDate = if (date.dayOfWeek.value == 7) date.plusDays(1) else date
            SorteoDomain(
                id = d.toLong(),
                loteria = Jurisdiccion.PROVINCIA,
                fechaIso = safeDate.toString(),
                turno = TurnoSorteo.NOCTURNA,
                numeros = sample20(1000 + d),
                estado = EstadoVerificacion.VERIFICADO
            )
        }
        val engine = StatisticalEngine(cal)
        val sundayRes = engine.analyze(
            allDraws = draws,
            jurisdiccion = Jurisdiccion.PROVINCIA,
            ventana = VentanaAnalisis.DIAS_90,
            topCount = 5,
            referenceDate = LocalDate.of(2026, 11, 22)
        )
        assertTrue(sundayRes.esDomingo)
        assertFalse(sundayRes.esDiaDeSorteo)
        assertEquals("Sugerencia de jugadas para la semana", sundayRes.tituloModo)
        assertEquals(5, sundayRes.candidatos.size)
        val first = sundayRes.candidatos.first()
        assertTrue(first.margenErrorPct > 0.0)
        assertTrue(
            first.resumen.startsWith("En racha") ||
                first.resumen.startsWith("Atrasado") ||
                first.resumen.startsWith("Equilibrado")
        )
        assertTrue(sundayRes.candidatos.map { it.numero.last() }.toSet().size >= 4)
    }

    @Test
    fun quiniela_plus_validation_and_hits() {
        val invalid = QuinielaPlusEngine.validarCombinacion(listOf("01", "01", "02"))
        assertFalse(invalid.esValida)

        val picked = listOf("00", "01", "02", "03", "04", "05", "06", "07")
        val draw = SorteoDomain(1, Jurisdiccion.PROVINCIA, "2026-11-24", TurnoSorteo.NOCTURNA, sample20(1000), EstadoVerificacion.VERIFICADO)
        val eval = QuinielaPlusEngine.controlarContraNocturnaProvincia(picked, draw, 1000.0)
        assertTrue(eval.esValida)
        assertEquals(8, eval.aciertosPlus)
        assertEquals("Pozo Mayor (8 aciertos)", eval.premioTier)
    }

    @Test
    fun cross_validation_and_notifications_integration() {
        val cal = SorteoCalendarProvider()
        val mgr = DataSourcesManager(FakeSorteoDao(), FakeHealthDao(), cal)
        val a = sample20(2000)
        val b = sample20(4000)

        val res = mgr.crossValidate(
            listOf(
                ParsedDrawCandidate(Jurisdiccion.PROVINCIA, "2026-11-24", TurnoSorteo.MATUTINA, a, "loteria.gba.gov.ar"),
                ParsedDrawCandidate(Jurisdiccion.PROVINCIA, "2026-11-24", TurnoSorteo.MATUTINA, a, "vivitusuerte.com"),
                ParsedDrawCandidate(Jurisdiccion.CIUDAD, "2026-11-24", TurnoSorteo.MATUTINA, a, "loteriadelaciudad"),
                ParsedDrawCandidate(Jurisdiccion.CIUDAD, "2026-11-24", TurnoSorteo.VESPERTINA, a, "loteriadelaciudad"),
                ParsedDrawCandidate(Jurisdiccion.CIUDAD, "2026-11-24", TurnoSorteo.VESPERTINA, b, "vivitusuerte.com"),
                // Domingo rechazado
                ParsedDrawCandidate(Jurisdiccion.PROVINCIA, "2026-11-22", TurnoSorteo.NOCTURNA, a, "loteria.gba.gov.ar")
            )
        )
        val map = res.associateBy { it.loteria to it.turno }
        assertEquals(EstadoVerificacion.VERIFICADO, map[Jurisdiccion.PROVINCIA to TurnoSorteo.MATUTINA]?.estado)
        assertEquals(EstadoVerificacion.NO_VERIFICADO, map[Jurisdiccion.CIUDAD to TurnoSorteo.MATUTINA]?.estado)
        assertEquals(EstadoVerificacion.PENDIENTE, map[Jurisdiccion.CIUDAD to TurnoSorteo.VESPERTINA]?.estado)
        assertFalse(map.containsKey(Jurisdiccion.PROVINCIA to TurnoSorteo.NOCTURNA))

        // Notificaciones ART 09:00 y 23:00
        val art = ZoneId.of("America/Argentina/Buenos_Aires")
        val now = ZonedDateTime.of(2026, 11, 24, 10, 0, 0, 0, art)
        val nextMorning = NotificationScheduler.computeNextTriggerMillis(9, 0, now)
        assertTrue(nextMorning > now.toInstant().toEpochMilli())

        val (sunTitle, sunBody) = NotificationContentBuilder.buildMorningContent(
            LocalDate.of(2026, 11, 22), cal, listOf("14", "32"), listOf("07", "88")
        )
        assertTrue(sunTitle.contains("Domingo"))
        assertTrue(sunBody.contains("NO hay sorteos"))

        val (_, nightSunBody) = NotificationContentBuilder.buildNightContent(
            LocalDate.of(2026, 11, 22),
            emptyList(),
            listOf(BoletaJugada("1", "2026-11-20", Jurisdiccion.PROVINCIA, TurnoSorteo.NOCTURNA, listOf("14"), 500.0)),
            listOf("14")
        )
        assertTrue(nightSunBody.contains("Hoy domingo no hubo sorteos"))
    }


    @Test
    fun meanings_table_complete_and_quantitative_metrics_populated() = runBlocking {
        assertEquals(100, QuinielaMeanings.todos.size)
        assertEquals("El Muerto que habla", QuinielaMeanings.buscarPorNumero("48")?.significado)
        assertEquals("Los Huevos", QuinielaMeanings.buscarPorNumero("00")?.significado)
        assertEquals("Los Hermanos", QuinielaMeanings.buscarPorNumero("99")?.significado)

        val cal = SorteoCalendarProvider()
        val draws = (1..35).map { d ->
            val date = LocalDate.of(2026, 10, 10).plusDays(d.toLong())
            val safeDate = if (date.dayOfWeek.value == 7) date.plusDays(1) else date
            SorteoDomain(
                id = d.toLong(),
                loteria = Jurisdiccion.PROVINCIA,
                fechaIso = safeDate.toString(),
                turno = TurnoSorteo.NOCTURNA,
                numeros = sample20(1000 + d),
                estado = EstadoVerificacion.VERIFICADO
            )
        }
        val res = StatisticalEngine(cal).analyze(draws, Jurisdiccion.PROVINCIA, VentanaAnalisis.DIAS_90, topCount = 5)
        assertTrue(res.entropiaShannonBits > 0.0)
        assertTrue(res.candidatos.first().puntajeCuantitativo in 1..99)
        assertTrue(res.candidatos.first().markovLift > 0.0)
        assertTrue(res.candidatos.first().significado.isNotEmpty())
        assertTrue(res.numerosCalientes.isNotEmpty())
        assertTrue(res.numerosFrios.isNotEmpty())
    }

    @Test
    fun quiniela_plus_csv_parser_auto_asset_flexible_and_mapping() {
        val assetCsv = buildString {
            appendLine("fecha,juego,turno," + (1..20).joinToString(",") { "n$it" })
            appendLine("2026-11-24,PROVINCIA,NOCTURNA," + sample20(1000).joinToString(","))
            appendLine("2026-11-24,PROVINCIA,MATUTINA," + sample20(2000).joinToString(","))
            appendLine("2026-11-23,PROVINCIA,NOCTURNA," + sample20(1100).joinToString(","))
        }
        val parsed = QuinielaPlusCsvParser.parseAssetCsv(assetCsv, "provincia_completo.csv")
        assertEquals(2, parsed.size)
        assertEquals("2026-11-24", parsed.first().fechaIso)
        assertEquals(20, parsed.first().numerosPlus.size)
        assertEquals(20, parsed.first().numerosCompletos4.size)
        assertEquals("00", parsed.first().numerosPlus.first())

        assertEquals("2026-11-24", QuinielaPlusCsvParser.normalizeDateIso("24/11/2026"))
        assertEquals("2026-11-24", QuinielaPlusCsvParser.normalizeDateIso("24-11-2026"))

        val ambiguousCsv = "colA;colB\n24/11/2026;01 02 03 04 05 06 07 08 09 10 11 12 13 14 15 16 17 18 19 20"
        val flex = QuinielaPlusCsvParser.parseFlexibleImport(ambiguousCsv, "custom.txt")
        assertTrue(flex is PlusCsvImportResult.NeedsMapping)
        val mapping = (flex as PlusCsvImportResult.NeedsMapping).suggestion
        val resolved = QuinielaPlusCsvParser.parseWithMapping(
            rawText = mapping.rawContent,
            fileName = mapping.fileName,
            delimiter = mapping.delimiter,
            hasHeader = mapping.hasHeader,
            dateCol = 0,
            numberCols = emptyList(),
            packedCol = 1
        )
        assertTrue(resolved is PlusCsvImportResult.Success)
        assertEquals(1, (resolved as PlusCsvImportResult.Success).sorteos.size)
    }

    @Test
    fun quiniela_plus_control_jugadas_evaluation_and_summary() {
        val sorteo = PlusSorteo(
            fechaIso = "2026-11-24",
            numerosPlus = (0 until 20).map { it.toString().padStart(2, '0') },
            numerosCompletos4 = sample20(1000)
        )
        val reglas = PlusReglasPremios()

        val ganadora = QuinielaPlusEngine.evaluarJugada(
            PlusJugada("1", "2026-11-24", listOf("00", "01", "02", "03", "04", "55", "66", "77"), ModalidadPlus.QUINIELA_PLUS, 1000.0),
            sorteo,
            reglas
        )
        assertEquals(EstadoJugada.GANO, ganadora.estado)
        assertEquals(5, ganadora.aciertosExactos.size)
        assertTrue(ganadora.premioGanado >= 3000.0)

        val pendiente = QuinielaPlusEngine.evaluarJugada(
            PlusJugada("2", "2026-11-25", listOf("00", "01", "02", "03", "04", "05", "06", "07"), ModalidadPlus.QUINIELA_PLUS, 1000.0),
            null,
            reglas
        )
        assertEquals(EstadoJugada.PENDIENTE, pendiente.estado)

        val perdedora = QuinielaPlusEngine.evaluarJugada(
            PlusJugada("3", "2026-11-24", listOf("40", "41", "42", "43", "44", "45", "46", "47"), ModalidadPlus.QUINIELA_PLUS, 500.0),
            sorteo,
            reglas.copy(habilitarParcialAproximacion = false, habilitarParcialTerminacion = false)
        )
        assertEquals(EstadoJugada.NO_GANO, perdedora.estado)

        val resumen = QuinielaPlusEngine.calcularResumenJugadas(listOf(ganadora, pendiente, perdedora))
        assertEquals(3, resumen.totalJugadas)
        assertEquals(2, resumen.jugadasResueltas)
        assertEquals(1, resumen.jugadasGanadoras)
        assertEquals(1, resumen.jugadasPendientes)
        assertEquals(50.0, resumen.porcentajeAcierto, 0.01)
    }

    @Test
    fun quiniela_plus_analytics_engine_deterministic_and_empty() {
        val emptyRes = QuinielaPlusAnalyticsEngine.analyze(emptyList())
        assertFalse(emptyRes.tieneDatos)
        assertTrue(emptyRes.combinacionesSugeridas.isEmpty())
        assertTrue(emptyRes.mensajeSinDatos.isNotBlank())

        val uniqueDates = generateSequence(LocalDate.of(2026, 9, 1)) { it.plusDays(1) }
            .filter { it.dayOfWeek.value != 7 }
            .take(36)
            .toList()
        val draws = uniqueDates.mapIndexed { d, safeDate ->
            val base = ((d + 1) * 3) % 80
            val nums2 = (0 until 20).map { k -> ((base + k) % 100).toString().padStart(2, '0') }
            PlusSorteo(
                fechaIso = safeDate.toString(),
                numerosPlus = nums2,
                origen = "Test"
            )
        }
        val r1 = QuinielaPlusAnalyticsEngine.analyze(draws, VentanaPlus.TOTAL, PlusPesosMotor(), topCombinaciones = 4)
        val r2 = QuinielaPlusAnalyticsEngine.analyze(draws, VentanaPlus.TOTAL, PlusPesosMotor(), topCombinaciones = 4)

        assertTrue(r1.tieneDatos)
        assertEquals(36, r1.totalSorteosAnalizados)
        assertEquals(100, r1.rankingCandidatos.size)
        assertEquals(4, r1.combinacionesSugeridas.size)
        assertEquals(8, r1.combinacionesSugeridas.first().numeros.size)
        assertTrue(r1.patrones.paresFrecuentes.isNotEmpty())
        assertTrue(r1.patrones.terminaciones.size == 10)
        assertTrue(r1.patrones.distribucionDecenas.size == 10)
        assertTrue(r1.tendenciasDiaSemana.isNotEmpty())
        assertTrue(r1.estacionalidadMensual.isNotEmpty())
        // Determinismo absoluto: dos ejecuciones producen exactamente el mismo ranking y combinaciones
        assertEquals(r1.combinacionesSugeridas, r2.combinacionesSugeridas)
        assertEquals(r1.rankingCandidatos.take(10).map { it.numero }, r2.rankingCandidatos.take(10).map { it.numero })
        assertTrue(r1.calientes.isNotEmpty())
        assertTrue(r1.frios.isNotEmpty())
    }

    @Test
    fun statistical_engine_window_fallback_and_fast_large_dataset() = runBlocking {
        val cal = SorteoCalendarProvider()
        val dates = generateSequence(LocalDate.of(2025, 1, 2)) { it.plusDays(1) }
            .filter { it.dayOfWeek.value != 7 }
            .take(400)
            .toList()
        val draws = ArrayList<SorteoDomain>(2000)
        var idSeq = 1L
        for ((dIdx, dt) in dates.withIndex()) {
            for (t in TurnoSorteo.entries) {
                draws.add(
                    SorteoDomain(
                        id = idSeq++,
                        loteria = Jurisdiccion.PROVINCIA,
                        fechaIso = dt.toString(),
                        turno = t,
                        numeros = sample20(1000 + dIdx * 7 + t.orden),
                        estado = EstadoVerificacion.HISTORIAL
                    )
                )
            }
        }
        // Incluso con referenceDate 120 días posterior al último sorteo, TODAS las ventanas devuelven calientes, fríos y sugeridos
        val futureRef = dates.last().plusDays(120)
        val t0 = System.currentTimeMillis()
        for (win in VentanaAnalisis.entries) {
            val res = StatisticalEngine(cal).analyze(
                allDraws = draws,
                jurisdiccion = Jurisdiccion.PROVINCIA,
                ventana = win,
                topCount = 5,
                referenceDate = futureRef
            )
            assertTrue("Faltan candidatos en $win", res.candidatos.size == 5)
            assertTrue("Faltan calientes en $win", res.numerosCalientes.size == 5)
            assertTrue("Faltan fríos en $win", res.numerosFrios.size == 5)
        }
        val elapsedMs = System.currentTimeMillis() - t0
        assertTrue("Motor estadístico demasiado lento (${elapsedMs}ms)", elapsedMs < 4000L)

        // Verificar también rendimiento de QuinielaPlusAnalyticsEngine sobre 450 sorteos
        val plusDraws = generateSequence(LocalDate.of(2025, 1, 2)) { it.plusDays(1) }
            .filter { it.dayOfWeek.value != 7 }
            .take(450)
            .mapIndexed { idx, dt ->
                PlusSorteo(
                    fechaIso = dt.toString(),
                    numerosPlus = (0 until 20).map { k -> ((idx * 5 + k * 3) % 100).toString().padStart(2, '0') },
                    origen = "Bench"
                )
            }.toList()
        val tp0 = System.currentTimeMillis()
        val plusRes = QuinielaPlusAnalyticsEngine.analyze(plusDraws, VentanaPlus.TOTAL)
        val tpElapsed = System.currentTimeMillis() - tp0
        assertTrue(plusRes.tieneDatos)
        assertTrue(plusRes.calientes.isNotEmpty())
        assertTrue(plusRes.frios.isNotEmpty())
        assertTrue(plusRes.combinacionesSugeridas.isNotEmpty())
        assertTrue("Motor Plus demasiado lento (${tpElapsed}ms)", tpElapsed < 3000L)
    }
    @Test
    fun snapshot_json_preserves_verified_status_for_provincia_ciudad_and_plus() {
        val numsJson = sample20(4321).joinToString(",") { "\"$it\"" }
        val raw = """{"sorteos_recientes":[{"loteria":"PROVINCIA","fecha":"2026-11-28","turno":"NOCTURNA","numeros":[$numsJson],"estado":"VERIFICADO","fuente_primaria":"loteriadelaciudad_api","fuente_secundaria":"vivitusuerte.com","nro_sorteo":"12345"}]}"""
        val parsed = com.quinielazero.app.core.network.DataParsers.parseSnapshotJson(raw)
        assertEquals(2, parsed.size)
        val cal = SorteoCalendarProvider()
        val mgr = DataSourcesManager(FakeSorteoDao(), FakeHealthDao(), cal)
        val consolidated = mgr.crossValidate(parsed)
        assertEquals(1, consolidated.size)
        assertEquals(EstadoVerificacion.VERIFICADO, consolidated[0].estado)
        assertEquals("2026-11-28", consolidated[0].fechaIso)
        assertEquals(TurnoSorteo.NOCTURNA, consolidated[0].turno)
    }

    @Test
    fun v5_coverage_optimizer_and_plus_audit_and_turno_filter() = runBlocking {
        // 1. Auditoría detecta choque ±1 y optimizador lo corrige a 8/8 term y 24/100 zonas
        val colliding = listOf("41", "42", "11", "21", "55", "56", "78", "90")
        val badAudit = QuinielaPlusEngine.auditarBoleta(colliding)
        assertFalse(badAudit.esOptima)
        assertTrue(badAudit.paresCercanos.isNotEmpty())
        assertTrue(badAudit.coberturaAprox < 24)

        val fixed = QuinielaPlusEngine.optimizarBoleta(colliding, emptyList())
        assertEquals(8, fixed.size)
        val goodAudit = QuinielaPlusEngine.auditarBoleta(fixed)
        assertTrue(goodAudit.esOptima)
        assertEquals(8, goodAudit.terminacionesUnicas)
        assertEquals(24, goodAudit.coberturaAprox)

        // 2. StatisticalEngine soporta filtro por turno y estrategia con métricas de cobertura
        val cal = SorteoCalendarProvider()
        val draws = (1..35).map { d ->
            val dt = LocalDate.of(2026, 10, 1).plusDays(d.toLong())
            val safe = if (dt.dayOfWeek.value == 7) dt.plusDays(1) else dt
            SorteoDomain(
                id = d.toLong(),
                loteria = Jurisdiccion.PROVINCIA,
                fechaIso = safe.toString(),
                turno = TurnoSorteo.NOCTURNA,
                numeros = sample20(1200 + d * 13),
                estado = EstadoVerificacion.VERIFICADO
            )
        }
        val res = StatisticalEngine(cal).analyze(
            allDraws = draws,
            jurisdiccion = Jurisdiccion.PROVINCIA,
            ventana = VentanaAnalisis.TODO,
            topCount = 5,
            turnoFiltro = TurnoSorteo.NOCTURNA,
            estrategia = EstrategiaSeleccion.COBERTURA_APROX,
            referenceDate = LocalDate.of(2026, 12, 1)
        )
        assertEquals(5, res.candidatos.size)
        assertEquals(15, res.coberturaAprox)
        assertEquals(5, res.terminacionesUnicas)
        assertEquals(5, res.decenasUnicas)
        assertEquals(TurnoSorteo.NOCTURNA, res.turnoFiltro)

        // 3. QuinielaPlusAnalyticsEngine devuelve backtest real y combos con cobertura óptima 24/100
        val plusDraws = (1..65).map { d ->
            val dt = LocalDate.of(2026, 9, 1).plusDays(d.toLong())
            val nums2 = (0 until 20).map { k -> ((d * 7 + k * 5) % 100).toString().padStart(2, '0') }
            PlusSorteo(fechaIso = dt.toString(), numerosPlus = nums2, origen = "TestV5")
        }
        val pa = QuinielaPlusAnalyticsEngine.analyze(
            allDrawsDesc = plusDraws.reversed(),
            ventana = VentanaPlus.TOTAL,
            estrategia = PlusEstrategia.COBERTURA_MAX
        )
        assertTrue(pa.backtest.sorteosEvaluados > 0)
        assertTrue(pa.combinacionesSugeridas.isNotEmpty())
        assertEquals(24, pa.combinacionesSugeridas.first().coberturaAprox)
        assertEquals(8, pa.combinacionesSugeridas.first().terminacionesUnicas)
    }


    @Test
    fun v6_cabeza_only_log_and_plus_wheel_and_3mod() = runBlocking {
        // 1. Modo SOLO_CABEZA genera registro real sorteo-por-sorteo de 1° premio
        val cal = SorteoCalendarProvider()
        val draws = (1..40).map { d ->
            val dt = LocalDate.of(2026, 9, 1).plusDays(d.toLong())
            val safe = if (dt.dayOfWeek.value == 7) dt.plusDays(1) else dt
            SorteoDomain(
                id = d.toLong(),
                loteria = Jurisdiccion.PROVINCIA,
                fechaIso = safe.toString(),
                turno = TurnoSorteo.NOCTURNA,
                numeros = sample20(1500 + d * 17),
                estado = EstadoVerificacion.VERIFICADO
            )
        }
        val res = StatisticalEngine(cal).analyze(
            allDraws = draws,
            jurisdiccion = Jurisdiccion.PROVINCIA,
            ventana = VentanaAnalisis.TODO,
            topCount = 5,
            estrategia = EstrategiaSeleccion.SOLO_CABEZA,
            referenceDate = LocalDate.of(2026, 12, 1)
        )
        assertTrue(res.cabezaEvaluados > 0)
        assertTrue(res.ultimosCabeza.isNotEmpty())
        assertEquals(EstrategiaSeleccion.SOLO_CABEZA, res.estrategia)

        // 2. Quiniela Plus genera sistemas de 3 y 4 boletas SIN repetir números + backtest 3 modalidades
        val plusDraws = (1..90).map { d ->
            val dt = LocalDate.of(2026, 8, 1).plusDays(d.toLong())
            val nums4 = (0 until 20).map { k -> ((d * 137 + k * 53) % 10000).toString().padStart(4, '0') }
            PlusSorteo(
                fechaIso = dt.toString(),
                numerosPlus = nums4.map { it.takeLast(2) },
                numerosCompletos4 = nums4,
                origen = "TestV6"
            )
        }
        val pa = QuinielaPlusAnalyticsEngine.analyze(
            allDrawsDesc = plusDraws.reversed(),
            ventana = VentanaPlus.TOTAL,
            estrategia = PlusEstrategia.EQUILIBRADA
        )
        assertTrue(pa.backtest.tiene4Digitos)
        assertEquals(5, pa.backtest.distribucionAciertos.size)
        assertTrue(pa.backtest.ultimosVerificados.isNotEmpty())
        assertEquals(5, pa.sistemasRueda.size)
        val expectedCounts = listOf(3, 4, 5, 6, 8)
        expectedCounts.forEachIndexed { idx, nb ->
            val w = pa.sistemasRueda[idx]
            assertEquals(nb, w.cantidadBoletas)
            assertEquals(nb * 8, w.numerosUnicos)
            assertEquals(nb * 8, w.boletas.flatten().distinct().size)
        }
    }

    @Test
    fun v7_oracle_cross_engine_methods_and_backtest() {
        // Verify mirror/invert/jaladores exact math for 01
        assertEquals(10, OracleCrossEngine.invertAmbo(1))
        assertEquals(56, OracleCrossEngine.mirrorAmbo(1))
        assertEquals(listOf(26, 51, 76), OracleCrossEngine.jaladoresFamily(1))

        val date = LocalDate.of(2026, 12, 19)
        val cruceta = OracleCrossEngine.buildCruceta(date, 1, 5)
        assertEquals(5, cruceta.pares.distinct().size)
        val piramide = OracleCrossEngine.buildPiramide(date, 1, 5)
        assertEquals(6, piramide.filas.size)
        assertEquals(1, piramide.filas.last().size)
        assertEquals(5, piramide.pares.distinct().size)

        // Build deterministic Ciudad + Provincia draw history
        val draws = ArrayList<SorteoDomain>()
        val start = LocalDate.of(2026, 1, 1)
        val turnos = listOf(TurnoSorteo.LA_PREVIA, TurnoSorteo.PRIMERA, TurnoSorteo.MATUTINA, TurnoSorteo.VESPERTINA, TurnoSorteo.NOCTURNA)
        var seed = 17
        for (day in 0 until 20) {
            val f = start.plusDays(day.toLong()).toString()
            for (t in turnos) {
                seed = (seed * 37 + 13) % 100
                val c1 = "%02d".format(seed)
                seed = (seed * 29 + 7) % 100
                val c2 = "%02d".format(seed)
                draws.add(
                    SorteoDomain(
                        loteria = Jurisdiccion.CIUDAD,
                        fechaIso = f,
                        turno = t,
                        numeros = List(20) { idx -> if (idx == 0) "12$c1" else "%04d".format((idx * 101 + seed) % 10000) },
                        estado = EstadoVerificacion.VERIFICADO
                    )
                )
                draws.add(
                    SorteoDomain(
                        loteria = Jurisdiccion.PROVINCIA,
                        fechaIso = f,
                        turno = t,
                        numeros = List(20) { idx -> if (idx == 0) "34$c2" else "%04d".format((idx * 113 + seed) % 10000) },
                        estado = EstadoVerificacion.VERIFICADO
                    )
                )
            }
        }

        val report = OracleCrossEngine.analyze(draws, Jurisdiccion.CIUDAD, LocalDate.of(2026, 12, 20))
        assertTrue(report != null)
        report!!
        assertEquals(5, report.consensoPicks.distinct().size)
        assertTrue(report.picksPorMetodo.size >= 8)
        report.picksPorMetodo.forEach { mp ->
            assertEquals(5, mp.numeros.distinct().size)
            assertTrue(mp.numeros.all { it.toInt() in 0..99 })
        }
        assertTrue(report.backtest.size >= 8)
        assertTrue(report.backtest.all { it.evaluados > 0 && it.cabPorSemana60 >= 0.0 })
        assertTrue(report.cruceOpuesta != null)
        assertTrue(report.seguidoresUltimaCabeza.isNotEmpty())
    }

    @Test
    fun v8_oracle_maestro_hedge_pool_sizes_and_bias_diagnostics() {
        val draws = ArrayList<SorteoDomain>()
        val start = LocalDate.of(2026, 1, 1)
        val turnos = listOf(TurnoSorteo.LA_PREVIA, TurnoSorteo.PRIMERA, TurnoSorteo.MATUTINA, TurnoSorteo.VESPERTINA, TurnoSorteo.NOCTURNA)
        var seed = 23
        for (day in 0 until 25) {
            val f = start.plusDays(day.toLong()).toString()
            for (t in turnos) {
                seed = (seed * 37 + 11) % 100
                val c1 = "%02d".format(seed)
                seed = (seed * 29 + 19) % 100
                val c2 = "%02d".format(seed)
                draws.add(
                    SorteoDomain(
                        loteria = Jurisdiccion.CIUDAD,
                        fechaIso = f,
                        turno = t,
                        numeros = List(20) { idx -> if (idx == 0) "12$c1" else "%04d".format((idx * 103 + seed) % 10000) },
                        estado = EstadoVerificacion.VERIFICADO
                    )
                )
                draws.add(
                    SorteoDomain(
                        loteria = Jurisdiccion.PROVINCIA,
                        fechaIso = f,
                        turno = t,
                        numeros = List(20) { idx -> if (idx == 0) "34$c2" else "%04d".format((idx * 109 + seed) % 10000) },
                        estado = EstadoVerificacion.VERIFICADO
                    )
                )
            }
        }

        for (k in listOf(5, 8, 10)) {
            val rep = OracleCrossEngine.analyze(draws, Jurisdiccion.CIUDAD, LocalDate.of(2026, 12, 20), poolSize = k)
            assertTrue(rep != null)
            rep!!
            assertEquals(k, rep.poolSize)
            assertEquals(k, rep.consensoPicks.distinct().size)
            assertTrue(rep.picksPorMetodo.size >= 13)
            assertTrue(rep.pesosAdaptativos.isNotEmpty())
            assertTrue(rep.ultimos15.size == 15)
            assertTrue(rep.dualSummary != null)
            assertEquals(k, rep.dualSummary!!.poolSize)
            assertTrue(rep.diagnosticoSesgo.pValueCabeza in 0.0..1.0)
            assertTrue(rep.diagnosticoSesgo.pValueDecena in 0.0..1.0)
            assertTrue(rep.diagnosticoSesgo.pValueUnidad in 0.0..1.0)
        }
    }

    @Test
    fun v9_oracle_evolutivo_fixed_share_and_softmax_sgd() {
        val draws = ArrayList<SorteoDomain>()
        val start = LocalDate.of(2026, 1, 1)
        val turnos = listOf(TurnoSorteo.LA_PREVIA, TurnoSorteo.PRIMERA, TurnoSorteo.MATUTINA, TurnoSorteo.VESPERTINA, TurnoSorteo.NOCTURNA)
        var seed = 31
        for (day in 0 until 28) {
            val f = start.plusDays(day.toLong()).toString()
            for (t in turnos) {
                seed = (seed * 41 + 17) % 100
                val c1 = "%02d".format(seed)
                seed = (seed * 23 + 13) % 100
                val c2 = "%02d".format(seed)
                draws.add(
                    SorteoDomain(
                        loteria = Jurisdiccion.CIUDAD,
                        fechaIso = f,
                        turno = t,
                        numeros = List(20) { idx -> if (idx == 0) "12$c1" else "%04d".format((idx * 107 + seed) % 10000) },
                        estado = EstadoVerificacion.VERIFICADO
                    )
                )
                draws.add(
                    SorteoDomain(
                        loteria = Jurisdiccion.PROVINCIA,
                        fechaIso = f,
                        turno = t,
                        numeros = List(20) { idx -> if (idx == 0) "34$c2" else "%04d".format((idx * 111 + seed) % 10000) },
                        estado = EstadoVerificacion.VERIFICADO
                    )
                )
            }
        }
        val rep5 = OracleCrossEngine.analyze(draws, Jurisdiccion.CIUDAD, LocalDate.of(2026, 12, 21), poolSize = 5)!!
        val rep10 = OracleCrossEngine.analyze(draws, Jurisdiccion.PROVINCIA, LocalDate.of(2026, 12, 21), poolSize = 10)!!
        assertEquals(17, rep5.picksPorMetodo.size)
        assertEquals(17, rep5.backtest.size)
        assertEquals(5, rep5.consensoPicks.distinct().size)
        assertEquals(10, rep10.consensoPicks.distinct().size)
        assertTrue(rep5.pesosAdaptativos.size == 5)
        assertTrue(rep5.pesosSoftmaxSgd.size == 5)
        assertTrue(rep5.dualSummary != null)
        assertTrue(rep5.dualSummary!!.pctSemanas6Plus in 0.0..100.0)
        assertTrue(rep5.ultimos15.size == 15)
        assertTrue(rep5.ultimos15.first().pronostico.size == 5)
    }

    @Test
    fun v10_five_lotteries_enum_parsing_and_oracle_quick_picks() {
        assertEquals(Jurisdiccion.PROVINCIA, Jurisdiccion.fromString("PROVINCIA"))
        assertEquals(Jurisdiccion.CIUDAD, Jurisdiccion.fromString("CIUDAD"))
        assertEquals(Jurisdiccion.SANTA_FE, Jurisdiccion.fromString("Santa Fe"))
        assertEquals(Jurisdiccion.CORDOBA, Jurisdiccion.fromString("Córdoba"))
        assertEquals(Jurisdiccion.MONTEVIDEO, Jurisdiccion.fromString("Montevideo"))
        assertEquals(Jurisdiccion.MONTEVIDEO, Jurisdiccion.fromString("Uruguaya"))
        assertEquals(5, Jurisdiccion.entries.size)

        val draws = mutableListOf<SorteoDomain>()
        val turnos = listOf(TurnoSorteo.MATUTINA, TurnoSorteo.NOCTURNA)
        for (day in 1..25) {
            val f = "2026-12-%02d".format(day)
            for (jur in Jurisdiccion.entries) {
                for (t in turnos) {
                    val seed = day * 13 + t.orden * 7 + jur.ordinal * 19
                    val c2 = "%02d".format((seed * 29) % 100)
                    draws.add(
                        SorteoDomain(
                            loteria = jur,
                            fechaIso = f,
                            turno = t,
                            numeros = List(20) { idx -> if (idx == 0) "12$c2" else "%04d".format((idx * 97 + seed) % 10000) },
                            estado = EstadoVerificacion.VERIFICADO
                        )
                    )
                }
            }
        }
        val rep = OracleCrossEngine.analyze(draws, Jurisdiccion.SANTA_FE, LocalDate.of(2026, 12, 26), poolSize = 5)!!
        assertEquals(5, rep.resumen5Quinielas.size)
        assertTrue(rep.resumen5Quinielas.all { it.numeros.size == 5 })
        assertEquals(5, rep.consensoPicks.distinct().size)
    }

    @Test
    fun v11_1_montevideo_schedule_all_5_lotteries_and_date_format_ar() {
        // Formato de fecha argentino DD/MM/AAAA
        assertEquals("21/12/2026", formatFechaAr("2026-12-21"))
        assertEquals("21/12", formatFechaCortaAr("2026-12-21"))
        assertEquals("--", formatFechaAr("--"))
        assertEquals("2026-12-21", QuinielaPlusCsvParser.normalizeDateIso("21/12/2026"))

        // Montevideo: Lun–Vie 2 sorteos (Vespertina 15:00, Nocturna 21:00); Sáb 1 (Nocturna 21:00); Dom 0
        val cal = SorteoCalendarProvider()
        val monday = LocalDate.of(2026, 12, 21)
        val saturday = LocalDate.of(2026, 12, 26)
        val sunday = LocalDate.of(2026, 12, 27)

        assertEquals(listOf(TurnoSorteo.VESPERTINA, TurnoSorteo.NOCTURNA), Jurisdiccion.MONTEVIDEO.turnosOficiales(monday.dayOfWeek))
        assertEquals(listOf(TurnoSorteo.NOCTURNA), Jurisdiccion.MONTEVIDEO.turnosOficiales(saturday.dayOfWeek))
        assertEquals(emptyList<TurnoSorteo>(), Jurisdiccion.MONTEVIDEO.turnosOficiales(sunday.dayOfWeek))
        assertEquals("15:00", Jurisdiccion.MONTEVIDEO.horaOficial(TurnoSorteo.VESPERTINA))
        assertEquals("21:00", Jurisdiccion.MONTEVIDEO.horaOficial(TurnoSorteo.NOCTURNA))
        assertEquals(11, Jurisdiccion.MONTEVIDEO.sorteosPorSemana())

        assertFalse(cal.isTurnAllowed(Jurisdiccion.MONTEVIDEO, monday, TurnoSorteo.LA_PREVIA))
        assertFalse(cal.isTurnAllowed(Jurisdiccion.MONTEVIDEO, monday, TurnoSorteo.PRIMERA))
        assertFalse(cal.isTurnAllowed(Jurisdiccion.MONTEVIDEO, monday, TurnoSorteo.MATUTINA))
        assertTrue(cal.isTurnAllowed(Jurisdiccion.MONTEVIDEO, monday, TurnoSorteo.VESPERTINA))
        assertTrue(cal.isTurnAllowed(Jurisdiccion.MONTEVIDEO, monday, TurnoSorteo.NOCTURNA))
        assertFalse(cal.isTurnAllowed(Jurisdiccion.MONTEVIDEO, saturday, TurnoSorteo.VESPERTINA))
        assertTrue(cal.isTurnAllowed(Jurisdiccion.MONTEVIDEO, saturday, TurnoSorteo.NOCTURNA))

        val mvMonLabel = cal.summaryLabelFor(Jurisdiccion.MONTEVIDEO, monday)
        assertTrue(mvMonLabel.contains("2 sorteos"))
        assertFalse(mvMonLabel.contains("5 sorteos"))
        val mvSatLabel = cal.summaryLabelFor(Jurisdiccion.MONTEVIDEO, saturday)
        assertTrue(mvSatLabel.contains("1 sorteo"))
        assertTrue(mvSatLabel.contains("21:00"))

        // 4 loterías AR: 5 turnos Lun–Sáb (30/sem)
        for (jur in listOf(Jurisdiccion.PROVINCIA, Jurisdiccion.CIUDAD, Jurisdiccion.SANTA_FE, Jurisdiccion.CORDOBA)) {
            assertEquals(5, jur.turnosOficiales(monday.dayOfWeek).size)
            assertEquals(5, jur.turnosOficiales(saturday.dayOfWeek).size)
            assertEquals(0, jur.turnosOficiales(sunday.dayOfWeek).size)
            assertEquals(30, jur.sorteosPorSemana())
        }

        // Normalización de millar constante en extracto Montevideo (ej: 19/12/2026 Nocturna)
        val rawMv = listOf("2856", "2129", "2407", "2169", "2659", "2826", "2725", "2125", "2768", "2289", "2596", "2960", "2719", "2710", "2019", "2176", "2350", "2535", "2653", "2886")
        val normMv = normalizeMontevideoNumbers(rawMv)
        assertEquals("0856", normMv.first())
        assertTrue(normMv.all { it.startsWith("0") })
    }
    @Test
    fun v12EtiquetaConfianzaYValorEsperado() {
        assertEquals("Alta", OracleV12Math.etiquetaConfianza(0.50))
        assertEquals("Alta", OracleV12Math.etiquetaConfianza(0.75))
        assertEquals("Media", OracleV12Math.etiquetaConfianza(0.25))
        assertEquals("Baja", OracleV12Math.etiquetaConfianza(0.24))

        val ev = OracleV12Math.calcularEV(cifras = 2, alcance = 1, valorResultado = 70.0, costoUnitario = 1.0)
        assertNotNull(ev)
        assertEquals(0.01, ev!!.probabilidad, 1e-9)
        assertEquals(-0.30, ev.valorEsperado, 1e-9)
        assertEquals(100.0, ev.valorEquilibrio, 1e-9)
        assertNull(OracleV12Math.calcularEV(cifras = 2, alcance = 1, valorResultado = 70.0, costoUnitario = 0.0))
        assertNull(OracleV12Math.calcularEV(cifras = 5, alcance = 1, valorResultado = 70.0, costoUnitario = 1.0))
    }

    @Test
    fun v12RecalcularEnsembleYCombinacionesPorCifrasReales() {
        val m1 = MetodoScoreV12(
            nombre = "frequency",
            descripcion = "frecuencia",
            pesoNormalizado = 0.5,
            scores = listOf(1.0, 0.2, 0.1, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0),
            ranking = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9)
        )
        val m2 = MetodoScoreV12(
            nombre = "recency",
            descripcion = "recencia",
            pesoNormalizado = 0.5,
            scores = listOf(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.2, 0.3, 1.0),
            ranking = listOf(9, 8, 7, 6, 5, 4, 3, 2, 1, 0)
        )
        val base = EnsembleResultV12(
            loteria = "MONTEVIDEO",
            posicion = 0,
            etiquetaPosicion = "Cabeza",
            cifrasReales = 3,
            scoresFinales = List(10) { 0.5 },
            ranking = (0..9).toList(),
            agreementTop3 = List(10) { 0.0 },
            confianzaPorDigito = List(10) { "Baja" },
            metodosRespaldo = List(10) { emptyList() },
            detalleMetodos = listOf(m1, m2)
        )

        val prefFreq = OracleV12Math.recalcularEnsemble(base, mapOf("frequency" to 4.0, "recency" to 0.0))
        assertEquals(0, prefFreq.ranking.first())
        assertEquals(1.0, prefFreq.detalleMetodos.sumOf { it.pesoNormalizado }, 1e-9)

        val prefRec = OracleV12Math.recalcularEnsemble(base, mapOf("frequency" to 0.0, "recency" to 4.0))
        assertEquals(9, prefRec.ranking.first())
        assertEquals(1.0, prefRec.detalleMetodos.sumOf { it.pesoNormalizado }, 1e-9)

        // Combinaciones respetan cifras reales: 4 AR, 3 MV, 2 Plus
        val pos4 = List(4) { prefFreq }
        assertTrue(OracleV12Math.recalcularCombinaciones(pos4, listOf(0, 1, 2, 3), topN = 3).all { it.numero.length == 4 })
        assertTrue(OracleV12Math.recalcularCombinaciones(pos4, listOf(1, 2, 3), topN = 3).all { it.numero.length == 3 })
        assertTrue(OracleV12Math.recalcularCombinaciones(pos4, listOf(2, 3), topN = 3).all { it.numero.length == 2 })
    }

    @Test
    fun v12ParserProcesaReporteJsonRealOValido() {
        val assetFile = java.io.File("src/main/assets/oracle_v12_report.json")
        if (assetFile.exists()) {
            val report = OracleV12Parser.parse(assetFile.readText(Charsets.UTF_8))
            assertTrue(report.loterias.containsKey("CIUDAD"))
            assertTrue(report.loterias.containsKey("PROVINCIA"))
            assertTrue(report.loterias.containsKey("CORDOBA"))
            assertTrue(report.loterias.containsKey("SANTA FE"))
            assertTrue(report.loterias.containsKey("MONTEVIDEO"))
            assertTrue(report.loterias.containsKey("QUINIELA PLUS"))
            assertEquals(4, report.loterias["CIUDAD"]!!.validacion.cifrasReales)
            assertEquals(3, report.loterias["MONTEVIDEO"]!!.validacion.cifrasReales)
            assertEquals(2, report.loterias["QUINIELA PLUS"]!!.validacion.cifrasReales)
            assertTrue(report.loterias["MONTEVIDEO"]!!.recomendacion.combinaciones.all { it.numero.length == 3 })
            assertTrue(report.loterias["QUINIELA PLUS"]!!.recomendacion.combinaciones.all { it.numero.length == 2 })
            assertTrue(report.loterias["CIUDAD"]!!.recomendacion.combinaciones.all { it.numero.length == 4 })
            assertEquals("13.0.0", report.versionMotor)
            assertEquals(500, report.loterias["CIUDAD"]!!.historialCausal.totalSugerencias)
            assertEquals(500, report.loterias["MONTEVIDEO"]!!.historialCausal.totalSugerencias)
            assertEquals(500, report.loterias["QUINIELA PLUS"]!!.historialCausal.totalSugerencias)
        }
    }

    @Test
    fun v13CacheLogicEligeMasRecienteYFormateaFechaAr() {
        assertEquals("22/12/2026", OracleV12CacheLogic.formatearFechaUtcAr("2026-12-22T15:00:00Z"))
        val assetFile = java.io.File("src/main/assets/oracle_v12_report.json")
        if (assetFile.exists()) {
            val base = OracleV12Parser.parse(assetFile.readText(Charsets.UTF_8))
            val masNuevo = base.copy(totalSorteosReales = base.totalSorteosReales + 5, generadoUtc = "2026-12-23T00:00:00Z")
            val masViejo = base.copy(totalSorteosReales = base.totalSorteosReales - 1, generadoUtc = "2026-12-20T00:00:00Z")
            assertEquals(masNuevo, OracleV12CacheLogic.elegirMasReciente(base, masNuevo))
            assertEquals(base, OracleV12CacheLogic.elegirMasReciente(base, masViejo))
            val mismoConteoMasReciente = base.copy(generadoUtc = "2099-01-01T00:00:00Z")
            assertEquals(mismoConteoMasReciente, OracleV12CacheLogic.elegirMasReciente(base, mismoConteoMasReciente))
            assertEquals(base, OracleV12CacheLogic.elegirMasReciente(base, null))
            assertEquals(base, OracleV12CacheLogic.elegirMasReciente(null, base))
        }
    }
    @Test
    fun v131RechazaPizarrasNoJugadasYHorariosFuturosYCorrigeIdsLotba() {
        // 1. isValidExtracto rechaza pizarras vacías/repetidas y acepta un sorteo real aunque la cabeza sea 0000
        assertFalse(DataParsers.isValidExtracto(List(20) { "0000" }))
        assertFalse(DataParsers.isValidExtracto(List(12) { "0000" } + listOf("1234", "2345", "3456", "4567", "5678", "6789", "7890", "8901")))
        assertFalse(DataParsers.isValidExtracto(List(20) { "1234" }))
        val realConCabezaCero = listOf("0000") + (1..19).map { (1000 + it * 137).toString().padStart(4, '0') }
        assertTrue(DataParsers.isValidExtracto(realConCabezaCero))
        assertNull(DataParsers.parseFourDigitsOrNull("----"))
        assertNull(DataParsers.parseFourDigitsOrNull(""))
        assertEquals("0042", DataParsers.parseFourDigitsOrNull("42"))

        // 2. ViviTuSuerte con "----" en turnos no jugados NO genera candidatos 0000
        val viviNoJugada = buildString {
            append("""<div id="seccionPizarra" data-fecha-default="2026-12-22"><div class="card"><div class="card-header">Matutina</div><table data-pizarra-momento="2">""")
            (1..20).forEach { i ->
                append("""<tr><td class="caja-slot">$i.</td><td class="caja-resultado">----</td></tr>""")
            }
            append("""</table></div></div>""")
        }
        assertTrue(DataParsers.parseVivitusuerteHtml(viviNoJugada, Jurisdiccion.PROVINCIA).isEmpty())

        // 3. LOTBA JS con val vacío "" o "--" NO genera candidatos 0000
        val ciudadVacio = """window.RESULTADOS_DATA = [{"sorteo":53399,"fecha":"22\/12\/2026","modalidad":"NOCT","jurisdicciones":{"51":{"numeros":[${
            (1..20).joinToString(",") { """{"pos":"$it","val":"----"}""" }
        }]},"53":{"numeros":[${
            (1..20).joinToString(",") { """{"pos":"$it","val":""}""" }
        }]}}}];"""
        assertTrue(DataParsers.parseCiudadResultadosJs(ciudadVacio).isEmpty())

        // 4. SoyTimbero y Montevideo con "----" / vacío NO generan candidatos 0000
        val stVacio = buildString {
            append("<table><thead><tr><th>NOCTURNA</th></tr></thead><tbody>")
            (1..20).forEach { i -> append("<tr><td>$i</td><td>----</td></tr>") }
            append("</tbody></table>")
        }
        assertTrue(DataParsers.parseSoTimberoHtml(stVacio, Jurisdiccion.CORDOBA, "2026-12-22").isEmpty())

        val mvVacio = buildString {
            append("""<article class="result-card"><h3>Vespertina</h3><table class="result-table"><tbody>""")
            (1..20).forEach { i -> append("""<tr><th class="result-position">$i</th><td class="result-number"></td></tr>""") }
            append("</tbody></table></article>")
        }
        assertTrue(DataParsers.parseMontevideoHtml(mvVacio, "2026-12-22").isEmpty())

        // 5. parseCiudadIndexIds ignora años del desplegable (2025/2026/2027) y extrae sorteo real del script
        val lotbaHome = """
            <li class="custom-option" data-value="2025">2025</li>
            <li class="custom-option" data-value="2026">2026</li>
            <li class="custom-option" data-value="2027">2027</li>
            <script src="includes/resultados-data.php?sorteo=53323"></script>
        """.trimIndent()
        assertEquals(listOf("53323"), DataParsers.parseCiudadIndexIds(lotbaHome))

        // 6. Ventana horaria oficial en Argentina: a las 12:20 del 22/12 NO permite Matutina/Vespertina/Nocturna
        val cal = SorteoCalendarProvider()
        val zone = java.time.ZoneId.of("America/Argentina/Buenos_Aires")
        val now1220 = java.time.ZonedDateTime.of(2026, 12, 22, 12, 20, 0, 0, zone)
        val today = java.time.LocalDate.of(2026, 12, 22)
        assertTrue(cal.isTurnPublishedWindow(Jurisdiccion.PROVINCIA, today, TurnoSorteo.LA_PREVIA, now1220))
        assertTrue(cal.isTurnPublishedWindow(Jurisdiccion.PROVINCIA, today, TurnoSorteo.PRIMERA, now1220))
        assertFalse(cal.isTurnPublishedWindow(Jurisdiccion.PROVINCIA, today, TurnoSorteo.MATUTINA, now1220))
        assertFalse(cal.isTurnPublishedWindow(Jurisdiccion.PROVINCIA, today, TurnoSorteo.VESPERTINA, now1220))
        assertFalse(cal.isTurnPublishedWindow(Jurisdiccion.PROVINCIA, today, TurnoSorteo.NOCTURNA, now1220))
        assertFalse(cal.isTurnPublishedWindow(Jurisdiccion.PROVINCIA, today.plusDays(1), TurnoSorteo.LA_PREVIA, now1220))
        assertTrue(cal.isTurnPublishedWindow(Jurisdiccion.PROVINCIA, today.minusDays(1), TurnoSorteo.NOCTURNA, now1220))
    }
    @Test
    fun v14TicketScanParserTodasLas5LoteriasYPlus() {
        // 1. Provincia 4D con Cabeza y código de barras
        val txtProv = """
            LOTERIA DE LA PROVINCIA - IPLYC
            Agencia 12345 · Tel 1144556677
            Sorteo: 22/12/2026  NOCTURNA
            A LA CABEZA
            4820 32 $500
            Total $500
        """.trimIndent()
        val rProv = TicketScanParser.parseTicketText(txtProv, barcode = "77901234567890")
        assertEquals(Jurisdiccion.PROVINCIA, rProv.loteria)
        assertEquals(TurnoSorteo.NOCTURNA, rProv.turno)
        assertEquals("2026-12-22", rProv.fechaIso)
        assertEquals(1, rProv.alcanceSugerido)
        assertEquals("77901234567890", rProv.codigoBarras)
        assertTrue(rProv.numerosCandidatos.contains("4820"))
        assertTrue(rProv.numerosCandidatos.contains("32"))
        assertFalse(rProv.numerosCandidatos.contains("12345"))

        // 2. Montevideo 3D (respeta solo Vespertina / Nocturna)
        val txtMv = """
            QUINIELA DE MONTEVIDEO
            Fecha 21/12/2026  VESPERTINA
            A los 5
            0371  856  71
        """.trimIndent()
        val rMv = TicketScanParser.parseTicketText(txtMv)
        assertEquals(Jurisdiccion.MONTEVIDEO, rMv.loteria)
        assertEquals(TurnoSorteo.VESPERTINA, rMv.turno)
        assertEquals(5, rMv.alcanceSugerido)
        assertTrue(rMv.numerosCandidatos.all { it.length in 2..3 })
        assertTrue(rMv.numerosCandidatos.contains("371"))

        // 3. Montevideo bloquea turno no permitido (La Previa)
        val txtMvBad = "MONTEVIDEO 21/12/2026 LA PREVIA 371"
        assertNull(TicketScanParser.parseTicketText(txtMvBad).turno)

        // 4. Quiniela Plus (8 números de 2 cifras)
        val txtPlus = """
            QUINIELA PLUS - 21/12/2026
            05-14-21-33-48-65-72-89
            Valor $1000
        """.trimIndent()
        val rPlus = TicketScanParser.parseTicketText(txtPlus, barcode = "9900112233")
        assertTrue(rPlus.esQuinielaPlus)
        assertEquals(Jurisdiccion.PROVINCIA, rPlus.loteria)
        assertEquals(TurnoSorteo.NOCTURNA, rPlus.turno)
        assertEquals(listOf("05", "14", "21", "33", "48", "65", "72", "89"), rPlus.numerosCandidatos)

        // 5. Verificación real contra extracto 5 loterías (Cabeza, pos #4) y Plus
        val sorteoProv = SorteoDomain(
            id = 1L,
            loteria = Jurisdiccion.PROVINCIA,
            fechaIso = "2026-12-22",
            turno = TurnoSorteo.NOCTURNA,
            numeros = listOf("4820", "1132", "5501", "7732") + sample20(6000).drop(4),
            estado = EstadoVerificacion.VERIFICADO
        )
        val chk1 = TicketScanParser.evaluarBoletaEnExtracto(listOf("4820", "32"), alcance = 1, sorteo = sorteoProv)
        assertTrue(chk1.sorteoEncontrado)
        assertEquals(1, chk1.aciertos.size)
        assertEquals(1, chk1.aciertos.first().posicionPremio)

        val chk5 = TicketScanParser.evaluarBoletaEnExtracto(listOf("4820", "32"), alcance = 5, sorteo = sorteoProv)
        assertEquals(3, chk5.aciertos.size) // 4820 (#1), 32->1132 (#2), 32->7732 (#4)

        val sorteoPlus = PlusSorteo(
            fechaIso = "2026-12-21",
            numerosPlus = listOf("05", "14", "21", "33", "99", "88", "77", "66", "55", "44", "10", "11", "12", "13", "15", "16", "17", "18", "19", "20"),
            numerosCompletos4 = emptyList()
        )
        val (foundPlus, hitsPlus) = TicketScanParser.evaluarPlusEnExtracto(rPlus.numerosCandidatos, sorteoPlus)
        assertTrue(foundPlus)
        assertEquals(listOf("05", "14", "21", "33"), hitsPlus)
    }

    @Test
    fun calendarPerformance_bucketsWeekAndMonthSeparatelyPerLotteryAndZeroLeakage() {
        val draws = mutableListOf<SorteoDomain>()
        val startDate = java.time.LocalDate.of(2026, 11, 20)
        // 35 días de sorteos reales válidos para las 5 loterías (Nocturna)
        for (i in 0 until 34) {
            val d = startDate.plusDays(i.toLong()).toString()
            for ((jIdx, jur) in Jurisdiccion.entries.withIndex()) {
                val base = (1000 + i * 37 + jIdx * 113) % 9000 + 1000
                draws.add(
                    SorteoDomain(
                        id = (i * 10 + jIdx).toLong(),
                        loteria = jur,
                        fechaIso = d,
                        turno = TurnoSorteo.NOCTURNA,
                        numeros = sample20(base),
                        estado = EstadoVerificacion.VERIFICADO
                    )
                )
            }
        }
        val today = java.time.LocalDate.of(2026, 12, 23) // Miércoles (semana 21/12–27/12, mes Diciembre)
        val summaryA = CalendarPerformanceEngine.evaluarQuinielasCalendario(
            allDraws = draws,
            today = today,
            estrategia = EstrategiaSeleccion.SOLO_CABEZA,
            topCount = 5
        )
        assertEquals(5, summaryA.porLoteria.size)
        // Semana 21/12, 22/12, 23/12 = 3 sorteos por lotería
        summaryA.porLoteria.forEach { st ->
            assertEquals(3, st.semanaEvaluados)
            // Diciembre 01/12 al 23/12 = 23 sorteos por lotería
            assertEquals(23, st.mesEvaluados)
        }
        assertEquals(15, summaryA.totalSemanaEvaluados)
        assertEquals(115, summaryA.totalMesEvaluados)

        // Cero fuga de datos: alterar los números del sorteo del 23/12 NO debe cambiar los pronósticos hechos para ese día
        val modifiedDraws = draws.map {
            if (it.fechaIso == "2026-12-23" && it.loteria == Jurisdiccion.PROVINCIA) {
                it.copy(numeros = sample20(5555))
            } else it
        }
        val summaryB = CalendarPerformanceEngine.evaluarQuinielasCalendario(
            allDraws = modifiedDraws,
            today = today,
            estrategia = EstrategiaSeleccion.SOLO_CABEZA,
            topCount = 5
        )
        val provPicksA = summaryA.porLoteria.first { it.jurisdiccion == Jurisdiccion.PROVINCIA }.semanaUltimos.first { it.fechaIso == "2026-12-23" }.pronostico
        val provPicksB = summaryB.porLoteria.first { it.jurisdiccion == Jurisdiccion.PROVINCIA }.semanaUltimos.first { it.fechaIso == "2026-12-23" }.pronostico
        assertEquals(provPicksA, provPicksB)
    }

    @Test
    fun calendarPerformance_plusEvaluates3DisjointTicketsAndCrownsWinner() {
        val startDate = java.time.LocalDate.of(2026, 11, 20)
        val plusHist = (0 until 34).map { i ->
            val d = startDate.plusDays(i.toLong()).toString()
            val nums4 = sample20((1200 + i * 71) % 8500 + 1000)
            PlusSorteo(
                fechaIso = d,
                numerosPlus = nums4.map { it.takeLast(2) },
                numerosCompletos4 = nums4
            )
        }
        val today = java.time.LocalDate.of(2026, 12, 23)
        val cal = CalendarPerformanceEngine.evaluarPlus3BoletasCalendario(
            historial = plusHist,
            today = today,
            estrategia = PlusEstrategia.EQUILIBRADA
        )
        assertEquals(3, cal.boletas.size)
        assertEquals(3, cal.semanaSorteos)
        assertEquals(23, cal.mesSorteos)
        assertTrue(cal.boletas.any { it.esMejorSemana })
        assertTrue(cal.boletas.any { it.esMejorMes })
        // Verificar que las 3 boletas de cada sorteo son disjuntas (24 números únicos)
        cal.ultimosSorteos.forEach { row ->
            assertEquals(3, row.numerosPorBoleta.size)
            val all24 = row.numerosPorBoleta.flatten()
            assertEquals(24, all24.size)
            assertEquals(24, all24.toSet().size)
        }
    }

    @Test
    fun ticketScanner_evaluarPlusCompleto_detects3ModalidadesAndPrize() {
        val nums4 = listOf(
            "1205", "3414", "5621", "7833", "9048",
            "1101", "2202", "3303", "4404", "5506",
            "6607", "7708", "8809", "9910", "1011",
            "2012", "3013", "4015", "5016", "6017"
        )
        val sorteo = PlusSorteo(
            fechaIso = "2026-12-22",
            numerosPlus = nums4.map { it.takeLast(2) },
            numerosCompletos4 = nums4
        )
        val res = TicketScanParser.evaluarPlusCompleto(
            listOf("05", "14", "21", "33", "48", "99", "88", "77"),
            sorteo
        )
        assertTrue(res.sorteoEncontrado)
        assertTrue(res.tiene4Cifras)
        assertEquals("05", res.cabezaReal)
        assertEquals(5, res.aciertosPlus.size)
        assertEquals(5, res.mejorCantidad)
        assertTrue(res.premioTexto.contains("5 aciertos"))
    }

    @Test
    fun plusAnalyticsV142_empiricalBayesCalibrationAndHeadToHeadBacktest() {
        val startDate = java.time.LocalDate.of(2025, 1, 1)
        val draws = (0 until 180).map { i ->
            val d = startDate.plusDays(i.toLong()).toString()
            val nums4 = sample20((1357 + i * 97) % 8500 + 1000)
            PlusSorteo(
                fechaIso = d,
                numerosPlus = nums4.map { it.takeLast(2) },
                numerosCompletos4 = nums4
            )
        }.reversed()
        val resA = com.quinielazero.app.core.plus.QuinielaPlusAnalyticsEngine.analyze(
            allDrawsDesc = draws,
            estrategia = PlusEstrategia.EQUILIBRADA
        )
        val resB = com.quinielazero.app.core.plus.QuinielaPlusAnalyticsEngine.analyze(
            allDrawsDesc = draws,
            estrategia = PlusEstrategia.EQUILIBRADA
        )
        assertTrue(resA.tieneDatos)
        assertEquals(100, resA.rankingCandidatos.size)
        // Determinismo exacto
        assertEquals(resA.rankingCandidatos.take(8).map { it.numero }, resB.rankingCandidatos.take(8).map { it.numero })
        // Métricas calibradas finitas y en rango
        for (s in resA.rankingCandidatos) {
            assertTrue(s.probCalibradaPct in 5.0..45.0)
            assertTrue(s.consensoFamilias in 0..4)
            assertTrue(s.estabilidadPct in 0.0..100.0)
            assertTrue(s.entropiaIntervalo in 0.0..1.0)
        }
        val bt = resA.backtest
        assertTrue(bt.sorteosEvaluados >= 100)
        assertTrue(bt.ci95Low <= bt.promedioAciertos && bt.promedioAciertos <= bt.ci95High)
        assertTrue(bt.pValor in 0.0..1.0)
        assertTrue(bt.brierObservado.isFinite() && bt.brierObservado in 0.05..0.35)
        assertTrue(bt.logLossObservado.isFinite() && bt.logLossObservado in 0.2..1.2)
        assertEquals(6, bt.comparativaMetodos.size)
        assertTrue(bt.veredictoHonesto.isNotBlank())
        assertTrue(resA.combinacionesSugeridas.first().esperadoAciertos > 0.5)
    }
}

private class FakeSorteoDao : SorteoDao {
    override fun observeAll(): Flow<List<SorteoEntity>> = flowOf(emptyList())
    override suspend fun getAllOnce(): List<SorteoEntity> = emptyList()
    override suspend fun countAll(): Int = 0
    override suspend fun countByLoteria(loteria: String): Int = 0
    override suspend fun getByLoteria(loteria: String): List<SorteoEntity> = emptyList()
    override suspend fun insertIgnoreAll(items: List<SorteoEntity>) = Unit
    override suspend fun findOne(loteria: String, fecha: String, turno: String): SorteoEntity? = null
    override suspend fun upsertAll(items: List<SorteoEntity>) = Unit
    override suspend fun deleteByIds(ids: List<Long>) = Unit
}

private class FakeHealthDao : FuenteSaludDao {
    override fun observeAll(): Flow<List<FuenteSaludEntity>> = flowOf(emptyList())
    override suspend fun upsertAll(items: List<FuenteSaludEntity>) = Unit
}
