package com.quinielazero.app.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.quinielazero.app.core.model.Jurisdiccion
import com.quinielazero.app.core.model.SorteoDomain
import com.quinielazero.app.core.model.TurnoSorteo
import com.quinielazero.app.core.model.formatFechaAr
import com.quinielazero.app.core.model.horaOficial
import com.quinielazero.app.core.model.turnosOficiales
import com.quinielazero.app.core.plus.PlusSorteo
import com.quinielazero.app.core.scanner.TicketScanParser
import com.quinielazero.app.ui.theme.VerifiedGreen
import java.io.File

private fun createTempScanUri(context: Context): Uri {
    val dir = File(context.cacheDir, "scans").apply { mkdirs() }
    val file = File(dir, "boleta_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun runMlKitScan(
    context: Context,
    uri: Uri,
    onDone: (text: String, barcode: String, error: String?) -> Unit
) {
    val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrElse {
        onDone("", "", "No se pudo abrir la imagen seleccionada.")
        return
    }
    val textClient = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    val barcodeClient = BarcodeScanning.getClient()

    var detectedText = ""
    var detectedBarcode = ""
    var finished = 0
    var errMsg: String? = null

    fun maybeComplete() {
        finished++
        if (finished >= 2) {
            runCatching { textClient.close() }
            runCatching { barcodeClient.close() }
            onDone(detectedText, detectedBarcode, errMsg)
        }
    }

    textClient.process(image)
        .addOnSuccessListener { result -> detectedText = result.text.orEmpty() }
        .addOnFailureListener { errMsg = "No se pudo leer el texto de la boleta." }
        .addOnCompleteListener { maybeComplete() }

    barcodeClient.process(image)
        .addOnSuccessListener { barcodes ->
            detectedBarcode = barcodes.firstNotNullOfOrNull { it.rawValue?.trim()?.takeIf(String::isNotEmpty) }.orEmpty()
        }
        .addOnCompleteListener { maybeComplete() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TicketScannerDialog(
    initialPlusMode: Boolean,
    defaultFechaIso: String,
    allDraws: List<SorteoDomain>,
    plusHistory: List<PlusSorteo>,
    onDismiss: () -> Unit,
    onSaveRegularTicket: ((Jurisdiccion, TurnoSorteo, String, String, Double, String) -> Unit)? = null,
    onLoadPlusTicket: ((String, List<String>, String) -> Unit)? = null
) {
    val context = LocalContext.current
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    var hasScanned by remember { mutableStateOf(false) }

    var isPlusMode by remember { mutableStateOf(initialPlusMode) }
    var jur by remember { mutableStateOf(Jurisdiccion.PROVINCIA) }
    var turno by remember { mutableStateOf(TurnoSorteo.NOCTURNA) }
    var fechaInput by remember { mutableStateOf(formatFechaAr(defaultFechaIso)) }
    var numsInput by remember { mutableStateOf("") }
    var montoInput by remember { mutableStateOf(if (initialPlusMode) "1000" else "500") }
    var barcodeTxt by remember { mutableStateOf("") }
    var alcance by remember { mutableIntStateOf(1) }

    fun procesarUri(uri: Uri) {
        scanning = true
        scanMessage = null
        runMlKitScan(context, uri) { text, barcode, error ->
            scanning = false
            if (error != null && text.isBlank() && barcode.isBlank()) {
                scanMessage = error
                return@runMlKitScan
            }
            val parsed = TicketScanParser.parseTicketText(text, barcode, preferPlus = initialPlusMode)
            hasScanned = true
            isPlusMode = if (initialPlusMode) true else parsed.esQuinielaPlus
            parsed.loteria?.let { detectedJur ->
                jur = detectedJur
                if (turno !in detectedJur.turnosOficiales()) {
                    turno = detectedJur.turnosOficiales().last()
                }
            }
            parsed.turno?.let { detectedTurno ->
                if (detectedTurno in jur.turnosOficiales()) turno = detectedTurno
            }
            parsed.fechaIso?.let { fechaInput = formatFechaAr(it) }
            parsed.alcanceSugerido?.let { alcance = it }
            if (parsed.numerosCandidatos.isNotEmpty()) {
                numsInput = parsed.numerosCandidatos.joinToString(" ")
            }
            if (parsed.codigoBarras.isNotEmpty()) {
                barcodeTxt = parsed.codigoBarras
            }
            scanMessage = when {
                parsed.numerosCandidatos.isEmpty() && barcode.isNotEmpty() ->
                    "Código leído. Revisá o escribí los números jugados para comparar."
                parsed.numerosCandidatos.isNotEmpty() ->
                    "Lectura lista. Verificá los datos antes de guardar o comparar."
                else -> "No se detectaron números claros. Probá con mejor luz o cargalos a mano."
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingPhotoUri
        if (ok && uri != null) {
            procesarUri(uri)
        }
    }

    fun launchCamera() {
        val uri = runCatching { createTempScanUri(context) }.getOrNull() ?: run {
            scanMessage = "No se pudo abrir la cámara en este dispositivo."
            return
        }
        pendingPhotoUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera() else scanMessage = "Se necesita permiso de cámara para fotografiar la boleta."
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) procesarUri(uri)
    }

    val fechaIsoEvaluar = remember(fechaInput, defaultFechaIso) {
        TicketScanParser.parseFechaUsuarioAIso(fechaInput) ?: defaultFechaIso
    }
    val cleanNums = remember(numsInput, isPlusMode) {
        numsInput.split(",", " ", ";", "\n")
            .map { it.trim().filter(Char::isDigit) }
            .filter { if (isPlusMode) it.length in 1..2 else it.length in 2..4 }
            .map { if (isPlusMode) it.padStart(2, '0').takeLast(2) else it }
            .distinct()
    }

    val checkRegular = remember(isPlusMode, jur, turno, fechaIsoEvaluar, cleanNums, alcance, allDraws) {
        if (isPlusMode) null
        else {
            val sorteo = allDraws.firstOrNull {
                it.loteria == jur && it.fechaIso == fechaIsoEvaluar && it.turno == turno
            }
            TicketScanParser.evaluarBoletaEnExtracto(cleanNums, alcance, sorteo)
        }
    }

    val checkPlus = remember(isPlusMode, fechaIsoEvaluar, cleanNums, plusHistory) {
        if (!isPlusMode) null
        else {
            val sorteo = plusHistory.firstOrNull { it.fechaIso == fechaIsoEvaluar }
            TicketScanParser.evaluarPlusEnExtracto(cleanNums, sorteo)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Escanear boleta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Sacá una foto o elegí una imagen de la boleta para leer los números y el código de barras en el teléfono (offline).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (ok) launchCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cámara", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Galería", fontSize = 12.sp)
                    }
                }

                if (scanning) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Leyendo texto y código de barras…", style = MaterialTheme.typography.bodySmall)
                    }
                }

                scanMessage?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }

                // Modo: 5 loterías o Quiniela Plus
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !isPlusMode,
                        onClick = { isPlusMode = false },
                        label = { Text("5 Loterías") }
                    )
                    FilterChip(
                        selected = isPlusMode,
                        onClick = { isPlusMode = true },
                        label = { Text("Quiniela Plus") }
                    )
                }

                if (!isPlusMode) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Jurisdiccion.entries.forEach { j ->
                            FilterChip(
                                selected = jur == j,
                                onClick = {
                                    jur = j
                                    if (turno !in j.turnosOficiales()) turno = j.turnosOficiales().last()
                                },
                                label = { Text(if (j == Jurisdiccion.MONTEVIDEO) "${j.label} (3D)" else j.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        jur.turnosOficiales().forEach { t ->
                            FilterChip(
                                selected = turno == t,
                                onClick = { turno = t },
                                label = { Text("${t.label} ${jur.horaOficial(t)}", fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1 to "Cabeza", 5 to "A los 5", 10 to "A los 10", 20 to "A los 20").forEach { (alc, lbl) ->
                            FilterChip(
                                selected = alcance == alc,
                                onClick = { alcance = alc },
                                label = { Text(lbl, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = fechaInput,
                    onValueChange = { fechaInput = it },
                    label = { Text("Fecha del sorteo (DD/MM/AAAA)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = numsInput,
                    onValueChange = { numsInput = it },
                    label = {
                        Text(
                            if (isPlusMode) "8 números de 2 cifras (separados por espacio)"
                            else if (jur == Jurisdiccion.MONTEVIDEO) "Números jugados (2 o 3 cifras)"
                            else "Números jugados (2 a 4 cifras)"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = barcodeTxt,
                    onValueChange = { barcodeTxt = it },
                    label = { Text("Código de barras / ticket (respaldo)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!isPlusMode && onSaveRegularTicket != null) {
                    OutlinedTextField(
                        value = montoInput,
                        onValueChange = { montoInput = it.filter(Char::isDigit) },
                        label = { Text("Monto (ARS)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Comparación automática en vivo contra los resultados oficiales guardados en la app
                if (cleanNums.isNotEmpty() || hasScanned) {
                    HorizontalDivider()
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Verificación orientativa", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            if (isPlusMode && checkPlus != null) {
                                val (found, hits) = checkPlus
                                if (!found) {
                                    Text("No hay extracto de Nocturna Provincia guardado para ${formatFechaAr(fechaIsoEvaluar)}.", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    Text(
                                        "${hits.size} acierto(s) en ${cleanNums.size} números: ${if (hits.isEmpty()) "ninguno" else hits.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (hits.size >= 5) VerifiedGreen else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else if (checkRegular != null) {
                                if (!checkRegular.sorteoEncontrado) {
                                    Text("Todavía no está cargado el extracto oficial de ${jur.label} · ${turno.label} (${formatFechaAr(fechaIsoEvaluar)}).", style = MaterialTheme.typography.bodySmall)
                                } else if (checkRegular.aciertos.isEmpty()) {
                                    Text("Cabeza real: ${checkRegular.cabezaReal}. Sin coincidencias en los primeros ${checkRegular.alcance} premios.", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    Text(
                                        "Cabeza real: ${checkRegular.cabezaReal}. Coincidencias encontradas:",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VerifiedGreen
                                    )
                                    checkRegular.aciertos.take(8).forEach { h ->
                                        val posLbl = if (h.posicionPremio == 1) "Cabeza (#1)" else "Posición #${h.posicionPremio}"
                                        Text("• ${h.numeroJugado} -> ${h.extractoMatch} ($posLbl)", style = MaterialTheme.typography.labelSmall, color = VerifiedGreen)
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "La validación oficial para cobro es siempre la de la agencia.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isPlusMode && onLoadPlusTicket != null) {
                Button(
                    onClick = {
                        onLoadPlusTicket(fechaIsoEvaluar, cleanNums.take(8), barcodeTxt)
                        onDismiss()
                    },
                    enabled = cleanNums.isNotEmpty()
                ) { Text("Cargar en Plus") }
            } else if (!isPlusMode && onSaveRegularTicket != null) {
                Button(
                    onClick = {
                        onSaveRegularTicket(
                            jur,
                            turno,
                            fechaIsoEvaluar,
                            cleanNums.joinToString(", "),
                            montoInput.toDoubleOrNull() ?: 0.0,
                            barcodeTxt
                        )
                        onDismiss()
                    },
                    enabled = cleanNums.isNotEmpty()
                ) { Text("Guardar boleta") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
