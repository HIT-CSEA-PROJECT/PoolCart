package com.example.poolcart

import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

class GroupDetailActivity : AppCompatActivity() {

    private val brandBlue = Color.parseColor("#1D4ED8")
    private val darkText = Color.parseColor("#0F172A")
    private val mutedText = Color.parseColor("#475569")
    private val greenOk = Color.parseColor("#15803D")
    private val greenBg = Color.parseColor("#DCFCE7")
    private val amberText = Color.parseColor("#B45309")
    private val amberBg = Color.parseColor("#FEF3C7")
    private val redText = Color.parseColor("#B91C1C")
    private val pageBg = Color.parseColor("#F1F5F9")

    private lateinit var db: HostelPoolDBHelper
    private lateinit var contentScroll: ScrollView
    private lateinit var contentContainer: LinearLayout
    private lateinit var chatBar: LinearLayout
    private lateinit var chatInput: EditText
    private lateinit var quickRow: LinearLayout
    private lateinit var headerTitle: TextView
    private lateinit var headerSub: TextView
    private lateinit var topActionBtn: TextView
    private val tabViews = mutableMapOf<String, TextView>()
    private lateinit var tabsRow: LinearLayout

    private var groupId = -1L
    private var userName = "guhan"
    private var userReg = "53"
    private var myLat = 11.0168
    private var myLng = 76.9558
    private var activeTab = "MEMBERS"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        db = HostelPoolDBHelper(this)
        groupId = intent.getLongExtra("GROUP_ID", -1L)
        userName = intent.getStringExtra("USER_NAME") ?: "guhan"
        userReg = intent.getStringExtra("USER_REG") ?: "53"
        myLat = intent.getDoubleExtra("MY_LAT", 11.0168)
        myLng = intent.getDoubleExtra("MY_LNG", 76.9558)

