package com.example.poolcart

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity3 : AppCompatActivity() {

    private lateinit var db: DBHelper
    private lateinit var poolContainer: LinearLayout
    private lateinit var btnFilterAll: Button
    private lateinit var btnFilterActive: Button
    private lateinit var btnFilterLocked: Button
    private lateinit var btnFilterMy: Button

    private var userId: String = "student"
    private var userName: String = "Student"
    private var currentFilter: String = "ALL"
    private var searchQuery: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main3)
        supportActionBar?.hide()

        db = DBHelper(this)
        userId = intent.getStringExtra("USER_ID") ?: "student"
        userName = intent.getStringExtra("USER_NAME") ?: userId

        val tvWelcome = findViewById<TextView>(R.id.tvWelcome)
        val btnCreatePool = findViewById<Button>(R.id.btnCreatePool)
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        val etSearch = findViewById<EditText>(R.id.etSearch)
        poolContainer = findViewById(R.id.poolContainer)

        btnFilterAll = findViewById(R.id.btnFilterAll)
        btnFilterActive = findViewById(R.id.btnFilterActive)
        btnFilterLocked = findViewById(R.id.btnFilterLocked)
        btnFilterMy = findViewById(R.id.btnFilterMy)

        tvWelcome.text = "Hi, $userName ($userId)"

        btnCreatePool.setOnClickListener { showCreatePoolDialog() }

        btnLogout.setOnClickListener {
            getSharedPreferences("PoolCartSession", MODE_PRIVATE).edit().clear().apply()
            startActivity(Intent(this, MainActivity2::class.java))
            finish()
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim() ?: ""
                renderPools()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnFilterAll.setOnClickListener { setFilter("ALL") }
        btnFilterActive.setOnClickListener { setFilter("ACTIVE") }
        btnFilterLocked.setOnClickListener { setFilter("LOCKED") }
        btnFilterMy.setOnClickListener { setFilter("MY") }

        updateFilterStyles()
        renderPools()
    }

    override fun onResume() {
        super.onResume()
        renderPools()
    }

    private fun setFilter(filter: String) {
        currentFilter = filter
        updateFilterStyles()
        renderPools()
    }

    private fun updateFilterStyles() {
        val mapping = listOf(
            "ALL" to btnFilterAll,
            "ACTIVE" to btnFilterActive,
            "LOCKED" to btnFilterLocked,
            "MY" to btnFilterMy
        )
        for ((key, btn) in mapping) {
            if (key == currentFilter) {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1D4ED8"))
                btn.setTextColor(Color.WHITE)
            } else {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E2E8F0"))
                btn.setTextColor(Color.parseColor("#334155"))
            }
        }
    }

    private fun renderPools() {
        poolContainer.removeAllViews()
        val deals = db.getAllPools(userId, currentFilter, searchQuery)

        if (deals.isEmpty()) {
            val emptyView = TextView(this).apply {
                text = "No pools found.\nTap '+ New' to create a group deal!"
                textSize = 15f
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#64748B"))
                setPadding(24, 120, 24, 24)
            }
            poolContainer.addView(emptyView)
            return
        }

        for (deal in deals) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(40, 34, 40, 34)
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 28f
                    setStroke(2, Color.parseColor("#E2E8F0"))
                }
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.bottomMargin = 28
                layoutParams = params
            }

            val tvCategory = TextView(this).apply {
                text = deal.category.uppercase()
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#1D4ED8"))
                setPadding(22, 8, 22, 8)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#DBEAFE"))
                    cornerRadius = 20f
                }
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.bottomMargin = 14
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
                setPadding(0, 10, 0, 14)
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
                params.topMargin = 10
                params.bottomMargin = 18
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
                            if (db.joinPool(deal.id, userId)) {
                                val lockedNow = (deal.joined + 1) >= deal.target
                                val msg = if (lockedNow) {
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
            }

            card.addView(tvCategory)
            card.addView(tvTitle)
            card.addView(tvPrice)
            card.addView(tvStatus)
            card.addView(progressBar)
            card.addView(btnJoin)

            val tvHint = TextView(this).apply {
                text = "Tap card for members, share & order details →"
                textSize = 12f
                setTextColor(Color.parseColor("#1D4ED8"))
                setPadding(0, 12, 0, 0)
            }
            card.addView(tvHint)

            card.setOnClickListener {
                val intent = Intent(this@MainActivity3, MainActivity::class.java)
                intent.putExtra("POOL_ID", deal.id)
                intent.putExtra("USER_ID", userId)
                startActivity(intent)
            }

            poolContainer.addView(card)
        }
    }

    private fun showCreatePoolDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
        }

        val etItem = EditText(this).apply { hint = "Item Name (e.g., Mini Drafter)" }

        val categories = arrayOf("Electronics", "Lab Kits", "Stationery", "Hostel Needs", "Books", "Other")
        val spCategory = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity3,
                android.R.layout.simple_spinner_dropdown_item,
                categories
            )
        }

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
        layout.addView(spCategory)
        layout.addView(etNormal)
        layout.addView(etPool)
        layout.addView(etTarget)

        AlertDialog.Builder(this)
            .setTitle("Create New Group Pool")
            .setView(layout)
            .setPositiveButton("Create") { _, _ ->
                val title = etItem.text.toString().trim()
                val category = spCategory.selectedItem.toString()
                val normal = etNormal.text.toString().toIntOrNull()
                val pool = etPool.text.toString().toIntOrNull()
                val target = etTarget.text.toString().toIntOrNull()

                if (title.isEmpty() || normal == null || pool == null || target == null || target < 2) {
                    Toast.makeText(this, "Please enter valid details", Toast.LENGTH_SHORT).show()
                } else if (pool >= normal) {
                    Toast.makeText(this, "Pool price must be lower than Normal price", Toast.LENGTH_SHORT).show()
                } else {
                    db.addPool(title, category, normal, pool, target, userId)
                    renderPools()
                    Toast.makeText(this, "Pool Saved to Database!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}