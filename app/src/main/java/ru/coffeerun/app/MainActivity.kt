package ru.coffeerun.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val model by viewModels<CoffeeViewModel> {
        viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                CoffeeViewModel(CoffeeRepository(CoffeeDatabase.get(app)))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { CoffeeRunTheme { MenuCatalog { CoffeeRun(model) } } }
    }
}

class CoffeeViewModel(private val repository: CoffeeRepository) : ViewModel() {
    val products = repository.products
    val cart = repository.cart
    val orders = repository.orders
    val favoriteIds = repository.favoriteIds
    val selectedPickupId = repository.selectedPickupId
    fun order(id: Long) = repository.order(id)

    private val submitting = MutableStateFlow(false)
    val checkoutInProgress = submitting.asStateFlow()
    private val repeating = MutableStateFlow(false)
    val repeatInProgress = repeating.asStateFlow()
    private val events = Channel<CoffeeEvent>(Channel.BUFFERED)
    val eventFlow = events.receiveAsFlow()

    fun changeQuantity(id: Int, variant: DrinkVariant, delta: Int) {
        viewModelScope.launch {
            safely("Не удалось обновить корзину") { repository.changeQuantity(id, variant, delta) }
        }
    }

    fun toggleFavorite(id: Int) {
        viewModelScope.launch {
            safely("Не удалось обновить избранное") { repository.toggleFavorite(id) }
        }
    }

    fun repeatOrder(id: Long) {
        if (!repeating.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                safely("Не удалось повторить заказ") {
                    val result = repository.repeatOrder(id)
                    if (result.added == 0) {
                        events.send(CoffeeEvent.Message("Позиции недоступны или в корзине достигнут лимит"))
                    } else {
                        events.send(CoffeeEvent.Repeat(result.added < result.requested))
                    }
                }
            } finally {
                repeating.value = false
            }
        }
    }

    fun selectPickup(id: Int) {
        viewModelScope.launch {
            safely("Не удалось сохранить точку самовывоза") { repository.selectPickup(id) }
        }
    }

    fun checkout(pickupAt: Long, pickup: PickupPoint) {
        if (!submitting.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                safely("Не удалось оформить заказ") {
                    if (!isPickupTimeAvailable(pickupAt)) {
                        events.send(CoffeeEvent.Message("Время самовывоза недоступно. Выберите другое время."))
                        return@safely
                    }
                    val id = repository.checkout(pickupAt, pickup)
                    events.send(if (id == null) CoffeeEvent.Message("Корзина пуста") else CoffeeEvent.Checkout(id))
                }
            } finally {
                submitting.value = false
            }
        }
    }

    private suspend fun safely(message: String, action: suspend () -> Unit) {
        try {
            action()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            events.send(CoffeeEvent.Message(message))
        }
    }
}

sealed interface CoffeeEvent {
    data class Checkout(val orderId: Long) : CoffeeEvent
    data class Repeat(val partial: Boolean) : CoffeeEvent
    data class Message(val text: String) : CoffeeEvent
}

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Menu("menu", "Меню", Icons.Filled.Home),
    Cart("cart", "Корзина", Icons.Filled.ShoppingCart),
    Orders("orders", "Заказы", Icons.AutoMirrored.Filled.List),
    Profile("profile", "Профиль", Icons.Filled.Person)
}

private const val productRoute = "product/{id}"
private const val orderRoute = "order/{id}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoffeeRun(model: CoffeeViewModel) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { scope.launch { snackbar.showSnackbar(it) } }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: Tab.Menu.route
    val cart by model.cart.collectAsStateWithLifecycle(initialValue = null)
    val cartCount = cart?.sumOf { it.quantity } ?: 0
    val checkoutInProgress by model.checkoutInProgress.collectAsStateWithLifecycle()
    val repeatInProgress by model.repeatInProgress.collectAsStateWithLifecycle()
    val favoriteIds by model.favoriteIds.collectAsStateWithLifecycle(initialValue = emptyList())
    val favorites = remember(favoriteIds) { favoriteIds.toSet() }
    val selectedPickupId by model.selectedPickupId.collectAsStateWithLifecycle(initialValue = null)
    val pickup = pickupPoints.firstOrNull { it.id == selectedPickupId } ?: pickupPoints.first()

    fun openTab(tab: Tab) {
        nav.navigate(tab.route) {
            popUpTo(Tab.Menu.route)
            launchSingleTop = true
        }
    }

    LaunchedEffect(model, nav) {
        model.eventFlow.collect { event ->
            when (event) {
                is CoffeeEvent.Message -> showMessage(event.text)
                is CoffeeEvent.Repeat -> {
                    openTab(Tab.Cart)
                    showMessage(if (event.partial) "Часть позиций добавлена. Проверьте корзину." else "Позиции добавлены. Выберите время самовывоза.")
                }
                is CoffeeEvent.Checkout -> {
                    openTab(Tab.Orders)
                    nav.navigate("order/${event.orderId}")
                    showMessage("Предзаказ сохранён")
                }
            }
        }
    }

    val detail = route == productRoute || route == orderRoute
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (route) {
                            Tab.Menu.route -> "CoffeeRun"
                            productRoute -> "О продукте"
                            orderRoute -> "Детали заказа"
                            else -> Tab.entries.first { it.route == route }.label
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    if (detail) {
                        IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!detail) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { openTab(tab) },
                            label = { Text(tab.label) },
                            icon = {
                                BadgedBox(badge = {
                                    if (tab == Tab.Cart && cartCount > 0) Badge { Text(cartCount.toString()) }
                                }) { Icon(tab.icon, contentDescription = null) }
                            }
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Tab.Menu.route,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            composable(Tab.Menu.route) {
                val products by model.products.collectAsStateWithLifecycle(initialValue = null)
                MenuScreen(products, favorites, model::toggleFavorite, { nav.navigate("product/$it") })
            }
            composable(productRoute, arguments = listOf(navArgument("id") { type = NavType.IntType })) { screen ->
                val id = checkNotNull(screen.arguments).getInt("id")
                val products by model.products.collectAsStateWithLifecycle(initialValue = null)
                ProductScreen(
                    products = products,
                    id = id,
                    quantities = cart.orEmpty().filter { it.product.id == id }.associate { it.options to it.quantity },
                    canOpenCart = cartCount > 0,
                    favorite = id in favorites,
                    toggleFavorite = { model.toggleFavorite(id) },
                    changeQuantity = { variant, delta -> model.changeQuantity(id, variant, delta) },
                    openCart = { openTab(Tab.Cart) }
                )
            }
            composable(Tab.Cart.route) {
                CartScreen(cart, checkoutInProgress, pickup, model::selectPickup,
                    model::changeQuantity, model::checkout, { openTab(Tab.Menu) })
            }
            composable(Tab.Orders.route) {
                val orders by model.orders.collectAsStateWithLifecycle(initialValue = null)
                OrdersScreen(orders, { nav.navigate("order/$it") }, { openTab(Tab.Menu) })
            }
            composable(orderRoute, arguments = listOf(navArgument("id") { type = NavType.LongType })) { screen ->
                val id = checkNotNull(screen.arguments).getLong("id")
                val orderFlow = remember(id) { model.order(id) }
                val result by orderFlow.collectAsStateWithLifecycle(initialValue = null)
                OrderScreen(result, repeatInProgress, model::repeatOrder, showMessage)
            }
            composable(Tab.Profile.route) { ProfileScreen(pickup, model::selectPickup, showMessage) }
        }
    }
}
