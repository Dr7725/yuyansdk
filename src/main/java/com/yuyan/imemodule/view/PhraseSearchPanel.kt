package com.yuyan.imemodule.view

import android.view.View
import android.widget.RelativeLayout
import com.yuyan.imemodule.data.theme.Theme
import com.yuyan.imemodule.data.theme.ThemeManager

class PhraseSearchPanel(
    private val container: RelativeLayout,
    private val anchor: View,
    private val onPhraseSelected: (String) -> Unit,
    private val onClose: () -> Unit,
) {
    var isShowing = false
        private set

    private var searchView: PhraseSearchView? = null

    val visibleView: PhraseSearchView?
        get() = searchView?.takeIf { isShowing }

    fun show(): PhraseSearchView {
        val view = ensureView()
        isShowing = true
        view.visibility = View.VISIBLE
        view.clearSearch()
        return view
    }

    fun hide() {
        val view = searchView ?: return
        isShowing = false
        view.clearSearchFocus()
        view.clearSearch()
        view.visibility = View.GONE
    }

    fun syncVisibility() { searchView?.visibility = if (isShowing) View.VISIBLE else View.GONE }
    fun updateTheme(theme: Theme) { searchView?.updateTheme(theme) }

    private fun ensureView(): PhraseSearchView {
        searchView?.let { return it }
        val view = PhraseSearchView(container.context, onPhraseSelected, onClose).apply {
            visibility = View.GONE
            updateTheme(ThemeManager.activeTheme)
        }
        container.addView(
            view,
            RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                addRule(RelativeLayout.ABOVE, anchor.id)
                addRule(RelativeLayout.ALIGN_LEFT, anchor.id)
            }
        )
        searchView = view
        return view
    }
}
