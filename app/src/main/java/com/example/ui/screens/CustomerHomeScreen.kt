package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiRecommendation
import com.example.data.ai.AiRecommendationBundle
import com.example.data.model.CanteenSettingsEntity
import com.example.data.model.CartItem
import com.example.data.model.CustomerSession
import com.example.data.model.DayOfWeekSlot
import com.example.data.model.MealCategory
import com.example.data.model.MenuItemEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.ui.components.FastBiteLogoBadge
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.RulesAndRegulationsDialog
import com.example.ui.components.TokenTypeBadge
import com.example.ui.components.VegBadge
import com.example.ui.components.formatRupees
import kotlinx.coroutines.launch

@Composable
fun CustomerHomeScreen(
    customer: CustomerSession,
    menuItems: List<MenuItemEntity>,
    selectedCategory: MealCategory,
    cart: List<CartItem>,
    directOrderItem: CartItem?,
    scheduledPickupTime: String,
    customerOrders: List<OrderEntity>,
    latestTokenOrder: OrderEntity?,
    notifications: List<NotificationEntity>,
    aiBundle: AiRecommendationBundle,
    settings: CanteenSettingsEntity,
    todaySlot: DayOfWeekSlot,
    onSelectCategory: (MealCategory) -> Unit,
    onAddToCart: (MenuItemEntity, Int) -> Unit,
    onUpdateCartQty: (Long, Int) -> Unit,
    onStartDirectOrder: (MenuItemEntity, Int) -> Unit,
    onClearDirectOrder: () -> Unit,
    onUpdatePickupTime: (String) -> Unit,
    onCheckoutOrder: (PaymentMethod, Boolean, (OrderEntity) -> Unit) -> Unit,
    onQuickOrderAgain: (OrderEntity) -> Unit,
    onCancelOrder: (OrderEntity) -> Unit,
    onRateOrder: (OrderEntity, Int, String) -> Unit,
    onSubmitFeedback: (String, String, Int) -> Unit,
    onMarkNotificationsRead: () -> Unit,
    onSignOut: () -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var selectedDishForAction by remember { mutableStateOf<MenuItemEntity?>(null) }
    var showCartOrderSheet by remember { mutableStateOf(false) }
    var isDirectOrderCheckout by remember { mutableStateOf(false) }
    var showPaymentSheet by remember { mutableStateOf(false) }
    var showTokenSheet by remember { mutableStateOf(false) }
    var activeTokenTarget by remember { mutableStateOf<OrderEntity?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showWeeklyCalendarSheet by remember { mutableStateOf(false) }
    var showOrderHistorySheet by remember { mutableStateOf(false) }
    var showFeedbackSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var orderToRate by remember { mutableStateOf<OrderEntity?>(null) }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val cartCount = cart.sumOf { it.quantity }
    val unreadNotifCount = notifications.count { !it.isRead }
    val activeOrders = remember(customerOrders) {
        customerOrders.filter {
            val st = it.statusEnum()
            st == OrderStatus.PLACED || st == OrderStatus.PREPARING || st == OrderStatus.READY
        }
    }
    val currentTokenOrder = activeTokenTarget ?: latestTokenOrder ?: activeOrders.firstOrNull() ?: customerOrders.firstOrNull()
    val filteredDishes = remember(menuItems, selectedCategory) {
        menuItems.filter { it.mealCategory() == selectedCategory }
    }
    val lastCompletedOrPastOrder = remember(customerOrders) {
        customerOrders.firstOrNull { it.statusEnum() != OrderStatus.CANCELLED }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FastBiteLogoBadge(size = 44.dp)
                        Column {
                            Text("FastBite", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = customer.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                        label = { Text("Weekly 7-Days Calendar") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showWeeklyCalendarSheet = true
                        },
                        modifier = Modifier.testTag("drawer_weekly_calendar")
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                        label = { Text("Order History, Receipts & Payments") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showOrderHistorySheet = true
                        },
                        modifier = Modifier.testTag("drawer_order_history")
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Rounded.Feedback, contentDescription = null) },
                        label = { Text("Feedback & Issue Report") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showFeedbackSheet = true
                        },
                        modifier = Modifier.testTag("drawer_feedback")
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Rounded.Gavel, contentDescription = null) },
                        label = { Text("Canteen Rules & Regulations") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showRulesDialog = true
                        },
                        modifier = Modifier.testTag("drawer_rules")
                    )
                }
            }
        }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CustomerHeaderBar(
                    selectedCategory = selectedCategory,
                    cartCount = cartCount,
                    unreadNotifications = unreadNotifCount,
                    hasActiveToken = currentTokenOrder != null,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onSelectCategory = onSelectCategory,
                    onTokenClick = {
                        activeTokenTarget = currentTokenOrder
                        showTokenSheet = true
                    },
                    onCartClick = {
                        isDirectOrderCheckout = false
                        showCartOrderSheet = true
                    },
                    onProfileClick = {
                        onMarkNotificationsRead()
                        showProfileSheet = true
                    }
                )
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val columns = if (maxWidth >= 700.dp) 2 else 1

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Live Order Status Banner
                    if (activeOrders.isNotEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            val topOrder = activeOrders.first()
                            LiveActiveOrderBanner(
                                order = topOrder,
                                onViewToken = {
                                    activeTokenTarget = topOrder
                                    showTokenSheet = true
                                }
                            )
                        }
                    }

                    // Quick "Order Again" strip for regular daily items
                    if (lastCompletedOrPastOrder != null) {
                        item(span = { GridItemSpan(columns) }) {
                            QuickOrderAgainCard(
                                order = lastCompletedOrPastOrder,
                                onOrderAgain = {
                                    onQuickOrderAgain(lastCompletedOrPastOrder)
                                    isDirectOrderCheckout = true
                                    showCartOrderSheet = true
                                }
                            )
                        }
                    }

                    // AI / Popular Recommendations section
                    if (aiBundle.recommendations.isNotEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            AiRecommendationsSection(
                                bundle = aiBundle,
                                onSelectDish = { dish -> selectedDishForAction = dish }
                            )
                        }
                    }

                    // Category Section Header
                    item(span = { GridItemSpan(columns) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${selectedCategory.label} Menu",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = "Tap any dish to add to Cart or Order Now • Today: ${todaySlot.fullName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${filteredDishes.count { it.isAvailable }} ready",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (filteredDishes.isEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            EmptyMenuPlaceholder(selectedCategory.label)
                        }
                    } else {
                        items(filteredDishes, key = { it.id }) { dish ->
                            DishMenuCard(
                                dish = dish,
                                onClick = { selectedDishForAction = dish }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dish Action Sheet (Cart with Quantity OR Direct Order)
    selectedDishForAction?.let { dish ->
        DishActionSheet(
            dish = dish,
            onDismiss = { selectedDishForAction = null },
            onAddToCart = { qty ->
                onAddToCart(dish, qty)
                selectedDishForAction = null
            },
            onOrderNow = { qty ->
                onStartDirectOrder(dish, qty)
                selectedDishForAction = null
                isDirectOrderCheckout = true
                showCartOrderSheet = true
            }
        )
    }

    // Cart & Order Schedule Sheet
    if (showCartOrderSheet) {
        CartAndOrderSheet(
            isDirectOrder = isDirectOrderCheckout,
            cartItems = if (isDirectOrderCheckout) listOfNotNull(directOrderItem) else cart,
            scheduledPickupTime = scheduledPickupTime,
            onUpdatePickupTime = onUpdatePickupTime,
            onUpdateCartQty = { dishId, newQty ->
                if (isDirectOrderCheckout && directOrderItem != null) {
                    if (newQty <= 0) {
                        onClearDirectOrder()
                        showCartOrderSheet = false
                    } else {
                        onStartDirectOrder(directOrderItem.dish, newQty)
                    }
                } else {
                    onUpdateCartQty(dishId, newQty)
                }
            },
            onProceedToPayment = {
                showCartOrderSheet = false
                showPaymentSheet = true
            },
            onDismiss = { showCartOrderSheet = false }
        )
    }

    // Payment Selection Sheet
    if (showPaymentSheet) {
        val checkoutItems = if (isDirectOrderCheckout) listOfNotNull(directOrderItem) else cart
        PaymentSelectionSheet(
            items = checkoutItems,
            scheduledPickupTime = scheduledPickupTime,
            settings = settings,
            onConfirmPayment = { method ->
                onCheckoutOrder(method, isDirectOrderCheckout) { created ->
                    showPaymentSheet = false
                    activeTokenTarget = created
                    showTokenSheet = true
                }
            },
            onDismiss = { showPaymentSheet = false }
        )
    }

    // Token Sheet
    if (showTokenSheet) {
        TokenDetailSheet(
            order = currentTokenOrder,
            penaltyPercent = settings.penaltyPercent,
            onCancelOrder = { order ->
                onCancelOrder(order)
            },
            onRateOrder = { order ->
                showTokenSheet = false
                orderToRate = order
            },
            onDismiss = { showTokenSheet = false }
        )
    }

    // Profile & Notifications Sheet
    if (showProfileSheet) {
        ProfileAndNotificationsSheet(
            customer = customer,
            notifications = notifications,
            onSignOut = {
                showProfileSheet = false
                onSignOut()
            },
            onDismiss = { showProfileSheet = false }
        )
    }

    // 7-Day Weekly Calendar Sheet
    if (showWeeklyCalendarSheet) {
        WeeklyCalendarSheet(
            menuItems = menuItems,
            todaySlot = todaySlot,
            onSelectDish = { dish ->
                showWeeklyCalendarSheet = false
                selectedDishForAction = dish
            },
            onDismiss = { showWeeklyCalendarSheet = false }
        )
    }

    // Order History, Receipts & Payment History Sheet
    if (showOrderHistorySheet) {
        OrderHistoryAndReceiptsSheet(
            orders = customerOrders,
            penaltyPercent = settings.penaltyPercent,
            onViewToken = { order ->
                showOrderHistorySheet = false
                activeTokenTarget = order
                showTokenSheet = true
            },
            onOrderAgain = { order ->
                showOrderHistorySheet = false
                onQuickOrderAgain(order)
                isDirectOrderCheckout = true
                showCartOrderSheet = true
            },
            onCancelOrder = onCancelOrder,
            onRateOrder = { order ->
                orderToRate = order
            },
            onDismiss = { showOrderHistorySheet = false }
        )
    }

    // Feedback & Issue Report Sheet
    if (showFeedbackSheet) {
        FeedbackReportSheet(
            onSubmit = { category, msg, rating ->
                onSubmitFeedback(category, msg, rating)
                showFeedbackSheet = false
            },
            onDismiss = { showFeedbackSheet = false }
        )
    }

    // Rating Dialog
    orderToRate?.let { order ->
        RatingDialog(
            order = order,
            onSubmit = { stars, comment ->
                onRateOrder(order, stars, comment)
                orderToRate = null
            },
            onDismiss = { orderToRate = null }
        )
    }

    if (showRulesDialog) {
        RulesAndRegulationsDialog(
            initialTab = 0,
            penaltyPercent = settings.penaltyPercent,
            onDismiss = { showRulesDialog = false }
        )
    }
}

@Composable
private fun CustomerHeaderBar(
    selectedCategory: MealCategory,
    cartCount: Int,
    unreadNotifications: Int,
    hasActiveToken: Boolean,
    onMenuClick: () -> Unit,
    onSelectCategory: (MealCategory) -> Unit,
    onTokenClick: () -> Unit,
    onCartClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Row: App Logo & App Name top-left, Profile + Alerts top-right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FastBiteLogoBadge(size = 38.dp)
                    Column {
                        Text(
                            text = "FastBite",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Fresh Canteen Express",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onProfileClick,
                        modifier = Modifier.testTag("customer_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifications > 0) {
                                    Badge { Text(unreadNotifications.toString()) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notifications"
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onProfileClick)
                            .testTag("customer_profile_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Customer Profile",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Second Row (bottom of app name): 3-Lines Menu, Snacks/Lunch/Breakfast, Token, Cart
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onMenuClick)
                        .testTag("customer_three_lines_menu")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Open Menu Drawer"
                        )
                    }
                }

                MealCategory.entries.forEach { category ->
                    val selected = category == selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(category) },
                        label = {
                            Text(
                                text = category.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasActiveToken) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onTokenClick)
                        .testTag("customer_token_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ConfirmationNumber,
                            contentDescription = "Token",
                            tint = if (hasActiveToken) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Token",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hasActiveToken) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onCartClick)
                        .testTag("customer_cart_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCart,
                            contentDescription = "Cart",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (cartCount > 0) "Cart ($cartCount)" else "Cart",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveActiveOrderBanner(
    order: OrderEntity,
    onViewToken: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onViewToken)
            .testTag("live_active_order_banner")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = order.tokenCode,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    OrderStatusPill(order.statusEnum())
                }
                Text(
                    text = "${order.itemsSummary} • Pickup: ${order.scheduledPickupTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            TokenTypeBadge(order.tokenTypeEnum())
        }
    }
}

@Composable
private fun QuickOrderAgainCard(
    order: OrderEntity,
    onOrderAgain: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Quick Reorder",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = order.itemsSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onOrderAgain,
                modifier = Modifier.testTag("quick_order_again_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Order Again")
            }
        }
    }
}

