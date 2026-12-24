package com.itsaky.androidide.editor

import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan

object SyntaxHighlighter {

  private const val COLOR_COMMENT = 0xFF6A9955.toInt()
  private const val COLOR_STRING = 0xFFCE9178.toInt()
  private const val COLOR_KEYWORD = 0xFF569CD6.toInt()

  private val keywords = setOf(
    "package", "import", "class", "object", "interface", "fun", "val", "var",
    "if", "else", "when", "for", "while", "return", "true", "false", "null",
    "private", "public", "internal", "protected", "override", "open", "data",
    "sealed", "enum", "companion", "suspend", "try", "catch", "finally", "throw",
  )

  private val lineComment = Regex("//.*")
  private val stringLiteral = Regex("\"(?:\\\\.|[^\"\\\\])*\"")
  private val keywordRegex = Regex("\\b[a-zA-Z_][a-zA-Z0-9_]*\\b")

  fun highlight(source: CharSequence): CharSequence {
    val result = SpannableString(source)
    apply(result, lineComment, COLOR_COMMENT, italic = true)
    apply(result, stringLiteral, COLOR_STRING)
    for (match in keywordRegex.findAll(source)) {
      if (match.value in keywords) {
        result.setSpan(
          ForegroundColorSpan(COLOR_KEYWORD),
          match.range.first,
          match.range.last + 1,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        result.setSpan(
          StyleSpan(Typeface.BOLD),
          match.range.first,
          match.range.last + 1,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
      }
    }
    return result
  }

  private fun apply(
    result: SpannableString,
    regex: Regex,
    color: Int,
    italic: Boolean = false,
  ) {
    for (match in regex.findAll(result)) {
      val start = match.range.first
      val end = match.range.last + 1
      result.setSpan(ForegroundColorSpan(color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
      if (italic) {
        result.setSpan(StyleSpan(Typeface.ITALIC), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
      }
    }
  }
}
