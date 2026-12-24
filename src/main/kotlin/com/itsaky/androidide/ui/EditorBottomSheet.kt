package com.itsaky.androidide.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.itsaky.androidide.R

class EditorBottomSheet @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
  defStyleAttr: Int = 0,
  defStyleRes: Int = 0,
) : RelativeLayout(context, attrs, defStyleAttr, defStyleRes) {

  private val titles = intArrayOf(
    R.string.build_output,
    R.string.app_logs,
    R.string.ide_logs,
    R.string.view_diags,
    R.string.view_search_results,
  )
  private val pageContents = MutableList(titles.size) { "" }
  private val pageViews = mutableMapOf<Int, TextView>()
  private lateinit var pager: ViewPager2
  private lateinit var tabs: TabLayout
  private lateinit var statusText: TextView

  init {
    LayoutInflater.from(context).inflate(R.layout.layout_editor_bottom_sheet, this, true)
    val root = getChildAt(0)
    pager = root.findViewById(R.id.pager)
    tabs = root.findViewById(R.id.tabs)
    statusText = root.findViewById(R.id.statusText)
    root.findViewById<FloatingActionButton>(R.id.clear_fab).setOnClickListener { clearOutput() }
    root.findViewById<FloatingActionButton>(R.id.share_output_fab).visibility = View.GONE

    pager.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
      override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val textView = TextView(parent.context).apply {
          layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )
          setBackgroundColor(Color.rgb(30, 30, 30))
          setTextColor(Color.rgb(220, 220, 220))
          typeface = Typeface.MONOSPACE
          textSize = 12f
          setPadding(16, 16, 16, 16)
        }
        return object : RecyclerView.ViewHolder(textView) {}
      }

      override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val textView = holder.itemView as TextView
        pageViews[position] = textView
        textView.text = pageContents[position]
      }

      override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        val index = pageViews.entries.firstOrNull { it.value === holder.itemView }?.key
        if (index != null) pageViews.remove(index)
      }

      override fun getItemCount(): Int = titles.size
    }
    TabLayoutMediator(tabs, pager) { tab, position ->
      tab.text = context.getString(titles[position])
    }.attach()
  }

  fun setStatus(text: String) {
    statusText.text = text
  }

  fun clearOutput() {
    pageContents[0] = ""
    pageViews[0]?.text = ""
    pager.setCurrentItem(0, false)
  }

  fun appendOutput(text: String) {
    pageContents[0] += text
    pageViews[0]?.text = pageContents[0]
  }

  fun expand() {
    val behavior = (layoutParams as? CoordinatorLayout.LayoutParams)?.behavior
    if (behavior is BottomSheetBehavior<*>) {
      behavior.state = BottomSheetBehavior.STATE_EXPANDED
    }
  }
}
