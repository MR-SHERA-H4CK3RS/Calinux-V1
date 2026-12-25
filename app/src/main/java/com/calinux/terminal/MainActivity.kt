
package com.calinux.terminal

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.*
import android.graphics.Color
import android.graphics.Typeface
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var output: TextView
    private lateinit var input: EditText
    private lateinit var prompt: TextView
    private lateinit var scroll: ScrollView

    private lateinit var home: File
    private lateinit var currentDir: File
    private lateinit var pkgManager: PkgManager

    private val history = mutableListOf<String>()
    private var historyIndex = 0

    private val green = Color.rgb(80, 255, 130)
    private val bg = Color.rgb(8, 13, 11)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )

        home = File(filesDir, "calinux")
        home.mkdirs()
        currentDir = home

        pkgManager = PkgManager(home) { message ->
            printLine(message)
        }

        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(this))
        }

        buildTerminal()

        printLine("Calinux Terminal v1.4")
        printLine("Python runtime initialized.")
        printLine("Package manager initialized.")
        printLine("Type help to see commands.")

        updatePrompt()
    }

    private fun buildTerminal() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(12, 12, 12, 12)
        }

        val header = TextView(this).apply {
            text = "CALINUX // TERMINAL"
            textSize = 18f
            setTextColor(green)
            typeface = Typeface.MONOSPACE
            setPadding(4, 8, 4, 12)
        }

        scroll = ScrollView(this)

        output = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(4, 4, 4, 12)
        }

        scroll.addView(output)

        prompt = TextView(this).apply {
            textSize = 13f
            setTextColor(green)
            typeface = Typeface.MONOSPACE
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        input = EditText(this).apply {
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            hint = "Enter command..."
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setBackgroundColor(Color.rgb(25, 35, 29))
            setPadding(10, 8, 10, 8)
        }

        val runButton = Button(this).apply {
            text = "RUN"
            setTextColor(green)
            setOnClickListener { runCommand() }
        }

        row.addView(
            input,
            LinearLayout.LayoutParams(0, 52, 1f)
        )
        row.addView(runButton)

        input.setOnEditorActionListener { _, _, _ ->
            runCommand()
            true
        }

        input.setOnKeyListener { _, keyCode, event ->
            if (event.action != KeyEvent.ACTION_DOWN) {
                false
            } else {
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (history.isNotEmpty()) {
                            historyIndex =
                                (historyIndex - 1).coerceAtLeast(0)
                            input.setText(history[historyIndex])
                            input.setSelection(input.text.length)
                        }
                        true
                    }

                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (historyIndex < history.size - 1) {
                            historyIndex++
                            input.setText(history[historyIndex])
                        } else {
                            historyIndex = history.size
                            input.setText("")
                        }
                        true
                    }

                    else -> false
                }
            }
        }

        root.addView(header)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
        root.addView(prompt)
        root.addView(row)

        setContentView(root)
    }

    private fun printLine(text: String) {
        output.append(text)
        output.append("\n")
        scroll.post {
            scroll.fullScroll(ScrollView.FOCUS_DOWN)
        }
    }

    private fun updatePrompt() {
        val relative = currentDir.relativeTo(home).path
        val shown = if (relative.isEmpty()) "~" else "~/$relative"
        prompt.text = "calinux:$shown\$ "
    }

    private fun safeFile(path: String): File? {
        return try {
            val file = File(currentDir, path).canonicalFile
            val base = home.canonicalFile

            if (
                file.path == base.path ||
                file.path.startsWith(base.path + File.separator)
            ) file else null
        } catch (_: Exception) {
            null
        }
    }

    private fun tokenize(text: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var quote: Char? = null
        var escaped = false

        for (c in text) {
            when {
                escaped -> {
                    current.append(c)
                    escaped = false
                }

                c == '\\' && quote != null -> {
                    escaped = true
                }

                quote != null && c == quote -> {
                    quote = null
                }

                quote == null && (c == '"' || c == '\'') -> {
                    quote = c
                }

                quote == null && c.isWhitespace() -> {
                    if (current.isNotEmpty()) {
                        result.add(current.toString())
                        current.clear()
                    }
                }

                else -> current.append(c)
            }
        }

        if (current.isNotEmpty()) {
            result.add(current.toString())
        }

        return result
    }

    private fun runCommand() {
        val command = input.text.toString().trim()
        input.setText("")

        if (command.isEmpty()) return

        printLine("${prompt.text}$command")

        history.add(command)
        historyIndex = history.size

        try {
            execute(command)
        } catch (e: Exception) {
            printLine("Error: ${e.message ?: "Unknown error"}")
        }

        updatePrompt()
    }

    private fun execute(raw: String) {
        val args = tokenize(raw)
        if (args.isEmpty()) return

        val cmd = args[0]
        val rest = raw.substringAfter(cmd, "").trim()

        when (cmd) {

            "help" -> {
                printLine(
                    """
CALINUX COMMANDS

help       Show commands
clear      Clear terminal
pwd        Current directory
ls         List files
cd         Change directory
mkdir      Create directory
touch      Create file
cat        Read file
nano       Edit file
echo       Print text / write file
date       Show date
uname      System information
whoami     Current user
tree       Directory tree
find       Search files
history    Command history
rm         Delete file
rmdir      Remove empty directory
cp         Copy file
mv         Move or rename file
python     Run Python script
bash       Run shell script

PACKAGE MANAGER

pkg update       Update package catalogue
pkg search       Search packages
pkg list         List available packages
                    """.trimIndent()
                )
            }

            "clear" -> output.text = ""

            "pwd" -> printLine(currentDir.absolutePath)

            "whoami" -> printLine("calinux")

            "date" -> {
                printLine(
                    SimpleDateFormat(
                        "EEE MMM dd HH:mm:ss yyyy",
                        Locale.getDefault()
                    ).format(Date())
                )
            }

            "uname" -> {
                printLine(
                    "Calinux userspace on Android ${android.os.Build.VERSION.RELEASE}"
                )
            }

            "echo" -> {
                val redirect = Regex("""^(.*)\s+>\s+(.+)$""").find(rest)

                if (redirect != null) {
                    val text = redirect.groupValues[1]
                    val target = safeFile(redirect.groupValues[2])

                    if (target == null) {
                        printLine("Invalid path.")
                    } else if (target.parentFile?.exists() == false) {
                        printLine("Parent directory does not exist.")
                    } else {
                        target.writeText(text)
                        printLine("Written to ${target.name}")
                    }
                } else {
                    printLine(rest)
                }
            }

            "pkg" -> {
                when (args.getOrNull(1)) {
                    "update" -> pkgManager.update()

                    "search" -> {
                        val query = args.getOrNull(2)

                        if (query == null) {
                            printLine("Usage: pkg search package_name")
                        } else {
                            pkgManager.search(query)
                        }
                    }

                    "list" -> pkgManager.listAvailable()

                    else -> {
                        printLine("Usage: pkg {update|search|list}")
                    }
                }
            }

            "ls" -> {
                val dir = safeFile(args.getOrNull(1) ?: ".")

                if (dir == null || !dir.isDirectory) {
                    printLine("Directory not found.")
                } else {
                    val files = dir.listFiles()
                        ?.sortedBy { it.name.lowercase() }

                    if (files.isNullOrEmpty()) {
                        printLine("(empty)")
                    } else {
                        files.forEach {
                            val suffix = if (it.isDirectory) "/" else ""
                            printLine(it.name + suffix)
                        }
                    }
                }
            }

            "cd" -> {
                val name = args.getOrNull(1) ?: "~"
                val target = if (name == "~") home else safeFile(name)

                if (target != null && target.isDirectory) {
                    currentDir = target
                } else {
                    printLine("Directory not found.")
                }
            }

            "mkdir" -> {
                val target = safeFile(args.getOrNull(1) ?: "")

                if (target == null) {
                    printLine("Invalid path.")
                } else if (target.exists()) {
                    printLine("Already exists.")
                } else {
                    printLine(
                        if (target.mkdirs()) "Directory created."
                        else "Could not create directory."
                    )
                }
            }

            "touch" -> {
                val target = safeFile(args.getOrNull(1) ?: "")

                if (target == null) {
                    printLine("Invalid path.")
                } else if (target.exists()) {
                    printLine("File already exists.")
                } else if (target.parentFile?.exists() == false) {
                    printLine("Parent directory does not exist.")
                } else {
                    printLine(
                        if (target.createNewFile()) "File created."
                        else "Could not create file."
                    )
                }
            }

            "cat" -> {
                val target = safeFile(args.getOrNull(1) ?: "")

                if (target == null || !target.isFile) {
                    printLine("File not found.")
                } else {
                    printLine(target.readText())
                }
            }

            "nano" -> {
                val name = args.getOrNull(1)

                if (name == null) {
                    printLine("Usage: nano filename")
                } else {
                    val target = safeFile(name)

                    if (target == null || target.isDirectory) {
                        printLine("Invalid file path.")
                    } else {
                        openEditor(target)
                    }
                }
            }

            "rm" -> {
                val target = safeFile(args.getOrNull(1) ?: "")

                if (target == null || !target.isFile) {
                    printLine("File not found. rm only deletes files.")
                } else {
                    printLine(
                        if (target.delete()) "File deleted."
                        else "Could not delete file."
                    )
                }
            }

            "rmdir" -> {
                val target = safeFile(args.getOrNull(1) ?: "")

                if (
                    target == null ||
                    !target.isDirectory ||
                    target == home
                ) {
                    printLine("Invalid directory.")
                } else if (target.listFiles()?.isNotEmpty() == true) {
                    printLine("Directory is not empty.")
                } else {
                    printLine(
                        if (target.delete()) "Directory removed."
                        else "Could not remove directory."
                    )
                }
            }

            "cp", "mv" -> {
                val source = safeFile(args.getOrNull(1) ?: "")
                val destination = safeFile(args.getOrNull(2) ?: "")

                if (
                    source == null ||
                    destination == null ||
                    !source.exists() ||
                    source == home
                ) {
                    printLine("Usage: $cmd source destination")
                } else {
                    val finalDestination =
                        if (destination.isDirectory) {
                            File(destination, source.name)
                        } else {
                            destination
                        }

                    if (
                        finalDestination == source ||
                        finalDestination.exists()
                    ) {
                        printLine("Destination already exists.")
                    } else if (
                        source.isDirectory && cmd == "cp"
                    ) {
                        printLine("Directory copying not supported yet.")
                    } else if (
                        finalDestination.parentFile?.exists() == false
                    ) {
                        printLine("Destination parent does not exist.")
                    } else if (cmd == "cp") {
                        source.copyTo(finalDestination)
                        printLine("File copied.")
                    } else {
                        printLine(
                            if (source.renameTo(finalDestination)) {
                                "Moved successfully."
                            } else {
                                "Move failed."
                            }
                        )
                    }
                }
            }

            "history" -> {
                if (history.isEmpty()) printLine("No history.")

                history.forEachIndexed { index, item ->
                    printLine("${index + 1}  $item")
                }
            }

            "find" -> {
                val filter = args.getOrNull(1)?.lowercase()
                var count = 0

                home.walkTopDown()
                    .drop(1)
                    .takeWhile { count < 200 }
                    .filter {
                        filter == null ||
                            it.name.lowercase().contains(filter)
                    }
                    .forEach {
                        printLine(it.relativeTo(home).path)
                        count++
                    }

                if (count == 0) printLine("No matches.")
            }

            "tree" -> {
                printLine(home.name + "/")
                showTree(home, "", 0, intArrayOf(0))
            }

            "python" -> runPython(args.getOrNull(1))

            "bash" -> runShell(args.getOrNull(1))

            else -> printLine("Command not found: $cmd")
        }
    }

    private fun openEditor(file: File) {
        val editor = EditText(this).apply {
            setText(if (file.exists()) file.readText() else "")
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            hint = "Write your code here..."
            textSize = 14f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            minLines = 12
            setPadding(16, 16, 16, 16)
            setBackgroundColor(Color.rgb(15, 25, 19))
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("nano - ${file.name}")
            .setView(editor)
            .setPositiveButton("SAVE", null)
            .setNegativeButton("CANCEL", null)
            .create()

        dialog.setOnShowListener {
            dialog.window?.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            )

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {
                    try {
                        file.writeText(editor.text.toString())
                        printLine("Saved: ${file.name}")
                        dialog.dismiss()
                    } catch (e: Exception) {
                        Toast.makeText(
                            this,
                            "Save failed: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }

        dialog.show()
    }

    private fun runPython(name: String?) {
        if (name == null) {
            printLine("Usage: python filename.py")
            return
        }

        val file = safeFile(name)

        if (
            file == null ||
            !file.isFile ||
            !file.name.endsWith(".py")
        ) {
            printLine("Python file not found. Use a .py file.")
            return
        }

        try {
            val runner = Python.getInstance()
                .getModule("calinux_runner")

            val result = runner.callAttr(
                "run_script",
                file.absolutePath
            )

            printLine(result.toString())
        } catch (e: Exception) {
            printLine("Python error: ${e.message}")
        }
    }

    private fun runShell(name: String?) {
        if (name == null) {
            printLine("Usage: bash filename.sh")
            return
        }

        val file = safeFile(name)

        if (
            file == null ||
            !file.isFile ||
            !file.name.endsWith(".sh")
        ) {
            printLine("Shell script not found. Use a .sh file.")
            return
        }

        try {
            val process = ProcessBuilder(
                "/system/bin/sh",
                file.absolutePath
            )
                .directory(currentDir)
                .redirectErrorStream(true)
                .start()

            val result = process.inputStream
                .bufferedReader()
                .use { it.readText() }

            val exitCode = process.waitFor()

            if (result.isNotBlank()) {
                printLine(result.trimEnd())
            }

            printLine("Shell exit code: $exitCode")

        } catch (error: Exception) {
            printLine("Shell error: ${error.message}")
        }
    }

    private fun showTree(
        directory: File,
        prefix: String,
        depth: Int,
        count: IntArray
    ) {
        if (depth >= 6 || count[0] >= 300) return

        val children = directory.listFiles()
            ?.sortedBy { it.name.lowercase() }
            ?: return

        children.forEachIndexed { index, child ->
            if (count[0] >= 300) return

            val last = index == children.lastIndex
            val suffix = if (child.isDirectory) "/" else ""

            printLine(
                prefix +
                    (if (last) "└── " else "├── ") +
                    child.name +
                    suffix
            )

            count[0]++

            if (child.isDirectory) {
                val nextPrefix =
                    prefix + if (last) "    " else "│   "

                showTree(
                    child,
                    nextPrefix,
                    depth + 1,
                    count
                )
            }
        }
    }
}
