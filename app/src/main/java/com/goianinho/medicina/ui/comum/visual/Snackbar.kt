package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.VerdeBrilho

/** Snackbar do protótipo: fundo [AzulNoite], texto branco, raio 12. Uso: `SnackbarHost(estado) { SnackbarGoianinho(it) }`. */
@Composable
fun SnackbarGoianinho(data: SnackbarData) {
    Snackbar(
        snackbarData = data,
        shape = RoundedCornerShape(12.dp),
        containerColor = AzulNoite,
        contentColor = Branco,
        actionColor = VerdeBrilho
    )
}
