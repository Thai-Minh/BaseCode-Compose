/**
*Created by: ThaiND
*/

package com.looper.ads.ui.dialog

import android.content.res.Configuration
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import java.util.Locale

private const val ARG_LANGUAGE_CODE = "ARG_LANGUAGE_CODE"
private const val DEFAULT_LANGUAGE_CODE = "en"

internal fun languageArguments(languageCode: String): Bundle {
    return Bundle().apply {
        putString(
            ARG_LANGUAGE_CODE,
            languageCode,
        )
    }
}

/**
 * The app shows its language through Compose only, so the host Activity may still use the system
 * locale: the View-based ad dialogs apply the language passed in their arguments.
 */
@Suppress("DEPRECATION")
internal fun DialogFragment.applyLanguageFromArguments() {
    val languageCode = arguments?.getString(ARG_LANGUAGE_CODE) ?: DEFAULT_LANGUAGE_CODE
    val configuration = Configuration(requireContext().resources.configuration)

    configuration.setLocale(Locale(languageCode))

    requireContext().applicationContext.resources.updateConfiguration(
        configuration,
        requireContext().resources.displayMetrics,
    )
    resources.updateConfiguration(
        configuration,
        requireContext().resources.displayMetrics,
    )
}
