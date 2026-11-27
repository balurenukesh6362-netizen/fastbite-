package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppEntryMode
import com.example.notifications.FastBiteNotifier
import com.example.ui.FastBiteViewModel
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.CustomerLoginScreen
import com.example.ui.screens.LandingScreen
import com.example.ui.screens.StaffDashboardScreen
import com.example.ui.screens.StaffLoginScreen
import com.example.ui.theme.FastBiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        FastBiteNotifier.ensureChannel(this)
        setContent {
            FastBiteTheme {
                FastBiteRootApp()
            }
        }
    }
}

@Composable
fun FastBiteRootApp() {
    val context = LocalContext.current
    val viewModel: FastBiteViewModel = viewModel(
        factory = FastBiteViewModel.provideFactory(context)
    )

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val entryMode by viewModel.entryMode.collectAsStateWithLifecycle()
    val customerSession by viewModel.customerSession.collectAsStateWithLifecycle()
    val staffSession by viewModel.staffSession.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val menuItems by viewModel.menuItems.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val directOrderItem by viewModel.directOrderItem.collectAsStateWithLifecycle()
    val scheduledPickupTime by viewModel.scheduledPickupTime.collectAsStateWithLifecycle()
    val customerOrders by viewModel.customerOrders.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val latestTokenOrder by viewModel.latestTokenOrder.collectAsStateWithLifecycle()
    val customerNotifications by viewModel.customerNotifications.collectAsStateWithLifecycle()
    val aiBundle by viewModel.aiRecommendations.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val salesSummary by viewModel.salesSummary.collectAsStateWithLifecycle()
    val wastageLogs by viewModel.wastageLogs.collectAsStateWithLifecycle()
    val feedbackList by viewModel.feedbackList.collectAsStateWithLifecycle()
    val hasRegisteredStaff by viewModel.hasRegisteredStaff.collectAsStateWithLifecycle()
    val hasRegisteredOwner by viewModel.hasRegisteredOwner.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiMessage) {
        val msg = uiMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (entryMode) {
            AppEntryMode.LANDING -> {
                LandingScreen(
                    penaltyPercent = settings.penaltyPercent,
                    onCustomerLoginClick = { viewModel.openCustomerEntry() },
                    onStaffLoginClick = { viewModel.openStaffEntry() }
                )
            }

            AppEntryMode.CUSTOMER_LOGIN -> {
                CustomerLoginScreen(
                    errorText = authError,
                    onBack = { viewModel.navigateToLanding() },
                    onGoogleLogin = { name, email -> viewModel.loginCustomerWithGoogle(name, email) },
                    onPhoneLogin = { name, phone -> viewModel.loginCustomerWithPhone(name, phone) },
                    onClearError = { viewModel.clearAuthError() }
                )
            }

            AppEntryMode.STAFF_LOGIN -> {
                StaffLoginScreen(
                    hasRegisteredStaff = hasRegisteredStaff,
                    hasRegisteredOwner = hasRegisteredOwner,
                    errorText = authError,
                    onBack = { viewModel.navigateToLanding() },
                    onSignIn = { email, pwd -> viewModel.signInStaff(email, pwd) },
                    onRegister = { name, email, pwd, role -> viewModel.registerStaffOrOwner(name, email, pwd, role) },
                    onClearError = { viewModel.clearAuthError() }
                )
            }

            AppEntryMode.CUSTOMER_APP -> {
                val activeCustomer = customerSession
                if (activeCustomer == null) {
                    CustomerLoginScreen(
                        errorText = authError,
                        onBack = { viewModel.navigateToLanding() },
                        onGoogleLogin = { name, email -> viewModel.loginCustomerWithGoogle(name, email) },
                        onPhoneLogin = { name, phone -> viewModel.loginCustomerWithPhone(name, phone) },
                        onClearError = { viewModel.clearAuthError() }
                    )
                } else {
                    CustomerHomeScreen(
                        customer = activeCustomer,
                        menuItems = menuItems,
                        selectedCategory = selectedCategory,
                        cart = cart,
                        directOrderItem = directOrderItem,
                        scheduledPickupTime = scheduledPickupTime,
                        customerOrders = customerOrders,
                        latestTokenOrder = latestTokenOrder,
                        notifications = customerNotifications,
                        aiBundle = aiBundle,
                        settings = settings,
                        todaySlot = viewModel.todaySlot(),
                        onSelectCategory = viewModel::selectCategory,
                        onAddToCart = viewModel::addToCart,
                        onUpdateCartQty = viewModel::updateCartItemQty,
                        onStartDirectOrder = viewModel::startDirectOrder,
                        onClearDirectOrder = viewModel::clearDirectOrder,
                        onUpdatePickupTime = viewModel::updateScheduledPickupTime,
                        onCheckoutOrder = viewModel::placeCheckoutOrder,
                        onQuickOrderAgain = viewModel::quickOrderAgain,
                        onCancelOrder = viewModel::cancelOrder,
                        onRateOrder = viewModel::submitOrderRating,
                        onSubmitFeedback = viewModel::submitFeedback,
                        onMarkNotificationsRead = viewModel::markNotificationsRead,
                        onSignOut = viewModel::signOutCustomer
                    )
                }
            }

            AppEntryMode.STAFF_APP -> {
                val activeStaff = staffSession
                if (activeStaff == null) {
                    StaffLoginScreen(
                        hasRegisteredStaff = hasRegisteredStaff,
                        hasRegisteredOwner = hasRegisteredOwner,
                        errorText = authError,
                        onBack = { viewModel.navigateToLanding() },
                        onSignIn = { email, pwd -> viewModel.signInStaff(email, pwd) },
                        onRegister = { name, email, pwd, role -> viewModel.registerStaffOrOwner(name, email, pwd, role) },
                        onClearError = { viewModel.clearAuthError() }
                    )
                } else {
                    StaffDashboardScreen(
                        staffSession = activeStaff,
                        menuItems = menuItems,
                        allOrders = allOrders,
                        settings = settings,
                        salesSummary = salesSummary,
                        wastageLogs = wastageLogs,
                        feedbackList = feedbackList,
                        onToggleAudioMute = viewModel::toggleAudioMute,
                        onUpdateOrderStatus = viewModel::updateOrderStatus,
                        onPingCustomerExternal = viewModel::dispatchExternalCustomerPing,
                        onSaveDish = viewModel::saveDish,
                        onDeleteDish = viewModel::deleteDish,
                        onToggleDishAvailability = viewModel::toggleDishAvailability,
                        onToggleDishDay = viewModel::toggleDishDaySchedule,
                        onUpdatePenaltyPercent = viewModel::updatePenaltyPercent,
                        onLogWastage = viewModel::logWastage,
                        onToggleFeedbackResolved = viewModel::toggleFeedbackResolved,
                        onSaveOwnerBank = viewModel::saveOwnerBankAccount,
                        onSignOut = viewModel::signOutStaff
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        )
    }
}
