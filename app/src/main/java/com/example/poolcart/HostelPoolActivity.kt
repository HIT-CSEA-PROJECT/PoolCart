package com.example.poolcart

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

class HostelPoolActivity : AppCompatActivity() {

    private val brandBlue = Color.parseColor("#1D4ED8")
    private val darkText = Color.parseColor("#0F172A")
    private val mutedText = Color.parseColor("#475569")
    private val greenOk = Color.parseColor("#15803D")
    private val greenBg = Color.parseColor("#DCFCE7")
    private val amberText = Color.parseColor("#B45309")
    private val amberBg = Color.parseColor("#FEF3C7")
    private val pageBg = Color.parseColor("#F1F5F9")

    private val defaultLat = 11.0168
    private val defaultLng = 76.9558
    private val scanRadiusMeters = 500

    private lateinit var db: HostelPoolDBHelper
    private lateinit var locationManager: LocationManager
    private lateinit var listContainer: LinearLayout
    private lateinit var locationStatusText: TextView
    private lateinit var locationSwitch: Switch
    private lateinit var searchInput: EditText
    private val tabViews = mutableMapOf<String, TextView>()

    private var userName = "guhan"
    private var userReg = "53"
    private var currentBlockLabel = "Hostel Block B"

    private var locationEnabled = false
    private var myLat = defaultLat
    private var myLng = defaultLng
    private var activeTab = "ALL"
    private var searchQuery = ""
    private var gpsCallbackDone = false
    private val handler = Handler(Looper.getMainLooper())

    private val gpsFallbackRunnable = Runnable {
        if (!gpsCallbackDone && locationEnabled) {
            gpsCallbackDone = true
            locationStatusText.text = "Location ON • Using Hostel Pin ($currentBlockLabel)"
            Toast.makeText(
                this,
                "GPS signal unavailable — using default Hostel pin.",
                Toast.LENGTH_SHORT
            ).show()
            renderGroups()
        }
    }

