
package com.calinux.terminal

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import java.io.File

class MainActivity : Activity() {

    private lateinit var output: TextView
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView

    private val green = Color.rgb(0, 255, 100)
    private val bgColor = Color.rgb(10, 14, 12)

    private lateinit var rootDir: File
    private lateinit var currentDir: File

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        rootDir = File(filesDir, "calinux").apply {
            mkdirs()
        }

        currentDir = rootDir

        window.statusBarColor = bgColor
        window.navigationBarColor = bgColor

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 20, 16, 16)
            setBackgroundColor(bgColor)
        }

        val header = TextView(this).apply {
            text = "CALINUX"
            textSize = 27f
            setTextColor(green)
            typeface = Typeface.DEFAULT_BOLD
        }

        val subtitle = TextView(this).apply {
            text = "Linux Environment | Non-root"
            textSize = 12f
            setTextColor(Color.LTGRAY)
        }

        output = TextView(this).apply {
            text = """
CALINUX TERMINAL v1.1
------------------------------
Welcome to Calinux!

Filesystem: Initialized
Access: Non-root

Type 'help' to get started.

            """.trimIndent() + "\n"

            textSize = 14f
            setTextColor(green)
            typeface = Typeface.MONOSPACE
            setPadding(8, 20, 8, 8)
        }

        scroll = ScrollView(this).apply {
            addView(output)
        }

        input = EditText(this).apply {
            hint = "Enter command..."
            setHintTextColor(Color.GRAY)
            setTextColor(green)
            setSingleLine(true)
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setBackgroundColor(Color.rgb(25, 32, 27))
        }

        val execute = Button(this).apply {
            text = "RUN"
            setTextColor(Color.BLACK)
            setBackgroundColor(green)

            setOnClickListener {
                runCommand()
            }
        }

        val commandBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            addView(input, LinearLayout.LayoutParams(
                0, 55, 1f
            ))

            addView(execute, LinearLayout.LayoutParams(
                75, 55
            ))
        }

        root.addView(header)
        root.addView(subtitle)

        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0, 1f
        ))

        root.addView(commandBar)

        setContentView(root)
    }

    private fun print(text: String) {
        output.append(text)
        scroll.post {
            scroll.fullScroll(ScrollView.FOCUS_DOWN)
        }
    }

    private fun resolvePath(path: String): File? {
        val target = File(currentDir, path).canonicalFile
        val base = rootDir.canonicalFile

        return if (
            target.path == base.path ||
            target.path.startsWith(base.path + File.separator)
        ) {
            target
        } else {
            null
        }
    }

    private fun runCommand() {
        val command = input.text.toString().trim()
        if (command.isEmpty()) return

        print("\n$ $command\n")

        val parts = command.split(Regex("\\s+"), limit = 2)
        val name = parts[0]
        val argument = parts.getOrNull(1) ?: ""

        when (name) {

            "help" -> {
                print("""
Available commands:

help       Show commands
pwd        Current directory
ls         List files
cd         Change directory
mkdir      Create directory
touch      Create file
cat        Read file
whoami     Current user
clear      Clear terminal

""")
            }

            "pwd" -> {
                print(currentDir.absolutePath + "\n")
            }

            "whoami" -> {
                print("calinux\n")
            }

            "ls" -> {
                val target = if (argument.isEmpty()) {
                    currentDir
                } else {
                    resolvePath(argument)
                }

                if (target == null) {
                    print("Permission denied: outside Calinux filesystem\n")
                } else if (!target.exists()) {
                    print("Directory not found\n")
                } else if (!target.isDirectory) {
                    print("Not a directory\n")
                } else {
                    val files = target.listFiles()

                    if (files.isNullOrEmpty()) {
                        print("Directory is empty\n")
                    } else {
                        files.sortedBy { it.name }.forEach {
                            print(
                                it.name +
                                if (it.isDirectory) "/" else "" +
                                "\n"
                            )
                        }
                    }
                }
            }

            "cd" -> {
                val path = if (argument.isEmpty()) "." else argument
                val target = resolvePath(path)

                if (target == null) {
                    print("Permission denied\n")
                } else if (target.isDirectory) {
                    currentDir = target
                } else {
                    print("Directory not found\n")
                }
            }

            "mkdir" -> {
                if (argument.isEmpty()) {
                    print("Usage: mkdir directory_name\n")
                } else {
                    val target = resolvePath(argument)

                    if (target == null) {
                        print("Permission denied\n")
                    } else if (target.mkdirs()) {
                        print("Directory created\n")
                    } else {
                        print("Could not create directory\n")
                    }
                }
            }

            "touch" -> {
                if (argument.isEmpty()) {
                    print("Usage: touch filename\n")
                } else {
                    val target = resolvePath(argument)

                    if (target == null) {
                        print("Permission denied\n")
                    } else {
                        try {
                            target.parentFile?.mkdirs()

                            if (target.createNewFile()) {
                                print("File created\n")
                            } else if (target.exists()) {
                                print("File already exists\n")
                            } else {
                                print("Could not create file\n")
                            }
                        } catch (e: Exception) {
                            print("Error: ${e.message}\n")
                        }
                    }
                }
            }

            "cat" -> {
                if (argument.isEmpty()) {
                    print("Usage: cat filename\n")
                } else {
                    val target = resolvePath(argument)

                    if (target == null) {
                        print("Permission denied\n")
                    } else if (target.isFile) {
                        try {
                            print(target.readText() + "\n")
                        } catch (e: Exception) {
                            print("Error: ${e.message}\n")
                        }
                    } else {
                        print("File not found\n")
                    }
                }
            }

            "clear" -> {
                output.text = ""
            }

            else -> {
                print("Command not found: $name\n")
            }
        }

        input.text.clear()
    }
}
