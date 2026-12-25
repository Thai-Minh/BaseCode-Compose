package com.looper.ads.ui.dialog

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.looper.ads.R
import com.looper.ads.databinding.DialogLoadingSponsorBinding

class SponsorLoadingDialog : DialogFragment() {
    private var binding: DialogLoadingSponsorBinding? = null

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

        val viewBinding = DialogLoadingSponsorBinding.inflate(inflater, container, false)
        binding = viewBinding

        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initSystemInsets()
    }

    override fun onStart() {
        super.onStart()

        dialog?.window?.apply {
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        binding?.progress?.smoothToShow()
    }

    override fun onDestroyView() {
        super.onDestroyView()

        binding?.progress?.smoothToHide()
        binding = null
    }

    fun showOnce(manager: FragmentManager, tag: String) {
        if (!manager.isDestroyed && !manager.isStateSaved && !isAdded && manager.findFragmentByTag(tag) == null) {
            show(manager, tag)
        }
    }

    private fun initSystemInsets(callback: () -> Unit = {}) {
        val view = view ?: return

        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            val loadingDotAnimation = binding?.loadingDotAnimation ?: return@setOnApplyWindowInsetsListener insets
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            (loadingDotAnimation.layoutParams as ViewGroup.MarginLayoutParams).apply {
                setMargins(0, 0, 0, systemBars.bottom + dpToPx(dp = 16))
            }

            callback()

            insets
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    companion object {
        fun newInstance(languageCode: String): SponsorLoadingDialog {
            return SponsorLoadingDialog().apply {
                arguments = languageArguments(languageCode = languageCode)
            }
        }
    }
}
