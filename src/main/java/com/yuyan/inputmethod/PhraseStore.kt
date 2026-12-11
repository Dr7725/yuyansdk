package com.yuyan.inputmethod

import android.content.Context
import com.yuyan.imemodule.application.Launcher
import com.yuyan.imemodule.manager.PrivacyManager
import com.yuyan.inputmethod.core.Rime

/**
 * 常用语存储（去快捷码联动 + 支持自定义长按拖拽排序持久化）。
 */
object PhraseStore {

    private const val PREF_NAME = "yuyan_phrase_custom_order"
    private const val KEY_ORDER = "ordered_contents"
    private const val SEP = "\u001F"
    private const val DUMMY_CODE = "__"
    private val t9KeyLetters = "adgjmptw".toSet()

    data class Entry(
        val content: String,
        val codes: List<String>,
        val keep: Boolean,
        val updatedAt: Long,
    ) {
        val qwerty: String
            get() {
                val pinyin = codes.filter { code -> code.all { it in 'a'..'z' } }
                return pinyin.firstOrNull { code -> code.any { it !in t9KeyLetters } }
                    ?: pinyin.firstOrNull().orEmpty()
            }
    }

    private fun orderPrefs() = Launcher.instance.context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun loadSavedOrder(): MutableList<String> {
        val raw = orderPrefs().getString(KEY_ORDER, null) ?: return mutableListOf()
        if (raw.isEmpty()) return mutableListOf()
        return raw.split(SEP).filter { it.isNotEmpty() }.toMutableList()
    }

    private fun saveOrder(order: List<String>) {
        orderPrefs().edit().putString(KEY_ORDER, order.joinToString(SEP)).apply()
    }

    fun list(): List<Entry> {
        val rawList = Rime.getPhrases().lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull(::parse)
            .toList()
        val savedOrder = loadSavedOrder()
        if (savedOrder.isEmpty()) return rawList
        val rank = HashMap<String, Int>(savedOrder.size)
        savedOrder.forEachIndexed { idx, content -> rank[content] = idx }
        val unknown = rawList.filter { it.content !in rank }
        val known = rawList.filter { it.content in rank }.sortedBy { rank[it.content] }
        return unknown + known
    }

    /** 彻底断开常用语与拼音候选词的联动 */
    fun query(code: String): List<Entry> = emptyList()

    fun add(codes: Collection<String>, content: String, keep: Boolean = false): Boolean {
        if (PrivacyManager.isIncognito()) return false
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return false
        val csv = codes.asSequence().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(",")
            .ifEmpty { DUMMY_CODE }
        val ok = Rime.addPhrase(csv, trimmed, keep)
        if (ok) {
            val order = loadSavedOrder()
            if (order.isNotEmpty()) {
                order.remove(trimmed)
                order.add(0, trimmed)
                saveOrder(order)
            }
        }
        return ok
    }

    fun saveEdited(oldContent: String?, newContent: String): Boolean {
        if (PrivacyManager.isIncognito()) return false
        val trimmed = newContent.trim()
        if (trimmed.isEmpty()) return false
        val order = loadSavedOrder().ifEmpty { list().map { it.content }.toMutableList() }
        if (!oldContent.isNullOrEmpty() && oldContent != trimmed) {
            Rime.removePhrase(oldContent)
            order.remove(trimmed)
            val idx = order.indexOf(oldContent)
            if (idx >= 0) order[idx] = trimmed else order.add(0, trimmed)
        } else {
            if (trimmed !in order) order.add(0, trimmed)
        }
        val ok = Rime.addPhrase(DUMMY_CODE, trimmed, false)
        if (ok) saveOrder(order)
        return ok
    }

    fun reorder(orderedContents: List<String>) {
        if (orderedContents.isEmpty()) return
        saveOrder(orderedContents)
    }

    fun remove(content: String): Boolean {
        val ok = Rime.removePhrase(content)
        val order = loadSavedOrder()
        if (order.remove(content)) saveOrder(order)
        return ok
    }

    private fun parse(line: String): Entry? {
        val fields = line.split('\t')
        if (fields.size < 4) return null
        val codes = fields[0].split(',').filter { it.isNotEmpty() }
        val content = unescape(fields[3])
        if (codes.isEmpty() || content.isEmpty()) return null
        return Entry(
            content = content,
            codes = codes,
            keep = fields[1].trim() == "1",
            updatedAt = fields[2].trim().toLongOrNull() ?: 0L,
        )
    }

    private fun unescape(value: String): String {
        if ('\\' !in value) return value
        val builder = StringBuilder(value.length)
        var index = 0
        while (index < value.length) {
            val current = value[index]
            if (current != '\\' || index + 1 >= value.length) {
                builder.append(current)
                index++
                continue
            }
            when (val next = value[++index]) {
                't' -> builder.append('\t')
                'n' -> builder.append('\n')
                'r' -> builder.append('\r')
                '\\' -> builder.append('\\')
                else -> builder.append('\\').append(next)
            }
            index++
        }
        return builder.toString()
    }
}
