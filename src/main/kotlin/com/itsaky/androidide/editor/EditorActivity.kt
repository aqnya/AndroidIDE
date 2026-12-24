package com.itsaky.androidide.editor

import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.itsaky.androidide.R
import com.itsaky.androidide.workspace.Workspace
import java.io.File

class EditorActivity : AppCompatActivity() {

  private lateinit var workspace: Workspace
  private lateinit var filesContainer: LinearLayout
  private lateinit var editor: CodeEditorView
  private lateinit var currentFileLabel: TextView
  private var currentFile: File? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_workspace)

    workspace = Workspace(File(filesDir, "workspace"))
    workspace.ensureSample()

    filesContainer = findViewById(R.id.workspace_files)
    editor = findViewById(R.id.workspace_editor)
    currentFileLabel = findViewById(R.id.workspace_current_file)

    val toolbar = findViewById<MaterialToolbar>(R.id.workspace_toolbar)
    toolbar.menu.add(0, MENU_NEW, 0, R.string.new_file)
    toolbar.menu.add(0, MENU_SAVE, 1, R.string.save)
    toolbar.setOnMenuItemClickListener { item ->
      when (item.itemId) {
        MENU_NEW -> {
          showNewFileDialog()
          true
        }
        MENU_SAVE -> {
          saveCurrentFile()
          true
        }
        else -> false
      }
    }

    refreshFiles()
    workspace.files().firstOrNull()?.let(::openFile)
  }

  private fun refreshFiles() {
    filesContainer.removeAllViews()
    val textColor = resolveColor(android.R.attr.textColorPrimary)
    for (file in workspace.files()) {
      filesContainer.addView(
        TextView(this).apply {
          text = file.name
          textSize = 14f
          setPadding(8, 12, 8, 12)
          setTextColor(if (file == currentFile) textColor else 0xFF808080.toInt())
          typeface = if (file == currentFile) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
          setOnClickListener { openFile(file) }
        },
        LinearLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.WRAP_CONTENT,
        ),
      )
    }
  }

  private fun openFile(file: File) {
    currentFile = file
    editor.setSource(workspace.read(file))
    currentFileLabel.text = file.name
    refreshFiles()
  }

  private fun saveCurrentFile() {
    val file = currentFile ?: run {
      Toast.makeText(this, R.string.workspace_no_file, Toast.LENGTH_SHORT).show()
      return
    }
    workspace.write(file, editor.source())
    Toast.makeText(this, getString(R.string.workspace_saved, file.name), Toast.LENGTH_SHORT).show()
  }

  private fun showNewFileDialog() {
    val input = EditText(this).apply {
      hint = getString(R.string.file_name)
      inputType = InputType.TYPE_CLASS_TEXT
    }
    MaterialAlertDialogBuilder(this)
      .setTitle(R.string.new_file)
      .setView(input)
      .setPositiveButton(android.R.string.ok) { _, _ ->
        runCatching { workspace.create(input.text.toString().trim(), "// New file\n") }
          .onSuccess {
            refreshFiles()
            openFile(it)
          }
          .onFailure { Toast.makeText(this, it.message, Toast.LENGTH_SHORT).show() }
      }
      .setNegativeButton(android.R.string.cancel, null)
      .show()
  }

  private fun resolveColor(attr: Int): Int {
    val value = TypedValue()
    if (!theme.resolveAttribute(attr, value, true)) return 0xFF000000.toInt()
    return if (value.resourceId != 0) ContextCompat.getColor(this, value.resourceId) else value.data
  }

  companion object {
    private const val MENU_NEW = 1
    private const val MENU_SAVE = 2
  }
}
