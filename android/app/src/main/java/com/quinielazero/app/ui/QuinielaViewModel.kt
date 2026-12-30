package com.quinielazero.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.quinielazero.app.core.analytics.CalendarPerformanceEngine
import com.quinielazero.app.core.analytics.PlusCalendarSummary
import com.quinielazero.app.core.analytics.QuinielaCalendarSummary
import com.quinielazero.app.core.analytics.OracleCrossEngine
import com.quinielazero.app.core.analytics.OracleReport
import com.quinielazero.app.core.analytics.StatisticalEngine
import com.quinielazero.app.core.calendar.CalendarDayStatus
import com.quinielazero.app.core.calendar.SorteoCalendarProvider
import com.quinielazero.app.core.model.BoletaJugada
import com.quinielazero.app.core.model.ConfiguracionApp
import com.quinielazero.app.core.model.FuenteSaludInfo
import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.NumeroConStats
import com.quinielazero.app.core.model.PlusEvaluacion
import com.quinielazero.app.core.model.QuinielaMeanings
import com.quinielazero.app.core.model.ResultadoEstadistico
import com.quinielazero.app.core.model.SorteoDomain
import com.quinielazero.app.core.model.TurnoSorteo
import com.quinielazero.app.core.model.VentanaAnalisis
import com.quinielazero.app.core.model.formatFechaAr
import com.quinielazero.app.core.model.turnosOficiales
import com.quinielazero.app.core.network.DataSourcesManager
import com.quinielazero.app.core.network.SyncReport
import com.quinielazero.app.core.plus.ModalidadPlus
import com.quinielazero.app.core.plus.PlusCsvImportResult
import com.quinielazero.app.core.plus.PlusCsvMappingSuggestion
import com.quinielazero.app.core.plus.PlusEstrategia
import com.quinielazero.app.core.plus.PlusJugada
import com.quinielazero.app.core.plus.PlusPesosMotor
import com.quinielazero.app.core.plus.PlusReglasPremios
import com.quinielazero.app.core.plus.PlusResultadoAnalisis
import com.quinielazero.app.core.plus.PlusResumenJugadas
import com.quinielazero.app.core.plus.PlusSorteo
import com.quinielazero.app.core.plus.PlusSubTab
import com.quinielazero.app.core.plus.QuinielaPlusAnalyticsEngine
import com.quinielazero.app.core.plus.QuinielaPlusCsvParser
import com.quinielazero.app.core.plus.QuinielaPlusEngine
import com.quinielazero.app.core.plus.VentanaPlus
import com.quinielazero.app.data.local.EncryptedTicketStore
import com.quinielazero.app.data.local.ExportManager
import com.quinielazero.app.data.local.OraclePredictionStore
import com.quinielazero.app.data.local.HistorialBootstrap
import com.quinielazero.app.data.local.PlusSorteoEntity
import com.quinielazero.app.data.local.QuinielaDatabase
import com.quinielazero.app.data.local.QuinielaPlusBootstrap
import com.quinielazero.app.data.local.QuinielaPlusPrefsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class QuinielaPlusUiState(
    val isReady: Boolean = false,
    val activeSubTab: PlusSubTab = PlusSubTab.CONTROL_JUGADAS,
    val historial: List<PlusSorteo> = emptyList(),
    val jugadasEvaluadas: List<PlusJugada> = emptyList(),
    val resumenJugadas: PlusResumenJugadas = PlusResumenJugadas(0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0),
    val reglasPremios: PlusReglasPremios = PlusReglasPremios(),
    val ventanaAnalisis: VentanaPlus = VentanaPlus.TOTAL,
    val estrategia: PlusEstrategia = PlusEstrategia.EQUILIBRADA,
    val pesosMotor: PlusPesosMotor = PlusPesosMotor(),
    val topCombinaciones: Int = 4,
    val analisis: PlusResultadoAnalisis? = null,
    val pendingCsvMapping: PlusCsvMappingSuggestion? = null,
    val editingJugada: PlusJugada? = null,
    val defaultFechaIso: String = ""
)

