package com.tonic.app.core.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * A piece of user-visible text that is resolved at render time.
 *
 * Presentation code emits [UiText] instead of building strings, so every message keeps its
 * resource identity and follows the active configuration and locale.
 */
sealed interface UiText {

    /** Text backed by a string resource, with optional format arguments. */
    data class Resource(
        @StringRes val resId: Int,
        val args: List<Any> = emptyList(),
    ) : UiText

    /** Text that is already localized elsewhere (for example by an external service). */
    data class Dynamic(val value: String) : UiText
}

/** Resolves this text inside composition, respecting the current locale and configuration. */
@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Resource -> stringResource(resId, *args.toTypedArray())
    is UiText.Dynamic -> value
}

/** Resolves this text outside composition (toasts, notifications, snackbar hosts). */
fun UiText.asString(context: Context): String = when (this) {
    is UiText.Resource -> context.getString(resId, *args.toTypedArray())
    is UiText.Dynamic -> value
}