@Composable
private fun AiRecommendationsSection(
    bundle: AiRecommendationBundle,
    onSelectDish: (MenuItemEntity) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Popular & AI Picks",
                style = MaterialTheme.typography.titleMedium
            )
        }

        AnimatedVisibility(visible = bundle.isPlaceholderMode) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = bundle.noticeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(bundle.recommendations, key = { it.id }) { pick ->
                AiPickCard(pick = pick, onClick = { onSelectDish(pick.dish) })
            }
        }
    }
}

@Composable
private fun AiPickCard(
    pick: AiRecommendation,
    onClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .width(248.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = pick.dish.imageRes()),
                contentDescription = pick.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = pick.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = pick.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatRupees(pick.dish.price)} • ${pick.reason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DishMenuCard(
    dish: MenuItemEntity,
    onClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (dish.isAvailable) 1f else 0.65f)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("dish_card_${dish.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                Image(
                    painter = painterResource(id = dish.imageRes()),
                    contentDescription = dish.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.94f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            VegBadge(isVeg = dish.isVeg)
                            Text(
                                text = if (dish.isVeg) "Veg" else "Non-Veg",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF1E1916)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (dish.isAvailable) Color(0xFF1B7F5C) else Color(0xFFBA1A1A)
                    ) {
                        Text(
                            text = if (dish.isAvailable) "Available" else "Sold Out",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .align(Alignment.BottomStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = String.format("%.1f (%d)", dish.avgRating, dish.ratingCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${dish.prepTimeMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dish.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatRupees(dish.price),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = dish.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onClick,
                    enabled = dish.isAvailable,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(if (dish.isAvailable) "Select: Add to Cart / Order" else "Currently Sold Out")
                }
            }
        }
    }
}

@Composable
private fun EmptyMenuPlaceholder(categoryLabel: String) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "No $categoryLabel dishes available right now",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Try switching between Breakfast, Lunch, or Snacks above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
