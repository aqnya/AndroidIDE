package com.itsaky.androidide.ui

import android.content.Context
import android.util.AttributeSet
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class SymbolInputView @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
  defStyleAttr: Int = 0,
) : RecyclerView(context, attrs, defStyleAttr) {
  init {
    layoutManager = LinearLayoutManager(context, HORIZONTAL, false)
  }
}
