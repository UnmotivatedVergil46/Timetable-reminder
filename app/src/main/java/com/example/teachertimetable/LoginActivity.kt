package com.example.teachertimetable

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etTeacherName = findViewById<EditText>(R.id.etTeacherName)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        btnLogin.setOnClickListener {
            val teacherName = etTeacherName.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (teacherName.isNotEmpty() && password == "1234") {
                val prefs = getSharedPreferences("AppPrefs", Context.MODE_PRIVATE)
                prefs.edit().putString("LOGGED_IN_TEACHER", teacherName).apply()

                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Enter teacher name & password (1234)", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
