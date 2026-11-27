package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.CanteenSettingsEntity
import com.example.data.model.DayOfWeekSlot
import com.example.data.model.DishImageKey
import com.example.data.model.FeedbackEntity
import com.example.data.model.MealCategory
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.StaffRole
import com.example.data.model.StaffSession
import com.example.data.model.WastageLogEntity
import com.example.ui.SalesSummary
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.TokenTypeBadge
import com.example.ui.components.formatRupees
import com.example.ui.components.formatTimestamp
import kotlin.math.roundToInt

@Composable
fun StaffSalesAndPaymentsTab(
    sales: SalesSummary,
    orders: List<OrderEntity>,
    penaltyPercent: Int,
    onUpdatePenalty: (Int) -> Unit
) {
    var sliderVal by remember(penaltyPercent) { mutableFloatStateOf(penaltyPercent.toFloat()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Sales & Payment Analytics", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Total Orders",
                    value = sales.totalOrders.toString(),
                    sub = "${sales.cancelledCount} cancelled",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Total Collection",
                    value = formatRupees(sales.totalCollection),
                    sub = "Net incl. penalty",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Online Paid",
                    value = "${sales.onlineCount} members",
                    sub = formatRupees(sales.onlineAmount),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Cash on Delivery",
                    value = "${sales.codCount} members",
                    sub = formatRupees(sales.codAmount),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                        Text("Cancellation Penalty %", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${sliderVal.roundToInt()}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Applied automatically when customers cancel online-paid orders; remaining amount refunds to customer bank/UPI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = sliderVal,
                        onValueChange = { sliderVal = it },
                        valueRange = 0f..50f,
                        steps = 9
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Retained: ${formatRupees(sales.penaltyRetained)} • Refunded: ${formatRupees(sales.totalRefunded)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { onUpdatePenalty(sliderVal.roundToInt()) },
                            modifier = Modifier.testTag("save_penalty_button")
                        ) {
                            Text("Save %")
                        }
                    }
                }
            }
        }

        item {
            Text("Payment History (${orders.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (orders.isEmpty()) {
            item {
                Text(
                    text = "No payment transactions recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(orders, key = { it.id }) { order ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${order.customerName} • ${order.orderNumber}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = formatRupees(order.totalAmount),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TokenTypeBadge(order.tokenTypeEnum())
                            OrderStatusPill(order.statusEnum())
                        }
                        Text(
                            text = "${order.paymentMethodEnum().label} • ${formatTimestamp(order.createdAtMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (order.settlementAccountMask.isNotBlank()) {
                            Text(
                                text = "Settlement: ${order.settlementAccountMask}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (order.statusEnum() == OrderStatus.CANCELLED && order.paymentMethodEnum().isOnline) {
                            Text(
                                text = "Penalty ${order.penaltyPercentApplied}% (${formatRupees(order.penaltyAmount)}) • Refunded ${formatRupees(order.refundAmount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StaffWastageAndFeedbackTab(
    wastageLogs: List<WastageLogEntity>,
    feedbackList: List<FeedbackEntity>,
    onLogWastage: (dishName: String, category: String, portions: Int, loss: Double, reason: String) -> Unit,
    onToggleFeedbackResolved: (FeedbackEntity) -> Unit
) {
    var dishName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MealCategory.LUNCH) }
    var portionsText by remember { mutableStateOf("") }
    var lossText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("Unsold end-of-service") }

    val totalPortionsWasted = wastageLogs.sumOf { it.portionsWasted }
    val totalLoss = wastageLogs.sumOf { it.estimatedLoss }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Wastage Tracker & Issues", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Log Food Wastage", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$totalPortionsWasted portions • ${formatRupees(totalLoss)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MealCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = dishName,
                        onValueChange = { dishName = it },
                        label = { Text("Dish Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = portionsText,
                            onValueChange = { portionsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Portions") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lossText,
                            onValueChange = { lossText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Est. Loss (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val portions = portionsText.toIntOrNull() ?: 0
                            val loss = lossText.toDoubleOrNull() ?: 0.0
                            onLogWastage(dishName, selectedCategory.label, portions, loss, reason)
                            dishName = ""
                            portionsText = ""
                            lossText = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("log_wastage_button")
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Record Wastage")
                    }
                }
            }
        }

        if (wastageLogs.isNotEmpty()) {
            item {
                Text("Recent Wastage Logs (${wastageLogs.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(wastageLogs, key = { "waste_${it.id}" }) { log ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${log.dishName} (${log.category})", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${log.portionsWasted} portions • ${log.reason} • ${formatTimestamp(log.createdAtMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "-${formatRupees(log.estimatedLoss)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(4.dp))
            Text("Customer Feedback & Issue Reports (${feedbackList.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (feedbackList.isEmpty()) {
            item {
                Text(
                    text = "No customer issues or feedback submitted yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(feedbackList, key = { "fb_${it.id}" }) { item ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${item.issueCategory} • ${item.rating}★", style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = { onToggleFeedbackResolved(item) }) {
                                Text(if (item.isResolved) "Resolved ✓" else "Mark Resolved")
                            }
                        }
                        Text(item.message, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${item.customerName} (${item.customerContact}) • ${formatTimestamp(item.createdAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerBankSettlementTab(
    staffSession: StaffSession,
    settings: CanteenSettingsEntity,
    onSaveBankAccount: (
        ownerEmail: String,
        ownerPassword: String,
        accountHolder: String,
        bankName: String,
        accountNumber: String,
        ifsc: String,
        upiId: String,
        onSuccess: () -> Unit
    ) -> Unit
) {
    val isOwner = staffSession.role == StaffRole.OWNER
    var ownerEmail by remember(staffSession.email) { mutableStateOf(staffSession.email) }
    var ownerPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var holderName by remember(settings.bankAccountHolder) { mutableStateOf(settings.bankAccountHolder) }
    var bankName by remember(settings.bankName) { mutableStateOf(settings.bankName) }
    var accountNumber by remember { mutableStateOf("") }
    var ifsc by remember(settings.ifscCode) { mutableStateOf(settings.ifscCode) }
    var upiId by remember(settings.upiId) { mutableStateOf(settings.upiId) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Owner Bank Settlement", style = MaterialTheme.typography.headlineSmall)

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (settings.isBankConfigured) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.tertiaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = if (settings.isBankConfigured) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onTertiaryContainer
                )
                Column {
                    Text(
                        text = if (settings.isBankConfigured) "Linked Settlement Account" else "No Bank Account Linked Yet",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (settings.isBankConfigured) {
                            "${settings.bankName} • ${settings.maskedAccountNumber} (${settings.ifscCode})\nHolder: ${settings.bankAccountHolder}"
                        } else {
                            "Online payments remain safely tracked in escrow until the Canteen Owner links a bank account."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (!isOwner) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staff_bank_locked_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            text = "Owner Authority Required",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        text = "Staff members cannot add, view full numbers, or change the settlement bank account. Only the authenticated Canteen Owner can configure bank settlement.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } else {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Owner Verification & Bank Link", style = MaterialTheme.typography.titleMedium)
                    }

                    Text(
                        text = "Re-enter your Owner Gmail & strong password to securely authorize bank changes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = ownerEmail,
                        onValueChange = { ownerEmail = it },
                        label = { Text("Owner Gmail") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_bank_email_input")
                    )

                    OutlinedTextField(
                        value = ownerPassword,
                        onValueChange = { ownerPassword = it },
                        label = { Text("Owner Strong Password") },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle password"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_bank_password_input")
                    )

                    HorizontalDivider()

                    OutlinedTextField(
                        value = holderName,
                        onValueChange = { holderName = it },
                        label = { Text("Account Holder Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bank_holder_input")
                    )

                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it },
                        label = { Text("Bank Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bank_name_input")
                    )

                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Account Number (9–18 digits)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bank_account_number_input")
                    )

                    OutlinedTextField(
                        value = ifsc,
                        onValueChange = { ifsc = it.uppercase() },
                        label = { Text("IFSC Code (e.g. HDFC0001234)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bank_ifsc_input")
                    )

                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("Merchant UPI ID (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSaveBankAccount(
                                ownerEmail,
                                ownerPassword,
                                holderName,
                                bankName,
                                accountNumber,
                                ifsc,
                                upiId
                            ) {
                                ownerPassword = ""
                                accountNumber = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_owner_bank_button")
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Authorize & Link Bank Account")
                    }
                }
            }
        }
    }
}

@Composable
fun DishEditorDialog(
    initialDish: MenuItemEntity?,
    onSave: (MenuItemEntity) -> Unit,
    onDelete: ((Long) -> Unit)?,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialDish?.name ?: "") }
    var description by remember { mutableStateOf(initialDish?.description ?: "") }
    var priceText by remember { mutableStateOf(initialDish?.price?.roundToInt()?.toString() ?: "60") }
    var prepText by remember { mutableStateOf(initialDish?.prepTimeMinutes?.toString() ?: "10") }
    var category by remember { mutableStateOf(initialDish?.mealCategory() ?: MealCategory.LUNCH) }
    var imageKey by remember { mutableStateOf(initialDish?.let { DishImageKey.fromKey(it.imageKey) } ?: DishImageKey.LUNCH) }
    var isVeg by remember { mutableStateOf(initialDish?.isVeg ?: true) }
    var isAvailable by remember { mutableStateOf(initialDish?.isAvailable ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialDish == null) "Add New Dish" else "Edit Dish & Price") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Dish Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = prepText,
                        onValueChange = { prepText = it.filter { c -> c.isDigit() } },
                        label = { Text("Prep (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                Text("Photo Style", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DishImageKey.entries.forEach { key ->
                        FilterChip(
                            selected = imageKey == key,
                            onClick = { imageKey = key },
                            label = { Text(key.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vegetarian Dish")
                    Switch(checked = isVeg, onCheckedChange = { isVeg = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Instant Availability")
                    Switch(checked = isAvailable, onCheckedChange = { isAvailable = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 50.0
                    val prep = prepText.toIntOrNull()?.coerceIn(1, 60) ?: 10
                    val saved = (initialDish ?: MenuItemEntity(
                        name = "",
                        description = "",
                        category = category.name,
                        price = price,
                        imageKey = imageKey.key
                    )).copy(
                        name = name.trim().ifBlank { "Special Dish" },
                        description = description.trim().ifBlank { "Freshly prepared in FastBite kitchen." },
                        category = category.name,
                        price = price,
                        imageKey = imageKey.key,
                        prepTimeMinutes = prep,
                        isVeg = isVeg,
                        isAvailable = isAvailable
                    )
                    onSave(saved)
                }
            ) {
                Text("Save Dish")
            }
        },
        dismissButton = {
            Row {
                if (initialDish != null && onDelete != null) {
                    IconButton(onClick = { onDelete(initialDish.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete dish",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
