package com.example.poolcart

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class PoolItem(
    val id: Int,
    val title: String,
    val category: String,
    val normalPrice: Int,
    val poolPrice: Int,
    val joined: Int,
    val target: Int,
    val createdBy: String,
    val userJoined: Boolean
)

class DBHelper(context: Context) : SQLiteOpenHelper(context, "PoolCart.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                reg_no TEXT UNIQUE NOT NULL,
                password TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE pools (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                normal_price INTEGER NOT NULL,
                pool_price INTEGER NOT NULL,
                joined INTEGER NOT NULL,
                target INTEGER NOT NULL,
                created_by TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE pool_members (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pool_id INTEGER NOT NULL,
                user_reg TEXT NOT NULL,
                UNIQUE(pool_id, user_reg)
            )
            """.trimIndent()
        )

        // Default demo student login (RegNo: 720824103053, Pass: 1234)
        val demoUser = ContentValues().apply {
            put("name", "Guhan A")
            put("reg_no", "720824103053")
            put("password", "1234")
        }
        db.insert("users", null, demoUser)

        // Starter college group-buy deals
        seedPool(db, "Casio Scientific Calculator (fx-991CW)", "Electronics", 1595, 1150, 4, 5, "admin")
        seedPool(db, "Arduino Uno Lab Starter Kit", "Lab Kits", 1200, 850, 2, 5, "admin")
        seedPool(db, "Classmate A4 Notebooks (Pack of 12)", "Stationery", 720, 540, 3, 6, "admin")
        seedPool(db, "College Lab Coat (White Cotton)", "Lab Kits", 650, 420, 1, 4, "admin")
    }

    private fun seedPool(
        db: SQLiteDatabase,
        title: String,
        category: String,
        normal: Int,
        pool: Int,
        joined: Int,
        target: Int,
        createdBy: String
    ) {
        val cv = ContentValues().apply {
            put("title", title)
            put("category", category)
            put("normal_price", normal)
            put("pool_price", pool)
            put("joined", joined)
            put("target", target)
            put("created_by", createdBy)
        }
        db.insert("pools", null, cv)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS pool_members")
        db.execSQL("DROP TABLE IF EXISTS pools")
        db.execSQL("DROP TABLE IF EXISTS users")
        onCreate(db)
    }

    // --- USER AUTH ---
    fun registerUser(name: String, regNo: String, password: String): Boolean {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("name", name)
            put("reg_no", regNo.lowercase())
            put("password", password)
        }
        val result = db.insertWithOnConflict("users", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        return result != -1L
    }

    fun loginUser(regNo: String, password: String): String? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT name FROM users WHERE reg_no = ? AND password = ?",
            arrayOf(regNo.lowercase(), password)
        )
        var userName: String? = null
        if (cursor.moveToFirst()) {
            userName = cursor.getString(0)
        }
        cursor.close()
        return userName
    }

    // --- POOLS CRUD ---
    fun addPool(
        title: String,
        category: String,
        normalPrice: Int,
        poolPrice: Int,
        target: Int,
        createdBy: String
    ): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("title", title)
            put("category", category)
            put("normal_price", normalPrice)
            put("pool_price", poolPrice)
            put("joined", 1)
            put("target", target)
            put("created_by", createdBy.lowercase())
        }
        val poolId = db.insert("pools", null, cv)
        if (poolId != -1L) {
            val memberCv = ContentValues().apply {
                put("pool_id", poolId)
                put("user_reg", createdBy.lowercase())
            }
            db.insertWithOnConflict("pool_members", null, memberCv, SQLiteDatabase.CONFLICT_IGNORE)
        }
        return poolId
    }

    fun getAllPools(currentUser: String, filter: String = "ALL", query: String = ""): List<PoolItem> {
        val db = readableDatabase
        val list = mutableListOf<PoolItem>()
        val userKey = currentUser.lowercase()
        val cursor = db.rawQuery("SELECT * FROM pools ORDER BY id DESC", null)

        while (cursor.moveToNext()) {
            val id = cursor.getInt(0)
            val title = cursor.getString(1)
            val category = cursor.getString(2)
            val normalPrice = cursor.getInt(3)
            val poolPrice = cursor.getInt(4)
            val joined = cursor.getInt(5)
            val target = cursor.getInt(6)
            val createdBy = cursor.getString(7)
            val userJoined = hasUserJoined(db, id, userKey)

            val item = PoolItem(id, title, category, normalPrice, poolPrice, joined, target, createdBy, userJoined)

            val matchesFilter = when (filter) {
                "ACTIVE" -> joined < target
                "LOCKED" -> joined >= target
                "MY" -> userJoined || createdBy == userKey
                else -> true
            }

            val matchesSearch = query.isBlank() ||
                    title.contains(query, ignoreCase = true) ||
                    category.contains(query, ignoreCase = true)

            if (matchesFilter && matchesSearch) {
                list.add(item)
            }
        }
        cursor.close()
        return list
    }

    fun getPoolById(poolId: Int, currentUser: String): PoolItem? {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM pools WHERE id = ?", arrayOf(poolId.toString()))
        var item: PoolItem? = null
        if (cursor.moveToFirst()) {
            item = PoolItem(
                id = cursor.getInt(0),
                title = cursor.getString(1),
                category = cursor.getString(2),
                normalPrice = cursor.getInt(3),
                poolPrice = cursor.getInt(4),
                joined = cursor.getInt(5),
                target = cursor.getInt(6),
                createdBy = cursor.getString(7),
                userJoined = hasUserJoined(db, poolId, currentUser.lowercase())
            )
        }
        cursor.close()
        return item
    }

    private fun hasUserJoined(db: SQLiteDatabase, poolId: Int, userReg: String): Boolean {
        val c = db.rawQuery(
            "SELECT 1 FROM pool_members WHERE pool_id = ? AND user_reg = ?",
            arrayOf(poolId.toString(), userReg)
        )
        val exists = c.moveToFirst()
        c.close()
        return exists
    }

    fun joinPool(poolId: Int, userReg: String): Boolean {
        val db = writableDatabase
        val userKey = userReg.lowercase()
        val cv = ContentValues().apply {
            put("pool_id", poolId)
            put("user_reg", userKey)
        }
        val inserted = db.insertWithOnConflict("pool_members", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        if (inserted == -1L) return false

        db.execSQL("UPDATE pools SET joined = joined + 1 WHERE id = ? AND joined < target", arrayOf(poolId))
        return true
    }

    fun leavePool(poolId: Int, userReg: String): Boolean {
        val db = writableDatabase
        val deleted = db.delete(
            "pool_members",
            "pool_id = ? AND user_reg = ?",
            arrayOf(poolId.toString(), userReg.lowercase())
        )
        if (deleted > 0) {
            db.execSQL("UPDATE pools SET joined = joined - 1 WHERE id = ? AND joined > 0", arrayOf(poolId))
            return true
        }
        return false
    }

    fun deletePool(poolId: Int): Boolean {
        val db = writableDatabase
        db.delete("pool_members", "pool_id = ?", arrayOf(poolId.toString()))
        return db.delete("pools", "id = ?", arrayOf(poolId.toString())) > 0
    }

    fun getJoinedMembers(poolId: Int): List<String> {
        val db = readableDatabase
        val members = mutableListOf<String>()
        val cursor = db.rawQuery(
            "SELECT user_reg FROM pool_members WHERE pool_id = ?",
            arrayOf(poolId.toString())
        )
        while (cursor.moveToNext()) {
            members.add(cursor.getString(0))
        }
        cursor.close()
        return members
    }
}