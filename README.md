# AndroidIDE

A minimal, single-module Android IDE written in Kotlin.

## Project layout

```
src/main/kotlin/com/itsaky/androidide/
├── MainActivity.kt
├── editor/       # code editor UI and workspace activity
├── proot/        # embedded PRoot environment, Gradle and LSP runners
├── workspace/    # workspace file model
└── ...
src/main/jniLibs/arm64-v8a/
├── libproot.so
├── libtalloc.so
└── libandroid-shmem.so
```

## PRoot

The app embeds PRoot (arm64-v8a) to run Gradle and language servers inside a
Linux root filesystem. If no rootfs is present, the app automatically downloads
Alpine minirootfs (arm64) from the Tsinghua TUNA mirror and extracts it to:

```
<app filesDir>/proot/rootfs
```

A rootfs can also be provided manually at the same path, or packaged at
`assets/proot/rootfs.tar.gz` / `assets/proot/rootfs.tar.xz`.

From the editor toolbar:

- **Build** first switches Alpine APK repositories to the Tsinghua mirror and
  installs `gradle` + `openjdk21-jdk` if needed, then runs `gradle assembleDebug`
  inside PRoot with the workspace mounted at `/workspace`.
- **LSP** starts `kotlin-language-server` for `.kt`/`.kts` files or `jdtls` for
  `.java` files inside PRoot. These binaries must be installed in the rootfs.

## Build

```bash
./gradlew assembleDebug
```
