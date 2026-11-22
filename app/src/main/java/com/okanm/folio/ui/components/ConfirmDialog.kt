package com.okanm.folio.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts

/** Geri alınamayan işlemler için onay penceresi. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = true,
) {
    val c = Folio.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = { Text(title, fontFamily = FolioFonts.Serif, fontSize = 20.sp, color = c.ink) },
        text = { Text(text, fontFamily = FolioFonts.Sans, fontSize = 14.sp, color = c.muted) },
        confirmButton = {
            TextButton({
                onConfirm()
                onDismiss()
            }) { Text(confirm, color = if (danger) c.roseInk else c.accentInk, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onDismiss) { Text("Vazgeç", color = c.muted) } },
    )
}
