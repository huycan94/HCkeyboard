package org.fcitx.fcitx5.android.utils

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object OnlineTranslator {
    private const val PREF_NAME = "hckeyboard_translate"
    private const val KEY_TARGET = "target_lang"

    val targetLanguages = listOf(
        "vi" to "Tiếng Việt",
        "ko" to "한국어",
        "ja" to "日本語",
        "en" to "English"
    )

    fun getTargetLang(context: Context): String {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return sp.getString(KEY_TARGET, "ko") ?: "ko"
    }

    fun getTargetLabel(code: String): String {
        return targetLanguages.firstOrNull { it.first == code }?.second ?: code
    }

    fun cycleTargetLang(context: Context): Pair<String, String> {
        val current = getTargetLang(context)
        val idx = targetLanguages.indexOfFirst { it.first == current }
        val next = targetLanguages[(idx + 1) % targetLanguages.size]
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TARGET, next.first)
            .apply()
        return next
    }

    suspend fun translate(text: String, targetLang: String): String = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val urlStr =
            "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetLang&dt=t&q=$encoded"
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        try {
            val response = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val segments = JSONArray(response).getJSONArray(0)
            val sb = StringBuilder()
            for (i in 0 until segments.length()) {
                sb.append(segments.getJSONArray(i).getString(0))
            }
            sb.toString().trim()
        } finally {
            conn.disconnect()
        }
    }
}
