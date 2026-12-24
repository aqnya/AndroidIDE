package com.itsaky.androidide.proot

class LspRunner(private val environment: ProotEnvironment) {

  fun start(
    language: String,
    env: Map<String, String> = emptyMap(),
    onOutput: (String) -> Unit = {},
    onExit: (Int) -> Unit = {},
  ): Process {
    val command = defaultCommand(language)
    return environment.run(command, env = env, onOutput = onOutput, onExit = onExit)
  }

  fun defaultCommand(language: String): List<String> =
    when (language.lowercase()) {
      "java" -> listOf("jdtls")
      "kotlin", "kt", "kts" -> listOf("kotlin-language-server")
      else -> throw IllegalArgumentException("Unsupported LSP language: $language")
    }
}
