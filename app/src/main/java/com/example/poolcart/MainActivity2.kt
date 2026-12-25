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
    private lateinit var db: DBHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("PoolCartSession", MODE_PRIVATE)
        if (prefs.getBoolean("IS_LOGGED_IN", false)) {
            val intent = Intent(this, HostelPoolActivity::class.java)
            intent.putExtra("USER_ID", prefs.getString("USER_ID", ""))
            intent.putExtra("USER_NAME", prefs.getString("USER_NAME", "Student"))
            startActivity(intent)
            finish()
            return
        }

        setContentView(R.layout.activity_main2)
        supportActionBar?.hide()

        db = DBHelper(this)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvSignUp = findViewById<TextView>(R.id.tvSignUp)

        btnLogin.setOnClickListener {
            val regNo = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (regNo.isEmpty()) {
                etEmail.error = "Enter College Email or Reg No"
                etEmail.requestFocus()
            } else if (password.isEmpty()) {
                etPassword.error = "Enter Password"
                etPassword.requestFocus()
            } else {
                val userName = db.loginUser(regNo, password)
                if (userName != null) {
                    prefs.edit()
                        .putBoolean("IS_LOGGED_IN", true)
                        .putString("USER_ID", regNo)
                        .putString("USER_NAME", userName)
                        .apply()

                    Toast.makeText(this, "Welcome, $userName!", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this, HostelPoolActivity::class.java)
                    intent.putExtra("USER_ID", regNo)
                    intent.putExtra("USER_NAME", userName)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(
                        this,
                        "Invalid Reg No or Password! New student? Register first.",
                        Toast.LENGTH_LONG
                    ).show()
                }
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
                    val created = db.registerUser(name, regNo, pass)
                    if (created) {
                        etEmail.setText(regNo)
                        etPassword.setText(pass)
                        Toast.makeText(this, "Registered! Tap Login to continue", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Account already exists! Please Login.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}