data class MainUiState(
    val isBootstrapping: Boolean = true,
    val isSyncing: Boolean = false,
    val selectedJurisdiccion: Jurisdiccion = Jurisdiccion.PROVINCIA,
    val selectedVentana: VentanaAnalisis = VentanaAnalisis.DIAS_90,
    val calendarStatus: CalendarDayStatus? = null,
    val estadistica: ResultadoEstadistico? = null,
    val estadisticaOpuesta: ResultadoEstadistico? = null,
    val oracleReport: OracleReport? = null,
    val allDraws: List<SorteoDomain> = emptyList(),
    val significadosConStats: List<NumeroConStats> = emptyList(),
    val tickets: List<BoletaJugada> = emptyList(),
    val plusNumbers: List<String> = listOf("04", "17", "29", "41", "53", "66", "78", "90"),
    val plusEvaluacion: PlusEvaluacion = QuinielaPlusEngine.validarCombinacion(listOf("04", "17", "29", "41", "53", "66", "78", "90")),
    val plusModule: QuinielaPlusUiState = QuinielaPlusUiState(),
    val fuentesSalud: List<FuenteSaludInfo> = emptyList(),
    val config: ConfiguracionApp = ConfiguracionApp(),
    val syncStatusBanner: String = "",
    val offlineMode: Boolean = false,
    val toastMessage: String? = null,
    val analysisError: String? = null,
    val calendarError: String? = null,
    val oracleError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class QuinielaViewModel(application: Application) : AndroidViewModel(application) {
    private val db = QuinielaDatabase.getInstance(application)
    private val ticketStore by lazy { EncryptedTicketStore(application) }
    private val exportManager = ExportManager(application)
    private val oraclePredictionStore by lazy { OraclePredictionStore(application) }
    private val calendarProvider = SorteoCalendarProvider()
    private val statisticalEngine = StatisticalEngine(calendarProvider)
    private val dataSourcesManager = DataSourcesManager(db.sorteoDao(), db.fuenteSaludDao(), calendarProvider)

    // Almacenamiento exclusivo del módulo Quiniela Plus
    private val plusPrefsStore by lazy { QuinielaPlusPrefsStore(application) }
    private val plusBootstrap by lazy { QuinielaPlusBootstrap(application, db, plusPrefsStore) }

    private val selectedJurisdiccion = MutableStateFlow(Jurisdiccion.PROVINCIA)
    private val selectedVentana = MutableStateFlow(VentanaAnalisis.DIAS_90)
    private val configState = MutableStateFlow(ConfiguracionApp())
    private val ticketsState = MutableStateFlow<List<BoletaJugada>>(emptyList())
    private val plusNumbersState = MutableStateFlow(listOf("04", "17", "29", "41", "53", "66", "78", "90"))
    private val plusBoletasCount = MutableStateFlow(1)
    private val isBootstrapping = MutableStateFlow(true)
    private val isSyncing = MutableStateFlow(false)
    private val syncBanner = MutableStateFlow("Provincia & Ciudad")
    private val offlineMode = MutableStateFlow(false)
    private val toastMessage = MutableStateFlow<String?>(null)
    private val statResult = MutableStateFlow<ResultadoEstadistico?>(null)
    private val oppositeResult = MutableStateFlow<ResultadoEstadistico?>(null)
    private val oracleResult = MutableStateFlow<OracleReport?>(null)
    private val _quinielaCalendarState = MutableStateFlow<QuinielaCalendarSummary?>(null)
    val quinielaCalendarState: StateFlow<QuinielaCalendarSummary?> = _quinielaCalendarState
    private val _plusCalendarState = MutableStateFlow<PlusCalendarSummary?>(null)
    val plusCalendarState: StateFlow<PlusCalendarSummary?> = _plusCalendarState
    private val analysisError = MutableStateFlow<String?>(null)
    private val _calendarError = MutableStateFlow<String?>(null)
    val calendarErrorState: StateFlow<String?> = _calendarError
    private val oracleError = MutableStateFlow<String?>(null)
    private val dbSeeded = MutableStateFlow(false)
    private val oraclePoolSize = MutableStateFlow(3)
    private var lastAutoSyncMillis: Long = 0L

    // Flujos exclusivos del módulo Quiniela Plus
    private val plusReadyState = MutableStateFlow(false)
    private val plusActiveSubTabState = MutableStateFlow(PlusSubTab.CONTROL_JUGADAS)
    @Volatile
    private var plusInitStarted = false
    private val plusJugadasRawState = MutableStateFlow<List<PlusJugada>>(emptyList())
    private val plusReglasState = MutableStateFlow(PlusReglasPremios())
    private val plusVentanaState = MutableStateFlow(VentanaPlus.TOTAL)
    private val plusEstrategiaState = MutableStateFlow(PlusEstrategia.EQUILIBRADA)
    private val plusPesosState = MutableStateFlow(PlusPesosMotor())
    private val plusTopCombosState = MutableStateFlow(4)
    private val plusAnalisisState = MutableStateFlow<PlusResultadoAnalisis?>(null)
    private val plusPendingMappingState = MutableStateFlow<PlusCsvMappingSuggestion?>(null)
    private val plusEditingJugadaState = MutableStateFlow<PlusJugada?>(null)

    // Única lectura compartida de SQLite (evita 5 queries simultáneas sobre ~39.500 sorteos)
    private val drawsFlow: StateFlow<List<SorteoDomain>> = dbSeeded
        .flatMapLatest { seeded ->
            if (!seeded) flowOf(emptyList())
            else db.sorteoDao().observeAll()
                .conflate()
                .map { list -> list.mapNotNull { it.toDomain() } }
                .flowOn(Dispatchers.Default)
        }
        .catch { err ->
            analysisError.value = "Error leyendo sorteos locales: ${err.message ?: err::class.java.simpleName}"
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val healthFlow: StateFlow<List<FuenteSaludInfo>> = db.fuenteSaludDao().observeAll()
        .conflate()
        .map { list -> list.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val plusHistoryFlow: StateFlow<List<PlusSorteo>> = dbSeeded
        .flatMapLatest { seeded ->
            if (!seeded) flowOf(emptyList())
            else db.plusSorteoDao().observeAll()
                .conflate()
                .map { list -> list.map { it.toDomain() } }
                .flowOn(Dispatchers.Default)
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val plusNavPairFlow = combine(plusReadyState, plusActiveSubTabState, plusEstrategiaState) { ready, tab, est -> Triple(ready, tab, est) }

    private val plusModuleFlow: StateFlow<QuinielaPlusUiState> = combine(
        plusNavPairFlow,
        plusHistoryFlow,
        plusJugadasRawState,
        plusReglasState,
        plusVentanaState,
        plusPesosState,
        plusTopCombosState,
        plusAnalisisState,
        plusPendingMappingState,
        plusEditingJugadaState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val navTriple = values[0] as Triple<Boolean, PlusSubTab, PlusEstrategia>
        val ready = navTriple.first
        val activeTab = navTriple.second
        val plusEst = navTriple.third
        @Suppress("UNCHECKED_CAST")
        val historial = values[1] as List<PlusSorteo>
        @Suppress("UNCHECKED_CAST")
        val rawJugadas = values[2] as List<PlusJugada>
        val reglas = values[3] as PlusReglasPremios
        val ventana = values[4] as VentanaPlus
        val pesos = values[5] as PlusPesosMotor
        val topCombos = values[6] as Int
        val analisis = values[7] as PlusResultadoAnalisis?
        val pendingMapping = values[8] as PlusCsvMappingSuggestion?
        val editing = values[9] as PlusJugada?

        val porFecha = historial.associateBy { it.fechaIso }
        val evaluadas = QuinielaPlusEngine.evaluarTodasJugadas(rawJugadas, porFecha, reglas)
        val resumen = QuinielaPlusEngine.calcularResumenJugadas(evaluadas)

        QuinielaPlusUiState(
            isReady = ready,
            activeSubTab = activeTab,
            historial = historial,
            jugadasEvaluadas = evaluadas,
            resumenJugadas = resumen,
            reglasPremios = reglas,
            ventanaAnalisis = ventana,
            estrategia = plusEst,
            pesosMotor = pesos,
            topCombinaciones = topCombos,
            analisis = analisis,
            pendingCsvMapping = pendingMapping,
            editingJugada = editing,
            defaultFechaIso = calendarProvider.todayArgentina().toString()
        )
    }.conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            QuinielaPlusUiState(defaultFechaIso = calendarProvider.todayArgentina().toString())
        )

    private val meaningsStatsFlow: Flow<List<NumeroConStats>> = combine(
        drawsFlow,
        selectedJurisdiccion,
        statResult
    ) { draws, jur, stat ->
        buildMeaningsStats(draws, jur, stat)
    }.conflate().flowOn(Dispatchers.Default)

    private val evaluatedTicketsFlow: Flow<List<BoletaJugada>> = combine(
        ticketsState,
        drawsFlow
    ) { tickets, draws ->
        evaluateTicketsAgainstDraws(tickets, draws)
    }.conflate().flowOn(Dispatchers.Default)

    private val plusEvaluacionFlow: Flow<PlusEvaluacion> = combine(
        plusNumbersState,
        plusBoletasCount,
        drawsFlow
    ) { plusNums, plusCnt, draws ->
        val latestNoctProv = draws.firstOrNull {
            it.loteria == Jurisdiccion.PROVINCIA && it.turno == TurnoSorteo.NOCTURNA
        }
        if (plusNums.size == 8 && latestNoctProv != null) {
            QuinielaPlusEngine.controlarContraNocturnaProvincia(
                plusNums,
                latestNoctProv,
                plusCnt * QuinielaPlusEngine.DEFAULT_TICKET_COST_ARS
            )
        } else {
            QuinielaPlusEngine.validarCombinacion(plusNums, plusCnt)
        }
    }.conflate().flowOn(Dispatchers.Default)

    private val errorMetaFlow = combine(analysisError, _calendarError, oracleError) { a, c, o -> Triple(a, c, o) }

    private val coreMetaFlow = combine(
        isBootstrapping,
        isSyncing,
        selectedJurisdiccion,
        selectedVentana,
        configState,
        syncBanner,
        offlineMode,
        toastMessage,
        errorMetaFlow
    ) { v ->
        @Suppress("UNCHECKED_CAST")
        val errs = v[8] as Triple<String?, String?, String?>
        CoreMeta(
            booting = v[0] as Boolean,
            syncing = v[1] as Boolean,
            jur = v[2] as Jurisdiccion,
            win = v[3] as VentanaAnalisis,
            cfg = v[4] as ConfiguracionApp,
            banner = v[5] as String,
            offline = v[6] as Boolean,
            toast = v[7] as String?,
            analysisError = errs.first,
            calendarError = errs.second,
            oracleError = errs.third
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        coreMetaFlow,
        drawsFlow,
        meaningsStatsFlow,
        evaluatedTicketsFlow,
        plusNumbersState,
        plusEvaluacionFlow,
        plusModuleFlow,
        healthFlow,
        statResult,
        oppositeResult,
        oracleResult
    ) { values ->
        val meta = values[0] as CoreMeta
        @Suppress("UNCHECKED_CAST")
        val draws = values[1] as List<SorteoDomain>
        @Suppress("UNCHECKED_CAST")
        val meaningsStats = values[2] as List<NumeroConStats>
        @Suppress("UNCHECKED_CAST")
        val evaluatedTickets = values[3] as List<BoletaJugada>
        @Suppress("UNCHECKED_CAST")
        val plusNums = values[4] as List<String>
        val plusEval = values[5] as PlusEvaluacion
        val plusModule = values[6] as QuinielaPlusUiState
        @Suppress("UNCHECKED_CAST")
        val health = values[7] as List<FuenteSaludInfo>
        val stat = values[8] as ResultadoEstadistico?
        val oppStat = values[9] as ResultadoEstadistico?
        val oracle = values[10] as OracleReport?

        MainUiState(
            isBootstrapping = meta.booting,
            isSyncing = meta.syncing,
            selectedJurisdiccion = meta.jur,
            selectedVentana = meta.win,
            calendarStatus = calendarProvider.getDayStatus(),
            estadistica = stat,
            estadisticaOpuesta = oppStat,
            oracleReport = oracle,
            allDraws = draws,
            significadosConStats = meaningsStats,
            tickets = evaluatedTickets,
            plusNumbers = plusNums,
            plusEvaluacion = plusEval,
            plusModule = plusModule,
            fuentesSalud = health,
            config = meta.cfg,
            syncStatusBanner = meta.banner,
            offlineMode = meta.offline,
            toastMessage = meta.toast,
            analysisError = meta.analysisError,
            calendarError = meta.calendarError,
            oracleError = meta.oracleError
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState())

    init {
        viewModelScope.launch {
            val payload = withContext(Dispatchers.IO) {
                val cfg = runCatching { ticketStore.loadConfig() }.getOrElse { ConfiguracionApp() }
                val tks = runCatching { ticketStore.loadTickets() }.getOrElse { emptyList() }
                val tab = runCatching { plusPrefsStore.loadActiveSubTab() }.getOrElse { PlusSubTab.CONTROL_JUGADAS }
                val jugs = runCatching { plusPrefsStore.loadJugadas() }.getOrElse { emptyList() }
                val regs = runCatching { plusPrefsStore.loadReglas() }.getOrElse { PlusReglasPremios() }
                val pes = runCatching { plusPrefsStore.loadPesos() }.getOrElse { PlusPesosMotor() }
                InitPayload(cfg, tks, tab, jugs, regs, pes)
            }
            configState.value = payload.cfg
            oraclePoolSize.value = payload.cfg.oraclePoolSize.coerceIn(3, 10)
            ticketsState.value = payload.tickets
            plusActiveSubTabState.value = payload.tab
            plusJugadasRawState.value = payload.jugadas
            plusReglasState.value = payload.reglas
            plusPesosState.value = payload.pesos

            // Siembra atómica única en IO ANTES de habilitar Room observers (evita tormenta de 44 re-lecturas de 39k filas)
            withContext(Dispatchers.IO) {
                runCatching { HistorialBootstrap(getApplication(), db).ensureSeededFromAssets() }
                    .onFailure { err ->
                        analysisError.value = "No se pudo cargar el historial base: ${err.message ?: err::class.java.simpleName}"
                    }
                runCatching { dataSourcesManager.purgeInvalidStoredDraws() }
                plusInitStarted = true
                runCatching {
                    plusBootstrap.ensureInitialized()
                    plusBootstrap.purgeInvalidAutoRows()
                }
            }
            dbSeeded.value = true
            plusReadyState.value = true
            isBootstrapping.value = false

            runCatching {
                com.quinielazero.app.notifications.NotificationScheduler.scheduleAll(
                    getApplication(),
                    configState.value
                )
            }

            // Sincronización de red en segundo plano sin bloquear el arranque local
            refreshFromSources(includeDirectScrape = true, manual = false)
        }

        // Motor A (prioridad máxima): "Jugada recomendada" + lotería opuesta
        // Desacoplado de Calendario y Oráculo para que nunca se cancele ni se bloquee
        viewModelScope.launch {
            var lastCalHistoryKey = ""
            var lastPlusSyncKey = ""
            combine(drawsFlow, selectedJurisdiccion, selectedVentana, configState) { draws, jur, win, cfg ->
                Quad(draws, jur, win, cfg)
            }
                .conflate()
                .distinctUntilChangedBy { (draws, jur, win, cfg) ->
                    val top = draws.firstOrNull()
                    val dk = if (top != null) "${draws.size}|${top.id}|${top.fechaIso}|${top.turno.orden}|${top.cabezaDosCifras}" else "0"
                    "$dk|${jur.ordinal}|${win.ordinal}|${cfg.estrategia.ordinal}|${cfg.topCount}|${cfg.avoidImmediateRepeat}|${cfg.includeCrossJurisdiction}|${cfg.turnoFiltro?.ordinal ?: -1}|${cfg.holidayMode}|${cfg.holidayDates.hashCode()}|${calendarProvider.todayArgentina()}"
                }
                .collectLatest { (draws, jur, win, cfg) ->
                    if (draws.isEmpty()) return@collectLatest
                    val topDrawKey = draws.firstOrNull()?.let { "${draws.size}|${it.id}|${it.fechaIso}|${it.turno.orden}|${it.cabezaDosCifras}" } ?: "0"
                    val todayArg = calendarProvider.todayArgentina()
                    val calHistoryKey = "$topDrawKey|${cfg.holidayMode}|${cfg.holidayDates.hashCode()}"

                    withContext(Dispatchers.Default) {
                        calendarProvider.updateHolidayConfig(cfg.holidayMode, cfg.holidayDates)
                        if (calHistoryKey != lastCalHistoryKey) {
                            runCatching { calendarProvider.calibrateFromHistory(draws) }
                            lastCalHistoryKey = calHistoryKey
                        }

                        runCatching {
                            statisticalEngine.analyze(
                                allDraws = draws,
                                jurisdiccion = jur,
                                ventana = win,
                                topCount = cfg.topCount,
                                avoidImmediateRepeat = cfg.avoidImmediateRepeat,
                                includeCrossJurisdiction = cfg.includeCrossJurisdiction,
                                referenceDate = todayArg,
                                turnoFiltro = cfg.turnoFiltro,
                                estrategia = cfg.estrategia
                            )
                        }.onSuccess { mainStat ->
                            statResult.value = mainStat
                            analysisError.value = null
                        }.onFailure { err ->
                            analysisError.value = "Error al calcular jugada: ${err.message ?: err::class.java.simpleName}"
                        }

                        val opp = if (jur == Jurisdiccion.PROVINCIA) Jurisdiccion.CIUDAD else Jurisdiccion.PROVINCIA
                        runCatching {
                            statisticalEngine.analyze(
                                allDraws = draws,
                                jurisdiccion = opp,
                                ventana = win,
                                topCount = cfg.topCount,
                                avoidImmediateRepeat = cfg.avoidImmediateRepeat,
                                includeCrossJurisdiction = cfg.includeCrossJurisdiction,
                                referenceDate = todayArg,
                                turnoFiltro = cfg.turnoFiltro,
                                estrategia = cfg.estrategia
                            )
                        }.onSuccess { oppStat ->
                            oppositeResult.value = oppStat
                        }
                    }

                    if (topDrawKey != lastPlusSyncKey) {
                        withContext(Dispatchers.IO) {
                            runCatching { plusBootstrap.syncFromNocturnaProvincia(draws) }
                        }
                        lastPlusSyncKey = topDrawKey
                    }
                }
        }

        // Motor B (independiente): "Cabezas acertadas · Calendario" para las 5 loterías
        // Nunca se cancela al cambiar de lotería, ventana o tamaño de pool del Oráculo
        viewModelScope.launch {
            combine(drawsFlow, configState) { draws, cfg -> draws to cfg }
                .conflate()
                .distinctUntilChangedBy { (draws, cfg) ->
                    val top = draws.firstOrNull()
                    val dk = if (top != null) "${draws.size}|${top.id}|${top.fechaIso}|${top.turno.orden}|${top.cabezaDosCifras}" else "0"
                    "$dk|${calendarProvider.todayArgentina()}|${cfg.estrategia.ordinal}|${cfg.topCount}|${cfg.avoidImmediateRepeat}|${cfg.turnoFiltro?.ordinal ?: -1}"
                }
                .collectLatest { (draws, cfg) ->
                    if (draws.isEmpty()) return@collectLatest
                    val todayArg = calendarProvider.todayArgentina()
                    withContext(Dispatchers.Default) {
                        runCatching {
                            CalendarPerformanceEngine.evaluarQuinielasCalendario(
                                allDraws = draws,
                                today = todayArg,
                                estrategia = cfg.estrategia,
                                topCount = cfg.topCount,
                                avoidImmediateRepeat = cfg.avoidImmediateRepeat,
                                turnoFiltro = cfg.turnoFiltro
                            )
                        }.onSuccess { calSummary ->
                            _quinielaCalendarState.value = calSummary
                            _calendarError.value = null
                        }.onFailure { err ->
                            _calendarError.value = "Error en calendario: ${err.message ?: err::class.java.simpleName}"
                        }
                    }
                }
        }

        // Motor C (independiente): Oráculo 5 loterías + registro pre-sorteo no bloqueante
        viewModelScope.launch {
            combine(drawsFlow, selectedJurisdiccion, oraclePoolSize) { draws, jur, pSize ->
                Triple(draws, jur, pSize)
            }
                .conflate()
                .distinctUntilChangedBy { (draws, jur, pSize) ->
                    val top = draws.firstOrNull()
                    val dk = if (top != null) "${draws.size}|${top.id}|${top.fechaIso}|${top.turno.orden}|${top.cabezaDosCifras}" else "0"
                    "$dk|${jur.ordinal}|$pSize|${calendarProvider.todayArgentina()}"
                }
                .collectLatest { (draws, jur, pSize) ->
                    if (draws.isEmpty()) return@collectLatest
                    val todayArg = calendarProvider.todayArgentina()
                    val rawOracle = withContext(Dispatchers.Default) {
                        runCatching {
                            OracleCrossEngine.analyze(
                                allDraws = draws,
                                jurisdiccion = jur,
                                today = todayArg,
                                poolSize = pSize
                            )
                        }.onFailure { err ->
                            oracleError.value = "Error en Oráculo: ${err.message ?: err::class.java.simpleName}"
                        }.getOrNull()
                    } ?: return@collectLatest

                    // Publicar inmediatamente antes del registro en disco
                    oracleError.value = null
                    oracleResult.value = rawOracle

                    val preSummary = withContext(Dispatchers.IO) {
                        runCatching {
                            val batch = ArrayList<OraclePredictionStore.BatchItem>(rawOracle.resumen5Quinielas.size + 1)
                            for (qp in rawOracle.resumen5Quinielas) {
                                if (qp.jurisdiccion != jur) {
                                    batch.add(
                                        OraclePredictionStore.BatchItem(
                                            jurisdiccion = qp.jurisdiccion,
                                            poolSize = pSize,
                                            baseFechaIso = qp.ultimoFechaIso,
                                            baseTurnoLabel = qp.ultimoTurnoLabel,
                                            picks = qp.numeros
                                        )
                                    )
                                }
                            }
                            batch.add(
                                OraclePredictionStore.BatchItem(
                                    jurisdiccion = jur,
                                    poolSize = pSize,
                                    baseFechaIso = rawOracle.ultimoFechaIso,
                                    baseTurnoLabel = rawOracle.ultimoTurnoLabel,
                                    picks = rawOracle.consensoPicks
                                )
                            )
                            oraclePredictionStore.recordAndEvaluateBatch(
                                allDraws = draws,
                                items = batch,
                                targetJurisdiccion = jur,
                                targetPoolSize = pSize
                            )
                        }.getOrDefault(rawOracle.preDrawSummary)
                    }
                    if (oracleResult.value?.ultimoFechaIso == rawOracle.ultimoFechaIso &&
                        oracleResult.value?.jurisdiccion == rawOracle.jurisdiccion &&
                        oracleResult.value?.poolSize == rawOracle.poolSize
                    ) {
                        oracleResult.value = rawOracle.copy(preDrawSummary = preSummary)
                    }
                }
        }

        // Recálculo automático del motor predictivo Plus cada vez que cambia el historial o parámetros
        viewModelScope.launch {
            var lastPlusCalKey = ""
            combine(plusHistoryFlow, plusVentanaState, plusPesosState, plusTopCombosState, plusEstrategiaState) { hist, win, pesos, topN, est ->
                arrayOf<Any>(hist, win, pesos, topN, est)
            }.conflate().distinctUntilChangedBy { arr ->
                @Suppress("UNCHECKED_CAST")
                val hist = arr[0] as List<PlusSorteo>
                val win = arr[1] as VentanaPlus
                val pesos = arr[2] as PlusPesosMotor
                val topN = arr[3] as Int
                val est = arr[4] as PlusEstrategia
                "${hist.size}|${hist.firstOrNull()?.fechaIso ?: ""}|${win.name}|${pesos.hashCode()}|$topN|${est.name}"
            }.collectLatest { arr ->
                @Suppress("UNCHECKED_CAST")
                val hist = arr[0] as List<PlusSorteo>
                val win = arr[1] as VentanaPlus
                val pesos = arr[2] as PlusPesosMotor
                val topN = arr[3] as Int
                val est = arr[4] as PlusEstrategia
                val computed = withContext(Dispatchers.Default) {
                    runCatching {
                        QuinielaPlusAnalyticsEngine.analyze(
                            allDrawsDesc = hist,
                            ventana = win,
                            pesos = pesos,
                            topCombinaciones = topN,
                            estrategia = est
                        )
                    }.getOrNull()
                }
                if (computed != null) {
                    plusAnalisisState.value = computed
                }
                val todayArg = calendarProvider.todayArgentina()
                val plusCalKey = "${hist.size}|${hist.firstOrNull()?.fechaIso ?: ""}|${est.name}|$todayArg"
                if (plusCalKey != lastPlusCalKey || _plusCalendarState.value == null) {
                    val computedCal = withContext(Dispatchers.Default) {
                        runCatching {
                            CalendarPerformanceEngine.evaluarPlus3BoletasCalendario(
                                historial = hist,
                                today = todayArg,
                                estrategia = est
                            )
                        }.getOrNull()
                    }
                    if (computedCal != null) {
                        _plusCalendarState.value = computedCal
                        lastPlusCalKey = plusCalKey
                    }
                }
            }
        }
    }

    private fun buildMeaningsStats(
        draws: List<SorteoDomain>,
        jur: Jurisdiccion,
        stat: ResultadoEstadistico?
    ): List<NumeroConStats> {
        val counts = IntArray(100)
        val lastIdx = IntArray(100) { -1 }
        val lastDate = Array(100) { "--" }
        val seen = BooleanArray(100)
        var jurCount = 0

        for (d in draws) {
            if (d.loteria != jur) continue
            val idx = jurCount++
            seen.fill(false)
            for (num4 in d.numeros) {
                val n2 = num4.takeLast(2).toIntOrNull() ?: continue
                if (n2 in 0..99) {
                    counts[n2]++
                    if (!seen[n2]) {
                        seen[n2] = true
                        if (lastIdx[n2] == -1) {
                            lastIdx[n2] = idx
                            lastDate[n2] = d.fechaIso
                        }
                    }
                }
            }
        }
        val topSet = stat?.candidatos?.map { it.numero }?.toSet().orEmpty()
        return QuinielaMeanings.todos.map { sig ->
            val idxNum = sig.numero.toIntOrNull() ?: 0
            val gap = if (lastIdx[idxNum] >= 0) lastIdx[idxNum] else jurCount
            NumeroConStats(
                significado = sig,
                apariciones = counts[idxNum],
                atrasoSorteos = gap,
                ultimaFecha = lastDate[idxNum],
                enTopMotor = sig.numero in topSet
            )
        }
    }

    private fun evaluateTicketsAgainstDraws(tickets: List<BoletaJugada>, draws: List<SorteoDomain>): List<BoletaJugada> {
        if (tickets.isEmpty()) return emptyList()
        val drawByKey = HashMap<String, SorteoDomain>(tickets.size * 2)
        val neededDates = tickets.mapTo(HashSet()) { it.fechaIso }
        for (d in draws) {
            if (d.fechaIso in neededDates) {
                drawByKey["${d.loteria.dbValue}_${d.fechaIso}_${d.turno.dbValue}"] = d
            }
        }
        return tickets.map { t ->
            val match = drawByKey["${t.jurisdiccion.dbValue}_${t.fechaIso}_${t.turno.dbValue}"]
            if (match == null) {
                t
            } else {
                val aciertos = t.numeros.filter { n ->
                    val clean = n.trim()
                    match.numeros.any { it.endsWith(clean) || it == clean }
                }
                t.copy(aciertos = aciertos, controlado = true)
            }
        }
    }

    fun onAppResumed() {
        val now = System.currentTimeMillis()
        if (now - lastAutoSyncMillis > 120_000L) {
            refreshFromSources(includeDirectScrape = true)
        }
    }

    fun selectJurisdiccion(jur: Jurisdiccion) {
        selectedJurisdiccion.value = jur
        val currentTurno = configState.value.turnoFiltro
        if (currentTurno != null && currentTurno !in jur.turnosOficiales()) {
            updateConfig { it.copy(turnoFiltro = null) }
        }
    }

    fun selectOraclePoolSize(size: Int) {
        val safe = size.coerceIn(3, 10)
        oraclePoolSize.value = safe
        updateConfig { it.copy(oraclePoolSize = safe) }
    }

    fun selectVentana(win: VentanaAnalisis) {
        selectedVentana.value = win
    }

    fun retryAnalysis() {
        analysisError.value = null
        _calendarError.value = null
        oracleError.value = null
        val draws = drawsFlow.value
        if (draws.isEmpty()) {
            refreshFromSources(includeDirectScrape = true, manual = true)
            return
        }
        val jur = selectedJurisdiccion.value
        val win = selectedVentana.value
        val cfg = configState.value
        val pSize = oraclePoolSize.value
        val todayArg = calendarProvider.todayArgentina()
        viewModelScope.launch(Dispatchers.Default) {
            runCatching {
                statisticalEngine.analyze(
                    allDraws = draws,
                    jurisdiccion = jur,
                    ventana = win,
                    topCount = cfg.topCount,
                    avoidImmediateRepeat = cfg.avoidImmediateRepeat,
                    includeCrossJurisdiction = cfg.includeCrossJurisdiction,
                    referenceDate = todayArg,
                    turnoFiltro = cfg.turnoFiltro,
                    estrategia = cfg.estrategia
                )
            }.onSuccess { statResult.value = it; analysisError.value = null }
                .onFailure { analysisError.value = "Error al calcular jugada: ${it.message ?: it::class.java.simpleName}" }

            runCatching {
                CalendarPerformanceEngine.evaluarQuinielasCalendario(
                    allDraws = draws,
                    today = todayArg,
                    estrategia = cfg.estrategia,
                    topCount = cfg.topCount,
                    avoidImmediateRepeat = cfg.avoidImmediateRepeat,
                    turnoFiltro = cfg.turnoFiltro
                )
            }.onSuccess { _quinielaCalendarState.value = it; _calendarError.value = null }
                .onFailure { _calendarError.value = "Error en calendario: ${it.message ?: it::class.java.simpleName}" }

            runCatching {
                OracleCrossEngine.analyze(
                    allDraws = draws,
                    jurisdiccion = jur,
                    today = todayArg,
                    poolSize = pSize
                )
            }.onSuccess { if (it != null) oracleResult.value = it; oracleError.value = null }
                .onFailure { oracleError.value = "Error en Oráculo: ${it.message ?: it::class.java.simpleName}" }
        }
    }

    fun refreshFromSources(includeDirectScrape: Boolean = true, manual: Boolean = false) {
        if (isSyncing.value) return
        lastAutoSyncMillis = System.currentTimeMillis()
        viewModelScope.launch {
            isSyncing.value = true
            val report: SyncReport = runCatching {
                dataSourcesManager.syncAllSources(includeDirectScrape)
            }.getOrElse { err ->
                SyncReport(0, 0, true, "Error de red (${err::class.java.simpleName}) · Usando historial local.")
            }
            if (report.nuevosGuardados > 0 || !plusInitStarted) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        plusBootstrap.ensureInitialized()
                        val cached = drawsFlow.value
                        val freshDraws = if (cached.isNotEmpty() && report.nuevosGuardados == 0) {
                            cached
                        } else {
                            db.sorteoDao().getAllOnce().mapNotNull { it.toDomain() }
                        }
                        plusBootstrap.syncFromNocturnaProvincia(freshDraws)
                    }
                }
            }
            val totalLoaded = drawsFlow.value.size
            offlineMode.value = report.offlineFallback
            syncBanner.value = when {
                report.offlineFallback -> "Sin conexión · $totalLoaded sorteos"
                report.nuevosGuardados > 0 -> "5 loterías · +${report.nuevosGuardados} nuevos"
                else -> "Al día · $totalLoaded sorteos"
            }
            if (manual) {
                toastMessage.value = when {
                    report.offlineFallback -> "${report.mensajeEstado} ($totalLoaded sorteos locales)"
                    report.nuevosGuardados > 0 -> "Actualizado: +${report.nuevosGuardados} sorteos nuevos."
                    else -> "Historial al día ($totalLoaded sorteos). Santa Fe/Cba/Mvd dependen del scrape directo."
                }
            }
            isSyncing.value = false
        }
    }

    fun updateConfig(transform: (ConfiguracionApp) -> ConfiguracionApp) {
        val updated = transform(configState.value)
        configState.value = updated
        calendarProvider.updateHolidayConfig(updated.holidayMode, updated.holidayDates)
        viewModelScope.launch(Dispatchers.IO) {
            ticketStore.saveConfig(updated)
            runCatching {
                com.quinielazero.app.notifications.NotificationScheduler.scheduleAll(getApplication(), updated)
            }
        }
    }

    fun addTicket(
        jurisdiccion: Jurisdiccion,
        turno: TurnoSorteo,
        rawNumbers: String,
        montoArs: Double,
        fechaIso: String = calendarProvider.todayArgentina().toString(),
        codigoBarras: String = ""
    ) {
        if (turno !in jurisdiccion.turnosOficiales()) {
            toastMessage.value = "${jurisdiccion.label} no sortea en turno ${turno.label}."
            return
        }
        val cleanNums = rawNumbers.split(",", " ", ";")
            .map { it.trim().filter(Char::isDigit) }
            .filter { it.length in 2..4 }
            .distinct()
        if (cleanNums.isEmpty()) {
            toastMessage.value = "Ingresá al menos un número válido de 2 a 4 cifras."
            return
        }
        val boleta = BoletaJugada(
            id = UUID.randomUUID().toString(),
            fechaIso = fechaIso,
            jurisdiccion = jurisdiccion,
            turno = turno,
            numeros = cleanNums,
            montoArs = montoArs.coerceAtLeast(0.0),
            codigoBarras = codigoBarras.trim()
        )
        val merged = evaluateTicketsAgainstDraws(listOf(boleta) + ticketsState.value, uiState.value.allDraws)
        ticketsState.value = merged
        viewModelScope.launch(Dispatchers.IO) { ticketStore.saveTickets(merged) }
        toastMessage.value = "Boleta guardada de forma cifrada."
    }

    fun deleteTicket(id: String) {
        val updated = ticketsState.value.filterNot { it.id == id }
        ticketsState.value = updated
        viewModelScope.launch(Dispatchers.IO) { ticketStore.saveTickets(updated) }
    }

    fun togglePlusNumber(num2: String) {
        val clean = num2.trim().takeLast(2).padStart(2, '0')
        val current = plusNumbersState.value.toMutableList()
        if (clean in current) {
            current.remove(clean)
        } else if (current.size < 8) {
            current.add(clean)
        } else {
            toastMessage.value = "Quiniela Plus permite 8 números. Tocá uno arriba para liberarlo."
            return
        }
        plusNumbersState.value = current.sorted()
    }

    fun autocompletarPlusDesdeMotor(seed: Int = 0) {
        val analisis = plusAnalisisState.value
        if (analisis != null && analisis.tieneDatos && analisis.combinacionesSugeridas.isNotEmpty()) {
            val combos = analisis.combinacionesSugeridas
            plusNumbersState.value = combos[seed.mod(combos.size)].numeros
            return
        }
        val stat = statResult.value ?: return
        plusNumbersState.value = QuinielaPlusEngine.autocompletarDesdeMotor(
            stat.candidatos,
            stat.numerosFrios,
            semillaExtra = seed
        )
    }

    fun setPlusBoletasCount(count: Int) {
        plusBoletasCount.value = count.coerceIn(1, 20)
    }

    // -------------------------------------------------------------------------
    // ACCIONES DEL MÓDULO QUINIELA PLUS (Control, Historial, Análisis)
    // -------------------------------------------------------------------------
    fun selectPlusSubTab(tab: PlusSubTab) {
        plusActiveSubTabState.value = tab
        viewModelScope.launch(Dispatchers.IO) {
            plusPrefsStore.saveActiveSubTab(tab)
        }
    }

    fun onQuinielaPlusOpened() {
        if (plusInitStarted) return
        plusInitStarted = true
        viewModelScope.launch {
            val imported = plusBootstrap.ensureInitialized()
            val currentDraws = runCatching { drawsFlow.first() }.getOrElse { emptyList() }
            plusBootstrap.syncFromNocturnaProvincia(currentDraws)
            plusReadyState.value = true
            if (imported > 0) {
                toastMessage.value = "Historial de Quiniela Plus actualizado ($imported sorteos)."
            }
        }
    }

    fun saveOrUpdatePlusJugada(
        fechaRaw: String,
        numerosInput: List<String>,
        modalidad: ModalidadPlus,
        montoApostado: Double,
        notas: String
    ): Boolean {
        val fechaIso = QuinielaPlusCsvParser.normalizeDateIso(fechaRaw)
        if (fechaIso == null) {
            toastMessage.value = "Fecha inválida. Usá formato DD/MM/AAAA (ej: 21/12/2026)."
            return false
        }
        val cleanNums = numerosInput
            .mapNotNull { tok ->
                val d = tok.trim().filter(Char::isDigit)
                if (d.isEmpty()) null else d.takeLast(2).padStart(2, '0')
            }
            .filter { it.toIntOrNull() in 0..99 }
            .distinct()

        val minRequired = if (modalidad == ModalidadPlus.CABEZA_EXACTA) 1 else 8
        if (cleanNums.size < minRequired || cleanNums.size > 8) {
            toastMessage.value = if (modalidad == ModalidadPlus.CABEZA_EXACTA) {
                "Ingresá entre 1 y 8 números de 2 cifras (00–99)."
            } else {
                "${modalidad.label} requiere exactamente 8 números distintos (tenés ${cleanNums.size}/8)."
            }
            return false
        }

        val editing = plusEditingJugadaState.value
        val item = PlusJugada(
            id = editing?.id ?: UUID.randomUUID().toString(),
            fechaIso = fechaIso,
            numeros = cleanNums.sorted(),
            modalidad = modalidad,
            montoApostado = montoApostado.coerceAtLeast(0.0),
            notas = notas.trim()
        )
        val updated = if (editing != null) {
            plusJugadasRawState.value.map { if (it.id == editing.id) item else it }
        } else {
            listOf(item) + plusJugadasRawState.value
        }.sortedByDescending { it.fechaIso }

        plusJugadasRawState.value = updated
        viewModelScope.launch(Dispatchers.IO) { plusPrefsStore.saveJugadas(updated) }
        plusEditingJugadaState.value = null
        toastMessage.value = if (editing != null) "Jugada Plus actualizada." else "Jugada Plus guardada y evaluada."
        return true
    }

    fun startEditPlusJugada(jugada: PlusJugada) {
        plusEditingJugadaState.value = jugada
        if (jugada.numeros.isNotEmpty()) {
            plusNumbersState.value = jugada.numeros
        }
    }

    fun cancelEditPlusJugada() {
        plusEditingJugadaState.value = null
    }

    fun deletePlusJugada(id: String) {
        val updated = plusJugadasRawState.value.filterNot { it.id == id }
        plusJugadasRawState.value = updated
        viewModelScope.launch(Dispatchers.IO) { plusPrefsStore.saveJugadas(updated) }
        if (plusEditingJugadaState.value?.id == id) {
            plusEditingJugadaState.value = null
        }
        toastMessage.value = "Jugada eliminada."
    }

    fun updatePlusReglasPremios(transform: (PlusReglasPremios) -> PlusReglasPremios) {
        val updated = transform(plusReglasState.value)
        plusReglasState.value = updated
        viewModelScope.launch(Dispatchers.IO) { plusPrefsStore.saveReglas(updated) }
    }

    fun cargarCombinacionEnControl(numeros: List<String>) {
        plusNumbersState.value = numeros.map { it.takeLast(2).padStart(2, '0') }.distinct().take(8).sorted()
        toastMessage.value = "Combinación cargada en la boleta de Control de Jugadas."
    }

    fun importPlusFileContent(rawText: String, fileName: String) {
        viewModelScope.launch(Dispatchers.Default) {
            when (val res = QuinielaPlusCsvParser.parseFlexibleImport(rawText, fileName)) {
                is PlusCsvImportResult.Success -> applyPlusImportSuccess(res.sorteos, res.sourceLabel, res.skippedRows)
                is PlusCsvImportResult.NeedsMapping -> plusPendingMappingState.value = res.suggestion
                is PlusCsvImportResult.Error -> toastMessage.value = res.message
            }
        }
    }

    fun confirmPlusCsvMapping(dateCol: Int, numberCols: List<Int>, packedCol: Int?) {
        val pending = plusPendingMappingState.value ?: return
        viewModelScope.launch(Dispatchers.Default) {
            when (
                val res = QuinielaPlusCsvParser.parseWithMapping(
                    rawText = pending.rawContent,
                    fileName = pending.fileName,
                    delimiter = pending.delimiter,
                    hasHeader = pending.hasHeader,
                    dateCol = dateCol,
                    numberCols = numberCols,
                    packedCol = packedCol
                )
            ) {
                is PlusCsvImportResult.Success -> {
                    plusPendingMappingState.value = null
                    applyPlusImportSuccess(res.sorteos, res.sourceLabel, res.skippedRows)
                }
                is PlusCsvImportResult.Error -> {
                    toastMessage.value = res.message
                }
                is PlusCsvImportResult.NeedsMapping -> Unit
            }
        }
    }

    fun dismissPlusCsvMapping() {
        plusPendingMappingState.value = null
    }

    private suspend fun applyPlusImportSuccess(sorteos: List<PlusSorteo>, sourceLabel: String, skippedRows: Int) {
        val existingDates = db.plusSorteoDao().getAllOnce().map { it.fechaIso }.toSet()
        val nuevos = sorteos.count { it.fechaIso !in existingDates }
        val actualizados = sorteos.size - nuevos
        val entities = sorteos.map { PlusSorteoEntity.fromDomain(it) }
        db.withTransaction {
            entities.chunked(400).forEach { chunk -> db.plusSorteoDao().upsertAll(chunk) }
        }
        val skipNote = if (skippedRows > 0) " ($skippedRows filas omitidas)" else ""
        toastMessage.value = "Importación $sourceLabel: +$nuevos nuevos, $actualizados actualizados por fecha$skipNote."
    }

    fun deletePlusSorteo(fechaIso: String) {
        viewModelScope.launch(Dispatchers.IO) {
            plusPrefsStore.markManuallyDeletedDate(fechaIso)
            db.plusSorteoDao().deleteByFecha(fechaIso)
        }
        toastMessage.value = "Sorteo ${formatFechaAr(fechaIso)} eliminado del historial Plus."
    }

    fun clearAllPlusHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            db.plusSorteoDao().deleteAll()
            plusPrefsStore.setBootstrapDone(true)
        }
        toastMessage.value = "Historial de Quiniela Plus vaciado."
    }

    fun reimportBaseCsvToPlus() {
        viewModelScope.launch {
            val count = plusBootstrap.reimportarCsvBase()
            toastMessage.value = if (count > 0) {
                "CSV histórico importado automáticamente ($count sorteos)."
            } else {
                "No se encontraron registros en el CSV base."
            }
        }
    }

    fun exportPlusHistoryCsv() {
        viewModelScope.launch {
            val draws = uiState.value.plusModule.historial
            if (draws.isEmpty()) {
                toastMessage.value = "No hay sorteos en Quiniela Plus para exportar."
                return@launch
            }
            val file = exportManager.exportPlusCsvAndShare(draws)
            exportManager.shareFile(file, "text/csv")
        }
    }

    fun selectPlusVentana(ventana: VentanaPlus) {
        plusVentanaState.value = ventana
    }

    fun selectPlusEstrategia(estrategia: PlusEstrategia) {
        plusEstrategiaState.value = estrategia
    }

    fun optimizarBoletaPlus() {
        val ranking = plusAnalisisState.value?.rankingCandidatos.orEmpty()
        val optimized = QuinielaPlusEngine.optimizarBoleta(plusNumbersState.value, ranking)
        plusNumbersState.value = optimized
        val audit = QuinielaPlusEngine.auditarBoleta(optimized)
        toastMessage.value = "Boleta optimizada · ${audit.resumenCorto}"
    }

    fun updatePlusPesos(pesos: PlusPesosMotor) {
        plusPesosState.value = pesos
        viewModelScope.launch(Dispatchers.IO) { plusPrefsStore.savePesos(pesos) }
    }

    fun setPlusTopCombinaciones(count: Int) {
        plusTopCombosState.value = count.coerceIn(1, 8)
    }

    fun exportCsv() {
        viewModelScope.launch {
            val draws = uiState.value.allDraws.take(2500)
            val file = exportManager.exportCsvAndShare(draws)
            exportManager.shareFile(file, "text/csv")
        }
    }

    fun exportPdf() {
        viewModelScope.launch {
            val draws = uiState.value.allDraws
            val file = exportManager.exportPdfAndShare(draws)
            exportManager.shareFile(file, "application/pdf")
        }
    }

    fun consumeToast() {
        toastMessage.value = null
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

private data class CoreMeta(
    val booting: Boolean,
    val syncing: Boolean,
    val jur: Jurisdiccion,
    val win: VentanaAnalisis,
    val cfg: ConfiguracionApp,
    val banner: String,
    val offline: Boolean,
    val toast: String?,
    val analysisError: String?,
    val calendarError: String?,
    val oracleError: String?
)

private data class InitPayload(
    val cfg: ConfiguracionApp,
    val tickets: List<BoletaJugada>,
    val tab: PlusSubTab,
    val jugadas: List<PlusJugada>,
    val reglas: PlusReglasPremios,
    val pesos: PlusPesosMotor
)
