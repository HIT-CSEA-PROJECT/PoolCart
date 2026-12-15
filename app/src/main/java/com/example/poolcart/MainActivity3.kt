package com.example.poolcart

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

data class PoolDeal(
    val title: String,
    val normalPrice: Int,
    val poolPrice: Int,
    var joined: Int,
    val target: Int,
    var userJoined: Boolean = false
)

class MainActivity3 : AppCompatActivity() {

    private lateinit var poolContainer: LinearLayout

    private val deals = mutableListOf(
        PoolDeal("Casio Scientific Calculator (fx-991CW)", 1595, 1150, 4, 5),
        PoolDeal("Arduino Uno Lab Starter Kit", 1200, 850, 2, 5),
        PoolDeal("Classmate A4 Notebooks (Pack of 12)", 720, 540, 3, 6)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main3)

        val userId = intent.getStringExtra("USER_ID") ?: "Student"
        val tvWelcome = findViewById<TextView>(R.id.tvWelcome)
        val btnCreatePool = findViewById<Button>(R.id.btnCreatePool)
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        poolContainer = findViewById(R.id.poolContainer)

        tvWelcome.text = "Logged in as: $userId"

        btnCreatePool.setOnClickListener {
            showCreatePoolDialog()
        }

        btnLogout.setOnClickListener {
            startActivity(Intent(this, MainActivity2::class.java))
            finish()
        }

        renderPools()
    }

    private fun renderPools() {
        poolContainer.removeAllViews()

        for (deal in deals) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(40, 36, 40, 36)
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 28f
                    setStroke(2, Color.parseColor("#E2E8F0"))
                }
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.bottomMargin = 32
                layoutParams = params
            }

            val tvTitle = TextView(this).apply {
                text = deal.title
                textSize = 17f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#0F172A"))
            }

            val savings = deal.normalPrice - deal.poolPrice
            val tvPrice = TextView(this).apply {
                text = "Pool Price: ₹${deal.poolPrice}  (MRP: ₹${deal.normalPrice} • Save ₹$savings)"
                textSize = 14f
                setTextColor(Color.parseColor("#16A34A"))
                setTypeface(null, Typeface.BOLD)
                setPadding(0, 12, 0, 16)
            }

            val isLocked = deal.joined >= deal.target
            val tvStatus = TextView(this).apply {
                text = if (isLocked) {
                    "Pool Locked (${deal.joined}/${deal.target}) — Bulk Order Ready!"
                } else {
                    "${deal.joined} / ${deal.target} Students Joined"
                }
                textSize = 13f
                setTextColor(
                    if (isLocked) Color.parseColor("#15803D") else Color.parseColor("#475569")
                )
            }

            val progressBar = ProgressBar(
                this,
                null,
                android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = deal.target
                progress = deal.joined
                progressTintList = ColorStateList.valueOf(
                    if (isLocked) Color.parseColor("#16A34A") else Color.parseColor("#1D4ED8")
                )
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.topMargin = 12
                params.bottomMargin = 20
                layoutParams = params
            }

            val btnJoin = Button(this).apply {
                setTextColor(Color.WHITE)
                when {
                    isLocked -> {
                        text = "Pool Locked ✓"
                        isEnabled = false
                        backgroundTintList = ColorStateList.valueOf(Color.parseColor("#16A34A"))
                    }
                    deal.userJoined -> {
                        text = "Joined ✓ (Waiting for others)"
                        isEnabled = false
                        backgroundTintList = ColorStateList.valueOf(Color.parseColor("#64748B"))
                    }
                    else -> {
                        text = "Join Pool"
                        backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1D4ED8"))
                        setOnClickListener {
                            deal.joined += 1
                            deal.userJoined = true
                            val msg = if (deal.joined >= deal.target) {
                                "Pool Locked! Bulk discount unlocked!"
                            } else {
                                "Joined ${deal.title}!"
                            }
                            Toast.makeText(this@MainActivity3, msg, Toast.LENGTH_SHORT).show()
                            renderPools()
                        }
                    }
                }
            }

            card.addView(tvTitle)
            card.addView(tvPrice)
            card.addView(tvStatus)
            card.addView(progressBar)
            card.addView(btnJoin)

            poolContainer.addView(card)
        }
    }

    private fun showCreatePoolDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
        }

        val etItem = EditText(this).apply { hint = "Item Name (e.g., Lab Coat)" }
        val etNormal = EditText(this).apply {
            hint = "Normal Price (₹)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val etPool = EditText(this).apply {
            hint = "Bulk Pool Price (₹)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val etTarget = EditText(this).apply {
            hint = "Members Needed (e.g., 5)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }

        layout.addView(etItem)
        layout.addView(etNormal)
        layout.addView(etPool)
        layout.addView(etTarget)

        AlertDialog.Builder(this)
            .setTitle("Create New Group Pool")
            .setView(layout)
            .setPositiveButton("Create") { _, _ ->
                val title = etItem.text.toString().trim()
                val normal = etNormal.text.toString().toIntOrNull()
                val pool = etPool.text.toString().toIntOrNull()
                val target = etTarget.text.toString().toIntOrNull()

                if (title.isEmpty() || normal == null || pool == null || target == null || target < 2) {
                    Toast.makeText(this, "Please enter valid details", Toast.LENGTH_SHORT).show()
                } else {
                    deals.add(0, PoolDeal(title, normal, pool, 1, target, userJoined = true))
                    renderPools()
                    Toast.makeText(this, "New Pool Created!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}