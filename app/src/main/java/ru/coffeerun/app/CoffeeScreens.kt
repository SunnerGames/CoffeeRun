@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package ru.coffeerun.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val light = lightColorScheme(
    primary = Color(0xFF6D3824), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBCA), onPrimaryContainer = Color(0xFF351001),
    secondary = Color(0xFF526143), secondaryContainer = Color(0xFFDCEACB),
    onSecondaryContainer = Color(0xFF192813),
    background = Color(0xFFFFF8F3), onBackground = Color(0xFF281A16),
    surface = Color(0xFFFFF8F3), onSurface = Color(0xFF281A16),
    surfaceContainer = Color(0xFFF9EDE5), surfaceContainerHigh = Color(0xFFF3E6DE),
    onSurfaceVariant = Color(0xFF56443D), outline = Color(0xFF83716A)
)

private val dark = darkColorScheme(
    primary = Color(0xFFFFB69A), onPrimary = Color(0xFF4D210E),
    primaryContainer = Color(0xFF673521), onPrimaryContainer = Color(0xFFFFDBCA),
    secondary = Color(0xFFC1CEB0), secondaryContainer = Color(0xFF3B4B30),
    onSecondaryContainer = Color(0xFFDCEACB),
    background = Color(0xFF1E1512), onBackground = Color(0xFFF5E3DA),
    surface = Color(0xFF1E1512), onSurface = Color(0xFFF5E3DA),
    surfaceContainer = Color(0xFF302420), surfaceContainerHigh = Color(0xFF3A2D28),
    onSurfaceVariant = Color(0xFFDCC5BA), outline = Color(0xFFA99288)
)

private val baseType = Typography()
private val coffeeType = baseType.copy(
    headlineLarge = baseType.headlineLarge.copy(fontFamily = FontFamily.Serif),
    headlineMedium = baseType.headlineMedium.copy(fontFamily = FontFamily.Serif),
    titleLarge = baseType.titleLarge.copy(fontWeight = FontWeight.SemiBold)
)

@Composable
fun CoffeeRunTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) dark else light, typography = coffeeType, content = content)
}

private val pagePadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)

@Composable
fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = "Загрузка" })
    }
}

@Composable
fun EmptyScreen(title: String, description: String, action: (() -> Unit)? = null) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(description, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (action != null) Button(onClick = action) { Text("Перейти в меню") }
        }
    }
}

