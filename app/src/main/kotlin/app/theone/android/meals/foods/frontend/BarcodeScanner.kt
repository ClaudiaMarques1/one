package app.theone.android.meals.foods.frontend

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/**
 * Opens Google's code scanner (#89): Play services shows the camera itself, so the app needs no camera permission.
 * Closing it without a scan calls nothing.
 */
internal fun scanBarcode(context: Context, onBarcode: (String) -> Unit, onFailed: () -> Unit) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
        .enableAutoZoom()
        .build()
    GmsBarcodeScanning.getClient(context, options).startScan()
        .addOnSuccessListener { code -> code.rawValue?.takeIf { it.isNotBlank() }?.let(onBarcode) }
        .addOnFailureListener { onFailed() }
}
