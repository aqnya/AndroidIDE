# AndroidIDE

A minimal, single-module Android IDE written in Kotlin.

## Status

This repository has been reset to a clean Kotlin project scaffold. The current
app provides a basic workspace: create and edit source files, save them, and
view them with lightweight syntax highlighting.

## Project layout

```
src/main/kotlin/com/itsaky/androidide/
├── MainActivity.kt
├── editor/
│   ├── CodeEditorView.kt
│   └── SyntaxHighlighter.kt
└── workspace/
    └── Workspace.kt
```

## Build

```bash
./gradlew assembleDebug
```