    private val gpsListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleGotLocation(location.latitude, location.longitude)
            try {
                locationManager.removeUpdates(this)
            } catch (_: Exception) {}
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val locOk = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (locOk) {
            locationEnabled = true
            fetchCurrentLocation()
        } else {
            locationEnabled = false
            locationSwitch.isChecked = false
            locationStatusText.text = "Location OFF • Enable to scan nearby orders"
            Toast.makeText(this, "Location permission needed to scan nearby!", Toast.LENGTH_SHORT).show()
            renderGroups()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        db = HostelPoolDBHelper(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager

        loadUserSession()
        db.seedDemoIfEmpty(defaultLat, defaultLng)

        val root = buildUi()
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        renderGroups()
    }

    override fun onResume() {
        super.onResume()
        renderGroups()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(gpsFallbackRunnable)
        try {
            locationManager.removeUpdates(gpsListener)
        } catch (_: Exception) {}
    }

    private fun loadUserSession() {
        val prefs = getSharedPreferences("poolcart_hostel_prefs", Context.MODE_PRIVATE)
        val iName = intent.getStringExtra("USER_NAME")
            ?: intent.getStringExtra("user_name")
            ?: intent.getStringExtra("name")
            ?: intent.getStringExtra("username")
        val iReg = intent.getStringExtra("REG_NO")
            ?: intent.getStringExtra("reg_no")
            ?: intent.getStringExtra("USER_ID")
            ?: intent.getStringExtra("user_id")
            ?: intent.getStringExtra("reg")

        userName = iName?.takeIf { it.isNotBlank() } ?: prefs.getString("user_name", "guhan") ?: "guhan"
        userReg = iReg?.takeIf { it.isNotBlank() } ?: prefs.getString("user_reg", "53") ?: "53"
        currentBlockLabel = prefs.getString("block_label", "Hostel Block B") ?: "Hostel Block B"
        prefs.edit().putString("user_name", userName).putString("user_reg", userReg).apply()
    }

    private fun buildUi(): LinearLayout {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pageBg)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(brandBlue)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(12), dp(14))
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(this).apply {
            text = "PoolCart Hostel"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        titleCol.addView(TextView(this).apply {
            text = "Hi, $userName ($userReg)"
            textSize = 12f
            setTextColor(Color.parseColor("#DBEAFE"))
        })
        header.addView(titleCol)

        header.addView(makeSmallHeaderBtn("+ NEW", Color.WHITE, brandBlue) { showCreateGroupDialog() })
        header.addView(spacerView(dp(8)))
        header.addView(makeSmallHeaderBtn("LOGOUT", Color.parseColor("#1E3A8A"), Color.WHITE) {
            getSharedPreferences("PoolCartSession", Context.MODE_PRIVATE).edit().clear().apply()
            getSharedPreferences("poolcart_hostel_prefs", Context.MODE_PRIVATE).edit().clear().apply()
            startActivity(Intent(this, MainActivity2::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        })
        root.addView(header)

        val locCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg(Color.WHITE, 12, Color.parseColor("#CBD5E1"), 1)
            setPadding(dp(14), dp(10), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(dp(12), dp(10), dp(12), dp(6))
            }
        }
        val toggleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        locationStatusText = TextView(this).apply {
            text = "Location OFF • Enable to scan nearby orders"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(darkText)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        locationSwitch = Switch(this).apply {
            setOnCheckedChangeListener { _, checked ->
                if (checked) {
                    requestLocationAndScan()
                } else {
                    locationEnabled = false
                    handler.removeCallbacks(gpsFallbackRunnable)
                    try { locationManager.removeUpdates(gpsListener) } catch (_: Exception) {}
                    locationStatusText.text = "Location OFF • Enable to scan nearby orders"
                    renderGroups()
                }
            }
        }
        toggleRow.addView(locationStatusText)
        toggleRow.addView(locationSwitch)
        locCard.addView(toggleRow)

        val locBtnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }
        locBtnRow.addView(Button(this).apply {
            text = "Scan Nearby (500 m)"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundBg(brandBlue, 8)
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1.3f)
            setOnClickListener {
                if (!locationEnabled) {
                    locationSwitch.isChecked = true
                    Toast.makeText(this@HostelPoolActivity, "Turning on location to scan...", Toast.LENGTH_SHORT).show()
                } else {
                    fetchCurrentLocation()
                }
                setActiveTab("NEARBY")
            }
        })
        locBtnRow.addView(spacerView(dp(8)))
        locBtnRow.addView(Button(this).apply {
            text = "Set Block"
            textSize = 12f
            isAllCaps = false
            setTextColor(brandBlue)
            background = roundBg(Color.parseColor("#EFF6FF"), 8, brandBlue, 1)
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 0.7f)
            setOnClickListener { showBlockPickerDialog() }
        })
        locCard.addView(locBtnRow)
        root.addView(locCard)

