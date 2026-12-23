package com.quinielazero.app.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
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
import com.quinielazero.app.ui.theme.GoldBright
import com.quinielazero.app.ui.theme.VerifiedGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.resume

private const val MAX_SCAN_DIMENSION_PX = 1600
private const val SCAN_TIMEOUT_MS = 18_000L

private data class MlScanOutcome(
    val text: String = "",
    val barcode: String = "",
    val error: String? = null
)

private data class DecodedScanBitmap(
    val bitmap: Bitmap,
    val rotationDegrees: Int
)

private fun createTempScanFile(context: Context): File {
    val dir = File(context.cacheDir, "scans").apply { mkdirs() }
    // Limpiar fotos viejas (> 15 min) para no llenar la caché del teléfono
    val cutoff = System.currentTimeMillis() - 15L * 60L * 1000L
    runCatching {
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.lastModified() < cutoff) f.delete()
        }
    }
    return File(dir, "boleta_${System.currentTimeMillis()}.jpg")
}

private fun fileToContentUri(context: Context, file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

private fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
    var sample = 1
    var w = width
    var h = height
    while (w / 2 >= maxDim || h / 2 >= maxDim) {
        sample *= 2
        w /= 2
        h /= 2
    }
    return sample.coerceAtLeast(1)
}

private fun readExifRotation(context: Context, uri: Uri?, file: File?): Int {
    val orientation = runCatching {
        if (file != null && file.exists() && file.length() > 0L) {
            FileInputStream(file).use { ins ->
                ExifInterface(ins).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        } else if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use { ins ->
                ExifInterface(ins).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        } else {
            ExifInterface.ORIENTATION_NORMAL
        }
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    return when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri?, file: File?): DecodedScanBitmap? {
    fun openStream() = when {
        file != null && file.exists() && file.length() > 0L -> FileInputStream(file)
        uri != null -> context.contentResolver.openInputStream(uri)
        else -> null
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching {
        openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
    }.getOrNull() ?: return null

    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_SCAN_DIMENSION_PX)
    val rotation = readExifRotation(context, uri, file)

    val configs = listOf(Bitmap.Config.ARGB_8888, Bitmap.Config.RGB_565)
    for (cfg in configs) {
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = cfg
        }
        val bmp = try {
            openStream()?.use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (_: Throwable) {
            null
        }
        if (bmp != null) {
            return DecodedScanBitmap(bmp, rotation)
        }
    }
    return null
}

private suspend fun <T> Task<T>.awaitSafe(): Result<T> =
    suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(Result.success(result))
        }
        addOnFailureListener { err ->
            if (cont.isActive) cont.resume(Result.failure(err))
        }
        addOnCanceledListener {
            if (cont.isActive) cont.resume(Result.failure(IllegalStateException("Operación cancelada")))
        }
    }

