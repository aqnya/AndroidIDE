package com.itsaky.androidide.proot

import java.io.File

class GradleRunner(private val environment: ProotEnvironment) {

  fun run(
    task: String = "assembleDebug",
    env: Map<String, String> = emptyMap(),
    onOutput: (String) -> Unit = {},
    onExit: (Int) -> Unit = {},
  ): Process {
    val workspace = environment.workspaceDir
    val gradlew = File(workspace, "gradlew")
    val command = if (gradlew.exists()) {
      listOf("./gradlew", task)
    } else {
      listOf("gradle", task)
    }
    return environment.run(command, env = env, onOutput = onOutput, onExit = onExit)
  }
}
