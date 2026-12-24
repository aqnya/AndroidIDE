package com.itsaky.androidide.workspace

import java.io.File

class Workspace(val root: File) {

  init {
    require(root.isDirectory || root.mkdirs()) { "Unable to create workspace: ${root.path}" }
  }

  fun files(): List<File> =
    root.listFiles()
      ?.filter { it.isFile && it.extension.lowercase() in SOURCE_EXTENSIONS }
      ?.sortedBy { it.name.lowercase() }
      .orEmpty()

  fun create(name: String, content: String = ""): File {
    require(name.isNotBlank() && '/' !in name && '\\' !in name) { "Invalid file name: $name" }
    val file = File(root, name)
    if (!file.exists()) {
      file.writeText(content)
    }
    return file
  }

  fun read(file: File): String = file.readText()

  fun write(file: File, content: String) {
    file.writeText(content)
  }

  fun ensureSample() {
    if (files().isEmpty()) {
      create("Main.kt", SAMPLE)
    }
  }

  companion object {
    private val SOURCE_EXTENSIONS =
      setOf("kt", "kts", "java", "xml", "gradle", "txt", "md", "json", "properties")

    private const val SAMPLE = """fun main() {
  println("Hello from AndroidIDE")
}
"""
  }
}
