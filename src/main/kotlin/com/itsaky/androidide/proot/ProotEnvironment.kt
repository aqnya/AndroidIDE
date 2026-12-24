package com.itsaky.androidide.proot

import android.content.Context
import android.system.ErrnoException
import android.system.Os
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream

class ProotEnvironment(private val context: Context) {

  val baseDir = File(context.filesDir, "proot")
  val rootfsDir = File(baseDir, "rootfs")
  val workspaceDir = File(context.filesDir, "workspace")
  val prootBinary = File(context.applicationInfo.nativeLibraryDir, PROOT_BINARY)
  private val nativeLibDir = File(context.applicationInfo.nativeLibraryDir)
  private val tmpDir = File(context.cacheDir, "proot-tmp").apply { mkdirs() }

  fun isRootfsReady(): Boolean =
    existsNoFollow(File(rootfsDir, "bin/sh")) &&
      existsNoFollow(File(rootfsDir, "usr/bin/env"))

  fun downloadRootfsFromTsinghua(onProgress: (Long, Long) -> Unit = { _, _ -> }): File {
    val archive = File(context.cacheDir, "alpine-minirootfs.tar.gz")
    val connection = (URL(ROOTFS_URL).openConnection() as HttpURLConnection).apply {
      connectTimeout = 15_000
      readTimeout = 30_000
      instanceFollowRedirects = true
      setRequestProperty("User-Agent", "AndroidIDE")
    }
    try {
      val code = connection.responseCode
      if (code !in 200..299) {
        throw IOException("HTTP $code while downloading rootfs")
      }
      val total = connection.contentLengthLong
      var downloaded = 0L
      connection.inputStream.use { input ->
        archive.outputStream().use { output ->
          val buffer = ByteArray(8192)
          while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            downloaded += read
            onProgress(downloaded, total)
          }
        }
      }
    } finally {
      connection.disconnect()
    }

    val digest = MessageDigest.getInstance("SHA-256").digest(archive.readBytes())
      .joinToString("") { "%02x".format(it) }
    if (!digest.equals(ROOTFS_SHA256, ignoreCase = true)) {
      archive.delete()
      throw IOException("Rootfs checksum mismatch (got $digest)")
    }