private suspend fun runSafeMlKitScan(decoded: DecodedScanBitmap): MlScanOutcome {
    var detectedText = ""
    var detectedBarcode = ""
    var errorMsg: String? = null

    val image = try {
        InputImage.fromBitmap(decoded.bitmap, decoded.rotationDegrees)
    } catch (_: Throwable) {
        runCatching { decoded.bitmap.recycle() }
        return MlScanOutcome(error = "No se pudo preparar la foto para leerla. Probá con otra imagen o cargala a mano.")
    }

    try {
        // 1. Texto (OCR offline)
        val textClient = try {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        } catch (_: Throwable) {
            null
        }
        if (textClient != null) {
            try {
                val res = withTimeoutOrNull(SCAN_TIMEOUT_MS) { textClient.process(image).awaitSafe() }
                res?.getOrNull()?.let { detectedText = it.text.orEmpty() }
                if (res == null || res.isFailure) {
                    errorMsg = "No se pudo leer el texto con claridad."
                }
            } catch (_: Throwable) {
                errorMsg = "El lector de texto no pudo procesar esta foto."
            } finally {
                runCatching { textClient.close() }
            }
        } else {
            errorMsg = "El lector de texto no está disponible en este teléfono."
        }

        // 2. Código de barras (secuencial para evitar picos de memoria en equipos con poca RAM)
        val barcodeClient = try {
            val opts = BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_CODE_128,
                    Barcode.FORMAT_CODE_39,
                    Barcode.FORMAT_CODE_93,
                    Barcode.FORMAT_CODABAR,
                    Barcode.FORMAT_ITF,
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A,
                    Barcode.FORMAT_UPC_E,
                    Barcode.FORMAT_QR_CODE,
                    Barcode.FORMAT_PDF417,
                    Barcode.FORMAT_DATA_MATRIX
                )
                .build()
            BarcodeScanning.getClient(opts)
        } catch (_: Throwable) {
            null
        }
        if (barcodeClient != null) {
            try {
                val res = withTimeoutOrNull(SCAN_TIMEOUT_MS) { barcodeClient.process(image).awaitSafe() }
                res?.getOrNull()?.let { barcodes ->
                    detectedBarcode = barcodes
                        .firstNotNullOfOrNull { it.rawValue?.trim()?.takeIf(String::isNotEmpty) }
                        .orEmpty()
                }
            } catch (_: Throwable) {
                // El texto igual puede bastar para controlar la boleta
            } finally {
                runCatching { barcodeClient.close() }
            }
        }
    } finally {
        runCatching { decoded.bitmap.recycle() }
    }

    val finalError = if (detectedText.isBlank() && detectedBarcode.isBlank()) {
        errorMsg ?: "No se detectaron números ni código de barras claros. Probá con mejor luz o cargalos a mano."
    } else null
    return MlScanOutcome(text = detectedText, barcode = detectedBarcode, error = finalError)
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
    val scope = rememberCoroutineScope()

    // rememberSaveable evita que se pierda la foto o el diálogo si Android recrea la Activity al abrir la cámara
    var pendingPhotoPath by rememberSaveable { mutableStateOf("") }
    var scanning by remember { mutableStateOf(false) }
    var scanMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var hasScanned by rememberSaveable { mutableStateOf(false) }

    var isPlusMode by rememberSaveable { mutableStateOf(initialPlusMode) }
    var jurName by rememberSaveable { mutableStateOf(Jurisdiccion.PROVINCIA.name) }
    var turnoName by rememberSaveable { mutableStateOf(TurnoSorteo.NOCTURNA.name) }
    var fechaInput by rememberSaveable { mutableStateOf(formatFechaAr(defaultFechaIso)) }
    var numsInput by rememberSaveable { mutableStateOf("") }
    var montoInput by rememberSaveable { mutableStateOf(if (initialPlusMode) "1000" else "500") }
    var barcodeTxt by rememberSaveable { mutableStateOf("") }
    var alcance by rememberSaveable { mutableIntStateOf(1) }

    val jur = remember(jurName) { runCatching { Jurisdiccion.valueOf(jurName) }.getOrDefault(Jurisdiccion.PROVINCIA) }
    val turno = remember(turnoName) { runCatching { TurnoSorteo.valueOf(turnoName) }.getOrDefault(TurnoSorteo.NOCTURNA) }

    fun aplicarResultado(outcome: MlScanOutcome) {
        if (outcome.error != null && outcome.text.isBlank() && outcome.barcode.isBlank()) {
            scanMessage = outcome.error
            return
        }
        val parsed = TicketScanParser.parseTicketText(
            rawText = outcome.text,
            barcode = outcome.barcode,
            preferPlus = initialPlusMode
        )
        hasScanned = true
        isPlusMode = if (initialPlusMode) true else parsed.esQuinielaPlus
        parsed.loteria?.let { detectedJur ->
            jurName = detectedJur.name
            val currentT = runCatching { TurnoSorteo.valueOf(turnoName) }.getOrDefault(TurnoSorteo.NOCTURNA)
            if (currentT !in detectedJur.turnosOficiales()) {
                turnoName = detectedJur.turnosOficiales().last().name
            }
        }
        parsed.turno?.let { detectedTurno ->
            val currentJ = runCatching { Jurisdiccion.valueOf(jurName) }.getOrDefault(Jurisdiccion.PROVINCIA)
            if (detectedTurno in currentJ.turnosOficiales()) turnoName = detectedTurno.name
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
            parsed.numerosCandidatos.isEmpty() && outcome.barcode.isNotEmpty() ->
                "Código leído (${outcome.barcode}). Escribí los 8/2-4 números jugados si no salieron en la foto."
            isPlusMode && parsed.numerosCandidatos.size in 1..7 ->
                "Se leyeron ${parsed.numerosCandidatos.size} de 8 números. Revisá y completá los faltantes antes de controlar."
            parsed.numerosCandidatos.isNotEmpty() ->
                "Lectura lista. Verificá los números y la fecha antes de guardar o controlar."
            else ->
                "No se detectaron números claros. Probá con mejor luz, Galería o cargalos a mano."
        }
    }

    fun procesarFuente(uri: Uri?, file: File?) {
        if (scanning) return
        scanning = true
        scanMessage = null
        scope.launch {
            val outcome = try {
                val decoded = withContext(Dispatchers.IO) {
                    decodeScaledBitmap(context, uri, file)
                }
                if (decoded == null) {
                    MlScanOutcome(error = "La foto llegó vacía o no se pudo abrir. Probá con Galería o sacá la foto nuevamente.")
                } else {
                    runSafeMlKitScan(decoded)
                }
            } catch (_: Throwable) {
                MlScanOutcome(error = "Ocurrió un problema al leer la foto en este teléfono. Probá desde Galería o cargá los números a mano.")
            } finally {
                if (file != null) {
                    runCatching { file.delete() }
                }
            }
            scanning = false
            aplicarResultado(outcome)
        }
    }

    fun procesarBitmapDirecto(bitmap: Bitmap) {
        if (scanning) return
        scanning = true
        scanMessage = null
        scope.launch {
            val outcome = try {
                val safeCopy = bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
                runSafeMlKitScan(DecodedScanBitmap(safeCopy, 0))
            } catch (_: Throwable) {
                MlScanOutcome(error = "No se pudo procesar la captura rápida. Probá con Galería o cargá los números a mano.")
            }
            scanning = false
            aplicarResultado(outcome)
        }
    }

    val previewCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            procesarBitmapDirecto(bitmap)
        } else {
            scanMessage = "No se recibió la foto. Podés elegirla desde Galería o cargar los números a mano."
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val path = pendingPhotoPath
        val file = if (path.isNotBlank()) File(path) else null
        pendingPhotoPath = ""
        if (ok && file != null && file.exists() && file.length() > 0L) {
            procesarFuente(uri = runCatching { fileToContentUri(context, file) }.getOrNull(), file = file)
        } else if (ok) {
            scanMessage = "La cámara no guardó la imagen. Probá con Foto rápida o Galería."
        }
    }

    fun launchCameraFallback() {
        val launchedPreview = runCatching { previewCameraLauncher.launch(null) }.isSuccess
        if (!launchedPreview) {
            scanMessage = "No se pudo abrir la cámara en este teléfono. Elegí la foto desde Galería."
        }
    }

    fun launchCamera() {
        try {
            val file = createTempScanFile(context)
            val uri = fileToContentUri(context, file)
            // Permiso explícito de escritura/lectura para cámaras Samsung/Xiaomi/Motorola
            runCatching {
                val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
                val matches = context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                for (resolve in matches) {
                    val pkg = resolve.activityInfo?.packageName ?: continue
                    context.grantUriPermission(
                        pkg,
                        uri,
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            pendingPhotoPath = file.absolutePath
            takePictureLauncher.launch(uri)
        } catch (_: Throwable) {
            pendingPhotoPath = ""
            launchCameraFallback()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else scanMessage = "Se necesita permiso de cámara para fotografiar la boleta. También podés usar Galería."
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            procesarFuente(uri = uri, file = null)
        }
    }

    val fechaIsoEvaluar = remember(fechaInput, defaultFechaIso) {
        TicketScanParser.parseFechaUsuarioAIso(fechaInput) ?: defaultFechaIso
    }
    val cleanNums = remember(numsInput, isPlusMode) {
        numsInput.split(",", " ", ";", "\n", "-")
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
            TicketScanParser.evaluarPlusCompleto(cleanNums, sorteo)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Escanear y controlar boleta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Sacá una foto o elegí una imagen de la boleta para leer los números y el código de barras en el teléfono (offline, optimizado para poca memoria).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (ok) launchCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        enabled = !scanning,
                        modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cámara", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val launched = runCatching { galleryLauncher.launch("image/*") }.isSuccess
                            if (!launched) scanMessage = "No se pudo abrir la Galería en este dispositivo."
                        },
                        enabled = !scanning,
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
                        Text("Leyendo imagen y código de barras…", style = MaterialTheme.typography.bodySmall)
                    }
                }

                scanMessage?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }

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
                                    jurName = j.name
                                    if (turno !in j.turnosOficiales()) turnoName = j.turnosOficiales().last().name
                                },
                                label = { Text(if (j == Jurisdiccion.MONTEVIDEO) "${j.label} (3D)" else j.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        jur.turnosOficiales().forEach { t ->
                            FilterChip(
                                selected = turno == t,
                                onClick = { turnoName = t.name },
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
                            if (isPlusMode) "8 números de 2 cifras (${cleanNums.size}/8)"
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
                                if (!checkPlus.sorteoEncontrado) {
                                    Text("No hay extracto de Nocturna Provincia guardado para ${formatFechaAr(fechaIsoEvaluar)}.", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    Text(
                                        checkPlus.premioTexto,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            checkPlus.mejorCantidad >= 5 -> VerifiedGreen
                                            checkPlus.mejorCantidad == 4 -> GoldBright
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        "Cabeza real: ${checkPlus.cabezaReal} · Plus: ${checkPlus.aciertosPlus.size}/${cleanNums.size}" +
                                            if (checkPlus.aciertosPlus.isNotEmpty()) " (${checkPlus.aciertosPlus.joinToString(", ")})" else "",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    if (checkPlus.tiene4Cifras) {
                                        Text(
                                            "Súper Plus: ${checkPlus.aciertosSuper.size} · Chance Plus: ${checkPlus.aciertosChance.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (cleanNums.size < 8) {
                                        Text(
                                            "Faltan ${8 - cleanNums.size} número(s) para completar la boleta Plus de 8.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldBright
                                        )
                                    }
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
                    enabled = cleanNums.isNotEmpty() && !scanning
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
                    enabled = cleanNums.isNotEmpty() && !scanning
                ) { Text("Guardar boleta") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
