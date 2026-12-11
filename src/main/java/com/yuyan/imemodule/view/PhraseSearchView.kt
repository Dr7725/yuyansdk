package com.yuyan.imemodule.view

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.yuyan.imemodule.data.theme.Theme
import com.yuyan.imemodule.data.theme.ThemeManager
import com.yuyan.imemodule.singleton.EnvironmentSingleton
import com.yuyan.imemodule.view.widget.ImeEditText
import com.yuyan.inputmethod.PhraseStore
import splitties.dimensions.dp
import splitties.views.dsl.core.add
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.wrapContent
import androidx.core.view.setPadding

class PhraseSearchView(
    context: Context,
    private val onPhraseSelected: (String) -> Unit,
    private val onClose: () -> Unit,
) : LinearLayout(context) {

    private val ivIcon: ImageView
    private val etSearch: ImeEditText
    private val ivClear: ImageView
    private val resultScroll: HorizontalScrollView
    private val resultContainer: LinearLayout

    init {
        orientation = VERTICAL
        setPadding(dp(8), dp(4), dp(8), dp(4))

        val topRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        ivIcon = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_menu_search)
            setPadding(dp(4))
        }
        etSearch = ImeEditText(context).apply {
            background = null
            isCursorVisible = true
            isFocusable = true
            isFocusableInTouchMode = true
            isSingleLine = true
            gravity = Gravity.CENTER_VERTICAL
            textSize = 15f
            setPadding(dp(8), dp(6), dp(8), dp(6))
            hint = "输入关键词查找常用语..."
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(editable: Editable?) {
                    refreshResults(editable?.toString().orEmpty())
                }
            })
        }
        ivClear = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setPadding(dp(6))
            isClickable = true
            isEnabled = true
            setOnClickListener {
                if (etSearch.text?.isNotEmpty() == true) etSearch.setText("") else onClose()
            }
        }
        topRow.add(ivIcon, lParams(width = dp(28), height = dp(28)))
        topRow.add(etSearch, lParams(width = 0, height = wrapContent, weight = 1f))
        topRow.add(ivClear, lParams(width = dp(32), height = dp(32)))

        resultContainer = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        resultScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, dp(4), 0, dp(2))
            addView(resultContainer)
        }

        add(topRow, lParams(width = matchParent, height = wrapContent))
        add(resultScroll, lParams(width = matchParent, height = wrapContent))
    }

    fun refreshResults(query: String = etSearch.text?.toString().orEmpty()) {
        resultContainer.removeAllViews()
        val keyTextColor = ThemeManager.activeTheme.keyTextColor
        val keyBgColor = ThemeManager.activeTheme.keyBackgroundColor
        val radius = ThemeManager.prefs.keyRadius.getValue().toFloat()
        val needle = query.trim()
        val matches = PhraseStore.list().filter {
            needle.isEmpty() || it.content.contains(needle, ignoreCase = true)
        }
        if (matches.isEmpty()) {
            val emptyTv = TextView(context).apply {
                text = "未找到匹配的常用语"
                setTextColor(keyTextColor)
                alpha = 0.6f
                textSize = 13f
                setPadding(dp(8), dp(6), dp(8), dp(6))
            }
            resultContainer.addView(emptyTv)
            return
        }
        for (entry in matches) {
            val chip = TextView(context).apply {
                text = entry.content.replace("\n", " ")
                maxLines = 1
                setTextColor(keyTextColor)
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, EnvironmentSingleton.instance.candidateTextSize)
                setPadding(dp(12), dp(6), dp(12), dp(6))
                background = GradientDrawable().apply {
                    setColor(keyBgColor)
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radius
                }
                setOnClickListener { onPhraseSelected(entry.content) }
            }
            val lp = LayoutParams(wrapContent, wrapContent).apply { marginEnd = dp(6) }
            resultContainer.addView(chip, lp)
        }
    }

    fun requestSearchFocus() { etSearch.requestFocus() }
    fun clearSearchFocus() { etSearch.clearFocus() }
    fun clearSearch() { etSearch.setText(""); refreshResults("") }
    fun commitText(text: String) { etSearch.commitText(text) }

    fun deleteBackward() {
        etSearch.onKeyDown(KeyEvent.KEYCODE_DEL, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        etSearch.onKeyUp(KeyEvent.KEYCODE_DEL, KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
    }

    fun deleteBackward(count: Int) {
        val editable = etSearch.text ?: return
        val selStart = etSearch.selectionStart.coerceAtLeast(0)
        val selEnd = etSearch.selectionEnd.coerceAtLeast(0)
        val from = if (selStart != selEnd) minOf(selStart, selEnd) else (minOf(selStart, selEnd) - count).coerceAtLeast(0)
        val to = maxOf(selStart, selEnd)
        if (from < to) editable.delete(from, to)
    }

    fun moveCursor(delta: Int) {
        val length = etSearch.text?.length ?: 0
        etSearch.setSelection((etSearch.selectionStart + delta).coerceIn(0, length))
    }

    fun insertKeyChar(keyCode: Int) {
        val unicodeChar = KeyEvent(KeyEvent.ACTION_DOWN, keyCode).unicodeChar.toChar()
        if (unicodeChar != Character.MIN_VALUE) etSearch.commitText(unicodeChar.toString())
    }

    fun updateTheme(theme: Theme) {
        val keyTextColor = ThemeManager.activeTheme.keyTextColor
        setBackgroundColor(theme.barColor)
        etSearch.background = GradientDrawable().apply {
            setColor(ThemeManager.activeTheme.keyBackgroundColor)
            shape = GradientDrawable.RECTANGLE
            cornerRadius = ThemeManager.prefs.keyRadius.getValue().toFloat()
        }
        etSearch.setTextColor(keyTextColor)
        etSearch.setHintTextColor(keyTextColor)
        ivIcon.drawable?.setTint(keyTextColor)
        ivClear.drawable?.setTint(keyTextColor)
        refreshResults()
    }
}
