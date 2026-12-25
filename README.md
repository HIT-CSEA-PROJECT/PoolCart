# PoolCart — Hostel Shared-Cart Order Pooling App

An Android (Kotlin) prototype built for hostel students to pool **Zomato, Swiggy, Blinkit, and Zepto** orders together, split delivery charges, unlock cart-value coupons, coordinate pickups privately, and track Cash on Delivery (COD) settlements.

**Repository:** `HIT-CSEA-PROJECT/PoolCart`  
**Register Number:** `720824103053`

---

## Features

- **Nearby GPS Scanning (500 m):** Uses Android `LocationManager` and `Location.distanceBetween()` to filter active pools within a 500 m radius, plus a manual hostel block selector (`Hostel Block A–D` / `Main Gate Area`).
- **Closed-Circle Privacy:** Member room numbers, exact GPS coordinates, map pins, and group chat stay hidden until a student joins that group.
- **Live Cart Progress & Notifications:** Tracks cart subtotal vs. target coupon threshold and triggers local notifications via `NotificationCompat` when a new pool starts, a coupon unlocks, or a COD order is confirmed.
- **Private Group Chat:** In-group messaging with quick replies (including one-tap **Send My Pin** coordinate sharing).
- **COD Bill Split & Settlement Tracking:** Splits delivery fees and unlocked coupon discounts across members (any odd rupee remainder is assigned to the host), supports **Host** confirmation (`#PC-10xx`), **Paid Cash / Paid UPI / Pending** tracking, and launches a UPI payment intent (`upi://pay`) when a UPI app is available.
- **Search, Filters & Session Handling:** Filter across `ALL`, `NEARBY`, `JOINED`, and `MY GROUPS` tabs, search by app/store/block, and manage login/logout state with `SharedPreferences` (`PoolCartSession`).

---

## Prototype Note (Current Scope)

This version is a **single-device working demo prototype** backed by local SQLite storage (`poolcart_hostel.db`):

- Preloaded hostel demo pools are seeded once via `seedDemoIfEmpty()` and positioned around the current GPS pin via `recenterDemoGroups()` so nearby scanning, closed-circle joining, chat, and bill splitting can be demonstrated immediately.
- On the Android Emulator, GPS coordinates reflect the emulator's default mock location; on a physical Android phone, real device GPS coordinates are used.
- Groups and chats are stored locally on the device and do not sync across separate phones yet.

---

## Project Structure

```text
app/src/main/java/com/example/poolcart/
├── HostelPoolDBHelper.kt   # SQLite schema (pool_groups, group_members, group_messages), GPS math, COD split & demo seeding
├── HostelPoolNotifier.kt   # Notification channel & local order/coupon alerts
├── HostelPoolActivity.kt   # Main dashboard, location toggle, 500 m scanner, search, tabs, create/join dialogs
├── GroupDetailActivity.kt  # Closed-circle screen: Members & Pins, Group Chat, COD Split tabs
├── MainActivity2.kt        # Login flow & PoolCartSession redirect to HostelPoolActivity
├── MainActivity.kt         # Existing entry/auth activity
├── DBHelper.kt             # Existing/legacy database helper
└── MainActivity3.kt        # Legacy activity retained from initial setup
```

---

## Tech Stack

- **Language:** Kotlin
- **Platform:** Android (Android Studio)
- **Database:** Local SQLite (`SQLiteOpenHelper`)
- **Location & Maps:** Android `LocationManager` + `geo:` Maps intents
- **Notifications:** `NotificationChannel` & `NotificationCompat`
- **Session Storage:** `SharedPreferences`
- **UI:** Programmatic Android Views (`LinearLayout`, `ScrollView`, `AlertDialog`)

---

## How to Run

1. Clone this repository:
   ```bash
   git clone [https://github.com/HIT-CSEA-PROJECT/PoolCart.git](https://github.com/HIT-CSEA-PROJECT/PoolCart.git)
   ```
2. Open the folder in **Android Studio** and let Gradle sync finish.
3. Run on an Android Emulator or physical device, then log in to reach **PoolCart Hostel**.
4. Grant **Location** (and **Notification** on Android 13+) permissions when prompted.

### Quick Demo Flow

1. Toggle **Location ON** and tap **Scan Nearby (500 m)** to filter out distant pools and view nearby hostel pools.
2. Open any unjoined group card to verify that member pins and chat remain locked until you join.
3. Tap **JOIN GROUP & ADD YOUR ITEM** on a pool (e.g., *Thalappakatti Biryani Pool*) to cross the target threshold and trigger the coupon unlock notification.
4. Explore **Members & Pins** (`Open Map`), **Group Chat** (`Send My Pin`), and **COD Split** (`Confirm COD Order`, `Paid Cash / Paid UPI / Pending`).
5. Tap **+ NEW** to create a custom hostel COD pool (all fields are labeled).

---

## Planned Next Enhancements

- **Cloud Sync (Firebase Firestore):** Real-time multi-phone syncing for active pools, member pins, chat messages, and payment statuses.
- **Editable Final Checkout Bill:** Allow the host to enter actual checkout delivery fees, taxes, and applied coupon amounts once all members finish joining (since live offers vary by cart size and restaurant).
- **Production Cleanup:** Remove demo seed data (`seedDemoIfEmpty()` / `recenterDemoGroups()`) and unused legacy files once cloud sync is active.