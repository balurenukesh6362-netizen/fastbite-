package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.AiRecommendationBundle
import com.example.data.ai.AiRepository
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.FastBiteDatabase
import com.example.data.model.AppEntryMode
import com.example.data.model.CanteenSettingsEntity
import com.example.data.model.CartItem
import com.example.data.model.CustomerSession
import com.example.data.model.DayOfWeekSlot
import com.example.data.model.FeedbackEntity
import com.example.data.model.LoginMethod
import com.example.data.model.MealCategory
import com.example.data.model.MenuItemEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.StaffRole
import com.example.data.model.StaffSession
import com.example.data.model.WastageLogEntity
import com.example.data.repository.FastBiteRepository
import com.example.notifications.FastBiteNotifier
import com.example.security.InputValidators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class SalesSummary(
    val totalOrders: Int = 0,
    val totalCollection: Double = 0.0,
    val onlineCount: Int = 0,
    val onlineAmount: Double = 0.0,
    val codCount: Int = 0,
    val codAmount: Double = 0.0,
    val cancelledCount: Int = 0,
    val penaltyRetained: Double = 0.0,
    val totalRefunded: Double = 0.0
)

class FastBiteViewModel(
    private val repository: FastBiteRepository,
    private val aiRepository: AiRepository,
    private val appContext: Context
) : ViewModel() {

    private val _entryMode = MutableStateFlow(AppEntryMode.LANDING)
    val entryMode: StateFlow<AppEntryMode> = _entryMode.asStateFlow()

    private val _customerSession = MutableStateFlow<CustomerSession?>(null)
    val customerSession: StateFlow<CustomerSession?> = _customerSession.asStateFlow()

    private val _staffSession = MutableStateFlow<StaffSession?>(null)
    val staffSession: StateFlow<StaffSession?> = _staffSession.asStateFlow()

    private val _selectedCategory = MutableStateFlow(MealCategory.BREAKFAST)
    val selectedCategory: StateFlow<MealCategory> = _selectedCategory.asStateFlow()

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _scheduledPickupTime = MutableStateFlow("ASAP (10–15 mins)")
    val scheduledPickupTime: StateFlow<String> = _scheduledPickupTime.asStateFlow()

    private val _directOrderItem = MutableStateFlow<CartItem?>(null)
    val directOrderItem: StateFlow<CartItem?> = _directOrderItem.asStateFlow()

    private val _latestTokenOrder = MutableStateFlow<OrderEntity?>(null)
    val latestTokenOrder: StateFlow<OrderEntity?> = _latestTokenOrder.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _hasRegisteredStaff = MutableStateFlow(false)
    val hasRegisteredStaff: StateFlow<Boolean> = _hasRegisteredStaff.asStateFlow()

    private val _hasRegisteredOwner = MutableStateFlow(false)
    val hasRegisteredOwner: StateFlow<Boolean> = _hasRegisteredOwner.asStateFlow()

    val menuItems: StateFlow<List<MenuItemEntity>> = repository.observeMenu()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrders: StateFlow<List<OrderEntity>> = repository.observeAllOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @Suppress("OPT_IN_USAGE")
    val customerOrders: StateFlow<List<OrderEntity>> = _customerSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else repository.observeOrdersForCustomer(session.contact)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @Suppress("OPT_IN_USAGE")
    val customerNotifications: StateFlow<List<NotificationEntity>> = _customerSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else repository.observeCustomerNotifications(session.contact)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val staffNotifications: StateFlow<List<NotificationEntity>> = repository.observeStaffNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<CanteenSettingsEntity> = repository.observeSettings()
        .combine(flowOf(Unit)) { entity, _ -> entity ?: CanteenSettingsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CanteenSettingsEntity())

    val wastageLogs: StateFlow<List<WastageLogEntity>> = repository.observeWastageLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val feedbackList: StateFlow<List<FeedbackEntity>> = repository.observeFeedback()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salesSummary: StateFlow<SalesSummary> = allOrders
        .combine(flowOf(Unit)) { orders, _ ->
            val nonCancelled = orders.filter { it.statusEnum() != OrderStatus.CANCELLED }
            val cancelled = orders.filter { it.statusEnum() == OrderStatus.CANCELLED }
            val onlineOrders = nonCancelled.filter { it.paymentMethodEnum().isOnline }
            val codOrders = nonCancelled.filter { !it.paymentMethodEnum().isOnline }
            val penaltySum = cancelled.sumOf { it.penaltyAmount }
            val refundSum = cancelled.sumOf { it.refundAmount }
            val onlineTotal = onlineOrders.sumOf { it.totalAmount }
            val codTotal = codOrders.sumOf { it.totalAmount }
            SalesSummary(
                totalOrders = orders.size,
                totalCollection = onlineTotal + codTotal + penaltySum,
                onlineCount = onlineOrders.size,
                onlineAmount = onlineTotal,
                codCount = codOrders.size,
                codAmount = codTotal,
                cancelledCount = cancelled.size,
                penaltyRetained = penaltySum,
                totalRefunded = refundSum
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SalesSummary())

    val aiRecommendations: StateFlow<AiRecommendationBundle> =
        combine(menuItems, customerOrders) { menu, orders ->
            aiRepository.getRecommendations(menu, orders)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AiRecommendationBundle(
                isPlaceholderMode = true,
                noticeText = "Sample recommendations shown. Enable Firebase AI Logic for personalized Gemini picks.",
                recommendations = emptyList()
            )
        )

    private var lastKnownOrderCount = -1

    init {
        viewModelScope.launch {
            repository.initializeDatabase()
            _hasRegisteredStaff.value = repository.hasRegisteredStaff()
            _hasRegisteredOwner.value = repository.hasRegisteredOwner()
        }
        viewModelScope.launch {
            repository.customerSession.collect { saved ->
                _customerSession.value = saved
            }
        }
        viewModelScope.launch {
            allOrders.collect { orders ->
                if (lastKnownOrderCount != -1 && orders.size > lastKnownOrderCount) {
                    if (_staffSession.value != null) {
                        FastBiteNotifier.playStaffOrderChime(settings.value.audioMuted)
                    }
                }
                lastKnownOrderCount = orders.size
            }
        }
    }

    fun todaySlot(): DayOfWeekSlot {
        return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> DayOfWeekSlot.MON
            Calendar.TUESDAY -> DayOfWeekSlot.TUE
            Calendar.WEDNESDAY -> DayOfWeekSlot.WED
            Calendar.THURSDAY -> DayOfWeekSlot.THU
            Calendar.FRIDAY -> DayOfWeekSlot.FRI
            Calendar.SATURDAY -> DayOfWeekSlot.SAT
            else -> DayOfWeekSlot.SUN
        }
    }

    fun clearMessage() {
        _uiMessage.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    // Navigation & Entry Routing
    fun openCustomerEntry() {
        _authError.value = null
        if (_customerSession.value != null) {
            _entryMode.value = AppEntryMode.CUSTOMER_APP
        } else {
            _entryMode.value = AppEntryMode.CUSTOMER_LOGIN
        }
    }

    fun openStaffEntry() {
        // Password is MANDATORY every time entering Staff Dashboard
        _authError.value = null
        _staffSession.value = null
        viewModelScope.launch {
            _hasRegisteredStaff.value = repository.hasRegisteredStaff()
            _hasRegisteredOwner.value = repository.hasRegisteredOwner()
        }
        _entryMode.value = AppEntryMode.STAFF_LOGIN
    }

    fun navigateToLanding() {
        _authError.value = null
        _staffSession.value = null
        _entryMode.value = AppEntryMode.LANDING
    }

    // Customer Auth
    fun loginCustomerWithGoogle(name: String, email: String) {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) {
            _authError.value = "Please enter your display name."
            return
        }
        if (!InputValidators.isValidGoogleEmail(cleanEmail)) {
            _authError.value = "Please enter a valid Google email address."
            return
        }
        viewModelScope.launch {
            val session = CustomerSession(cleanName, cleanEmail, LoginMethod.GOOGLE)
            repository.saveCustomerSession(session)
            _customerSession.value = session
            _authError.value = null
            _entryMode.value = AppEntryMode.CUSTOMER_APP
        }
    }

    fun loginCustomerWithPhone(name: String, phone: String) {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            _authError.value = "Please enter your name."
            return
        }
        if (!InputValidators.isValidPhone(phone)) {
            _authError.value = "Please enter a valid 10-digit mobile number."
            return
        }
        viewModelScope.launch {
            val normalized = InputValidators.normalizePhone(phone)
            val session = CustomerSession(cleanName, normalized, LoginMethod.PHONE)
            repository.saveCustomerSession(session)
            _customerSession.value = session
            _authError.value = null
            _entryMode.value = AppEntryMode.CUSTOMER_APP
        }
    }

    fun signOutCustomer() {
        viewModelScope.launch {
            repository.clearCustomerSession()
            _customerSession.value = null
            _cart.value = emptyList()
            _directOrderItem.value = null
            _latestTokenOrder.value = null
            _entryMode.value = AppEntryMode.LANDING
        }
    }

    // Staff & Owner Auth
    fun signInStaff(email: String, password: String) {
        viewModelScope.launch {
            val result = repository.authenticateStaff(email, password)
            result.onSuccess { session ->
                _staffSession.value = session
                _authError.value = null
                _entryMode.value = AppEntryMode.STAFF_APP
            }.onFailure { err ->
                _authError.value = err.message ?: "Authentication failed."
            }
        }
    }

    fun registerStaffOrOwner(name: String, email: String, password: String, role: StaffRole) {
        viewModelScope.launch {
            val result = repository.registerStaffOrOwner(name, email, password, role)
            result.onSuccess { session ->
                _hasRegisteredStaff.value = repository.hasRegisteredStaff()
                _hasRegisteredOwner.value = repository.hasRegisteredOwner()
                _staffSession.value = session
                _authError.value = null
                _entryMode.value = AppEntryMode.STAFF_APP
                _uiMessage.value = "${role.label} account created & signed in securely."
            }.onFailure { err ->
                _authError.value = err.message ?: "Registration failed."
            }
        }
    }

    fun signOutStaff() {
        _staffSession.value = null
        _entryMode.value = AppEntryMode.LANDING
    }

    // Customer Menu & Cart
    fun selectCategory(category: MealCategory) {
        _selectedCategory.value = category
    }

    fun addToCart(dish: MenuItemEntity, quantity: Int) {
        if (!dish.isAvailable) {
            _uiMessage.value = "${dish.name} is currently sold out."
            return
        }
        if (quantity <= 0) return
        val current = _cart.value.toMutableList()
        val index = current.indexOfFirst { it.dish.id == dish.id }
        if (index >= 0) {
            current[index] = current[index].copy(quantity = current[index].quantity + quantity)
        } else {
            current += CartItem(dish, quantity)
        }
        _cart.value = current
        _uiMessage.value = "Added $quantity × ${dish.name} to cart"
    }

    fun updateCartItemQty(dishId: Long, newQty: Int) {
        if (newQty <= 0) {
            _cart.value = _cart.value.filterNot { it.dish.id == dishId }
        } else {
            _cart.value = _cart.value.map {
                if (it.dish.id == dishId) it.copy(quantity = newQty) else it
            }
        }
    }

    fun startDirectOrder(dish: MenuItemEntity, quantity: Int) {
        if (!dish.isAvailable) {
            _uiMessage.value = "${dish.name} is currently sold out."
            return
        }
        _directOrderItem.value = CartItem(dish, quantity.coerceAtLeast(1))
    }

    fun clearDirectOrder() {
        _directOrderItem.value = null
    }

    fun updateScheduledPickupTime(slot: String) {
        _scheduledPickupTime.value = slot
    }

    fun placeCheckoutOrder(
        paymentMethod: PaymentMethod,
        isFromDirectOrder: Boolean,
        onOrderCreated: (OrderEntity) -> Unit
    ) {
        val customer = _customerSession.value ?: return
        val items = if (isFromDirectOrder) {
            listOfNotNull(_directOrderItem.value).map { it.dish to it.quantity }
        } else {
            _cart.value.map { it.dish to it.quantity }
        }
        viewModelScope.launch {
            val result = repository.placeOrder(
                customer = customer,
                items = items,
                paymentMethod = paymentMethod,
                scheduledPickupTime = _scheduledPickupTime.value
            )
            result.onSuccess { createdOrder ->
                _latestTokenOrder.value = createdOrder
                if (isFromDirectOrder) {
                    _directOrderItem.value = null
                } else {
                    _cart.value = emptyList()
                }
                FastBiteNotifier.showLocalNotification(
                    appContext,
                    createdOrder.id.toInt(),
                    "Order Placed • ${createdOrder.tokenCode}",
                    "${createdOrder.tokenTypeEnum().label} generated for pickup at ${createdOrder.scheduledPickupTime}."
                )
                onOrderCreated(createdOrder)
            }.onFailure { err ->
                _uiMessage.value = err.message ?: "Failed to place order."
            }
        }
    }

    fun quickOrderAgain(order: OrderEntity) {
        val dish = menuItems.value.firstOrNull { it.id == order.primaryDishId }
        if (dish == null || !dish.isAvailable) {
            _uiMessage.value = "This item is currently unavailable."
            return
        }
        startDirectOrder(dish, 1)
    }

    fun cancelOrder(order: OrderEntity) {
        viewModelScope.launch {
            val result = repository.cancelOrder(order)
            result.onSuccess { updated ->
                if (_latestTokenOrder.value?.id == updated.id) {
                    _latestTokenOrder.value = updated
                }
                val msg = if (updated.paymentMethodEnum().isOnline) {
                    "Cancelled. ${updated.penaltyPercentApplied}% penalty applied; ₹${String.format("%.0f", updated.refundAmount)} refund initiated."
                } else {
                    "Order ${updated.orderNumber} cancelled."
                }
                _uiMessage.value = msg
            }.onFailure { err ->
                _uiMessage.value = err.message ?: "Could not cancel order."
            }
        }
    }

    fun submitOrderRating(order: OrderEntity, stars: Int, comment: String) {
        viewModelScope.launch {
            repository.rateOrder(order, stars, comment)
                .onSuccess { _uiMessage.value = "Thanks for rating your meal $stars★!" }
                .onFailure { _uiMessage.value = it.message ?: "Rating failed." }
        }
    }

    fun submitFeedback(category: String, message: String, rating: Int) {
        val customer = _customerSession.value ?: return
        if (message.trim().length < 4) {
            _uiMessage.value = "Please enter your feedback details."
            return
        }
        viewModelScope.launch {
            repository.submitFeedback(customer, category, message, rating)
            _uiMessage.value = "Feedback submitted to Canteen Staff. Thank you!"
        }
    }

    fun markNotificationsRead() {
        val contact = _customerSession.value?.contact ?: return
        viewModelScope.launch {
            repository.markCustomerNotificationsRead(contact)
        }
    }

    // Staff Dashboard Operations
    fun updateOrderStatus(order: OrderEntity, status: OrderStatus, pingCustomer: Boolean = false) {
        viewModelScope.launch {
            repository.updateOrderStatus(order, status, pingCustomer)
            if (status == OrderStatus.READY || pingCustomer) {
                FastBiteNotifier.showLocalNotification(
                    appContext,
                    order.id.toInt() + 10_000,
                    "Order Ready • ${order.tokenCode}",
                    "${order.customerName}: ${order.itemsSummary} is ready for pickup!"
                )
                _uiMessage.value = "Customer notified via ${order.loginMethodEnum().label} & in-app alert."
            } else {
                _uiMessage.value = "Order ${order.orderNumber} updated to ${status.label}."
            }
        }
    }

    fun dispatchExternalCustomerPing(order: OrderEntity) {
        val launched = FastBiteNotifier.launchExternalAlert(
            context = appContext,
            loginMethod = order.loginMethodEnum(),
            contact = order.customerContact,
            orderNumber = order.orderNumber,
            tokenCode = order.tokenCode,
            customerName = order.customerName
        )
        viewModelScope.launch {
            repository.updateOrderStatus(order, order.statusEnum(), pingCustomer = true)
        }
        if (!launched) {
            val via = if (order.loginMethodEnum() == LoginMethod.PHONE) "WhatsApp" else "Gmail"
            _uiMessage.value = "In-app alert sent! ($via app not installed on this device.)"
        }
    }

    fun saveDish(dish: MenuItemEntity) {
        viewModelScope.launch {
            repository.saveDish(dish)
            _uiMessage.value = "Menu item '${dish.name}' saved."
        }
    }

    fun toggleDishAvailability(dish: MenuItemEntity) {
        viewModelScope.launch {
            repository.toggleDishAvailability(dish.id, !dish.isAvailable)
        }
    }

    fun toggleDishDaySchedule(dish: MenuItemEntity, day: DayOfWeekSlot) {
        val currentDays = dish.scheduledDays().toMutableSet()
        if (currentDays.contains(day)) currentDays.remove(day) else currentDays.add(day)
        val csv = currentDays.joinToString(",") { it.name }
        viewModelScope.launch {
            repository.saveDish(dish.copy(scheduledDaysCsv = csv))
        }
    }

    fun deleteDish(id: Long) {
        viewModelScope.launch {
            repository.deleteDish(id)
            _uiMessage.value = "Dish removed from menu."
        }
    }

    fun updatePenaltyPercent(percent: Int) {
        viewModelScope.launch {
            repository.updatePenaltyPercent(percent)
            _uiMessage.value = "Cancellation penalty set to $percent%."
        }
    }

    fun toggleAudioMute() {
        viewModelScope.launch {
            repository.toggleAudioMute()
        }
    }

    fun logWastage(dishName: String, category: String, portions: Int, loss: Double, reason: String) {
        val email = _staffSession.value?.email ?: return
        if (dishName.isBlank() || portions <= 0) {
            _uiMessage.value = "Enter a valid dish name and wasted portion count."
            return
        }
        viewModelScope.launch {
            repository.logWastage(dishName, category, portions, loss, reason, email)
            _uiMessage.value = "Wastage entry logged."
        }
    }

    fun toggleFeedbackResolved(item: FeedbackEntity) {
        viewModelScope.launch {
            repository.resolveFeedback(item.id, !item.isResolved)
        }
    }

    fun saveOwnerBankAccount(
        ownerEmail: String,
        ownerPassword: String,
        accountHolder: String,
        bankName: String,
        accountNumber: String,
        ifsc: String,
        upiId: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.updateOwnerBankAccount(
                ownerEmail = ownerEmail,
                ownerPassword = ownerPassword,
                accountHolder = accountHolder,
                bankName = bankName,
                accountNumber = accountNumber,
                ifscCode = ifsc,
                upiId = upiId
            )
            result.onSuccess {
                _uiMessage.value = "Settlement bank account securely linked by Owner."
                onSuccess()
            }.onFailure { err ->
                _uiMessage.value = err.message ?: "Bank account update failed."
            }
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val db = FastBiteDatabase.getInstance(appContext)
                val repo = FastBiteRepository(db.fastBiteDao(), appContext)
                val aiRepo = PlaceholderAiRepository()
                FastBiteViewModel(repo, aiRepo, appContext)
            }
        }
    }
}
