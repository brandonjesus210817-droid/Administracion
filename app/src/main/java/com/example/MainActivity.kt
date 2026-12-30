package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppLockManager
import com.example.data.AppLockSettings
import com.example.data.PartCategory
import com.example.data.WorkshopRepository
import com.example.data.signOutUser
import com.example.ui.OrderDraftPrefill
import com.example.ui.UiState
import com.example.ui.WorkshopViewModel
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.OrderFormScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.SuppliersScreen
import com.example.ui.theme.CelFixTheme
import kotlinx.coroutines.launch
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_ORDERS = "orders"
private const val ROUTE_INVENTORY = "inventory"
private const val ROUTE_CUSTOMERS = "customers"
private const val ROUTE_NEW_ORDER = "new_order"
private const val ROUTE_ORDER_DETAIL = "order_detail/{orderId}"
private const val ROUTE_POS = "pos"
private const val ROUTE_SUPPLIERS = "suppliers"

private data class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val MAIN_TABS = listOf(
    MainTab(ROUTE_DASHBOARD, "Panel", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    MainTab(ROUTE_ORDERS, "Órdenes", Icons.Filled.Build, Icons.Outlined.Build, "nav_orders"),
    MainTab(ROUTE_INVENTORY, "Stock", Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_inventory"),
    MainTab(ROUTE_CUSTOMERS, "Clientes", Icons.Filled.People, Icons.Outlined.People, "nav_customers")
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CelFixTheme {
                AppContent(activity = this)
            }
        }
    }
}

@Composable
private fun AppContent(activity: FragmentActivity) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appLockManager = remember(context) { AppLockManager(context.applicationContext) }
    val appLockSettings by appLockManager.settingsFlow.collectAsStateWithLifecycle(
        initialValue = AppLockSettings()
    )
    val canUseBiometric = remember(context) { appLockManager.isBiometricAvailable() }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isSessionUnlocked by remember { mutableStateOf(false) }
    var initialLockEvaluated by remember { mutableStateOf(false) }
    var isBiometricPromptActive by remember { mutableStateOf(false) }

    LaunchedEffect(appLockSettings.isLoaded) {
        if (appLockSettings.isLoaded && !initialLockEvaluated) {
            initialLockEvaluated = true
            isSessionUnlocked = !appLockSettings.isActivelyProtecting
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, appLockSettings.isActivelyProtecting, appLockSettings.lockOnBackground) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP &&
                appLockSettings.isActivelyProtecting &&
                appLockSettings.lockOnBackground &&
                !isBiometricPromptActive
            ) {
                isSessionUnlocked = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else if (!appLockSettings.isLoaded) {
        Box(modifier = Modifier.fillMaxSize())
    } else if (appLockSettings.isActivelyProtecting && !isSessionUnlocked) {
        AppLockScreen(
            settings = appLockSettings,
            canUseBiometric = canUseBiometric,
            appLockManager = appLockManager,
            onRequestBiometric = { onSuccess, onError ->
                isBiometricPromptActive = true
                AppLockManager.showBiometricPrompt(
                    activity = activity,
                    onSuccess = {
                        isBiometricPromptActive = false
                        onSuccess()
                    },
                    onError = { err ->
                        isBiometricPromptActive = false
                        onError(err)
                    }
                )
            },
            onUnlocked = { isSessionUnlocked = true },
            onResetAndSignOut = {
                scope.launch {
                    appLockManager.disableAndClearLock()
                    isSessionUnlocked = false
                    signOutUser(CredentialManager.create(context), scope)
                }
            }
        )
    } else {
        key(user.uid) {
            WorkshopAppRoot(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
                appLockSettings = appLockSettings,
                canUseBiometric = canUseBiometric,
                appLockManager = appLockManager,
                onLockNow = { isSessionUnlocked = false }
            )
        }
    }
}

