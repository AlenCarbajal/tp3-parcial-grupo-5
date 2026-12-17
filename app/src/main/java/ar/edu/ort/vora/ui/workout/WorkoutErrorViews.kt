package ar.edu.ort.vora.ui.workout

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import ar.edu.ort.vora.R
import ar.edu.ort.vora.domain.model.DataError
import ar.edu.ort.vora.ui.components.InfoCard
import ar.edu.ort.vora.ui.components.PrimaryButton
import ar.edu.ort.vora.ui.components.UiText
import ar.edu.ort.vora.ui.components.VoraTextButton
import ar.edu.ort.vora.ui.components.asString
import ar.edu.ort.vora.ui.theme.Spacing
import ar.edu.ort.vora.ui.theme.VoraError
import ar.edu.ort.vora.ui.theme.VoraTextPrimary
import ar.edu.ort.vora.ui.theme.VoraTextSecondary

// El Repository dice qué pasó (DataError); acá se elige cómo decirlo en el idioma del teléfono.
internal fun DataError.toUiText(): UiText = when (this) {
    DataError.Connection -> UiText(R.string.common_error_network)
    is DataError.Server -> UiText(R.string.common_error_server, listOf(code))
    DataError.InvalidResponse -> UiText(R.string.common_error_bad_data)
    DataError.NotFound -> UiText(R.string.workout_error_not_found)
    DataError.Unexpected -> UiText(R.string.common_error_unexpected)
}

// Aviso de que el contenido viene de Room porque el pedido falló (RF02, RF05).
@Composable
internal fun SavedDataNotice(error: DataError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    InfoCard(modifier) {
        Text(
            stringResource(R.string.workout_showing_saved),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = VoraTextPrimary,
        )
        Text(error.toUiText().asString(), style = MaterialTheme.typography.bodySmall, color = VoraTextSecondary)
        VoraTextButton(stringResource(R.string.common_retry), onRetry)
    }
}

// Detalle que no se puede mostrar: no hay copia en Room o el servidor dice que no existe.
@Composable
internal fun WorkoutDetailError(
    error: DataError,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    @StringRes backText: Int = R.string.workout_back_to_catalog,
) {
    Column(
        modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.s12),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Sin conexión y sin copia: se explica que nunca se descargó (RF02).
        val text = if (error == DataError.Connection) UiText(R.string.workout_error_offline_detail) else error.toUiText()
        Text(text.asString(), style = MaterialTheme.typography.bodyMedium, color = VoraError, textAlign = TextAlign.Center)
        // Reintentar un 404 no cambia nada: solo se ofrece volver.
        if (error != DataError.NotFound) PrimaryButton(stringResource(R.string.common_retry), onRetry)
        VoraTextButton(stringResource(backText), onBack)
    }
}
