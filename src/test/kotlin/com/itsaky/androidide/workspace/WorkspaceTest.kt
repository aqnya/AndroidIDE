package com.itsaky.androidide.workspace

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceTest {

  private val root: File = Files.createTempDirectory("workspace-test").toFile()

  @Test
  fun createsReadsAndWritesFiles() {
    val workspace = Workspace(root)
    workspace.ensureSample()
    assertTrue(workspace.files().any { it.name == "Main.kt" })

    val file = workspace.create("Test.kt", "val answer = 42")
    assertEquals("val answer = 42", workspace.read(file))

    workspace.write(file, "val answer = 43")
    assertEquals("val answer = 43", workspace.read(file))
  }

  @Test
  fun rejectsInvalidFileNames() {
    val workspace = Workspace(root)
    assertFalse(runCatching { workspace.create("../escape.kt") }.isSuccess)
  }
}
