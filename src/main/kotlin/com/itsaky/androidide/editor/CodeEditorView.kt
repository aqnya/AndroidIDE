package com.itsaky.androidide.editor

import android.content.Context
import android.graphics.Typeface
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.Gravity
import androidx.appcompat.R
import androidx.appcompat.widget.AppCompatEditText

class CodeEditorView @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
  defStyleAttr: Int = R.attr.editTextStyle,
) : AppCompatEditText(context, attrs, defStyleAttr) {

  private var updating = false

  init {
    setTextColor(0xFFD4D4D4.toInt())
    setHintTextColor(0xFF808080.toInt())
    setBackgroundColor(0xFF1E1E1E.toInt())
    typeface = runCatching {
      Typeface.createFromAsset(context.assets, "fonts/jetbrains-mono.ttf")
    }.getOrDefault(Typeface.MONOSPACE)
    textSize = 14f
    gravity = Gravity.TOP or Gravity.START
    setHorizontallyScrolling(true)
    setPadding(24, 24, 24, 24)
    inputType = InputType.TYPE_CLASS_TEXT or
      InputType.TYPE_TEXT_FLAG_MULTI_LINE or
      InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

    addTextChangedListener(object : TextWatcher {
      override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

      override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

      override fun afterTextChanged(s: Editable?) {
        if (updating) return
        val source = s?.toString() ?: return
        val cursor = selectionStart
        updating = true
        setText(SyntaxHighlighter.highlight(source))
        setSelection(cursor.coerceIn(0, length()))
        updating = false
      }
    })
  }

  fun source(): String = text?.toString().orEmpty()

  fun setSource(source: String) {
    updating = true
    setText(SyntaxHighlighter.highlight(source))
    setSelection(0)
    updating = false
  }
}
