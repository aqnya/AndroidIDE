package com.itsaky.androidide

import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.itsaky.androidide.editor.CodeEditorView
import com.itsaky.androidide.workspace.Workspace
import java.io.File

class MainActivity : AppCompatActivity() {

  private lateinit var workspace: Workspace
  private lateinit var filesContainer: LinearLayout
  private lateinit var editor: CodeEditorView
  private lateinit var status: TextView
  private var currentFile: File? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    workspace = Workspace(File(filesDir, "workspace"))
    workspace.ensureSample()
    setContentView(createContentView())
    refreshFiles()
    workspace.files().firstOrNull()?.let(::openFile)
  }

  private fun createContentView(): ViewGroup {
    val root = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setBackgroundColor(Color.BLACK)
    }

    val toolbar = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      setBackgroundColor(Color.rgb(37, 37, 38))
      setPadding(16, 12, 16, 12)
    }
    toolbar.addView(
      TextView(this).apply {
        text = "AndroidIDE"
        setTextColor(Color.WHITE)
        textSize = 18f
      },
      LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
    )
    toolbar.addView(Button(this).apply {
      text = "New"
      setOnClickListener { showNewFileDialog() }
    })
    toolbar.addView(Button(this).apply {
      text = "Save"
      setOnClickListener { saveCurrentFile() }
    })
    root.addView(toolbar)

    val content = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
    }
    content.addView(
      ScrollView(this).apply {
        setBackgroundColor(Color.rgb(30, 30, 30))
        addView(
          LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 8)
            filesContainer = this
          },
          ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
      },
      LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.38f),
    )

    editor = CodeEditorView(this)
    content.addView(
      editor,
      LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.62f),
    )
    root.addView(
      content,
      LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
    )

    status = TextView(this).apply {
      setTextColor(Color.GRAY)
      setBackgroundColor(Color.rgb(37, 37, 38))
      setPadding(16, 8, 16, 8)
      textSize = 12f
    }
    root.addView(status, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    return root
  }

  private fun refreshFiles() {
    filesContainer.removeAllViews()
    for (file in workspace.files()) {
      filesContainer.addView(
        TextView(this).apply {
          text = file.name
          setTextColor(if (file == currentFile) Color.WHITE else Color.LTGRAY)
          textSize = 14f
          gravity = Gravity.CENTER_VERTICAL
          setPadding(8, 12, 8, 12)
          setOnClickListener { openFile(file) }
        },
      )
    }
  }

  private fun openFile(file: File) {
    currentFile = file
    editor.setSource(workspace.read(file))
    status.text = file.name
    refreshFiles()
  }

  private fun saveCurrentFile() {
    val file = currentFile ?: run {
      Toast.makeText(this, "No file open", Toast.LENGTH_SHORT).show()
      return
    }
    workspace.write(file, editor.source())
    Toast.makeText(this, "Saved ${file.name}", Toast.LENGTH_SHORT).show()
  }

  private fun showNewFileDialog() {
    val input = EditText(this).apply {
      hint = "File name"
      inputType = InputType.TYPE_CLASS_TEXT
    }
    AlertDialog.Builder(this)
      .setTitle("New file")
      .setView(input)
      .setPositiveButton("Create") { _, _ ->
        runCatching { workspace.create(input.text.toString().trim(), "// New file\n") }
          .onSuccess {
            refreshFiles()
            openFile(it)
          }
          .onFailure { Toast.makeText(this, it.message, Toast.LENGTH_SHORT).show() }
      }
      .setNegativeButton("Cancel", null)
      .show()
  }
}