@Composable
private fun WorkshopAppRoot(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    appLockSettings: AppLockSettings,
    canUseBiometric: Boolean,
    appLockManager: AppLockManager,
    onLockNow: () -> Unit
) {
    val viewModel: WorkshopViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WorkshopViewModel(
                    repository = WorkshopRepository(db),
                    currentUserId = currentUserId,
                    currentUserDisplayName = userDisplayName
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val partsState by viewModel.partsState.collectAsStateWithLifecycle()
    val salesState by viewModel.salesState.collectAsStateWithLifecycle()
    val suppliersState by viewModel.suppliersState.collectAsStateWithLifecycle()
    val selectedOrderStatus by viewModel.selectedOrderStatusFilter.collectAsStateWithLifecycle()
    val showOnlyLowStock by viewModel.showOnlyLowStock.collectAsStateWithLifecycle()
    val orderPrefill by viewModel.orderDraftPrefill.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    var posInitialCategory by remember { mutableStateOf<PartCategory?>(PartCategory.ACCESORIOS) }

    val profile = (profileState as? UiState.Success)?.data
    val currency = profile?.currency ?: "$"
    val defaultWarrantyDays = profile?.defaultWarrantyDays ?: 30L
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val suppliers = (suppliersState as? UiState.Success)?.data.orEmpty()

    var showSettings by remember { mutableStateOf(false) }
    var openPartEditorTrigger by remember { mutableIntStateOf(0) }
    var openCustomerEditorTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isTopLevelRoute = MAIN_TABS.any { it.route == currentRoute }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (isTopLevelRoute && !useNavigationRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (isTopLevelRoute) {
                    FloatingActionButton(
                        onClick = {
                            when (currentRoute) {
                                ROUTE_INVENTORY -> openPartEditorTrigger++
                                ROUTE_CUSTOMERS -> openCustomerEditorTrigger++
                                else -> {
                                    viewModel.clearOrderPrefill()
                                    navController.navigate(ROUTE_NEW_ORDER)
                                }
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("main_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = when (currentRoute) {
                                ROUTE_INVENTORY -> "Nuevo repuesto"
                                ROUTE_CUSTOMERS -> "Nuevo cliente"
                                else -> "Nueva orden"
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelRoute && useNavigationRail) {
                    NavigationRail {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier.widthIn(max = 820.dp)
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                profile = profile,
                                ordersState = ordersState,
                                partsState = partsState,
                                onNewOrder = {
                                    viewModel.clearOrderPrefill()
                                    navController.navigate(ROUTE_NEW_ORDER)
                                },
                                onOpenOrder = { order ->
                                    navController.navigate("order_detail/${order.id}")
                                },
                                onFilterOrdersByStatus = { status ->
                                    viewModel.setOrderStatusFilter(status)
                                    navigateToTab(ROUTE_ORDERS)
                                },
                                onOpenLowStockInventory = {
                                    viewModel.setShowOnlyLowStock(true)
                                    navigateToTab(ROUTE_INVENTORY)
                                },
                                onOpenSettings = { showSettings = true },
                                onOpenPos = {
                                    posInitialCategory = PartCategory.ACCESORIOS
                                    navController.navigate(ROUTE_POS)
                                }
                            )
                        }

                        composable(ROUTE_ORDERS) {
                            OrdersScreen(
                                ordersState = ordersState,
                                selectedStatus = selectedOrderStatus,
                                currency = currency,
                                onSelectStatus = viewModel::setOrderStatusFilter,
                                onOpenOrder = { order ->
                                    navController.navigate("order_detail/${order.id}")
                                },
                                onNewOrder = {
                                    viewModel.clearOrderPrefill()
                                    navController.navigate(ROUTE_NEW_ORDER)
                                }
                            )
                        }

                        composable(ROUTE_INVENTORY) {
                            InventoryScreen(
                                partsState = partsState,
                                showOnlyLowStock = showOnlyLowStock,
                                currency = currency,
                                isSaving = isSaving,
                                onToggleLowStock = viewModel::setShowOnlyLowStock,
                                onAdjustStock = viewModel::adjustPartStock,
                                onSavePart = viewModel::savePart,
                                onDeletePart = viewModel::deletePart,
                                onOpenPos = { cat ->
                                    posInitialCategory = cat ?: PartCategory.ACCESORIOS
                                    navController.navigate(ROUTE_POS)
                                },
                                suppliers = suppliers,
                                onOpenSuppliers = {
                                    navController.navigate(ROUTE_SUPPLIERS)
                                },
                                openEditorTrigger = openPartEditorTrigger
                            )
                        }

                        composable(ROUTE_SUPPLIERS) {
                            SuppliersScreen(
                                suppliersState = suppliersState,
                                partsState = partsState,
                                currency = currency,
                                isSaving = isSaving,
                                onBack = { navController.popBackStack() },
                                onSaveSupplier = viewModel::saveSupplier,
                                onDeleteSupplier = viewModel::deleteSupplier,
                                onUpdatePartPricing = viewModel::updatePartPricing
                            )
                        }

                        composable(ROUTE_POS) {
                            PosScreen(
                                partsState = partsState,
                                salesState = salesState,
                                profile = profile,
                                isSaving = isSaving,
                                initialCategoryFilter = posInitialCategory,
                                onBack = { navController.popBackStack() },
                                onCompleteSale = viewModel::completePosSale,
                                onDeleteSale = viewModel::deleteSale
                            )
                        }

                        composable(ROUTE_CUSTOMERS) {
                            CustomersScreen(
                                customersState = customersState,
                                orders = orders,
                                isSaving = isSaving,
                                onCreateOrderForCustomer = { customer ->
                                    viewModel.setOrderPrefill(
                                        OrderDraftPrefill(
                                            customerId = customer.id,
                                            customerName = customer.name,
                                            customerPhone = customer.phone
                                        )
                                    )
                                    navController.navigate(ROUTE_NEW_ORDER)
                                },
                                onSaveCustomer = viewModel::saveCustomer,
                                onDeleteCustomer = viewModel::deleteCustomer,
                                openEditorTrigger = openCustomerEditorTrigger
                            )
                        }

                        composable(ROUTE_NEW_ORDER) {
                            OrderFormScreen(
                                customers = customers,
                                profile = profile,
                                prefill = orderPrefill,
                                defaultWarrantyDays = defaultWarrantyDays,
                                currency = currency,
                                isSaving = isSaving,
                                onBack = { navController.popBackStack() },
                                onOpenCreatedOrder = { createdOrderId ->
                                    navController.navigate("order_detail/$createdOrderId") {
                                        popUpTo(ROUTE_NEW_ORDER) { inclusive = true }
                                    }
                                },
                                onSubmit = { custId, custName, custPhone, brand, model, color, imei, lockNote,
                                             condition, issue, diagnosis, notes, delivery, priority, labor,
                                             partsCost, deposit, warranty, saveCust, customFolio,
                                             frontPhoto, rearPhoto, onCreated ->
                                    viewModel.createOrder(
                                        customerId = custId,
                                        customerName = custName,
                                        customerPhone = custPhone,
                                        brand = brand,
                                        model = model,
                                        color = color,
                                        imei = imei,
                                        lockNote = lockNote,
                                        physicalCondition = condition,
                                        issue = issue,
                                        diagnosis = diagnosis,
                                        techNotes = notes,
                                        estimatedDelivery = delivery,
                                        priority = priority,
                                        laborCost = labor,
                                        partsCost = partsCost,
                                        deposit = deposit,
                                        warrantyDays = warranty,
                                        saveCustomerIfNew = saveCust,
                                        customFolio = customFolio,
                                        frontPhoto = frontPhoto,
                                        rearPhoto = rearPhoto,
                                        onSuccess = { created ->
                                            onCreated(created.orderId, created.folio)
                                        }
                                    )
                                }
                            )
                        }

                        composable(
                            route = ROUTE_ORDER_DETAIL,
                            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                        ) { entry ->
                            val orderId = entry.arguments?.getString("orderId").orEmpty()
                            val order = orders.firstOrNull { it.id == orderId }
                            if (order != null) {
                                OrderDetailScreen(
                                    order = order,
                                    profile = profile,
                                    isSaving = isSaving,
                                    onBack = { navController.popBackStack() },
                                    onStatusChange = { status, markPaid ->
                                        viewModel.updateOrderStatus(order, status, markPaid)
                                    },
                                    onSaveDetails = { diagnosis, notes, delivery, priority, labor, partsCost, deposit, warranty ->
                                        viewModel.updateOrderDetails(
                                            order.id, diagnosis, notes, delivery, priority,
                                            labor, partsCost, deposit, warranty
                                        )
                                    },
                                    onAddPayment = { amount ->
                                        viewModel.addOrderPayment(order, amount)
                                    },
                                    onUpdatePhotos = { frontPhoto, rearPhoto ->
                                        viewModel.updateOrderPhotos(order.id, frontPhoto, rearPhoto)
                                    },
                                    onDelete = {
                                        viewModel.deleteOrder(order.id) {
                                            navController.popBackStack()
                                        }
                                    }
                                )
                            } else {
                                LaunchedEffect(orderId, ordersState) {
                                    if (ordersState is UiState.Success) {
                                        navController.popBackStack()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            profile = profile,
            userEmail = userEmail,
            isSaving = isSaving,
            appLockSettings = appLockSettings,
            canUseBiometric = canUseBiometric,
            appLockManager = appLockManager,
            onLockNow = onLockNow,
            onDismiss = { showSettings = false },
            onSave = { shopName, phone, address, curr, warranty, footer ->
                viewModel.saveProfile(shopName, phone, address, curr, warranty, footer) {
                    showSettings = false
                }
            },
            onSignOut = {
                showSettings = false
                signOutUser(CredentialManager.create(context), scope)
            }
        )
    }
}
