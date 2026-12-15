package com.example.poolcart

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity2 : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main2)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvSignUp = findViewById<TextView>(R.id.tvSignUp)

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty()) {
                etEmail.error = "Enter College Email or Reg No"
                etEmail.requestFocus()
            } else if (password.isEmpty()) {
                etPassword.error = "Enter Password"
                etPassword.requestFocus()
            } else {
                Toast.makeText(this, "Welcome to PoolCart!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, MainActivity3::class.java)
                intent.putExtra("USER_ID", email)
                startActivity(intent)
                finish()
            }
        }

        tvSignUp.setOnClickListener {
            showRegisterDialog()
        }
    }

    private fun showRegisterDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
        }

        val etName = EditText(this).apply { hint = "Student Name" }
        val etRegNo = EditText(this).apply { hint = "College Email / Reg No" }
        val etNewPass = EditText(this).apply {
            hint = "Create Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        layout.addView(etName)
        layout.addView(etRegNo)
        layout.addView(etNewPass)

        AlertDialog.Builder(this)
            .setTitle("Student Registration")
            .setView(layout)
            .setPositiveButton("Register") { _, _ ->
                val name = etName.text.toString().trim()
                val regNo = etRegNo.text.toString().trim()
                val pass = etNewPass.text.toString().trim()

                if (name.isEmpty() || regNo.isEmpty() || pass.isEmpty()) {
                    Toast.makeText(this, "Please fill all details", Toast.LENGTH_SHORT).show()
                } else {
                    etEmail.setText(regNo)
                    etPassword.setText(pass)
                    Toast.makeText(this, "Registered! Tap Login to continue", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}