    installRootfs(archive)
    archive.delete()
    return rootfsDir
  }

  fun installRootfsFromAsset(): Boolean {
    for (name in arrayOf("rootfs.tar.gz", "rootfs.tar.xz")) {
      try {
        val archive = File(context.cacheDir, name)
        context.assets.open("proot/$name").use { input ->
          archive.outputStream().use { input.copyTo(it) }
        }
        installRootfs(archive)
        archive.delete()
        return true
      } catch (_: Exception) {
        // Try the next supported archive format.
      }
    }
    return false
  }

  fun installRootfs(archive: File) {
    val tempDir = File(baseDir, "rootfs.tmp").apply {
      deleteRecursively()
      mkdirs()
    }
    val tempRoot = tempDir.canonicalFile
    val raw = FileInputStream(archive)
    val input: InputStream = when {
      archive.name.endsWith(".tar.gz") || archive.name.endsWith(".tgz") ->
        GzipCompressorInputStream(raw)
      archive.name.endsWith(".tar.xz") -> XZCompressorInputStream(raw)
      else -> raw
    }

    try {
      TarArchiveInputStream(input).use { tar ->
        while (true) {
          val entry = tar.nextEntry ?: break
          val entryName = entry.name.trimStart('/')
          val target = File(tempRoot, entryName).toPath().normalize().toFile()
          if (target != tempRoot && !target.path.startsWith("${tempRoot.path}/")) {
            throw IllegalArgumentException("Invalid rootfs entry: ${entry.name}")
          }
          if (entry.isDirectory) {
            target.mkdirs()
          } else if (entry.isSymbolicLink) {
            target.parentFile?.mkdirs()
            if (existsNoFollow(target)) {
              target.delete()
            }
            Os.symlink(entry.linkName, target.absolutePath)
          } else if (entry.isLink) {
            // Hard links are rare in rootfs archives; resolve against extracted files.
            target.parentFile?.mkdirs()
            val linkTarget = File(tempRoot, entry.linkName).toPath().normalize().toFile()
            if (linkTarget.exists()) {
              linkTarget.copyTo(target, overwrite = true)
            }
          } else {
            target.parentFile?.mkdirs()
            FileOutputStream(target).use { output -> tar.copyTo(output) }
            if (entry.mode and 0b001_001_001 != 0) {
              target.setExecutable(true, false)
            }
          }
        }
      }
    } finally {
      input.close()
    }

    rootfsDir.deleteRecursively()
    if (!tempDir.renameTo(rootfsDir)) {
      tempDir.copyRecursively(rootfsDir, overwrite = true)
      tempDir.deleteRecursively()
    }

    configureDns()
    configureTsinghuaMirror()
  }

  private fun existsNoFollow(file: File): Boolean =
    try {
      Os.lstat(file.absolutePath)
      true
    } catch (_: ErrnoException) {
      false
    }

  fun configureDns() {
    if (!isRootfsReady()) return
    val resolv = File(rootfsDir, "etc/resolv.conf")
    if (!resolv.exists() || resolv.readText().isBlank()) {
      resolv.parentFile?.mkdirs()
      resolv.writeText(
        "nameserver 223.5.5.5\n" +
          "nameserver 119.29.29.29\n" +
          "nameserver 114.114.114.114\n"
      )
    }
    val hosts = File(rootfsDir, "etc/hosts")
    if (!hosts.exists() || hosts.readText().isBlank()) {
      hosts.parentFile?.mkdirs()
      hosts.writeText("127.0.0.1 localhost\n::1 localhost\n")
    }
  }

  fun configureTsinghuaMirror() {
    if (!isRootfsReady()) return
    configureDns()
    val apk = File(rootfsDir, "sbin/apk")
    val alpineRelease = File(rootfsDir, "etc/alpine-release")
    if (!alpineRelease.exists() && !existsNoFollow(apk)) {
      return
    }
    val repositories = File(rootfsDir, "etc/apk/repositories")
    repositories.parentFile?.mkdirs()
    repositories.writeText(
      """
      $TUNA_ALPINE_BASE/main
      $TUNA_ALPINE_BASE/community
      """.trimIndent() + "\n"
    )
  }

  fun isGradleInstalled(): Boolean =
    isRootfsReady() && (
      File(rootfsDir, "root/.androidide-gradle-installed").exists() ||
        existsNoFollow(File(rootfsDir, "usr/bin/gradle")) ||
        existsNoFollow(File(rootfsDir, "usr/share/java/gradle/bin/gradle"))
      )

  fun installGradle(
    onOutput: (String) -> Unit = {},
    onExit: (Int) -> Unit = {},
  ): Process {
    configureTsinghuaMirror()
    return run(
      command = listOf(
        "/bin/sh",
        "-c",
        "apk update && apk add --no-cache gradle openjdk21-jdk && " +
          "touch /root/.androidide-gradle-installed",
      ),
      onOutput = onOutput,
      onExit = onExit,
    )
  }

  fun buildCommand(
    command: List<String>,
    workDir: String = "/workspace",
    env: Map<String, String> = emptyMap(),
  ): List<String> {
    check(prootBinary.exists()) {
      "PRoot is not available for this device ABI (${android.os.Build.SUPPORTED_ABIS.joinToString()})"
    }
    check(isRootfsReady()) {
      "PRoot filesystem is not installed at ${rootfsDir.absolutePath}"
    }

    configureDns()
    workspaceDir.mkdirs()
    tmpDir.mkdirs()

    return buildList {
      add(prootBinary.absolutePath)
      add("--kill-on-exit")
      add("--link2symlink")
      add("-0")
      add("-r")
      add(rootfsDir.absolutePath)
      add("-b")
      add("/dev:/dev")
      add("-b")
      add("/proc:/proc")
      add("-b")
      add("/sys:/sys")
      add("-b")
      add("${tmpDir.absolutePath}:/tmp")
      add("-b")
      add("${workspaceDir.absolutePath}:/workspace")
      add("-w")
      add(workDir)
      add("/usr/bin/env")
      add("-i")
      add("HOME=/root")
      add("PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin")
      add("TERM=xterm-256color")
      add("LANG=C.UTF-8")
      add("ANDROIDIDE_WORKSPACE=/workspace")
      for ((key, value) in env) {
        add("$key=$value")
      }
      addAll(command)
    }
  }

  fun run(
    command: List<String>,
    workDir: String = "/workspace",
    env: Map<String, String> = emptyMap(),
    onOutput: (String) -> Unit = {},
    onExit: (Int) -> Unit = {},
  ): Process {
    val processBuilder = ProcessBuilder(buildCommand(command, workDir, env))
    processBuilder.directory(workspaceDir)
    processBuilder.redirectErrorStream(true)
    processBuilder.environment().apply {
      put("LD_LIBRARY_PATH", nativeLibDir.absolutePath)
      put("PROOT_TMP_DIR", tmpDir.absolutePath)
    }

    val process = processBuilder.start()
    Thread({
      try {
        process.inputStream.bufferedReader().useLines { lines ->
          lines.forEach(onOutput)
        }
      } finally {
        onExit(runCatching { process.waitFor() }.getOrDefault(-1))
      }
    }, "proot-process-reader").start()
    return process
  }

  companion object {
    private const val PROOT_BINARY = "libproot.so"
    private const val TUNA_ALPINE_BASE =
      "https://mirrors.tuna.tsinghua.edu.cn/alpine/v3.25"
    private const val ROOTFS_URL =
      "$TUNA_ALPINE_BASE/releases/aarch64/alpine-minirootfs-3.25.1-aarch64.tar.gz"
    private const val ROOTFS_SHA256 =
      "ec3045bc27d4fdb0a6f4405f7f8a71058477832225c03f853f062e949d442964"
  }
}
