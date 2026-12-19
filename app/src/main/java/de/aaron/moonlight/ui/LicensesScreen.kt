/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.aaron.moonlight.R

/** Third-party components shipped in the app (keep in sync with THIRD_PARTY_NOTICES.md). */
private val COMPONENTS = listOf(
    Triple("whisper.cpp / ggml", "Georgi Gerganov & contributors", "MIT"),
    Triple("Whisper large-v3-turbo (weights)", "OpenAI", "MIT"),
    Triple("YAMNet (model)", "Google / TensorFlow Authors", "Apache-2.0"),
    Triple("EfficientAT mn40_as_ext (code + weights)", "Florian Schmid et al.", "MIT"),
    Triple("LiteRT (TensorFlow Lite)", "Google", "Apache-2.0"),
    Triple("ONNX Runtime", "Microsoft", "MIT"),
    Triple("Jetpack Compose, AndroidX", "The Android Open Source Project", "Apache-2.0"),
    Triple("Kotlin, kotlinx.coroutines", "JetBrains", "Apache-2.0"),
    Triple("Nunito (font)", "The Nunito Project Authors", "SIL OFL 1.1"),
    Triple("AudioSet ontology (class labels)", "Google", "CC BY 4.0")
)

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ScreenHeader(stringResource(R.string.app_name), stringResource(R.string.licenses_title), null, trailing = {
                WhitePill(stringResource(R.string.back), onClick = onBack)
            })
        }
        item {
            Text("Copyright 2026 Aaron Kreis (aaron.de)", style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.license_intro), style = MaterialTheme.typography.bodyMedium, color = Dusk.TextSoft)
        }
        items(COMPONENTS) { (name, author, license) ->
            DuskCard(Modifier.fillMaxWidth()) {
                Text(name, style = MaterialTheme.typography.titleSmall)
                Text("$author · $license", style = MaterialTheme.typography.bodySmall, color = Dusk.TextSoft)
            }
        }
    }
}
