/**
*Created by: ThaiND
*/

package com.looper.ads.ui.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import com.looper.ads.R
import com.looper.ads.databinding.DialogWelcomeBackBinding
import com.looper.wrapper.LooperAds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class WelcomeBackDialog : DialogFragment() {
    private var binding: DialogWelcomeBackBinding? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = Dialog(requireContext(), R.style.DialogSponsor)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)

        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        applyLanguageFromArguments()

        val viewBinding = DialogWelcomeBackBinding.inflate(inflater, container, false)
        binding = viewBinding

        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        showAppOpenAdAfterDelay()
    }

    override fun onDestroyView() {
        super.onDestroyView()

        binding = null
    }

    fun showOnce(manager: FragmentManager, tag: String) {
        if (manager.findFragmentByTag(tag) == null) {
            show(manager, tag)
        }
    }

    private fun showAppOpenAdAfterDelay() {
        viewLifecycleOwner.lifecycleScope.launch {
            delay(duration = 2000.milliseconds)
            LooperAds.setAppOpenAdEnabled(isEnabled = true)
            delay(duration = 250.milliseconds)

            LooperAds.showAppOpenAd(activity = requireActivity())

            if (isAdded) {
                dismissAllowingStateLoss()
            }
        }
    }

    companion object {
        fun newInstance(languageCode: String): WelcomeBackDialog {
            return WelcomeBackDialog().apply {
                arguments = languageArguments(languageCode = languageCode)
            }
        }
    }
}