        if (db.getGroupById(groupId) == null) {
            Toast.makeText(this, "Group not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val root = buildUi()
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        renderScreen()
    }

    private fun buildUi(): LinearLayout {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pageBg)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(brandBlue)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(12), dp(12), dp(12))
        }
        topBar.addView(TextView(this).apply {
            text = "←"
            textSize = 22f
            setTextColor(Color.WHITE)
            setPadding(dp(8), dp(4), dp(12), dp(4))
            setOnClickListener { finish() }
        })
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        headerTitle = TextView(this).apply {
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }
        headerSub = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.parseColor("#DBEAFE"))
        }
        titleCol.addView(headerTitle)
        titleCol.addView(headerSub)
        topBar.addView(titleCol)

        topBar.addView(TextView(this).apply {
            text = "SHARE"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(brandBlue)
            background = roundBg(Color.WHITE, 6)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setOnClickListener { shareGroup() }
        })
        topBar.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(6), 1) })
        topActionBtn = TextView(this).apply {
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = roundBg(redText, 6)
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        topBar.addView(topActionBtn)
        root.addView(topBar)

        tabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(10), dp(12), dp(6))
        }
        listOf(
            "MEMBERS" to "Members & Pins",
            "CHAT" to "Group Chat",
            "SPLIT" to "COD Split"
        ).forEachIndexed { idx, (key, label) ->
            val tv = TextView(this).apply {
                text = label
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(6), dp(10), dp(6), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) leftMargin = dp(6)
                }
                setOnClickListener {
                    activeTab = key
                    renderScreen()
                }
            }
            tabViews[key] = tv
            tabsRow.addView(tv)
        }
        root.addView(tabsRow)

        contentScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(6), dp(12), dp(16))
        }
        contentScroll.addView(contentContainer)
        root.addView(contentScroll)

        chatBar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(10), dp(8), dp(10), dp(10))
            visibility = View.GONE
        }
        val quickScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        quickRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(8))
        }
        quickScroll.addView(quickRow)
        chatBar.addView(quickScroll)

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        chatInput = EditText(this).apply {
            hint = "Message group (location / amount / OTP)..."
            textSize = 14f
            background = roundBg(pageBg, 10, Color.parseColor("#CBD5E1"), 1)
            setPadding(dp(12), dp(9), dp(12), dp(9))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        inputRow.addView(chatInput)
        inputRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        inputRow.addView(Button(this).apply {
            text = "Send"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundBg(brandBlue, 10)
            setOnClickListener { sendChat(chatInput.text.toString()) }
        })
        chatBar.addView(inputRow)
        root.addView(chatBar)

        return root
    }

    private fun renderScreen() {
        val group = db.getGroupById(groupId) ?: run { finish(); return }
        val members = db.getMembers(groupId)
        val isMember = members.any { it.memberReg.equals(userReg, true) }
        val isHost = group.hostReg.equals(userReg, true)

        headerTitle.text = "${group.platform} • ${group.title}"
        headerSub.text = "Host: ${group.hostName} • ${group.blockLabel} • Cutoff: ${group.cutoffMins}m • ${group.paymentMode}"

        when {
            isHost -> {
                topActionBtn.visibility = View.VISIBLE
                topActionBtn.text = "DELETE"
                topActionBtn.setOnClickListener {
                    AlertDialog.Builder(this)
                        .setTitle("Delete Group?")
                        .setMessage("Remove ${group.title}, members & chat?")
                        .setPositiveButton("Delete") { _, _ ->
                            db.deleteGroup(groupId)
                            Toast.makeText(this, "Group deleted", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
            isMember && group.status != "ORDERED" -> {
                topActionBtn.visibility = View.VISIBLE
                topActionBtn.text = "LEAVE"
                topActionBtn.setOnClickListener {
                    db.leaveGroup(groupId, userReg)
                    Toast.makeText(this, "Left group", Toast.LENGTH_SHORT).show()
                    renderScreen()
                }
            }
            else -> topActionBtn.visibility = View.GONE
        }

        contentContainer.removeAllViews()

        if (!isMember) {
            tabsRow.visibility = View.GONE
            chatBar.visibility = View.GONE
            renderLockedPreview(group, members)
            return
        }

        tabsRow.visibility = View.VISIBLE
        tabViews.forEach { (k, tv) ->
            if (k == activeTab) {
                tv.background = roundBg(brandBlue, 8)
                tv.setTextColor(Color.WHITE)
            } else {
                tv.background = roundBg(Color.WHITE, 8, Color.parseColor("#CBD5E1"), 1)
                tv.setTextColor(mutedText)
            }
        }

        chatBar.visibility = if (activeTab == "CHAT") View.VISIBLE else View.GONE

        when (activeTab) {
            "MEMBERS" -> renderMembersTab(group, members)
            "CHAT" -> renderChatTab(group)
            "SPLIT" -> renderSplitTab(group, members, isHost)
        }
    }

    private fun renderLockedPreview(group: PoolGroup, members: List<GroupMember>) {
        val (subtotal, discountApplied, _) = calculateCodSplits(group, members)
        val dist = distanceMetersBetween(myLat, myLng, group.lat, group.lng)
        val card = makeCard()
        card.addView(TextView(this).apply {
            text = "Closed Circle Privacy Locked"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(darkText)
        })
        card.addView(TextView(this).apply {
            text = "Join this group to unlock:\n• Exact hostel block, room & GPS map pins of circle members\n• Private group chat for pickup & amount updates\n• COD split-up calculator"
            textSize = 13f
            setTextColor(mutedText)
            setPadding(0, dp(8), 0, dp(10))
        })
        card.addView(TextView(this).apply {
            text = "Summary: ${group.blockLabel} (~${dist} m away) • ${members.size} joined • Cart ₹$subtotal / ₹${group.targetAmount}" +
                    if (discountApplied > 0) " (₹${group.couponDiscount} coupon unlocked!)" else ""
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(brandBlue)
        })
        if (group.status != "ORDERED") {
            card.addView(Button(this).apply {
                text = "JOIN GROUP & UNLOCK CLOSED CIRCLE"
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundBg(brandBlue, 10)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(46)
                ).apply { topMargin = dp(14) }
                setOnClickListener { showJoinDialog(group) }
            })
        }
        contentContainer.addView(card)
    }

    private fun renderMembersTab(group: PoolGroup, members: List<GroupMember>) {
        val infoCard = makeCard()
        infoCard.addView(TextView(this).apply {
            text = "Closed Circle Members (${members.size})"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(darkText)
        })
        infoCard.addView(TextView(this).apply {
            text = "Only members who joined ${group.title} can see these hostel pins & room notes."
            textSize = 12f
            setTextColor(mutedText)
            setPadding(0, dp(4), 0, 0)
        })
        contentContainer.addView(infoCard)

        members.forEach { m ->
            val dist = distanceMetersBetween(myLat, myLng, m.lat, m.lng)
            val card = makeCard()
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            col.addView(TextView(this).apply {
                text = "${m.memberName} (${m.memberReg})" + if (m.isHost) " • HOST" else ""
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(darkText)
            })
            col.addView(TextView(this).apply {
                text = "Item: ${m.itemName} (₹${m.itemPrice})"
                textSize = 13f
                setTextColor(brandBlue)
                setTypeface(null, Typeface.BOLD)
            })
            col.addView(TextView(this).apply {
                text = "Pin: ${m.blockRoom} • ~${dist} m away\nCoords: ${String.format(Locale.US, "%.5f, %.5f", m.lat, m.lng)}"
                textSize = 12f
                setTextColor(mutedText)
                setPadding(0, dp(4), 0, 0)
            })
            row.addView(col)

            row.addView(Button(this).apply {
                text = "Open Map"
                textSize = 11f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundBg(greenOk, 8)
                setOnClickListener { openGeoPin(m.lat, m.lng, "${m.memberName} - ${m.blockRoom}") }
            })
            card.addView(row)
            contentContainer.addView(card)
        }
    }

    private fun renderChatTab(group: PoolGroup) {
        quickRow.removeAllViews()
        val quickReplies = listOf(
            "Main gate vandhutaen",
            "COD order confirm panlama?",
            "Food reached!",
            "Send My Pin"
        )
        quickReplies.forEach { q ->
            quickRow.addView(TextView(this).apply {
                text = q
                textSize = 11f
                setTextColor(brandBlue)
                background = roundBg(Color.parseColor("#EFF6FF"), 16, brandBlue, 1)
                setPadding(dp(10), dp(6), dp(10), dp(6))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = dp(8) }
                setOnClickListener {
                    if (q == "Send My Pin") {
                        sendChat("My pin: ${group.blockLabel} (${String.format(Locale.US, "%.5f, %.5f", myLat, myLng)})")
                    } else {
                        sendChat(q)
                    }
                }
            })
        }

        val messages = db.getMessages(groupId)
        if (messages.isEmpty()) {
            contentContainer.addView(TextView(this).apply {
                text = "No messages yet. Say hi to coordinate pickup & COD split!"
                setTextColor(mutedText)
                gravity = Gravity.CENTER
                setPadding(0, dp(30), 0, 0)
            })
            return
        }

        messages.forEach { msg ->
            val isMe = msg.senderReg.equals(userReg, true)
            val holder = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = if (isMe) Gravity.END else Gravity.START
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            val bubble = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = roundBg(
                    if (isMe) brandBlue else Color.WHITE,
                    12,
                    if (isMe) 0 else Color.parseColor("#CBD5E1"),
                    if (isMe) 0 else 1
                )
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            bubble.addView(TextView(this).apply {
                text = "${msg.senderName} • ${msg.createdAt}"
                textSize = 10f
                setTextColor(if (isMe) Color.parseColor("#DBEAFE") else mutedText)
            })
            bubble.addView(TextView(this).apply {
                text = msg.message
                textSize = 13f
                setTextColor(if (isMe) Color.WHITE else darkText)
                setPadding(0, dp(2), 0, 0)
            })
            holder.addView(bubble)
            contentContainer.addView(holder)
        }
        contentScroll.post { contentScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun renderSplitTab(group: PoolGroup, members: List<GroupMember>, isHost: Boolean) {
        val (subtotal, discountApplied, splits) = calculateCodSplits(group, members)
        val grandTotal = splits.sumOf { it.netPayable }

        val summary = makeCard()
        if (group.status == "ORDERED") {
            summary.addView(TextView(this).apply {
                text = "COD ORDER CONFIRMED • ${group.orderRef}"
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(greenOk)
                background = roundBg(greenBg, 8)
                setPadding(dp(10), dp(7), dp(10), dp(7))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            })
        }
        summary.addView(TextView(this).apply {
            text = "Cash on Delivery (COD) Bill Split"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(darkText)
        })
        summary.addView(TextView(this).apply {
            val couponInfo = if (discountApplied > 0) "- ₹$discountApplied (Unlocked!)"
            else "₹0 (Need ₹${(group.targetAmount - subtotal).coerceAtLeast(0)} more)"
            text = "Items Subtotal: ₹$subtotal\nDelivery Fee: + ₹${group.deliveryFee} (split ÷ ${members.size})\nCoupon Discount: $couponInfo\nGrand Total (Pay Agent COD): ₹$grandTotal"
            textSize = 13f
            setTextColor(darkText)
            setPadding(0, dp(8), 0, 0)
        })

        if (isHost && group.status != "ORDERED") {
            summary.addView(Button(this).apply {
                text = "Confirm COD Order (#PC-${1000 + group.id})"
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundBg(greenOk, 10)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(44)
                ).apply { topMargin = dp(12) }
                setOnClickListener {
                    val ref = db.confirmCodOrder(group.id, userName, userReg)
                    HostelPoolNotifier.sendPoolAlert(
                        this@GroupDetailActivity,
                        "COD Order Confirmed ($ref)",
                        "${group.title} • Total COD ₹$grandTotal split across ${members.size} friends.",
                        (1000 + group.id).toInt()
                    )
                    Toast.makeText(this@GroupDetailActivity, "Order $ref confirmed!", Toast.LENGTH_SHORT).show()
                    renderScreen()
                }
            })
        }
        contentContainer.addView(summary)

        splits.forEach { sp ->
            val m = sp.member
            val isMe = m.memberReg.equals(userReg, true)
            val card = makeCard()
            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            top.addView(TextView(this).apply {
                text = "${m.memberName} (${m.memberReg})"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(darkText)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            val (bg, fg, stTxt) = when (m.paidStatus) {
                "HOST" -> Triple(Color.parseColor("#DBEAFE"), brandBlue, "HOST (COLLECTS)")
                "PAID_CASH" -> Triple(greenBg, greenOk, "PAID CASH")
                "PAID_UPI" -> Triple(greenBg, greenOk, "PAID UPI")
                else -> Triple(amberBg, amberText, "PENDING")
            }
            top.addView(TextView(this).apply {
                text = stTxt
                textSize = 10f
                setTypeface(null, Typeface.BOLD)
                setTextColor(fg)
                background = roundBg(bg, 6)
                setPadding(dp(8), dp(4), dp(8), dp(4))
            })
            card.addView(top)

            card.addView(TextView(this).apply {
                text = "${m.itemName}: ₹${m.itemPrice} + Delivery ₹${sp.deliveryShare} − Discount ₹${sp.discountShare}"
                textSize = 12f
                setTextColor(mutedText)
                setPadding(0, dp(4), 0, 0)
            })
            card.addView(TextView(this).apply {
                text = "Net Payable: ₹${sp.netPayable}"
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(brandBlue)
                setPadding(0, dp(2), 0, dp(6))
            })

            if (!m.isHost) {
                val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                if (isHost) {
                    btnRow.addView(makeTinyBtn("Paid Cash", greenOk) {
                        db.updateMemberPaidStatus(m.id, "PAID_CASH"); renderScreen()
                    })
                    btnRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(6), 1) })
                    btnRow.addView(makeTinyBtn("Paid UPI", brandBlue) {
                        db.updateMemberPaidStatus(m.id, "PAID_UPI"); renderScreen()
                    })
                    btnRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(6), 1) })
                    btnRow.addView(makeTinyBtn("Pending", amberText) {
                        db.updateMemberPaidStatus(m.id, "PENDING"); renderScreen()
                    })
                } else if (isMe && m.paidStatus == "PENDING") {
                    btnRow.addView(makeTinyBtn("Pay Host via UPI (₹${sp.netPayable})", brandBlue) {
                        launchUpiPayment(group.hostName, sp.netPayable, group.title)
                    })
                    btnRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
                    btnRow.addView(makeTinyBtn("I Paid Cash", greenOk) {
                        db.updateMemberPaidStatus(m.id, "PAID_CASH")
                        sendChat("Paid ₹${sp.netPayable} by cash to host.")
                        renderScreen()
                    })
                }
                card.addView(btnRow)
            }
            contentContainer.addView(card)
        }
    }

    private fun sendChat(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        db.addMessage(groupId, userName, userReg, text)
        chatInput.setText("")
        renderScreen()
    }

    private fun openGeoPin(lat: Double, lng: Double, label: String) {
        val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "No Maps app found. Pin: $lat, $lng", Toast.LENGTH_LONG).show()
        }
    }

    private fun launchUpiPayment(hostName: String, amount: Int, note: String) {
        val uri = Uri.parse(
            "upi://pay?pa=host@upi&pn=${Uri.encode(hostName)}&am=$amount&cu=INR&tn=${Uri.encode("PoolCart $note")}"
        )
        try {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW, uri), "Pay $hostName ₹$amount"))
        } catch (_: ActivityNotFoundException) {
            AlertDialog.Builder(this)
                .setTitle("Pay Host in Person")
                .setMessage("No UPI app detected on this device/emulator.\nPay $hostName ₹$amount directly via GPay / PhonePe / Cash when food arrives!")
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun shareGroup() {
        val group = db.getGroupById(groupId) ?: return
        val members = db.getMembers(groupId)
        val (subtotal, _, _) = calculateCodSplits(group, members)
        val shareText = "Join my ${group.platform} COD Pool on PoolCart!\n" +
                "${group.title} (${group.blockLabel})\n" +
                "Cart: ₹$subtotal / ₹${group.targetAmount} • Coupon: ₹${group.couponDiscount} OFF • Cutoff: ${group.cutoffMins} mins"
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(send, "Share Pool to Hostel Friends"))
    }

    private fun showJoinDialog(group: PoolGroup) {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(4))
        }
        val itemEt = EditText(this).apply { hint = "Your item name" }
        val priceEt = EditText(this).apply {
            hint = "Item price in ₹"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val roomEt = EditText(this).apply {
            hint = "Block & Room"
            setText("${group.blockLabel}, Rm ")
        }
        wrap.addView(itemEt); wrap.addView(priceEt); wrap.addView(roomEt)

        AlertDialog.Builder(this)
            .setTitle("Join ${group.title}")
            .setView(wrap)
            .setPositiveButton("Join") { _, _ ->
                val item = itemEt.text.toString().trim()
                val price = priceEt.text.toString().trim().toIntOrNull() ?: 0
                if (item.isEmpty() || price <= 0) {
                    Toast.makeText(this, "Enter valid item & price", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val unlocked = db.joinGroup(
                    group.id, userName, userReg, item, price,
                    roomEt.text.toString().trim().ifBlank { group.blockLabel }, myLat, myLng
                )
                if (unlocked) {
                    HostelPoolNotifier.sendPoolAlert(
                        this,
                        "Coupon Unlocked!",
                        "${group.title} crossed ₹${group.targetAmount}!",
                        group.id.toInt()
                    )
                }
                activeTab = "MEMBERS"
                renderScreen()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun makeCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundBg(Color.WHITE, 12, Color.parseColor("#E2E8F0"), 1)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) }
    }

    private fun makeTinyBtn(label: String, color: Int, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = roundBg(color, 7)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener { onClick() }
        }

    private fun roundBg(color: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeDp > 0) setStroke(dp(strokeDp), strokeColor)
        }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}