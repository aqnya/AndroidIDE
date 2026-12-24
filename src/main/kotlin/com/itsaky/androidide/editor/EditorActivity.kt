package com.itsaky.androidide.editor

import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import android.widget.ViewFlipper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.tabs.TabLayout
import com.itsaky.androidide.R
import com.itsaky.androidide.fragments.sidebar.EditorSidebarFragment
import com.itsaky.androidide.proot.GradleRunner
import com.itsaky.androidide.proot.LspRunner
import com.itsaky.androidide.proot.ProotEnvironment
import com.itsaky.androidide.ui.ContentTranslatingDrawerLayout
import com.itsaky.androidide.ui.EditorBottomSheet
import com.itsaky.androidide.workspace.Workspace
import java.io.File

class EditorActivity : AppCompatActivity() {

  private lateinit var workspace: Workspace
  private lateinit var editor: CodeEditorView
  private lateinit var editorContainer: ViewFlipper
  private lateinit var viewContainer: ViewFlipper
  private lateinit var topTabs: TabLayout
  private lateinit var drawer: ContentTranslatingDrawerLayout
  private lateinit var bottomSheet: EditorBottomSheet
  private lateinit var proot: ProotEnvironment
  private lateinit var gradleRunner: GradleRunner
  private lateinit var lspRunner: LspRunner
  private lateinit var toolbar: MaterialToolbar
  private var currentFile: File? = null
  private var activeProcess: Process? = null
  private var downloadingRootfs = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_editor)

    workspace = Workspace(File(filesDir, "workspace"))
    workspace.ensureSample()
    proot = ProotEnvironment(this)
    gradleRunner = GradleRunner(proot)
    lspRunner = LspRunner(proot)

    drawer = findViewById<ContentTranslatingDrawerLayout>(R.id.editor_drawerLayout)
    bottomSheet = findViewById<EditorBottomSheet>(R.id.bottom_sheet)
    viewContainer = findViewById<ViewFlipper>(R.id.view_container)
    editorContainer = findViewById<ViewFlipper>(R.id.editor_container)
    topTabs = findViewById<AppBarLayout>(R.id.editor_appBarLayout)
      .findViewById<TabLayout>(R.id.tabs)
    findViewById<LinearProgressIndicator>(R.id.progress_indicator).visibility = View.GONE

    toolbar = findViewById<MaterialToolbar>(R.id.editor_toolbar)
    val toolbarColor = resolveColor(android.R.attr.textColorPrimary)
    toolbar.title = getString(R.string.app_name)
    toolbar.setTitleTextColor(toolbarColor)
    toolbar.setNavigationIcon(R.drawable.ic_folder)
    toolbar.navigationIcon?.mutate()?.setTint(toolbarColor)
    toolbar.setNavigationOnClickListener { drawer.openDrawer(GravityCompat.START) }
    toolbar.menu.add(0, MENU_NEW, 0, R.string.new_file).apply {
      setIcon(R.drawable.ic_add)
      icon?.mutate()?.setTint(toolbarColor)
      setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
    }
    toolbar.menu.add(0, MENU_SAVE, 1, R.string.save).apply {
      setIcon(R.drawable.ic_save)
      icon?.mutate()?.setTint(toolbarColor)
      setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
    }
    toolbar.menu.add(0, MENU_BUILD, 2, R.string.workspace_build).apply {
      setIcon(R.drawable.ic_run)
      icon?.mutate()?.setTint(toolbarColor)
      setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
    }
    toolbar.menu.add(0, MENU_LSP, 3, R.string.workspace_lsp).apply {
      setIcon(R.drawable.ic_language_kotlin)
      icon?.mutate()?.setTint(toolbarColor)
      setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
    }
    toolbar.menu.findItem(MENU_LSP)?.title = getString(R.string.workspace_lsp)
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

    editor = CodeEditorView(this).apply {
      layoutParams = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
      )
    }
    editorContainer.addView(editor)

    refreshSidebar()
    workspace.files().firstOrNull()?.let(::openFile)
  }

  fun openWorkspaceFile(file: File) {
    openFile(file)
    if (drawer.isDrawerOpen(GravityCompat.START)) {
      drawer.closeDrawer(GravityCompat.START)
    }
  }

  private fun openFile(file: File) {
    currentFile = file
    editor.setSource(workspace.read(file))
    toolbar.title = file.name
    topTabs.removeAllTabs()
    topTabs.addTab(topTabs.newTab().setText(file.name))
    viewContainer.displayedChild = 0
    editorContainer.displayedChild = 0
  }

  private fun resolveColor(attr: Int): Int {
    val value = android.util.TypedValue()
    if (!theme.resolveAttribute(attr, value, true)) return 0xFF000000.toInt()
    return if (value.resourceId != 0) {
      androidx.core.content.ContextCompat.getColor(this, value.resourceId)
    } else {
      value.data
    }
  }

  private fun refreshSidebar() {
    supportFragmentManager.executePendingTransactions()
    (supportFragmentManager.findFragmentById(R.id.drawer_sidebar) as? EditorSidebarFragment)
      ?.refreshFiles()
  }

  private fun saveCurrentFile(silentIfNone: Boolean = false) {
    val file = currentFile
    if (file == null) {
      if (!silentIfNone) {
        Toast.makeText(this, R.string.workspace_no_file, Toast.LENGTH_SHORT).show()
      }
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
            refreshSidebar()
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
      if (gradleRunner.isGradleInstalled()) {
        runGradleTask(clearOutput = true)
      } else {
        installGradleThenRun()
      }
    }
  }

  private fun installGradleThenRun() {
    saveCurrentFile(silentIfNone = true)
    showOutput("${getString(R.string.workspace_installing_gradle)}\n")
    bottomSheet.setStatus(getString(R.string.workspace_installing_gradle))
    activeProcess?.destroy()
    activeProcess = runCatching {
      gradleRunner.installGradle(
        onOutput = { line -> runOnUiThread { appendOutput("$line\n") } },
        onExit = { code ->
          runOnUiThread {
            if (code == 0) {
              appendOutput("\n${getString(R.string.workspace_gradle_installed)}\n")
              runGradleTask(clearOutput = false)
            } else {
              appendOutput("\n${getString(R.string.workspace_gradle_install_failed, code)}\n")
              bottomSheet.setStatus(getString(R.string.workspace_gradle_install_failed, code))
            }
          }
        },
      )
    }.getOrElse { error ->
      appendOutput("${error.message}\n")
      null
    }
  }

  private fun runGradleTask(clearOutput: Boolean) {
    saveCurrentFile(silentIfNone = true)
    val task = "assembleDebug"
    val command = gradleRunner.commandFor(task).joinToString(" ")
    if (clearOutput) {
      showOutput("$ $command\n")
    } else {
      appendOutput("\n$ $command\n")
    }
    bottomSheet.setStatus(getString(R.string.workspace_build))
    activeProcess?.destroy()
    activeProcess = runCatching {
      gradleRunner.run(
        task = task,
        onOutput = { line -> runOnUiThread { appendOutput("$line\n") } },
        onExit = { code ->
          runOnUiThread {
            appendOutput("\n[exit $code]\n")
            bottomSheet.setStatus("Build exit: $code")
          }
        },
      )
    }.getOrElse { error ->
      appendOutput("${error.message}\n")
      null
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
      saveCurrentFile(silentIfNone = true)
      val command = lspRunner.defaultCommand(language)
      showOutput("$ ${command.joinToString(" ")}\n")
      bottomSheet.setStatus(language)
      activeProcess?.destroy()
      activeProcess = runCatching {
        lspRunner.start(
          language = language,
          onOutput = { line -> runOnUiThread { appendOutput("$line\n") } },
          onExit = { code ->
            runOnUiThread {
              appendOutput("\n[exit $code]\n")
              bottomSheet.setStatus("LSP exit: $code")
            }
          },
        )
      }.getOrElse { error ->
        appendOutput("${error.message}\n")
        null
      }
    }
  }

  private fun showOutput(initial: String) {
    bottomSheet.expand()
    bottomSheet.clearOutput()
    bottomSheet.appendOutput(initial)
  }

  private fun appendOutput(text: String) {
    bottomSheet.appendOutput(text)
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
