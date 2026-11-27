package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.DatabaseSeeder
import com.example.data.local.FastBiteDao
import com.example.data.model.CanteenSettingsEntity
import com.example.data.model.CustomerSession
import com.example.data.model.FeedbackEntity
import com.example.data.model.LoginMethod
import com.example.data.model.MenuItemEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.StaffAccountEntity
import com.example.data.model.StaffRole
import com.example.data.model.StaffSession
import com.example.data.model.TokenType
import com.example.data.model.WastageLogEntity
import com.example.security.InputValidators
import com.example.security.MaskingUtils
import com.example.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

private val Context.customerSessionStore by preferencesDataStore(name = "fastbite_customer_session")

class FastBiteRepository(
    private val dao: FastBiteDao,
    private val appContext: Context
) {
    private object Keys {
        val CUSTOMER_NAME = stringPreferencesKey("customer_name")
        val CUSTOMER_CONTACT = stringPreferencesKey("customer_contact")
        val CUSTOMER_METHOD = stringPreferencesKey("customer_method")
    }

    suspend fun initializeDatabase() {
        DatabaseSeeder.seedIfEmpty(dao)
    }

    val customerSession: Flow<CustomerSession?> = appContext.customerSessionStore.data.map { prefs ->
        val name = prefs[Keys.CUSTOMER_NAME]
        val contact = prefs[Keys.CUSTOMER_CONTACT]
        val methodRaw = prefs[Keys.CUSTOMER_METHOD]
        if (!name.isNullOrBlank() && !contact.isNullOrBlank() && !methodRaw.isNullOrBlank()) {
            val method = LoginMethod.entries.firstOrNull { it.name == methodRaw } ?: LoginMethod.GOOGLE
            CustomerSession(name = name, contact = contact, loginMethod = method)
        } else {
            null
        }
    }

    suspend fun saveCustomerSession(session: CustomerSession) {
        appContext.customerSessionStore.edit { prefs ->
            prefs[Keys.CUSTOMER_NAME] = session.name
            prefs[Keys.CUSTOMER_CONTACT] = session.contact
            prefs[Keys.CUSTOMER_METHOD] = session.loginMethod.name
        }
    }

    suspend fun clearCustomerSession() {
        appContext.customerSessionStore.edit { it.clear() }
    }

    // Reactive Streams
    fun observeMenu(): Flow<List<MenuItemEntity>> = dao.observeMenuItems()
    fun observeAllOrders(): Flow<List<OrderEntity>> = dao.observeAllOrders()
    fun observeOrdersForCustomer(contact: String): Flow<List<OrderEntity>> = dao.observeOrdersForCustomer(contact)
    fun observeSettings(): Flow<CanteenSettingsEntity?> = dao.observeSettings()
    fun observeStaffAccounts(): Flow<List<StaffAccountEntity>> = dao.observeStaffAccounts()
    fun observeWastageLogs(): Flow<List<WastageLogEntity>> = dao.observeWastageLogs()
    fun observeFeedback(): Flow<List<FeedbackEntity>> = dao.observeFeedback()
    fun observeStaffNotifications(): Flow<List<NotificationEntity>> = dao.observeNotificationsForAudience("STAFF")
    fun observeCustomerNotifications(contact: String): Flow<List<NotificationEntity>> = dao.observeCustomerNotifications(contact)

    // Staff & Owner Security Auth (Mandatory Gmail + Password every time)
    suspend fun hasRegisteredStaff(): Boolean = dao.getStaffCount() > 0
    suspend fun hasRegisteredOwner(): Boolean = dao.getOwnerCount() > 0

    suspend fun registerStaffOrOwner(
        displayName: String,
        email: String,
        password: String,
        role: StaffRole
    ): Result<StaffSession> {
        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim()
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Enter a valid name."))
        if (!InputValidators.isValidGmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Use a valid @gmail.com address."))
        }
        InputValidators.passwordStrengthError(password)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        val existing = dao.getStaffAccountByEmail(cleanEmail)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("An account with this Gmail already exists. Sign in instead."))
        }
        val hashed = PasswordHasher.hashPassword(password)
        val account = StaffAccountEntity(
            email = cleanEmail,
            displayName = cleanName,
            role = role.name,
            passwordHashBase64 = hashed.hashBase64,
            saltBase64 = hashed.saltBase64
        )
        dao.insertStaffAccount(account)
        if (role == StaffRole.OWNER) {
            val currentSettings = dao.getSettings() ?: CanteenSettingsEntity()
            if (currentSettings.ownerEmail.isBlank()) {
                dao.upsertSettings(currentSettings.copy(ownerEmail = cleanEmail))
            }
        }
        return Result.success(StaffSession(name = cleanName, email = cleanEmail, role = role))
    }

    suspend fun authenticateStaff(email: String, password: String): Result<StaffSession> {
        val cleanEmail = email.trim().lowercase()
        if (!InputValidators.isValidGmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Staff login requires a valid @gmail.com address."))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Password is mandatory every time for Staff Dashboard."))
        }
        val account = dao.getStaffAccountByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No staff/owner account found for this Gmail. Register first."))
        val valid = PasswordHasher.verifyPassword(
            password = password,
            expectedHashBase64 = account.passwordHashBase64,
            saltBase64 = account.saltBase64
        )
        if (!valid) {
            return Result.failure(IllegalArgumentException("Incorrect password. Access denied."))
        }
        return Result.success(
            StaffSession(
                name = account.displayName,
                email = account.email,
                role = account.roleEnum()
            )
        )
    }

    // Owner-Only Bank Account Update (Re-verifies Owner Gmail + Password!)
    suspend fun updateOwnerBankAccount(
        ownerEmail: String,
        ownerPassword: String,
        accountHolder: String,
        bankName: String,
        accountNumber: String,
        ifscCode: String,
        upiId: String
    ): Result<Unit> {
        val cleanEmail = ownerEmail.trim().lowercase()
        val account = dao.getStaffAccountByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("Owner Gmail not found."))
        if (account.roleEnum() != StaffRole.OWNER) {
            return Result.failure(IllegalArgumentException("Only the Canteen Owner can add or edit the settlement bank account."))
        }
        if (!PasswordHasher.verifyPassword(ownerPassword, account.passwordHashBase64, account.saltBase64)) {
            return Result.failure(IllegalArgumentException("Owner password verification failed."))
        }
        if (accountHolder.trim().length < 3) {
            return Result.failure(IllegalArgumentException("Enter valid account holder name."))
        }
        if (bankName.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Enter valid bank name."))
        }
        if (!InputValidators.isValidBankAccountNumber(accountNumber)) {
            return Result.failure(IllegalArgumentException("Bank account number must be 9–18 digits."))
        }
        if (!InputValidators.isValidIfsc(ifscCode)) {
            return Result.failure(IllegalArgumentException("Invalid IFSC code (e.g. HDFC0001234)."))
        }
        if (!InputValidators.isValidUpi(upiId)) {
            return Result.failure(IllegalArgumentException("Invalid UPI ID format."))
        }

        val current = dao.getSettings() ?: CanteenSettingsEntity()
        dao.upsertSettings(
            current.copy(
                ownerEmail = cleanEmail,
                bankAccountHolder = accountHolder.trim(),
                bankName = bankName.trim(),
                maskedAccountNumber = MaskingUtils.maskBankAccount(accountNumber),
                ifscCode = ifscCode.trim().uppercase(),
                upiId = upiId.trim(),
                updatedAtMillis = System.currentTimeMillis(),
                updatedByEmail = cleanEmail
            )
        )
        return Result.success(Unit)
    }

    // Order Placement, Token Generation & Safe Payment Settlement
    suspend fun placeOrder(
        customer: CustomerSession,
        items: List<Pair<MenuItemEntity, Int>>,
        paymentMethod: PaymentMethod,
        scheduledPickupTime: String
    ): Result<OrderEntity> {
        if (items.isEmpty()) {
            return Result.failure(IllegalArgumentException("Your cart is empty."))
        }
        val total = items.sumOf { (dish, qty) -> dish.price * qty }
        val settings = dao.getSettings() ?: CanteenSettingsEntity()

        val randomDigits = (1000..9999).random()
        val tokenType = if (paymentMethod.isOnline) TokenType.PERMANENT else TokenType.TEMPORARY
        val tokenPrefix = if (tokenType == TokenType.PERMANENT) "FB-PERM" else "FB-TEMP"
        val tokenCode = "$tokenPrefix-$randomDigits"
        val orderNumber = "ORD-${System.currentTimeMillis().toString().takeLast(5)}"
        val summary = items.joinToString(", ") { (dish, qty) -> "${qty}x ${dish.name}" }
        val settlementMask = if (paymentMethod.isOnline) {
            if (settings.isBankConfigured) "${settings.bankName} (${settings.maskedAccountNumber})"
            else "FastBite Escrow (Pending Owner Bank Link)"
        } else {
            "Cash at Canteen Counter"
        }

        val order = OrderEntity(
            orderNumber = orderNumber,
            customerContact = customer.contact,
            customerName = customer.name,
            customerLoginMethod = customer.loginMethod.name,
            itemsSummary = summary,
            primaryDishId = items.first().first.id,
            totalAmount = total,
            paymentMethod = paymentMethod.name,
            tokenCode = tokenCode,
            tokenType = tokenType.name,
            status = OrderStatus.PLACED.name,
            scheduledPickupTime = scheduledPickupTime,
            settlementAccountMask = settlementMask
        )
        val insertedId = dao.insertOrder(order)
        val savedOrder = order.copy(id = insertedId)

        dao.insertNotification(
            NotificationEntity(
                targetAudience = "STAFF",
                targetContact = "STAFF_ALL",
                title = "New Order $orderNumber",
                body = "${customer.name} ordered $summary • ₹${total.roundToInt()} (${paymentMethod.label})",
                dispatchChannel = "IN_APP"
            )
        )
        return Result.success(savedOrder)
    }

    // Order Cancellation with Automatic Penalty Deduction & Bank Refund
    suspend fun cancelOrder(order: OrderEntity): Result<OrderEntity> {
        val currentStatus = order.statusEnum()
        if (currentStatus == OrderStatus.READY || currentStatus == OrderStatus.COMPLETED || currentStatus == OrderStatus.CANCELLED) {
            return Result.failure(IllegalStateException("Order can no longer be cancelled once ${currentStatus.label}."))
        }
        val settings = dao.getSettings() ?: CanteenSettingsEntity()
        val isOnline = order.paymentMethodEnum().isOnline
        val penaltyPct = if (isOnline) settings.penaltyPercent.coerceIn(0, 100) else 0
        val penaltyAmt = if (isOnline) ((order.totalAmount * penaltyPct) / 100.0) else 0.0
        val refundAmt = if (isOnline) (order.totalAmount - penaltyAmt).coerceAtLeast(0.0) else 0.0

        val updated = order.copy(
            status = OrderStatus.CANCELLED.name,
            updatedAtMillis = System.currentTimeMillis(),
            penaltyPercentApplied = penaltyPct,
            penaltyAmount = penaltyAmt,
            refundAmount = refundAmt
        )
        dao.updateOrder(updated)

        val refundNote = if (isOnline) {
            "Penalty ${penaltyPct}% (₹${String.format("%.0f", penaltyAmt)}) deducted. Refund ₹${String.format("%.0f", refundAmt)} initiated to your bank/UPI."
        } else {
            "COD temporary token cancelled with zero charges."
        }

        dao.insertNotification(
            NotificationEntity(
                targetAudience = "CUSTOMER",
                targetContact = order.customerContact,
                title = "Order ${order.orderNumber} Cancelled",
                body = refundNote,
                dispatchChannel = if (order.loginMethodEnum() == LoginMethod.PHONE) "WHATSAPP" else "GMAIL"
            )
        )
        dao.insertNotification(
            NotificationEntity(
                targetAudience = "STAFF",
                targetContact = "STAFF_ALL",
                title = "Order Cancelled: ${order.orderNumber}",
                body = "${order.customerName} cancelled • Penalty retained: ₹${String.format("%.0f", penaltyAmt)}",
                dispatchChannel = "IN_APP"
            )
        )
        return Result.success(updated)
    }

    suspend fun rateOrder(order: OrderEntity, stars: Int, comment: String): Result<Unit> {
        if (stars !in 1..5) return Result.failure(IllegalArgumentException("Select 1 to 5 stars."))
        val updated = order.copy(
            ratingGiven = stars,
            ratingComment = comment.trim(),
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.updateOrder(updated)
        val dish = dao.getMenuItemById(order.primaryDishId)
        if (dish != null) {
            val newCount = dish.ratingCount + 1
            val newAvg = ((dish.avgRating * dish.ratingCount) + stars) / newCount
            dao.updateMenuItem(dish.copy(avgRating = newAvg, ratingCount = newCount))
        }
        return Result.success(Unit)
    }

    // Staff Operations
    suspend fun updateOrderStatus(order: OrderEntity, newStatus: OrderStatus, pingCustomer: Boolean = false) {
        val updated = order.copy(
            status = newStatus.name,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.updateOrder(updated)

        if (newStatus == OrderStatus.READY || pingCustomer) {
            val channel = if (order.loginMethodEnum() == LoginMethod.PHONE) "WHATSAPP" else "GMAIL"
            dao.insertNotification(
                NotificationEntity(
                    targetAudience = "CUSTOMER",
                    targetContact = order.customerContact,
                    title = "Food Ready! Token ${order.tokenCode}",
                    body = "Your order ${order.orderNumber} (${order.itemsSummary}) is ready at FastBite counter!",
                    dispatchChannel = channel
                )
            )
        }
    }

    suspend fun saveDish(dish: MenuItemEntity) {
        if (dish.id == 0L) dao.insertMenuItem(dish) else dao.updateMenuItem(dish)
    }

    suspend fun deleteDish(id: Long) = dao.deleteMenuItem(id)

    suspend fun toggleDishAvailability(id: Long, available: Boolean) {
        dao.updateDishAvailability(id, available)
    }

    suspend fun updatePenaltyPercent(percent: Int) {
        val current = dao.getSettings() ?: CanteenSettingsEntity()
        dao.upsertSettings(
            current.copy(
                penaltyPercent = percent.coerceIn(0, 50),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleAudioMute() {
        val current = dao.getSettings() ?: CanteenSettingsEntity()
        dao.upsertSettings(current.copy(audioMuted = !current.audioMuted))
    }

    suspend fun logWastage(
        dishName: String,
        category: String,
        portions: Int,
        estimatedLoss: Double,
        reason: String,
        staffEmail: String
    ) {
        dao.insertWastageLog(
            WastageLogEntity(
                dishName = dishName.trim(),
                category = category,
                portionsWasted = portions,
                estimatedLoss = estimatedLoss,
                reason = reason.trim(),
                loggedByEmail = staffEmail
            )
        )
    }

    suspend fun submitFeedback(
        customer: CustomerSession,
        category: String,
        message: String,
        rating: Int
    ) {
        dao.insertFeedback(
            FeedbackEntity(
                customerName = customer.name,
                customerContact = customer.contact,
                issueCategory = category,
                message = message.trim(),
                rating = rating
            )
        )
    }

    suspend fun resolveFeedback(id: Long, resolved: Boolean) {
        dao.updateFeedbackResolved(id, resolved)
    }

    suspend fun markCustomerNotificationsRead(contact: String) {
        dao.markCustomerNotificationsRead("CUSTOMER", contact)
    }
}
