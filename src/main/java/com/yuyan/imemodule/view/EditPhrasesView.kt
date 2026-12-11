package com.yuyan.imemodule.view

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.widget.LinearLayout
import com.yuyan.imemodule.R
import com.yuyan.imemodule.data.theme.Theme
import com.yuyan.imemodule.data.theme.ThemeManager
import com.yuyan.imemodule.keyboard.KeyboardManager
import com.yuyan.imemodule.manager.InputModeSwitcher
import com.yuyan.imemodule.view.widget.ImeEditText
import com.yuyan.inputmethod.PhraseStore
import splitties.dimensions.dp
import splitties.views.dsl.core.add
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.wrapContent
import androidx.core.view.setPadding

class EditPhrasesView(context: Context) : LinearLayout(context) {

    private var mEtPhrases: ImeEditText
    private var editingOriginalContent: String? = null

    init {
        orientation = VERTICAL
        mEtPhrases = ImeEditText(context).apply {
            background = null
            isCursorVisible = true
            isFocusable = true
            isFocusableInTouchMode = true
            gravity = Gravity.CENTER_VERTICAL
            textSize = 16f
            minLines = 3
            setPadding(dp(10))
            setHint(R.string.add_phrases_input_hint)
        }
        add(mEtPhrases, lParams(width = matchParent, height = wrapContent, weight = 1f))
    }

    fun requestEditorFocus() {
        mEtPhrases.requestFocus()
    }

    fun clearEditorFocus() {
        mEtPhrases.clearFocus()
    }

    fun clearPhrasesContent() {
        editingOriginalContent = null
        mEtPhrases.setText("")
    }

    fun addPhrasesHandle() {
        val content = mEtPhrases.text.toString()
        if (content.isNotBlank()) {
            PhraseStore.saveEdited(editingOriginalContent, content)
            KeyboardManager.instance.switchKeyboard(InputModeSwitcher.skbImeLayout)
        }
        editingOriginalContent = null
    }

    fun setExtraData(entry: PhraseStore.Entry) {
        val content = entry.content
        editingOriginalContent = content
        mEtPhrases.setText(content)
        mEtPhrases.setSelection(content.length)
    }

    fun commitText(text: String) {
        mEtPhrases.commitText(text)
    }

    fun deleteBackward() {
        mEtPhrases.onKeyDown(KeyEvent.KEYCODE_DEL, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        mEtPhrases.onKeyUp(KeyEvent.KEYCODE_DEL, KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
    }

    fun deleteBackward(count: Int) {
        val editable = mEtPhrases.text ?: return
        val selStart = mEtPhrases.selectionStart.coerceAtLeast(0)
        val selEnd = mEtPhrases.selectionEnd.coerceAtLeast(0)
        val from = if (selStart != selEnd) minOf(selStart, selEnd)
        else (minOf(selStart, selEnd) - count).coerceAtLeast(0)
        val to = maxOf(selStart, selEnd)
        if (from < to) editable.delete(from, to)
    }

    fun moveCursor(delta: Int) {
        val length = mEtPhrases.text?.length ?: 0
        mEtPhrases.setSelection((mEtPhrases.selectionStart + delta).coerceIn(0, length))
    }

    fun insertKeyChar(keyCode: Int) {
        val unicodeChar = KeyEvent(KeyEvent.ACTION_DOWN, keyCode).unicodeChar.toChar()
        if (unicodeChar != Character.MIN_VALUE) mEtPhrases.commitText(unicodeChar.toString())
    }

    fun updateTheme(theme: Theme) {
        val keyTextColor = ThemeManager.activeTheme.keyTextColor
        setBackgroundColor(theme.barColor)
        mEtPhrases.background = GradientDrawable().apply {
            setColor(ThemeManager.activeTheme.keyBackgroundColor)
            shape = GradientDrawable.RECTANGLE
            cornerRadius = ThemeManager.prefs.keyRadius.getValue().toFloat()
        }
        mEtPhrases.setTextColor(keyTextColor)
        mEtPhrases.setHintTextColor(keyTextColor)
    }
}
