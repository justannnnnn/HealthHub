package com.example.healthhub

import android.annotation.SuppressLint
import android.os.Bundle
import android.widget.TextView
import androidx.activity.ComponentActivity

class PermissionsRationaleActivity : ComponentActivity() {

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val textView = TextView(this).apply {
            text = """
                Health Hub

                Приложение использует Health Connect
                для чтения и записи данных о шагах и весе.

                Данные используются исключительно
                для отображения и управления записями
                о здоровье внутри приложения.
            """.trimIndent()

            textSize = 18f
            setPadding(48, 48, 48, 48)
        }

        setContentView(textView)
    }
}
