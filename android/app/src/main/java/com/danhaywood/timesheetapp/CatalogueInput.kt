package com.danhaywood.timesheetapp

import android.icu.text.CaseMap
import android.icu.text.Edits
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.util.Locale

internal val codeKeyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)

// Keep the original input for title searches and IME composition. Map the cursor
// through expanding uppercase mappings such as ß → SS.
internal val uppercaseCode = VisualTransformation { input ->
    val edits = Edits()
    val upper = CaseMap.toUpper().apply(Locale.ROOT, input.text, StringBuilder(), edits)
    val offsets = if (upper.length == input.length) OffsetMapping.Identity else object : OffsetMapping {
        private val iterator = edits.fineIterator
        override fun originalToTransformed(offset: Int) = iterator.destinationIndexFromSourceIndex(offset)
        override fun transformedToOriginal(offset: Int) = iterator.sourceIndexFromDestinationIndex(offset)
    }
    TransformedText(AnnotatedString(upper.toString()), offsets)
}

@Composable
internal fun CatalogueWarning(error: CatalogueError?, field: CatalogueField, index: Int? = null) {
    if (error == null || error.field != field || error.index != index) return
    val requester = remember { BringIntoViewRequester() }
    Text(error.message, Modifier.bringIntoViewRequester(requester).semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    LaunchedEffect(error) { requester.bringIntoView() }
}