        searchInput = EditText(this).apply {
            hint = "Search Zomato, Swiggy, Blinkit, dish or block..."
            textSize = 14f
            isSingleLine = true
            background = roundBg(Color.WHITE, 10, Color.parseColor("#CBD5E1"), 1)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(12), dp(2), dp(12), dp(8)) }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString()?.trim().orEmpty()
                    renderGroups()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        root.addView(searchInput)

        val tabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(12), 0, dp(12), dp(8)) }
        }
        listOf("ALL", "NEARBY", "JOINED", "MY GROUPS").forEachIndexed { idx, tab ->
            val tv = TextView(this).apply {
                text = tab
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(9), dp(4), dp(9))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) leftMargin = dp(6)
                }
                setOnClickListener { setActiveTab(tab) }
            }
            tabViews[tab] = tv
            tabsRow.addView(tv)
        }
        root.addView(tabsRow)
        refreshTabStyles()

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(2), dp(12), dp(20))
        }
        scroll.addView(listContainer)
        root.addView(scroll)

        return root
    }

    private fun setActiveTab(tab: String) {
        activeTab = tab
        refreshTabStyles()
        renderGroups()
    }

    private fun refreshTabStyles() {
        tabViews.forEach { (name, tv) ->
            if (name == activeTab) {
                tv.background = roundBg(brandBlue, 8)
                tv.setTextColor(Color.WHITE)
            } else {
                tv.background = roundBg(Color.WHITE, 8, Color.parseColor("#CBD5E1"), 1)
                tv.setTextColor(mutedText)
            }
        }
    }

    private fun requestLocationAndScan() {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            locationEnabled = true
            fetchCurrentLocation()
        } else {
            val perms = mutableListOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            permLauncher.launch(perms.toTypedArray())
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchCurrentLocation() {
        gpsCallbackDone = false
        locationStatusText.text = "Scanning GPS coordinates..."
        handler.removeCallbacks(gpsFallbackRunnable)

        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return

        var bestLast: Location? = null
        try {
            val gpsLast = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val netLast = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            bestLast = when {
                gpsLast != null && netLast != null -> if (gpsLast.time >= netLast.time) gpsLast else netLast
                gpsLast != null -> gpsLast
                else -> netLast
            }
        } catch (_: Exception) {}

        if (bestLast != null) {
            handleGotLocation(bestLast.latitude, bestLast.longitude)
        } else {
            try {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, gpsListener, Looper.getMainLooper())
                }
                if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f, gpsListener, Looper.getMainLooper())
                }
            } catch (_: Exception) {}
            handler.postDelayed(gpsFallbackRunnable, 3000L)
        }
    }

    private fun handleGotLocation(lat: Double, lng: Double) {
        gpsCallbackDone = true
        handler.removeCallbacks(gpsFallbackRunnable)
        myLat = lat
        myLng = lng

        val prefs = getSharedPreferences("poolcart_hostel_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("demo_recentered", false)) {
            db.recenterDemoGroups(lat, lng)
            prefs.edit().putBoolean("demo_recentered", true).apply()
        }

        locationStatusText.text = "Location ON • $currentBlockLabel (${String.format(Locale.US, "%.4f", lat)}, ${String.format(Locale.US, "%.4f", lng)})"
        renderGroups()
    }

    private fun renderGroups() {
        listContainer.removeAllViews()
        val allGroups = db.getAllGroups()

        val filtered = allGroups.filter { g ->
            val members = db.getMembers(g.id)
            val isMember = members.any { it.memberReg.equals(userReg, true) }
            val isHost = g.hostReg.equals(userReg, true)
            val dist = distanceMetersBetween(myLat, myLng, g.lat, g.lng)

            val matchTab = when (activeTab) {
                "NEARBY" -> locationEnabled && dist <= scanRadiusMeters
                "JOINED" -> isMember
                "MY GROUPS" -> isHost
                else -> true
            }
            val q = searchQuery.lowercase()
            val matchSearch = q.isEmpty() ||
                    g.title.lowercase().contains(q) ||
                    g.platform.lowercase().contains(q) ||
                    g.blockLabel.lowercase().contains(q)
            matchTab && matchSearch
        }

        if (activeTab == "NEARBY" && !locationEnabled) {
            listContainer.addView(makeEmptyBox("Turn ON the Location switch above to scan orders within 500 m."))
            return
        }

        if (filtered.isEmpty()) {
            val msg = if (activeTab == "NEARBY") "No active pools within 500 m. Tap + NEW to start one!"
            else "No matching groups found."
            listContainer.addView(makeEmptyBox(msg))
            return
        }

        filtered.forEach { g -> listContainer.addView(buildGroupCard(g)) }
    }

    private fun buildGroupCard(g: PoolGroup): LinearLayout {
        val members = db.getMembers(g.id)
        val isMember = members.any { it.memberReg.equals(userReg, true) }
        val (subtotal, discountApplied, _) = calculateCodSplits(g, members)
        val dist = distanceMetersBetween(myLat, myLng, g.lat, g.lng)
        val perHeadDel = if (members.isNotEmpty()) g.deliveryFee / members.size else g.deliveryFee
        val pct = (subtotal.toFloat() / g.targetAmount.coerceAtLeast(1)).coerceIn(0f, 1f)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg(Color.WHITE, 14, Color.parseColor("#E2E8F0"), 1)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
            setOnClickListener { openDetail(g.id) }
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val platformColor = when (g.platform.lowercase()) {
            "zomato" -> Color.parseColor("#DC2626")
            "swiggy" -> Color.parseColor("#EA580C")
            "blinkit" -> Color.parseColor("#A16207")
            else -> Color.parseColor("#7C3AED")
        }
        topRow.addView(makeBadge(g.platform.uppercase(), Color.parseColor("#F8FAFC"), platformColor))
        topRow.addView(spacerView(dp(6)))
        val (stBg, stFg, stTxt) = when (g.status) {
            "ORDERED" -> Triple(greenBg, greenOk, "COD ${g.orderRef}")
            "LOCKED" -> Triple(greenBg, greenOk, "COUPON UNLOCKED")
            else -> Triple(amberBg, amberText, "OPEN • ${g.cutoffMins}m LEFT")
        }
        topRow.addView(makeBadge(stTxt, stBg, stFg))
        topRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        if (locationEnabled) {
            topRow.addView(TextView(this).apply {
                text = if (dist < 1000) "~${dist} m" else "~${String.format(Locale.US, "%.1f", dist / 1000.0)} km"
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (dist <= scanRadiusMeters) greenOk else mutedText)
            })
        }
        card.addView(topRow)

        card.addView(TextView(this).apply {
            text = g.title
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(darkText)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        })
        card.addView(TextView(this).apply {
            text = "${g.blockLabel} • Host: ${g.hostName} • ${members.size} joined • COD"
            textSize = 12f
            setTextColor(mutedText)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        })

        card.addView(TextView(this).apply {
            val couponLine = if (discountApplied > 0) "₹${g.couponDiscount} OFF active!"
            else "Add ₹${(g.targetAmount - subtotal).coerceAtLeast(0)} for ₹${g.couponDiscount} OFF"
            text = "Cart: ₹$subtotal / ₹${g.targetAmount} • Delivery split ~₹$perHeadDel/head • $couponLine"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (discountApplied > 0) greenOk else brandBlue)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        })
        card.addView(buildProgressBar(pct, if (discountApplied > 0) greenOk else brandBlue))

        val actionBtn = Button(this).apply {
            isAllCaps = false
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42)
            ).apply { topMargin = dp(6) }
            when {
                isMember -> {
                    text = "OPEN CLOSED CIRCLE (PINS • CHAT • COD SPLIT)"
                    setTextColor(Color.WHITE)
                    background = roundBg(greenOk, 10)
                    setOnClickListener { openDetail(g.id) }
                }
                g.status == "ORDERED" -> {
                    text = "ORDER ALREADY PLACED"
                    setTextColor(Color.WHITE)
                    background = roundBg(Color.parseColor("#94A3B8"), 10)
                    isEnabled = false
                }
                else -> {
                    text = "JOIN GROUP & ADD YOUR ITEM"
                    setTextColor(Color.WHITE)
                    background = roundBg(brandBlue, 10)
                    setOnClickListener { showJoinDialog(g) }
                }
            }
        }
        card.addView(actionBtn)

        card.addView(TextView(this).apply {
            text = if (isMember) "Closed circle unlocked — tap to view member locations & chat →"
            else "Member pins & chat stay hidden until you join →"
            textSize = 11f
            setTextColor(if (isMember) brandBlue else mutedText)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        })

        return card
    }

    private fun openDetail(groupId: Long) {
        startActivity(Intent(this, GroupDetailActivity::class.java).apply {
            putExtra("GROUP_ID", groupId)
            putExtra("USER_NAME", userName)
            putExtra("USER_REG", userReg)
            putExtra("MY_LAT", myLat)
            putExtra("MY_LNG", myLng)
            putExtra("LOC_ENABLED", locationEnabled)
        })
    }

    private fun showBlockPickerDialog() {
        val blocks = arrayOf("Hostel Block A", "Hostel Block B", "Hostel Block C", "Hostel Block D", "Main Gate Area")
        AlertDialog.Builder(this)
            .setTitle("Select Your Hostel Block")
            .setItems(blocks) { _, idx ->
                currentBlockLabel = blocks[idx]
                getSharedPreferences("poolcart_hostel_prefs", Context.MODE_PRIVATE)
                    .edit().putString("block_label", currentBlockLabel).apply()
                if (locationEnabled) {
                    locationStatusText.text = "Location ON • $currentBlockLabel (${String.format(Locale.US, "%.4f", myLat)}, ${String.format(Locale.US, "%.4f", myLng)})"
                }
                Toast.makeText(this, "Set to $currentBlockLabel", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun showJoinDialog(group: PoolGroup) {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(4))
        }
        val itemEt = EditText(this).apply { hint = "Your item (e.g., Chicken Biryani)" }
        val priceEt = EditText(this).apply {
            hint = "Item price in ₹ (e.g., 180)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val roomEt = EditText(this).apply {
            hint = "Block & Room (shared only inside group)"
            setText("$currentBlockLabel, Rm ")
        }
        wrap.addView(itemEt)
        wrap.addView(priceEt)
        wrap.addView(roomEt)

        AlertDialog.Builder(this)
            .setTitle("Join ${group.title}")
            .setMessage("Your location pin will be shared ONLY with closed-circle members.")
            .setView(wrap)
            .setPositiveButton("Join Group") { _, _ ->
                val item = itemEt.text.toString().trim()
                val price = priceEt.text.toString().trim().toIntOrNull() ?: 0
                val room = roomEt.text.toString().trim().ifBlank { currentBlockLabel }
                if (item.isEmpty() || price <= 0) {
                    Toast.makeText(this, "Enter valid item name & price", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val unlocked = db.joinGroup(group.id, userName, userReg, item, price, room, myLat, myLng)
                if (unlocked) {
                    HostelPoolNotifier.sendPoolAlert(
                        this,
                        "Coupon Unlocked — ${group.platform}",
                        "${group.title} crossed ₹${group.targetAmount}! ₹${group.couponDiscount} OFF unlocked.",
                        group.id.toInt()
                    )
                }
                openDetail(group.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showCreateGroupDialog() {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(4))
        }
        val scroll = ScrollView(this).apply { addView(wrap) }

        val platforms = arrayOf("Zomato", "Swiggy", "Blinkit", "Zepto")
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@HostelPoolActivity, android.R.layout.simple_spinner_dropdown_item, platforms)
        }
        val titleEt = EditText(this).apply { hint = "Restaurant / Store (e.g., SS Hyderabad Biryani)" }
        val roomEt = EditText(this).apply {
            hint = "Hostel Block & Room"
            setText("$currentBlockLabel, Rm ")
        }
        val targetEt = EditText(this).apply {
            hint = "Target Cart for Coupon (₹)"
            setText("500")
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val delEt = EditText(this).apply {
            hint = "Delivery Fee (₹)"
            setText("45")
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val coupEt = EditText(this).apply {
            hint = "Coupon Discount (₹)"
            setText("90")
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val cutEt = EditText(this).apply {
            hint = "Cutoff Time (mins)"
            setText("15")
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val myItemEt = EditText(this).apply { hint = "Your item (e.g., Veg Fried Rice)" }
        val myPriceEt = EditText(this).apply {
            hint = "Your item price (₹)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }

        fun addLabeled(label: String, field: View) {
            wrap.addView(TextView(this).apply {
                text = label
                textSize = 11f
                setTextColor(mutedText)
                setPadding(0, dp(8), 0, 0)
            })
            wrap.addView(field)
        }

        addLabeled("Delivery App", spinner)
        addLabeled("Restaurant / Store Name", titleEt)
        addLabeled("Your Hostel Block & Room", roomEt)
        addLabeled("Target Cart Amount for Coupon (₹)", targetEt)
        addLabeled("Delivery Fee (₹)", delEt)
        addLabeled("Coupon Discount (₹)", coupEt)
        addLabeled("Order Cutoff Time (mins)", cutEt)
        addLabeled("Your Item Name", myItemEt)
        addLabeled("Your Item Price (₹)", myPriceEt)

        AlertDialog.Builder(this)
            .setTitle("Create Hostel COD Pool")
            .setView(scroll)
            .setPositiveButton("Create") { _, _ ->
                val title = titleEt.text.toString().trim()
                val myItem = myItemEt.text.toString().trim()
                val myPrice = myPriceEt.text.toString().trim().toIntOrNull() ?: 0
                if (title.isEmpty() || myItem.isEmpty() || myPrice <= 0) {
                    Toast.makeText(this, "Enter store, item & valid price", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val gid = db.createGroup(
                    platform = spinner.selectedItem.toString(),
                    title = title,
                    hostName = userName,
                    hostReg = userReg,
                    blockRoom = roomEt.text.toString().trim().ifBlank { currentBlockLabel },
                    lat = myLat,
                    lng = myLng,
                    targetAmount = targetEt.text.toString().toIntOrNull() ?: 500,
                    deliveryFee = delEt.text.toString().toIntOrNull() ?: 45,
                    couponDiscount = coupEt.text.toString().toIntOrNull() ?: 90,
                    cutoffMins = cutEt.text.toString().toIntOrNull() ?: 15,
                    hostItem = myItem,
                    hostPrice = myPrice
                )
                HostelPoolNotifier.sendPoolAlert(
                    this,
                    "New Hostel Pool Started",
                    "$title is live for COD pooling within 500 m!",
                    gid.toInt()
                )
                openDetail(gid)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun makeSmallHeaderBtn(label: String, bg: Int, fg: Int, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(fg)
            background = roundBg(bg, 8)
            setPadding(dp(10), dp(7), dp(10), dp(7))
            setOnClickListener { onClick() }
        }

    private fun makeBadge(textStr: String, bg: Int, fg: Int): TextView =
        TextView(this).apply {
            text = textStr
            textSize = 10f
            setTypeface(null, Typeface.BOLD)
            setTextColor(fg)
            background = roundBg(bg, 6)
            setPadding(dp(7), dp(3), dp(7), dp(3))
        }

    private fun makeEmptyBox(msg: String): TextView = TextView(this).apply {
        text = msg
        textSize = 14f
        setTextColor(mutedText)
        gravity = Gravity.CENTER
        background = roundBg(Color.WHITE, 12, Color.parseColor("#CBD5E1"), 1)
        setPadding(dp(20), dp(28), dp(20), dp(28))
    }

    private fun buildProgressBar(pct: Float, fillColor: Int): LinearLayout {
        val safe = pct.coerceIn(0f, 1f)
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 1f
            background = roundBg(Color.parseColor("#E2E8F0"), 4)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)).apply {
                topMargin = dp(6)
                bottomMargin = dp(6)
            }
            addView(View(this@HostelPoolActivity).apply {
                background = roundBg(fillColor, 4)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, safe)
            })
            addView(View(this@HostelPoolActivity).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f - safe)
            })
        }
    }

    private fun spacerView(widthPx: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(widthPx, 1)
    }

    private fun roundBg(color: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeDp > 0) setStroke(dp(strokeDp), strokeColor)
        }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}