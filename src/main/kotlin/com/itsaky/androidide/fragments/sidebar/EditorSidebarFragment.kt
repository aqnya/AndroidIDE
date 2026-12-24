package com.itsaky.androidide.fragments.sidebar

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.navigationrail.NavigationRailView
import com.itsaky.androidide.R
import com.itsaky.androidide.editor.EditorActivity
import com.itsaky.androidide.workspace.Workspace
import java.io.File

class EditorSidebarFragment : Fragment() {

  private var titleView: TextView? = null
  private var container: FrameLayout? = null
  private var currentSection = SECTION_FILES

  override fun onCreateView(
    inflater: LayoutInflater,
    parent: ViewGroup?,
    savedInstanceState: Bundle?,
  ): View = inflater.inflate(R.layout.fragment_editor_sidebar, parent, false)

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)
    titleView = view.findViewById(R.id.title)
    container = view.findViewById(R.id.fragment_container)
    val rail = view.findViewById<NavigationRailView>(R.id.navigation)
    rail.menu.clear()
    rail.menu.add(0, SECTION_FILES, 0, R.string.msg_file_tree).setIcon(R.drawable.ic_folder)
    rail.menu.add(0, SECTION_BUILD_VARIANTS, 1, R.string.title_build_variants)
      .setIcon(R.drawable.ic_android)
    rail.menu.add(0, SECTION_TERMINAL, 2, R.string.title_terminal).setIcon(R.drawable.ic_terminal)
    rail.menu.add(0, SECTION_PREFERENCES, 3, R.string.ide_preferences)
      .setIcon(R.drawable.ic_settings)
    rail.menu.add(0, SECTION_CLOSE, 4, R.string.title_close_project)
      .setIcon(R.drawable.ic_folder_close)
    rail.menu.findItem(SECTION_FILES)?.isChecked = true
    rail.setOnItemSelectedListener { item ->
      currentSection = item.itemId
      titleView?.text = item.title
      when (item.itemId) {
        SECTION_FILES -> renderFiles()
        SECTION_CLOSE -> requireActivity().finish()
        else -> renderPlaceholder(item.title.toString())
      }
      true
    }
    titleView?.text = getString(R.string.msg_file_tree)
    renderFiles()
  }

  fun refreshFiles() {
    if (currentSection == SECTION_FILES && view != null) {
      renderFiles()
    }
  }

  private fun renderFiles() {
    val host = container ?: return
    host.removeAllViews()
    val workspace = Workspace(File(requireContext().filesDir, "workspace"))
    val files = workspace.files()
    if (files.isEmpty()) {
      renderPlaceholder(getString(R.string.msg_empty_view))
      return
    }

    val list = LinearLayout(requireContext()).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(0, 8, 0, 8)
    }
    val inflater = LayoutInflater.from(requireContext())
    for (file in files) {
      val row = inflater.inflate(R.layout.layout_filetree_item, list, false)
      row.findViewById<View>(R.id.chevronLoadingSwitcher).visibility = View.INVISIBLE
      row.findViewById<ImageView>(R.id.filetree_icon).setImageResource(iconFor(file))
      row.findViewById<TextView>(R.id.filetree_name).text = file.name
      row.setOnClickListener {
        (activity as? EditorActivity)?.openWorkspaceFile(file)
      }
      list.addView(row)
    }
    host.addView(
      ScrollView(requireContext()).apply { addView(list) },
      FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT,
      ),
    )
  }

  private fun renderPlaceholder(text: String) {
    val host = container ?: return
    host.removeAllViews()
    host.addView(
      TextView(requireContext()).apply {
        this.text = text
        gravity = android.view.Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(0xFF808080.toInt())
      },
      FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT,
      ),
    )
  }

  private fun iconFor(file: File): Int =
    when (file.extension.lowercase()) {
      "java" -> R.drawable.ic_language_java
      "kt" -> R.drawable.ic_language_kotlin
      "kts" -> R.drawable.ic_language_kts
      "xml" -> R.drawable.ic_language_xml
      "gradle" -> R.drawable.ic_gradle
      "json" -> R.drawable.ic_language_json
      else -> R.drawable.ic_file_txt
    }

  companion object {
    private const val SECTION_FILES = 1
    private const val SECTION_BUILD_VARIANTS = 2
    private const val SECTION_TERMINAL = 3
    private const val SECTION_PREFERENCES = 4
    private const val SECTION_CLOSE = 5
  }
}
