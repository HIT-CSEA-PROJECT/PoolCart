package com.example.poolcart

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var db: DBHelper
    private var poolId: Int = -1
    private var userId: String = "student"

    private lateinit var tvCategory: TextView
    private lateinit var tvTitle: TextView
    private lateinit var tvPoolPrice: TextView
    private lateinit var tvNormalPrice: TextView
    private lateinit var tvSavings: TextView
    private lateinit var tvStatus: TextView
    private lateinit var pbDetail: ProgressBar
    private lateinit var tvMembersList: TextView
    private lateinit var btnDetailAction: Button
    private lateinit var btnShareDeal: Button
    private lateinit var btnDeletePool: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        supportActionBar?.hide()

        db = DBHelper(this)
        poolId = intent.getIntExtra("POOL_ID", -1)
        userId = intent.getStringExtra("USER_ID") ?: "student"

        if (poolId == -1) {
            finish()
            return
        }

        val btnBack = findViewById<Button>(R.id.btnBack)
        tvCategory = findViewById(R.id.tvDetailCategory)
        tvTitle = findViewById(R.id.tvDetailTitle)
        tvPoolPrice = findViewById(R.id.tvDetailPoolPrice)
        tvNormalPrice = findViewById(R.id.tvDetailNormalPrice)
        tvSavings = findViewById(R.id.tvDetailSavings)
        tvStatus = findViewById(R.id.tvDetailStatus)
        pbDetail = findViewById(R.id.pbDetail)
        tvMembersList = findViewById(R.id.tvMembersList)
        btnDetailAction = findViewById(R.id.btnDetailAction)
        btnShareDeal = findViewById(R.id.btnShareDeal)
        btnDeletePool = findViewById(R.id.btnDeletePool)

        btnBack.setOnClickListener { finish() }

        loadPoolDetails()
    }

    private fun loadPoolDetails() {
        val deal = db.getPoolById(poolId, userId)
        if (deal == null) {
            Toast.makeText(this, "Pool not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val perStudentSave = deal.normalPrice - deal.poolPrice
        val totalGroupSave = perStudentSave * deal.target
        val isLocked = deal.joined >= deal.target

        tvCategory.text = deal.category.uppercase()
        tvTitle.text = deal.title
        tvPoolPrice.text = "Pool Price: ₹${deal.poolPrice} / student"
        tvNormalPrice.text = "Normal MRP: ₹${deal.normalPrice}"
        tvSavings.text = "You Save ₹$perStudentSave • Total Group Savings: ₹$totalGroupSave"

        tvStatus.text = if (isLocked) {
            "Pool Locked (${deal.joined}/${deal.target}) — Ready for Bulk Order!"
        } else {
            "${deal.joined} / ${deal.target} Students Joined (${deal.target - deal.joined} spots left)"
        }

        pbDetail.max = deal.target
        pbDetail.progress = deal.joined
        pbDetail.progressTintList = ColorStateList.valueOf(
            if (isLocked) Color.parseColor("#16A34A") else Color.parseColor("#1D4ED8")
        )

        // Joined members list
        val recordedMembers = db.getJoinedMembers(deal.id)
        val memberLines = mutableListOf<String>()
        for (m in recordedMembers) {
            val tag = if (m.equals(userId, ignoreCase = true)) " (You)" else ""
            memberLines.add("• $m$tag")
        }
        val extraCount = deal.joined - recordedMembers.size
        if (extraCount > 0) {
            memberLines.add("• +$extraCount other campus students")
        }
        tvMembersList.text = if (memberLines.isEmpty()) {
            "No students joined yet."
        } else {
            memberLines.joinToString("\n")
        }

        // Main Action Button: Confirm Order / Leave / Join
        when {
            isLocked -> {
                btnDetailAction.text = "Confirm Order (Split UPI / COD)"
                btnDetailAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#16A34A"))
                btnDetailAction.setOnClickListener { showOrderConfirmDialog(deal) }
            }
            deal.userJoined -> {
                btnDetailAction.text = "Leave Pool"
                btnDetailAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EA580C"))
                btnDetailAction.setOnClickListener {
                    if (db.leavePool(deal.id, userId)) {
                        Toast.makeText(this, "Left pool successfully", Toast.LENGTH_SHORT).show()
                        loadPoolDetails()
                    }
                }
            }
            else -> {
                btnDetailAction.text = "Join Pool Now"
                btnDetailAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1D4ED8"))
                btnDetailAction.setOnClickListener {
                    if (db.joinPool(deal.id, userId)) {
                        Toast.makeText(this, "Joined ${deal.title}!", Toast.LENGTH_SHORT).show()
                        loadPoolDetails()
                    }
                }
            }
        }

        // Implicit Intent: Share Deal to WhatsApp / Other Apps
        btnShareDeal.setOnClickListener {
            val spotsLeft = (deal.target - deal.joined).coerceAtLeast(0)
            val shareText = """
                Join my PoolCart group deal!
                Item: ${deal.title}
                Pool Price: ₹${deal.poolPrice} (MRP ₹${deal.normalPrice} — Save ₹$perStudentSave!)
                Status: ${deal.joined}/${deal.target} joined ($spotsLeft spots left)
            """.trimIndent()

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            startActivity(Intent.createChooser(shareIntent, "Share PoolCart Deal via"))
        }

        // Show Delete button only if logged-in student created this pool
        if (deal.createdBy.equals(userId, ignoreCase = true)) {
            btnDeletePool.visibility = View.VISIBLE
            btnDeletePool.setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Delete Pool")
                    .setMessage("Delete '${deal.title}' permanently?")
                    .setPositiveButton("Delete") { _, _ ->
                        db.deletePool(deal.id)
                        Toast.makeText(this, "Pool deleted", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        } else {
            btnDeletePool.visibility = View.GONE
        }
    }

    private fun showOrderConfirmDialog(deal: PoolItem) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(54, 28, 54, 12)
        }

        val totalBulkAmount = deal.poolPrice * deal.target
        val tvSummary = TextView(this).apply {
            text = "Item: ${deal.title}\n" +
                    "Your Share: ₹${deal.poolPrice}\n" +
                    "Total Group Order (${deal.target} qty): ₹$totalBulkAmount\n\n" +
                    "Select Payment Mode:"
            textSize = 14f
        }

        val radioGroup = RadioGroup(this)
        val rbUpi = RadioButton(this).apply {
            id = View.generateViewId()
            text = "Split UPI (GPay / PhonePe)"
            isChecked = true
        }
        val rbCod = RadioButton(this).apply {
            id = View.generateViewId()
            text = "Cash on Delivery (Campus Gate Pickup)"
        }
        radioGroup.addView(rbUpi)
        radioGroup.addView(rbCod)

        layout.addView(tvSummary)
        layout.addView(radioGroup)

        AlertDialog.Builder(this)
            .setTitle("Bulk Order Checkout")
            .setView(layout)
            .setPositiveButton("Place Order") { _, _ ->
                val mode = if (rbUpi.isChecked) "Split UPI" else "Cash on Delivery"
                val orderId = "#PC-${1000 + deal.id}"

                AlertDialog.Builder(this)
                    .setTitle("Order Confirmed! ✓")
                    .setMessage(
                        "Order ID: $orderId\n" +
                                "Item: ${deal.title}\n" +
                                "Your Payable: ₹${deal.poolPrice}\n" +
                                "Payment Mode: $mode\n\n" +
                                "Delivery at College Hostel / Campus Gate."
                    )
                    .setPositiveButton("Done", null)
                    .show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}