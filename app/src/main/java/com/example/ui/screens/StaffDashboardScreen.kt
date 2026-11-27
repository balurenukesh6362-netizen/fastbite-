package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CanteenSettingsEntity
import com.example.data.model.DayOfWeekSlot
import com.example.data.model.FeedbackEntity
import com.example.data.model.LoginMethod
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.StaffSession
import com.example.data.model.WastageLogEntity
import com.example.ui.SalesSummary
import com.example.ui.components.FastBiteLogoBadge
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.RulesAndRegulationsDialog
import com.example.ui.components.TokenTypeBadge
import com.example.ui.components.formatRupees
import com.example.ui.components.formatTimestamp

private enum class StaffTab(val label: String, val icon: ImageVector) {
    QUEUE("Queue", Icons.Rounded.ReceiptLong),
    MENU("Menu & Week", Icons.Rounded.RestaurantMenu),
    SALES("Sales & Pay", Icons.Rounded.Analytics),
    WASTAGE("Wastage", Icons.Rounded.Warning),
    BANK("Owner Bank", Icons.Rounded.AccountBalance)
}

@Composable
fun StaffDashboardScreen(
    staffSession: StaffSession,
    menuItems: List<MenuItemEntity>,
    allOrders: List<OrderEntity>,
    settings: CanteenSettingsEntity,
    salesSummary: SalesSummary,
    wastageLogs: List<WastageLogEntity>,
    feedbackList: List<FeedbackEntity>,
    onToggleAudioMute: () -> Unit,
    onUpdateOrderStatus: (OrderEntity, OrderStatus, Boolean) -> Unit,
    onPingCustomerExternal: (OrderEntity) -> Unit,
    onSaveDish: (MenuItemEntity) -> Unit,
    onDeleteDish: (Long) -> Unit,
    onToggleDishAvailability: (MenuItemEntity) -> Unit,
    onToggleDishDay: (MenuItemEntity, DayOfWeekSlot) -> Unit,
    onUpdatePenaltyPercent: (Int) -> Unit,
    onLogWastage: (String, String, Int, Double, String) -> Unit,
    onToggleFeedbackResolved: (FeedbackEntity) -> Unit,
    onSaveOwnerBank: (String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler { onSignOut() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingDish by remember { mutableStateOf<MenuItemEntity?>(null) }
    var showCreateDish by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }

    val activeTab = StaffTab.entries[selectedTab]

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            FastBiteLogoBadge(size = 38.dp)
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("FastBite", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = staffSession.role.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${staffSession.name} • ${staffSession.email}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onToggleAudioMute,
                                modifier = Modifier.testTag("staff_audio_mute_button")
                            ) {
                                Icon(
                                    imageVector = if (settings.audioMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    contentDescription = if (settings.audioMuted) "Unmute Audio Alerts" else "Mute Audio Alerts",
                                    tint = if (settings.audioMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                )
                            }
                            IconButton(
                                onClick = { showRules = true },
                                modifier = Modifier.testTag("staff_rules_button")
                            ) {
                                Icon(Icons.Rounded.Gavel, contentDescription = "Rules & Regulations")
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("staff_sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign Out")
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        StaffTab.entries.forEachIndexed { index, tab ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("staff_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (activeTab == StaffTab.MENU) {
                    FloatingActionButton(
                        onClick = { showCreateDish = true },
                        modifier = Modifier.testTag("staff_add_dish_fab")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add Dish")
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        StaffTab.entries.forEachIndexed { index, tab ->
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("staff_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        StaffTab.QUEUE -> LiveOrderQueueTab(
                            orders = allOrders,
                            audioMuted = settings.audioMuted,
                            onUpdateStatus = onUpdateOrderStatus,
                            onPingCustomer = onPingCustomerExternal
                        )
                        StaffTab.MENU -> StaffMenuAndWeeklyTab(
                            menuItems = menuItems,
                            onEditDish = { editingDish = it },
                            onToggleAvailability = onToggleDishAvailability,
                            onToggleDishDay = onToggleDishDay
                        )
                        StaffTab.SALES -> StaffSalesAndPaymentsTab(
                            sales = salesSummary,
                            orders = allOrders,
                            penaltyPercent = settings.penaltyPercent,
                            onUpdatePenalty = onUpdatePenaltyPercent
                        )
                        StaffTab.WASTAGE -> StaffWastageAndFeedbackTab(
                            wastageLogs = wastageLogs,
                            feedbackList = feedbackList,
                            onLogWastage = onLogWastage,
                            onToggleFeedbackResolved = onToggleFeedbackResolved
                        )
                        StaffTab.BANK -> OwnerBankSettlementTab(
                            staffSession = staffSession,
                            settings = settings,
                            onSaveBankAccount = onSaveOwnerBank
                        )
                    }
                }
            }
        }
    }

    if (showCreateDish) {
        DishEditorDialog(
            initialDish = null,
            onSave = {
                onSaveDish(it)
                showCreateDish = false
            },
            onDelete = null,
            onDismiss = { showCreateDish = false }
        )
    }

    editingDish?.let { dish ->
        DishEditorDialog(
            initialDish = dish,
            onSave = {
                onSaveDish(it)
                editingDish = null
            },
            onDelete = { id ->
                onDeleteDish(id)
                editingDish = null
            },
            onDismiss = { editingDish = null }
        )
    }

    if (showRules) {
        RulesAndRegulationsDialog(
            initialTab = 1,
            penaltyPercent = settings.penaltyPercent,
            onDismiss = { showRules = false }
        )
    }
}

@Composable
private fun LiveOrderQueueTab(
    orders: List<OrderEntity>,
    audioMuted: Boolean,
    onUpdateStatus: (OrderEntity, OrderStatus, Boolean) -> Unit,
    onPingCustomer: (OrderEntity) -> Unit
) {
    val activeQueue = remember(orders) {
        orders.filter { it.statusEnum() != OrderStatus.COMPLETED && it.statusEnum() != OrderStatus.CANCELLED }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Live Order Queue (${activeQueue.size})", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = if (audioMuted) "Audio chimes muted (tap speaker above to enable)"
                        else "Audio chimes active for incoming orders",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (activeQueue.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No active orders in the queue right now. New customer orders appear here live.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(activeQueue, key = { it.id }) { order ->
                val status = order.statusEnum()
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${order.tokenCode} • ${order.customerName}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            OrderStatusPill(status)
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TokenTypeBadge(order.tokenTypeEnum())
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Text(
                                    text = "${order.paymentMethodEnum().label} • ${formatRupees(order.totalAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Pickup: ${order.scheduledPickupTime}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${order.orderNumber} • Placed ${formatTimestamp(order.createdAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Order Status Toggles
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                OrderStatus.PLACED,
                                OrderStatus.PREPARING,
                                OrderStatus.READY,
                                OrderStatus.COMPLETED
                            ).forEach { target ->
                                FilterChip(
                                    selected = status == target,
                                    onClick = { onUpdateStatus(order, target, target == OrderStatus.READY) },
                                    label = { Text(target.label) }
                                )
                            }
                        }

                        Button(
                            onClick = { onPingCustomer(order) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ping_customer_${order.id}")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            val channelLabel = if (order.loginMethodEnum() == LoginMethod.PHONE) "WhatsApp & In-App" else "Gmail & In-App"
                            Text("Ping Customer ($channelLabel)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffMenuAndWeeklyTab(
    menuItems: List<MenuItemEntity>,
    onEditDish: (MenuItemEntity) -> Unit,
    onToggleAvailability: (MenuItemEntity) -> Unit,
    onToggleDishDay: (MenuItemEntity, DayOfWeekSlot) -> Unit
) {
    var selectedDayFilter by remember { mutableStateOf<DayOfWeekSlot?>(null) }
    val filteredItems = remember(menuItems, selectedDayFilter) {
        val day = selectedDayFilter
        if (day == null) menuItems else menuItems.filter { it.scheduledDays().contains(day) }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Menu, Pricing & Weekly 7-Day Planner", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Toggle instant availability, edit dish prices, or customize weekly schedule days.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedDayFilter == null,
                    onClick = { selectedDayFilter = null },
                    label = { Text("All Days") }
                )
                DayOfWeekSlot.entries.forEach { day ->
                    FilterChip(
                        selected = selectedDayFilter == day,
                        onClick = { selectedDayFilter = day },
                        label = { Text(day.shortLabel) }
                    )
                }
            }
        }

        items(filteredItems, key = { it.id }) { dish ->
            val scheduled = dish.scheduledDays()
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = dish.imageRes()),
                            contentDescription = dish.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dish.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${dish.mealCategory().label} • ${formatRupees(dish.price)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onEditDish(dish) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Dish")
                        }
                        Switch(
                            checked = dish.isAvailable,
                            onCheckedChange = { onToggleAvailability(dish) }
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DayOfWeekSlot.entries.forEach { day ->
                            FilterChip(
                                selected = scheduled.contains(day),
                                onClick = { onToggleDishDay(dish, day) },
                                label = { Text(day.shortLabel, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(64.dp))
        }
    }
}
