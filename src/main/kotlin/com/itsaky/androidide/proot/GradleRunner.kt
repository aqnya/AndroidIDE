package com.itsaky.androidide.proot

import java.io.File

class GradleRunner(private val environment: ProotEnvironment) {

  fun isGradleInstalled(): Boolean = environment.isGradleInstalled()

  fun installGradle(
    onOutput: (String) -> Unit = {},
    onExit: (Int) -> Unit = {},
  ): Process = environment.installGradle(onOutput = onOutput, onExit = onExit)

  fun commandFor(task: String): List<String> {
    val gradlew = File(environment.workspaceDir, "gradlew")
    return if (isGradleInstalled()) {
      listOf("gradle", task)
    } else if (gradlew.exists()) {
      listOf("./gradlew", task)
    } else {
      listOf("gradle", task)
    }
  }

  fun run(
    task: String = "assembleDebug",
    env: Map<String, String> = emptyMap(),
    onOutput: (String) -> Unit = {},
    onExit: (Int) -> Unit = {},
  ): Process {
    return environment.run(
      command = commandFor(task),
      env = env,
      onOutput = onOutput,
      onExit = onExit,
    )
  }
}
