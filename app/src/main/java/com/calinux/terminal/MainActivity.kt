
package com.calinux.terminal

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {

    private lateinit var output: TextView
    private lateinit var input: EditText

    private val green = Color.rgb(0, 255, 100)
    private val bgColor = Color.rgb(10, 14, 12)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
            text = "Your Android Linux Environment"
            textSize = 12f
            setTextColor(Color.LTGRAY)
        }

        output = TextView(this).apply {
            text = """
CALINUX TERMINAL v1.0
------------------------------
Welcome to Calinux!

System: Android
Access: Non-root

Engine: Initializing...

Type 'help' to get started.
            """.trimIndent()

            textSize = 14f
            setTextColor(green)
            typeface = Typeface.MONOSPACE
            setPadding(8, 20, 8, 8)
        }

        val scroll = ScrollView(this).apply {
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

            addView(
                input,
                LinearLayout.LayoutParams(0, 55, 1f)
            )

            addView(
                execute,
                LinearLayout.LayoutParams(75, 55)
            )
        }

        root.addView(header)
        root.addView(subtitle)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        root.addView(commandBar)

        setContentView(root)
    }

    private fun runCommand() {
        val command = input.text.toString().trim()

        if (command.isEmpty()) return

        output.append("\n$ $command\n")

        when (command) {
            "help" -> {
                output.append(
                    "Available commands:\nhelp\nclear\nwhoami\n"
                )
            }

            "clear" -> {
                output.text = ""
            }

            "whoami" -> {
                output.append("calinux\n")
            }

            else -> {
                output.append("Command not found: $command\n")
            }
        }

        input.text.clear()
    }
}
