package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.R

enum class MealCategory(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    SNACKS("Snacks")
}

enum class PaymentMethod(val label: String, val isOnline: Boolean) {
    GOOGLE_PAY("Google Pay", true),
    PHONEPE("PhonePe", true),
    PAYTM("Paytm", true),
    COD("Cash on Delivery", false)
}

enum class TokenType(val label: String) {
    PERMANENT("Permanent Token"),
    TEMPORARY("Temporary Token")
}

enum class OrderStatus(val label: String) {
    PLACED("Order Placed"),
    PREPARING("Preparing"),
    READY("Ready for Pickup"),
    COMPLETED("Picked Up"),
    CANCELLED("Cancelled")
}

enum class DayOfWeekSlot(val shortLabel: String, val fullName: String) {
    MON("Mon", "Monday"),
    TUE("Tue", "Tuesday"),
    WED("Wed", "Wednesday"),
    THU("Thu", "Thursday"),
    FRI("Fri", "Friday"),
    SAT("Sat", "Saturday"),
    SUN("Sun", "Sunday")
}

enum class LoginMethod(val label: String) {
    GOOGLE("Google"),
    PHONE("Phone Number")
}

enum class StaffRole(val label: String) {
    STAFF("Staff"),
    OWNER("Owner")
}

enum class DishImageKey(val key: String, @DrawableRes val drawableRes: Int) {
    BREAKFAST("breakfast", R.drawable.img_dish_breakfast),
    LUNCH("lunch", R.drawable.img_dish_lunch),
    SNACKS("snacks", R.drawable.img_dish_snacks),
    COMBO("combo", R.drawable.img_dish_combo);

    companion object {
        fun fromKey(key: String): DishImageKey {
            return entries.firstOrNull { it.key == key } ?: COMBO
        }
    }
}

@Entity(tableName = "menu_items")
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String,
    val category: String, // MealCategory.name
    val price: Double,
    val imageKey: String, // DishImageKey.key
    val isAvailable: Boolean = true,
    val isVeg: Boolean = true,
    val prepTimeMinutes: Int = 10,
    val avgRating: Double = 4.6,
    val ratingCount: Int = 12,
    val scheduledDaysCsv: String = "MON,TUE,WED,THU,FRI,SAT,SUN",
    val isComboDeal: Boolean = false
) {
    fun mealCategory(): MealCategory =
        MealCategory.entries.firstOrNull { it.name == category } ?: MealCategory.LUNCH

    fun scheduledDays(): Set<DayOfWeekSlot> =
        scheduledDaysCsv.split(",")
            .mapNotNull { token -> DayOfWeekSlot.entries.firstOrNull { it.name == token.trim() } }
            .toSet()

    @DrawableRes
    fun imageRes(): Int = DishImageKey.fromKey(imageKey).drawableRes
}

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderNumber: String,
    val customerContact: String,
    val customerName: String,
    val customerLoginMethod: String, // LoginMethod.name
    val itemsSummary: String,
    val primaryDishId: Long,
    val totalAmount: Double,
    val paymentMethod: String, // PaymentMethod.name
    val tokenCode: String,
    val tokenType: String, // TokenType.name
    val status: String, // OrderStatus.name
    val scheduledPickupTime: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val penaltyPercentApplied: Int = 0,
    val penaltyAmount: Double = 0.0,
    val refundAmount: Double = 0.0,
    val settlementAccountMask: String = "",
    val ratingGiven: Int = 0,
    val ratingComment: String = ""
) {
    fun paymentMethodEnum(): PaymentMethod =
        PaymentMethod.entries.firstOrNull { it.name == paymentMethod } ?: PaymentMethod.COD

    fun tokenTypeEnum(): TokenType =
        TokenType.entries.firstOrNull { it.name == tokenType } ?: TokenType.TEMPORARY

    fun statusEnum(): OrderStatus =
        OrderStatus.entries.firstOrNull { it.name == status } ?: OrderStatus.PLACED

    fun loginMethodEnum(): LoginMethod =
        LoginMethod.entries.firstOrNull { it.name == customerLoginMethod } ?: LoginMethod.GOOGLE
}

@Entity(tableName = "staff_accounts")
data class StaffAccountEntity(
    @PrimaryKey val email: String,
    val displayName: String,
    val role: String, // StaffRole.name
    val passwordHashBase64: String,
    val saltBase64: String,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun roleEnum(): StaffRole =
        StaffRole.entries.firstOrNull { it.name == role } ?: StaffRole.STAFF
}

@Entity(tableName = "canteen_settings")
data class CanteenSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val penaltyPercent: Int = 10,
    val audioMuted: Boolean = false,
    val ownerEmail: String = "",
    val bankAccountHolder: String = "",
    val bankName: String = "",
    val maskedAccountNumber: String = "",
    val ifscCode: String = "",
    val upiId: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val updatedByEmail: String = ""
) {
    val isBankConfigured: Boolean
        get() = maskedAccountNumber.isNotBlank() && bankName.isNotBlank()
}

@Entity(tableName = "wastage_logs")
data class WastageLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dishName: String,
    val category: String,
    val portionsWasted: Int,
    val estimatedLoss: Double,
    val reason: String,
    val loggedByEmail: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "feedback_reports")
data class FeedbackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerName: String,
    val customerContact: String,
    val issueCategory: String,
    val message: String,
    val rating: Int = 5,
    val isResolved: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val targetAudience: String, // "CUSTOMER" or "STAFF"
    val targetContact: String,
    val title: String,
    val body: String,
    val dispatchChannel: String, // "WHATSAPP", "GMAIL", "IN_APP"
    val isRead: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class CartItem(
    val dish: MenuItemEntity,
    val quantity: Int
) {
    val subtotal: Double get() = dish.price * quantity
}

data class CustomerSession(
    val name: String,
    val contact: String,
    val loginMethod: LoginMethod
)

data class StaffSession(
    val name: String,
    val email: String,
    val role: StaffRole
)

enum class AppEntryMode {
    LANDING,
    CUSTOMER_LOGIN,
    STAFF_LOGIN,
    CUSTOMER_APP,
    STAFF_APP
}
