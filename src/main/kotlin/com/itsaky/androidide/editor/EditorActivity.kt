package com.itsaky.androidide.editor

import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.itsaky.androidide.R
import com.itsaky.androidide.proot.GradleRunner
import com.itsaky.androidide.proot.LspRunner
import com.itsaky.androidide.proot.ProotEnvironment
import com.itsaky.androidide.workspace.Workspace
import java.io.File

class EditorActivity : AppCompatActivity() {

  private lateinit var workspace: Workspace
  private lateinit var filesContainer: LinearLayout
  private lateinit var editor: CodeEditorView
  private lateinit var currentFileLabel: TextView
  private lateinit var outputScroll: ScrollView
  private lateinit var output: TextView
  private lateinit var proot: ProotEnvironment
  private lateinit var gradleRunner: GradleRunner
  private lateinit var lspRunner: LspRunner
  private var currentFile: File? = null
  private var activeProcess: Process? = null
  private var downloadingRootfs = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_workspace)

    workspace = Workspace(File(filesDir, "workspace"))
    workspace.ensureSample()
    proot = ProotEnvironment(this)
    gradleRunner = GradleRunner(proot)
    lspRunner = LspRunner(proot)

    filesContainer = findViewById(R.id.workspace_files)
    editor = findViewById(R.id.workspace_editor)
    currentFileLabel = findViewById(R.id.workspace_current_file)
    outputScroll = findViewById(R.id.workspace_output_scroll)
    output = findViewById(R.id.workspace_output)

    val toolbar = findViewById<MaterialToolbar>(R.id.workspace_toolbar)
    toolbar.menu.add(0, MENU_NEW, 0, R.string.new_file)
    toolbar.menu.add(0, MENU_SAVE, 1, R.string.save)
    toolbar.menu.add(0, MENU_BUILD, 2, R.string.workspace_build)
    toolbar.menu.add(0, MENU_LSP, 3, R.string.workspace_lsp)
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
        MENU_BUILD -> {
          runGradle()
          true
        }
        MENU_LSP -> {
          runLsp()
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

  private fun ensureProotReady(onReady: () -> Unit) {
    if (!proot.prootBinary.exists()) {
      Toast.makeText(this, R.string.workspace_proot_unavailable, Toast.LENGTH_LONG).show()
      return
    }
    if (proot.isRootfsReady() || proot.installRootfsFromAsset()) {
      onReady()
      return
    }
    if (downloadingRootfs) {
      Toast.makeText(this, R.string.workspace_rootfs_downloading, Toast.LENGTH_SHORT).show()
      return
    }

    downloadingRootfs = true
    showOutput("${getString(R.string.workspace_rootfs_downloading)}\n")
    Thread({
      var lastDecile = -1
      val result = runCatching {
        proot.downloadRootfsFromTsinghua { downloaded, total ->
          if (total > 0) {
            val percent = (downloaded * 100 / total).toInt()
            val decile = percent / 10
            if (decile != lastDecile) {
              lastDecile = decile
              runOnUiThread { appendOutput("  ${percent.coerceIn(0, 100)}%\n") }
            }
          }
        }
      }
      runOnUiThread {
        downloadingRootfs = false
        result.onSuccess {
          appendOutput("\nRootfs installed: ${it.absolutePath}\n")
          onReady()
        }.onFailure { error ->
          appendOutput("\n${error.message}\n")
          MaterialAlertDialogBuilder(this)
            .setTitle(R.string.workspace_rootfs_download_failed)
            .setMessage(
              error.message ?: getString(
                R.string.workspace_rootfs_missing_message,
                proot.rootfsDir.absolutePath,
              ),
            )
            .setPositiveButton(android.R.string.ok, null)
            .show()
        }
      }
    }, "rootfs-download").start()
  }

  private fun runGradle() {
    ensureProotReady {
      saveCurrentFile()
      showOutput("$ ./gradlew assembleDebug\n")
      activeProcess?.destroy()
      activeProcess = runCatching {
        gradleRunner.run(
          task = "assembleDebug",
          onOutput = { line -> runOnUiThread { appendOutput("$line\n") } },
          onExit = { code -> runOnUiThread { appendOutput("\n[exit $code]\n") } },
        )
      }.getOrElse { error ->
        appendOutput("${error.message}\n")
        null
      }
    }
  }

  private fun runLsp() {
    val language = when (currentFile?.extension?.lowercase()) {
      "java" -> "java"
      "kt", "kts" -> "kotlin"
      else -> {
        Toast.makeText(this, R.string.workspace_lsp_unsupported, Toast.LENGTH_SHORT).show()
        return
      }
    }
    ensureProotReady {
      saveCurrentFile()
      val command = lspRunner.defaultCommand(language)
      showOutput("$ ${command.joinToString(" ")}\n")
      activeProcess?.destroy()
      activeProcess = runCatching {
        lspRunner.start(
          language = language,
          onOutput = { line -> runOnUiThread { appendOutput("$line\n") } },
          onExit = { code -> runOnUiThread { appendOutput("\n[exit $code]\n") } },
        )
      }.getOrElse { error ->
        appendOutput("${error.message}\n")
        null
      }
    }
  }

  private fun showOutput(initial: String) {
    outputScroll.visibility = View.VISIBLE
    output.text = ""
    appendOutput(initial)
  }

  private fun appendOutput(text: String) {
    output.append(text)
    outputScroll.post { outputScroll.fullScroll(View.FOCUS_DOWN) }
  }

  private fun resolveColor(attr: Int): Int {
    val value = TypedValue()
    if (!theme.resolveAttribute(attr, value, true)) return 0xFF000000.toInt()
    return if (value.resourceId != 0) ContextCompat.getColor(this, value.resourceId) else value.data
  }

  override fun onDestroy() {
    activeProcess?.destroy()
    activeProcess = null
    super.onDestroy()
  }

  companion object {
    private const val MENU_NEW = 1
    private const val MENU_SAVE = 2
    private const val MENU_BUILD = 3
    private const val MENU_LSP = 4
  }
}