@Composable
fun Page(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(pagePadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
private fun MenuPhoto(height: Int) {
    Image(
        painterResource(R.drawable.menu_banner),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape(24.dp))
    )
}

@Composable
fun MenuScreen(products: List<Product>?, favorites: Set<Int>, toggleFavorite: (Int) -> Unit, openProduct: (Int) -> Unit) {
    if (products == null) {
        Loading()
        return
    }
    var category by rememberSaveable { mutableStateOf("Всё меню") }
    val visible = products.filter {
        when (category) {
            "Всё меню" -> true
            "Избранное" -> it.id in favorites
            else -> it.category == category
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            contentPadding = pagePadding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuPhoto(175)
                    Text("Кофе с собой", style = MaterialTheme.typography.headlineLarge)
                    Caption("Предзаказ к удобному времени. Оплата при получении.")
                }
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Всё меню", coffee, pastry, "Избранное").forEach { label ->
                        FilterChip(
                            selected = category == label,
                            onClick = { category = label },
                            label = { Text(label) }
                        )
                    }
                }
            }
            if (category == "Избранное" && visible.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("В избранном пока пусто", style = MaterialTheme.typography.titleLarge)
                        Caption("Нажмите на сердечко рядом с любимым товаром.")
                    }
                }
            }
            items(visible, key = { it.id }) { product ->
                Card(onClick = { openProduct(product.id) }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProductPhoto(product, Modifier.size(72.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(product.name, style = MaterialTheme.typography.titleMedium)
                            Caption(product.serving)
                            Text(rubles(product.price), style = MaterialTheme.typography.labelLarge)
                        }
                        FavoriteButton(product.name, product.id in favorites) { toggleFavorite(product.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteButton(name: String, favorite: Boolean, toggle: () -> Unit) {
    IconButton(onClick = toggle) {
        Icon(
            if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = if (favorite) "Убрать из избранного: $name" else "В избранное: $name",
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun ProductScreen(
    products: List<Product>?,
    id: Int,
    quantities: Map<DrinkVariant, Int>,
    canOpenCart: Boolean,
    favorite: Boolean,
    toggleFavorite: () -> Unit,
    changeQuantity: (DrinkVariant, Int) -> Unit,
    openCart: () -> Unit
) {
    if (products == null) {
        Loading()
        return
    }
    val product = products.firstOrNull { it.id == id }
    if (product == null) {
        EmptyScreen("Товар не найден", "Откройте другую позицию в меню.")
        return
    }
    var large by rememberSaveable(id) { mutableStateOf(false) }
    var oatMilk by rememberSaveable(id) { mutableStateOf(false) }
    val variant = DrinkVariant.of(large, oatMilk)
    val chosenQuantity = quantities[variant] ?: 0
    var pendingQuantity by remember(id, variant) { mutableStateOf<Int?>(null) }
    var justAdded by remember(id, variant) { mutableStateOf(false) }
    LaunchedEffect(id, variant, chosenQuantity) {
        val before = pendingQuantity
        if (before != null && chosenQuantity > before) {
            pendingQuantity = null
            justAdded = true
            delay(2_500)
        }
        justAdded = false
    }

    fun increaseQuantity() {
        pendingQuantity = chosenQuantity
        changeQuantity(variant, 1)
    }

    Column(Modifier.fillMaxSize()) {
        Page(Modifier.weight(1f)) {
            ProductPhoto(product, Modifier.fillMaxWidth().aspectRatio(1.25f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(product.name, Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
                FavoriteButton(product.name, favorite, toggleFavorite)
            }
            Caption("${product.category} · ${product.serving}")
            Text(product.description)
            product.largeServing?.let { bigServing ->
                DrinkChoice("Объём", product.serving, "$bigServing +${rubles(largeSurcharge)}", large) { large = it }
            }
            if (product.hasMilkOptions) {
                DrinkChoice("Молоко", "Обычное", "Овсяное +${rubles(oatSurcharge)}", oatMilk) { oatMilk = it }
            }
        }
        Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer) {
            Box(contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            rubles(product.price + variant.surcharge),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            if (justAdded) "Добавлено" else "",
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                        if (chosenQuantity == 0) {
                            Button(onClick = ::increaseQuantity, modifier = Modifier.fillMaxWidth()) {
                                Text("Добавить в корзину")
                            }
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = ButtonDefaults.shape
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            pendingQuantity = null
                                            justAdded = false
                                            changeQuantity(variant, -1)
                                        },
                                        modifier = Modifier.semantics { contentDescription = "Уменьшить количество" }
                                    ) {
                                        Text("−", style = MaterialTheme.typography.titleLarge)
                                    }
                                    Text(
                                        "$chosenQuantity шт.",
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    IconButton(onClick = ::increaseQuantity, enabled = chosenQuantity < maxQuantity) {
                                        Icon(Icons.Default.Add, contentDescription = "Увеличить количество")
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = openCart, enabled = canOpenCart, modifier = Modifier.fillMaxWidth()) {
                        Text("Перейти в корзину")
                    }
                }
            }
        }
    }
}

@Composable
private fun DrinkChoice(label: String, standard: String, alternative: String, selected: Boolean, choose: (Boolean) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !selected, onClick = { choose(false) }, label = { Text(standard) })
            FilterChip(selected = selected, onClick = { choose(true) }, label = { Text(alternative) })
        }
    }
}

@Composable
fun CartScreen(
    cart: List<CartLine>?,
    submitting: Boolean,
    pickup: PickupPoint,
    selectPickup: (Int) -> Unit,
    change: (Int, DrinkVariant, Int) -> Unit,
    checkout: (Long, PickupPoint) -> Unit,
    openMenu: () -> Unit
) {
    if (cart == null) {
        Loading()
        return
    }
    if (cart.isEmpty()) {
        EmptyScreen("Корзина пуста", "Добавьте кофе или выпечку из меню.", openMenu)
        return
    }
    var minutes by rememberSaveable { mutableStateOf(pickupOptions.first()) }
    var customTime by rememberSaveable { mutableStateOf<Long?>(null) }
    var showTime by rememberSaveable { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var confirmedPickupId by rememberSaveable { mutableStateOf(pickup.id) }
    var confirmedTime by rememberSaveable { mutableStateOf(0L) }
    var now by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val timeAvailable = isPickupTimeAvailable(customTime ?: (now + minutes * 60_000L), now)
    val total = cart.sumOf { it.subtotal }

    Page {
        Text("Ваш предзаказ", style = MaterialTheme.typography.headlineMedium)
        cart.forEach { line ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    PriceRow(line.product.name, rubles(line.subtotal))
                    line.configuration?.let { Caption(it) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { change(line.product.id, line.options, -1) },
                            enabled = !submitting,
                            modifier = Modifier.semantics { contentDescription = "Уменьшить количество: ${line.product.name}" }
                        ) { Text("−", style = MaterialTheme.typography.titleLarge) }
                        Text(line.quantity.toString(), modifier = Modifier.padding(horizontal = 8.dp))
                        IconButton(onClick = { change(line.product.id, line.options, 1) }, enabled = !submitting && line.quantity < maxQuantity) {
                            Icon(Icons.Default.Add, contentDescription = "Увеличить количество: ${line.product.name}")
                        }
                    }
                }
            }
        }
        Text("Когда заберёте?", style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pickupOptions.forEach { option ->
                FilterChip(
                    selected = customTime == null && minutes == option,
                    onClick = { minutes = option; customTime = null },
                    enabled = !submitting && isPickupTimeAvailable(now + option * 60_000L, now),
                    label = { Text("Через $option мин") }
                )
            }
            FilterChip(selected = customTime != null, onClick = { showTime = true },
                enabled = !submitting, label = { Text("Другое время") })
        }
        customTime?.let { Caption("Забрать ${pickupDate(it)}") }
        if (!timeAvailable) Caption("Самовывоз с 07:00 до 21:00. Выберите доступное время.")
        PickupSelector(pickup, selectPickup, enabled = !submitting)
        HorizontalDivider()
        PriceRow("Итого", rubles(total))
        Button(onClick = {
            now = System.currentTimeMillis()
            val chosen = customTime ?: (now + minutes * 60_000L)
            if (isPickupTimeAvailable(chosen, now)) {
                confirmedPickupId = pickup.id
                confirmedTime = chosen
                confirm = true
            }
        }, enabled = !submitting && timeAvailable, modifier = Modifier.fillMaxWidth()) {
            Text(if (submitting) "Сохраняем заказ…" else "Оформить предзаказ")
        }
    }
    if (showTime) {
        PickupTimeDialog(now, customTime, close = { showTime = false }, choose = { chosen ->
            customTime = chosen
            showTime = false
        })
    }
    if (confirm) {
        val confirmedPickup = pickupPoints.first { it.id == confirmedPickupId }
        val stillAvailable = isPickupTimeAvailable(confirmedTime, now)
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Подтвердите предзаказ") },
            text = {
                Text(if (stillAvailable) {
                    "Забрать ${pickupDate(confirmedTime)}.\n${confirmedPickup.address}\n\nК оплате при получении — ${rubles(total)}."
                } else {
                    "Выбранное время уже недоступно. Вернитесь в корзину и выберите новое."
                })
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Назад") } },
            confirmButton = {
                TextButton(enabled = stillAvailable, onClick = {
                    confirm = false
                    checkout(confirmedTime, confirmedPickup)
                }) { Text("Подтвердить") }
            }
        )
    }
}

@Composable
fun PickupSelector(pickup: PickupPoint, selectPickup: (Int) -> Unit, enabled: Boolean = true) {
    var showPoints by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Точка самовывоза", style = MaterialTheme.typography.titleLarge)
        Caption(pickup.address)
        OutlinedButton(
            onClick = { showPoints = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Выбрать точку самовывоза") }
    }
    if (showPoints) {
        AlertDialog(
            onDismissRequest = { showPoints = false },
            title = { Text("Точки самовывоза в Пензе") },
            text = {
                Column(Modifier.selectableGroup()) {
                    pickupPoints.forEach { point ->
                        val selected = point.id == pickup.id
                        Row(
                            Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton) {
                                selectPickup(point.id)
                                showPoints = false
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Column {
                                Text(point.name, style = MaterialTheme.typography.titleMedium)
                                Caption(point.address)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPoints = false }) { Text("Закрыть") } }
        )
    }
}

@Composable
fun OrdersScreen(orders: List<CoffeeOrder>?, openOrder: (Long) -> Unit, openMenu: () -> Unit) {
    if (orders == null) {
        Loading()
        return
    }
    if (orders.isEmpty()) {
        EmptyScreen("Пока нет заказов", "После оформления предзаказы появятся здесь.", openMenu)
        return
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            contentPadding = pagePadding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(orders, key = { it.id }) { order ->
                Card(onClick = { openOrder(order.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PriceRow("Заказ №${order.id}", rubles(order.total))
                        Caption("Самовывоз · ${pickupDate(order.pickupAt)}")
                    }
                }
            }
        }
    }
}

@Composable
fun OrderScreen(result: List<OrderDetails>?, repeating: Boolean, repeat: (Long) -> Unit, showMessage: (String) -> Unit) {
    if (result == null) {
        Loading()
        return
    }
    val details = result.singleOrNull()
    if (details == null) {
        EmptyScreen("Заказ не найден", "Вернитесь к списку заказов.")
        return
    }
    val order = details.order
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preparingReceipt by remember(order.id) { mutableStateOf(false) }
    Page {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Check, contentDescription = null)
                Text("Заказ №${order.id}", style = MaterialTheme.typography.headlineMedium)
                Text("Забрать ${pickupDate(order.pickupAt)}")
                Text(order.pickupAddress)
            }
        }
        Text("Состав заказа", style = MaterialTheme.typography.titleLarge)
        details.lines.sortedWith(compareBy(OrderLine::productId, OrderLine::variant)).forEach { line ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PriceRow("${line.name} × ${line.quantity}", rubles(line.price * line.quantity))
                line.configuration?.let { Caption(it) }
            }
        }
        HorizontalDivider()
        PriceRow("К оплате при получении", rubles(order.total))
        Button(onClick = { repeat(order.id) }, enabled = !repeating, modifier = Modifier.fillMaxWidth()) {
            Text(if (repeating) "Добавляем позиции…" else "Повторить заказ")
        }
        ActionButton("Маршрут в Яндекс Картах", Icons.Default.LocationOn) {
            openDirections(context, order.pickupAddress, showMessage)
        }
        ActionButton("Поделиться чеком", Icons.Default.Share, enabled = !preparingReceipt) {
            if (!preparingReceipt) {
                preparingReceipt = true
                scope.launch {
                    try {
                        shareReceipt(context, details, showMessage)
                    } finally {
                        preparingReceipt = false
                    }
                }
            }
        }
    }
}

@Composable
fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun PriceRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ActionButton(label: String, icon: ImageVector, enabled: Boolean = true, action: () -> Unit) {
    OutlinedButton(onClick = action, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(label, modifier = Modifier.padding(start = 8.dp))
    }
}
