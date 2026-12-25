package com.example.poolcart

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.location.Location
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PoolGroup(
    val id: Long,
    val platform: String,
    val title: String,
    val hostName: String,
    val hostReg: String,
    val blockLabel: String,
    val lat: Double,
    val lng: Double,
    val targetAmount: Int,
    val deliveryFee: Int,
    val couponDiscount: Int,
    val cutoffMins: Int,
    val paymentMode: String,
    val status: String,
    val orderRef: String,
    val createdAt: String,
    val demoTag: String
)

data class GroupMember(
    val id: Long,
    val groupId: Long,
    val memberName: String,
    val memberReg: String,
    val itemName: String,
    val itemPrice: Int,
    val blockRoom: String,
    val lat: Double,
    val lng: Double,
    val isHost: Boolean,
    val paidStatus: String,
    val isDemo: Boolean
)

data class GroupMessage(
    val id: Long,
    val groupId: Long,
    val senderName: String,
    val senderReg: String,
    val message: String,
    val createdAt: String
)

data class MemberSplit(
    val member: GroupMember,
    val deliveryShare: Int,
    val discountShare: Int,
    val netPayable: Int
)

fun nowTimeText(): String =
    SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

fun distanceMetersBetween(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Int {
    val result = FloatArray(1)
    Location.distanceBetween(lat1, lng1, lat2, lng2, result)
    return result[0].toInt()
}

fun calculateCodSplits(
    group: PoolGroup,
    members: List<GroupMember>
): Triple<Int, Int, List<MemberSplit>> {
    if (members.isEmpty()) return Triple(0, 0, emptyList())
    val subtotal = members.sumOf { it.itemPrice }
    val discountApplied = if (subtotal >= group.targetAmount) group.couponDiscount else 0
    val count = members.size

    val baseDel = group.deliveryFee / count
    val remDel = group.deliveryFee % count
    val baseDisc = discountApplied / count
    val remDisc = discountApplied % count

    val hostIdx = members.indexOfFirst { it.isHost }.takeIf { it >= 0 } ?: 0
    val splits = members.mapIndexed { idx, member ->
        val del = baseDel + if (idx == hostIdx) remDel else 0
        val disc = baseDisc + if (idx == hostIdx) remDisc else 0
        val net = (member.itemPrice + del - disc).coerceAtLeast(0)
        MemberSplit(member, del, disc, net)
    }
    return Triple(subtotal, discountApplied, splits)
}

class HostelPoolDBHelper(context: Context) :
    SQLiteOpenHelper(context, "poolcart_hostel.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE pool_groups (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                platform TEXT NOT NULL,
                title TEXT NOT NULL,
                host_name TEXT NOT NULL,
                host_reg TEXT NOT NULL,
                block_label TEXT NOT NULL,
                lat REAL NOT NULL,
                lng REAL NOT NULL,
                target_amount INTEGER NOT NULL,
                delivery_fee INTEGER NOT NULL,
                coupon_discount INTEGER NOT NULL,
                cutoff_mins INTEGER NOT NULL,
                payment_mode TEXT NOT NULL,
                status TEXT NOT NULL,
                order_ref TEXT NOT NULL,
                created_at TEXT NOT NULL,
                demo_tag TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE group_members (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                group_id INTEGER NOT NULL,
                member_name TEXT NOT NULL,
                member_reg TEXT NOT NULL,
                item_name TEXT NOT NULL,
                item_price INTEGER NOT NULL,
                block_room TEXT NOT NULL,
                lat REAL NOT NULL,
                lng REAL NOT NULL,
                is_host INTEGER NOT NULL DEFAULT 0,
                paid_status TEXT NOT NULL DEFAULT 'PENDING',
                is_demo INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE group_messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                group_id INTEGER NOT NULL,
                sender_name TEXT NOT NULL,
                sender_reg TEXT NOT NULL,
                message TEXT NOT NULL,
                created_at TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS group_messages")
        db.execSQL("DROP TABLE IF EXISTS group_members")
        db.execSQL("DROP TABLE IF EXISTS pool_groups")
        onCreate(db)
    }

    fun seedDemoIfEmpty(centerLat: Double, centerLng: Double) {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM pool_groups", null).use { c ->
            if (c.moveToFirst() && c.getInt(0) > 0) return
        }

        val g1 = insertGroupInternal(
            "Zomato", "Thalappakatti Biryani Pool", "Arun", "21", "Hostel Block B",
            centerLat + 0.0006, centerLng + 0.0004, 500, 45, 90, 15, "OPEN", "B1"
        )
        insertMemberInternal(g1, "Arun", "21", "Mutton Biryani", 220, "Block B, Rm 204", centerLat + 0.0006, centerLng + 0.0004, true, "HOST", true)
        insertMemberInternal(g1, "Kavin", "34", "Chicken 65 Half", 160, "Block B, Rm 209", centerLat + 0.00072, centerLng + 0.00031, false, "PENDING", true)
        insertMsgInternal(g1, "Arun", "21", "Ordering in 15 mins! Need ₹120 more for ₹90 coupon.")
        insertMsgInternal(g1, "Kavin", "34", "I'm in Rm 209. COD OK, I'll pay cash at pickup.")

        val g2 = insertGroupInternal(
            "Swiggy", "A2B Late-Night Tiffin", "Surya", "42", "Hostel Block A",
            centerLat - 0.0012, centerLng + 0.0007, 400, 40, 80, 10, "LOCKED", "A1"
        )
        insertMemberInternal(g2, "Surya", "42", "Ghee Roast + Idli", 190, "Block A, Rm 105", centerLat - 0.0012, centerLng + 0.0007, true, "HOST", true)
        insertMemberInternal(g2, "Bala", "18", "Mini Tiffin Combo", 230, "Block A, Rm 112", centerLat - 0.00108, centerLng + 0.00061, false, "PENDING", true)
        insertMsgInternal(g2, "Surya", "42", "Target reached! Coupon unlocked — waiting 10 mins if anyone else joins.")

        val g3 = insertGroupInternal(
            "Blinkit", "Hostel Maggi & Snacks Run", "Deepak", "09", "Hostel Block C",
            centerLat + 0.0019, centerLng - 0.0010, 350, 30, 50, 20, "OPEN", "C1"
        )
        insertMemberInternal(g3, "Deepak", "09", "Maggi 6-pack + Chips", 175, "Block C, Rm 302", centerLat + 0.0019, centerLng - 0.0010, true, "HOST", true)
        insertMsgInternal(g3, "Deepak", "09", "Anyone wants biscuits or soft drinks? Join before cutoff.")

        val g4 = insertGroupInternal(
            "Zepto", "Cold Coffee & Milk Pool", "Nithin", "55", "Hostel Block D",
            centerLat - 0.0029, centerLng + 0.0014, 300, 25, 50, 25, "OPEN", "D1"
        )
        insertMemberInternal(g4, "Nithin", "55", "Cold Coffee + Bread", 150, "Block D, Rm 108", centerLat - 0.0029, centerLng + 0.0014, true, "HOST", true)
        insertMsgInternal(g4, "Nithin", "55", "Block D pickup near lobby.")

        val g5 = insertGroupInternal(
            "Zomato", "Off-Campus Pizza Pool", "Raghav", "61", "Main Road PG",
            centerLat + 0.0140, centerLng + 0.0100, 600, 50, 120, 30, "OPEN", "FAR"
        )
        insertMemberInternal(g5, "Raghav", "61", "Farmhouse Medium Pizza", 340, "Main Rd PG, 2nd Fl", centerLat + 0.0140, centerLng + 0.0100, true, "HOST", true)
    }

    fun recenterDemoGroups(centerLat: Double, centerLng: Double) {
        val offsets = mapOf(
            "B1" to Pair(0.0006, 0.0004),
            "A1" to Pair(-0.0012, 0.0007),
            "C1" to Pair(0.0019, -0.0010),
            "D1" to Pair(-0.0029, 0.0014),
            "FAR" to Pair(0.0140, 0.0100)
        )
        val db = writableDatabase
        offsets.forEach { (tag, off) ->
            val newLat = centerLat + off.first
            val newLng = centerLng + off.second
            val cv = ContentValues().apply {
                put("lat", newLat)
                put("lng", newLng)
            }
            db.update("pool_groups", cv, "demo_tag = ?", arrayOf(tag))

            db.rawQuery("SELECT id FROM pool_groups WHERE demo_tag = ?", arrayOf(tag)).use { gc ->
                if (gc.moveToFirst()) {
                    val gid = gc.getLong(0)
                    db.rawQuery(
                        "SELECT id FROM group_members WHERE group_id = ? AND is_demo = 1 ORDER BY id ASC",
                        arrayOf(gid.toString())
                    ).use { mc ->
                        var idx = 0
                        while (mc.moveToNext()) {
                            val mid = mc.getLong(0)
                            val mcv = ContentValues().apply {
                                put("lat", newLat + (idx * 0.00012))
                                put("lng", newLng - (idx * 0.00009))
                            }
                            db.update("group_members", mcv, "id = ?", arrayOf(mid.toString()))
                            idx++
                        }
                    }
                }
            }
        }
    }

    private fun insertGroupInternal(
        platform: String, title: String, hostName: String, hostReg: String,
        blockLabel: String, lat: Double, lng: Double, targetAmount: Int,
        deliveryFee: Int, couponDiscount: Int, cutoffMins: Int,
        status: String, demoTag: String
    ): Long {
        val cv = ContentValues().apply {
            put("platform", platform)
            put("title", title)
            put("host_name", hostName)
            put("host_reg", hostReg)
            put("block_label", blockLabel)
            put("lat", lat)
            put("lng", lng)
            put("target_amount", targetAmount)
            put("delivery_fee", deliveryFee)
            put("coupon_discount", couponDiscount)
            put("cutoff_mins", cutoffMins)
            put("payment_mode", "COD")
            put("status", status)
            put("order_ref", "")
            put("created_at", nowTimeText())
            put("demo_tag", demoTag)
        }
        return writableDatabase.insert("pool_groups", null, cv)
    }

    private fun insertMemberInternal(
        groupId: Long, name: String, reg: String, item: String, price: Int,
        blockRoom: String, lat: Double, lng: Double, isHost: Boolean,
        paidStatus: String, isDemo: Boolean
    ): Long {
        val cv = ContentValues().apply {
            put("group_id", groupId)
            put("member_name", name)
            put("member_reg", reg)
            put("item_name", item)
            put("item_price", price)
            put("block_room", blockRoom)
            put("lat", lat)
            put("lng", lng)
            put("is_host", if (isHost) 1 else 0)
            put("paid_status", paidStatus)
            put("is_demo", if (isDemo) 1 else 0)
        }
        return writableDatabase.insert("group_members", null, cv)
    }

    private fun insertMsgInternal(groupId: Long, sender: String, reg: String, msg: String): Long {
        val cv = ContentValues().apply {
            put("group_id", groupId)
            put("sender_name", sender)
            put("sender_reg", reg)
            put("message", msg)
            put("created_at", nowTimeText())
        }
        return writableDatabase.insert("group_messages", null, cv)
    }

    fun createGroup(
        platform: String, title: String, hostName: String, hostReg: String,
        blockRoom: String, lat: Double, lng: Double, targetAmount: Int,
        deliveryFee: Int, couponDiscount: Int, cutoffMins: Int,
        hostItem: String, hostPrice: Int
    ): Long {
        val blockOnly = blockRoom.substringBefore(",").trim().ifBlank { blockRoom }
        val status = if (hostPrice >= targetAmount) "LOCKED" else "OPEN"
        val gid = insertGroupInternal(
            platform, title, hostName, hostReg, blockOnly, lat, lng,
            targetAmount, deliveryFee, couponDiscount, cutoffMins, status, ""
        )
        insertMemberInternal(gid, hostName, hostReg, hostItem, hostPrice, blockRoom, lat, lng, true, "HOST", false)
        insertMsgInternal(gid, hostName, hostReg, "Group created on $platform (COD). Join within $cutoffMins mins!")
        return gid
    }

    fun joinGroup(
        groupId: Long, memberName: String, memberReg: String,
        itemName: String, itemPrice: Int, blockRoom: String,
        lat: Double, lng: Double
    ): Boolean {
        val db = writableDatabase
        var existingId: Long? = null
        db.rawQuery(
            "SELECT id FROM group_members WHERE group_id = ? AND LOWER(member_reg) = LOWER(?)",
            arrayOf(groupId.toString(), memberReg)
        ).use { c ->
            if (c.moveToFirst()) existingId = c.getLong(0)
        }

        val cv = ContentValues().apply {
            put("group_id", groupId)
            put("member_name", memberName)
            put("member_reg", memberReg)
            put("item_name", itemName)
            put("item_price", itemPrice)
            put("block_room", blockRoom)
            put("lat", lat)
            put("lng", lng)
        }

        if (existingId != null) {
            db.update("group_members", cv, "id = ?", arrayOf(existingId.toString()))
        } else {
            cv.put("is_host", 0)
            cv.put("paid_status", "PENDING")
            cv.put("is_demo", 0)
            db.insert("group_members", null, cv)
            insertMsgInternal(
                groupId, memberName, memberReg,
                "Joined! Added $itemName (₹$itemPrice) • Pickup: $blockRoom"
            )
        }

        val group = getGroupById(groupId) ?: return false
        if (group.status == "ORDERED") return false
        val subtotal = getMembers(groupId).sumOf { it.itemPrice }
        val crossedTarget = group.status == "OPEN" && subtotal >= group.targetAmount
        if (crossedTarget) {
            db.update(
                "pool_groups",
                ContentValues().apply { put("status", "LOCKED") },
                "id = ?",
                arrayOf(groupId.toString())
            )
            insertMsgInternal(
                groupId, "PoolCart Bot", "00",
                "Cart crossed ₹${group.targetAmount}! ₹${group.couponDiscount} coupon unlocked."
            )
        }
        return crossedTarget
    }

    fun leaveGroup(groupId: Long, memberReg: String) {
        val db = writableDatabase
        db.delete(
            "group_members",
            "group_id = ? AND LOWER(member_reg) = LOWER(?) AND is_host = 0",
            arrayOf(groupId.toString(), memberReg)
        )
        val group = getGroupById(groupId) ?: return
        if (group.status == "LOCKED") {
            val subtotal = getMembers(groupId).sumOf { it.itemPrice }
            if (subtotal < group.targetAmount) {
                db.update(
                    "pool_groups",
                    ContentValues().apply { put("status", "OPEN") },
                    "id = ?",
                    arrayOf(groupId.toString())
                )
            }
        }
    }

    fun deleteGroup(groupId: Long) {
        val db = writableDatabase
        db.delete("group_messages", "group_id = ?", arrayOf(groupId.toString()))
        db.delete("group_members", "group_id = ?", arrayOf(groupId.toString()))
        db.delete("pool_groups", "id = ?", arrayOf(groupId.toString()))
    }

    fun addMessage(groupId: Long, senderName: String, senderReg: String, message: String) {
        insertMsgInternal(groupId, senderName, senderReg, message.trim())
    }

    fun confirmCodOrder(groupId: Long, hostName: String, hostReg: String): String {
        val ref = "#PC-${1000 + groupId}"
        val cv = ContentValues().apply {
            put("status", "ORDERED")
            put("order_ref", ref)
        }
        writableDatabase.update("pool_groups", cv, "id = ?", arrayOf(groupId.toString()))
        insertMsgInternal(
            groupId, hostName, hostReg,
            "COD Order Confirmed ($ref)! Check the COD Split tab and pay your share in person (UPI / Cash) on delivery."
        )
        return ref
    }

    fun updateMemberPaidStatus(memberId: Long, newStatus: String) {
        val cv = ContentValues().apply { put("paid_status", newStatus) }
        writableDatabase.update("group_members", cv, "id = ?", arrayOf(memberId.toString()))
    }

    fun getAllGroups(): List<PoolGroup> {
        val list = mutableListOf<PoolGroup>()
        readableDatabase.rawQuery("SELECT * FROM pool_groups ORDER BY id DESC", null).use { c ->
            while (c.moveToNext()) list.add(readGroup(c))
        }
        return list
    }

    fun getGroupById(groupId: Long): PoolGroup? {
        readableDatabase.rawQuery("SELECT * FROM pool_groups WHERE id = ?", arrayOf(groupId.toString())).use { c ->
            return if (c.moveToFirst()) readGroup(c) else null
        }
    }

    fun getMembers(groupId: Long): List<GroupMember> {
        val list = mutableListOf<GroupMember>()
        readableDatabase.rawQuery(
            "SELECT * FROM group_members WHERE group_id = ? ORDER BY is_host DESC, id ASC",
            arrayOf(groupId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    GroupMember(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        groupId = c.getLong(c.getColumnIndexOrThrow("group_id")),
                        memberName = c.getString(c.getColumnIndexOrThrow("member_name")),
                        memberReg = c.getString(c.getColumnIndexOrThrow("member_reg")),
                        itemName = c.getString(c.getColumnIndexOrThrow("item_name")),
                        itemPrice = c.getInt(c.getColumnIndexOrThrow("item_price")),
                        blockRoom = c.getString(c.getColumnIndexOrThrow("block_room")),
                        lat = c.getDouble(c.getColumnIndexOrThrow("lat")),
                        lng = c.getDouble(c.getColumnIndexOrThrow("lng")),
                        isHost = c.getInt(c.getColumnIndexOrThrow("is_host")) == 1,
                        paidStatus = c.getString(c.getColumnIndexOrThrow("paid_status")),
                        isDemo = c.getInt(c.getColumnIndexOrThrow("is_demo")) == 1
                    )
                )
            }
        }
        return list
    }

    fun getMessages(groupId: Long): List<GroupMessage> {
        val list = mutableListOf<GroupMessage>()
        readableDatabase.rawQuery(
            "SELECT * FROM group_messages WHERE group_id = ? ORDER BY id ASC",
            arrayOf(groupId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    GroupMessage(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        groupId = c.getLong(c.getColumnIndexOrThrow("group_id")),
                        senderName = c.getString(c.getColumnIndexOrThrow("sender_name")),
                        senderReg = c.getString(c.getColumnIndexOrThrow("sender_reg")),
                        message = c.getString(c.getColumnIndexOrThrow("message")),
                        createdAt = c.getString(c.getColumnIndexOrThrow("created_at"))
                    )
                )
            }
        }
        return list
    }

    fun isUserMember(groupId: Long, userReg: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM group_members WHERE group_id = ? AND LOWER(member_reg) = LOWER(?) LIMIT 1",
            arrayOf(groupId.toString(), userReg)
        ).use { c ->
            return c.moveToFirst()
        }
    }

    private fun readGroup(c: Cursor): PoolGroup = PoolGroup(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        platform = c.getString(c.getColumnIndexOrThrow("platform")),
        title = c.getString(c.getColumnIndexOrThrow("title")),
        hostName = c.getString(c.getColumnIndexOrThrow("host_name")),
        hostReg = c.getString(c.getColumnIndexOrThrow("host_reg")),
        blockLabel = c.getString(c.getColumnIndexOrThrow("block_label")),
        lat = c.getDouble(c.getColumnIndexOrThrow("lat")),
        lng = c.getDouble(c.getColumnIndexOrThrow("lng")),
        targetAmount = c.getInt(c.getColumnIndexOrThrow("target_amount")),
        deliveryFee = c.getInt(c.getColumnIndexOrThrow("delivery_fee")),
        couponDiscount = c.getInt(c.getColumnIndexOrThrow("coupon_discount")),
        cutoffMins = c.getInt(c.getColumnIndexOrThrow("cutoff_mins")),
        paymentMode = c.getString(c.getColumnIndexOrThrow("payment_mode")),
        status = c.getString(c.getColumnIndexOrThrow("status")),
        orderRef = c.getString(c.getColumnIndexOrThrow("order_ref")),
        createdAt = c.getString(c.getColumnIndexOrThrow("created_at")),
        demoTag = c.getString(c.getColumnIndexOrThrow("demo_tag"))
    )
}