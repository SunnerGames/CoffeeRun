package ru.coffeerun.app

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.withTransaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val coffee = "Кофе"
const val pastry = "Выпечка"
const val maxQuantity = 20

data class PickupPoint(val id: Int, val name: String, val address: String, val coordinates: String)

val pickupPoints = listOf(
    PickupPoint(1, "ЦУМ", "Пенза, ул. Кирова, 73", "53.198118,45.021307"),
    PickupPoint(2, "Суворовский", "Пенза, ул. Суворова, 144А", "53.202572,44.997861"),
    PickupPoint(3, "Коллаж", "Пенза, просп. Строителей, 1В", "53.220509,44.951670")
)

@Entity(tableName = "pickup_preferences")
data class PickupPreference(@PrimaryKey val id: Int = 1, val pickupId: Int)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey val id: Int,
    val name: String,
    val category: String,
    val description: String,
    val serving: String,
    val price: Int
)

@Entity(tableName = "favorites", foreignKeys = [
    ForeignKey(entity = Product::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.CASCADE)
])
data class Favorite(@PrimaryKey val productId: Int)

@Entity(tableName = "cart", primaryKeys = ["productId", "variant"], foreignKeys = [
    ForeignKey(entity = Product::class, parentColumns = ["id"], childColumns = ["productId"])
])
data class CartItem(val productId: Int, val variant: Int, val quantity: Int)

data class CartLine(
    @Embedded val product: Product,
    val variant: Int,
    val quantity: Int
) {
    val options get() = DrinkVariant.fromId(variant)
    val unitPrice get() = product.price + options.surcharge
    val configuration get() = product.configuration(options)
    val subtotal get() = unitPrice * quantity
}

@Entity(tableName = "orders")
data class CoffeeOrder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val pickupAt: Long,
    val pickupAddress: String,
    val total: Int
)

@Entity(tableName = "order_lines", primaryKeys = ["orderId", "productId", "variant"], foreignKeys = [
    ForeignKey(entity = CoffeeOrder::class, parentColumns = ["id"], childColumns = ["orderId"], onDelete = ForeignKey.CASCADE)
])
data class OrderLine(
    val orderId: Long,
    val productId: Int,
    val variant: Int,
    val configuration: String?,
    val name: String,
    val price: Int,
    val quantity: Int
)

data class OrderDetails(
    @Embedded val order: CoffeeOrder,
    @Relation(parentColumn = "id", entityColumn = "orderId") val lines: List<OrderLine>
)

@Dao
interface CoffeeDao {
    @Query("SELECT pickupId FROM pickup_preferences WHERE id = 1")
    fun selectedPickupId(): Flow<Int?>

    @Upsert suspend fun selectPickup(preference: PickupPreference)

    @Query("SELECT * FROM products ORDER BY id")
    fun products(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun product(id: Int): Product?

    @Query("SELECT productId FROM favorites ORDER BY productId")
    fun favoriteIds(): Flow<List<Int>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE productId = :id)")
    suspend fun isFavorite(id: Int): Boolean

    @Insert suspend fun insertFavorite(favorite: Favorite)

    @Query("DELETE FROM favorites WHERE productId = :id")
    suspend fun deleteFavorite(id: Int)

    @Query("SELECT products.*, cart.variant, cart.quantity FROM cart JOIN products ON products.id = cart.productId ORDER BY products.id, cart.variant")
    fun cart(): Flow<List<CartLine>>

    @Query("SELECT products.*, cart.variant, cart.quantity FROM cart JOIN products ON products.id = cart.productId ORDER BY products.id, cart.variant")
    suspend fun cartSnapshot(): List<CartLine>

    @Query("SELECT quantity FROM cart WHERE productId = :productId AND variant = :variant")
    suspend fun quantity(productId: Int, variant: Int): Int?

    @Upsert suspend fun upsert(item: CartItem)

    @Query("DELETE FROM cart WHERE productId = :productId AND variant = :variant")
    suspend fun deleteLine(productId: Int, variant: Int)

    @Query("DELETE FROM cart")
    suspend fun clearCart()

    @Insert suspend fun insertOrder(order: CoffeeOrder): Long
    @Insert suspend fun insertLines(lines: List<OrderLine>)

    @Query("SELECT * FROM order_lines WHERE orderId = :id ORDER BY productId, variant")
    suspend fun orderLines(id: Long): List<OrderLine>

    @Query("SELECT * FROM orders ORDER BY id DESC")
    fun orders(): Flow<List<CoffeeOrder>>

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :id")
    fun order(id: Long): Flow<List<OrderDetails>>
}

@Database(entities = [Product::class, CartItem::class, CoffeeOrder::class, OrderLine::class, PickupPreference::class, Favorite::class], version = 3)
abstract class CoffeeDatabase : RoomDatabase() {
    abstract fun coffeeDao(): CoffeeDao

    companion object {
        @Volatile private var instance: CoffeeDatabase? = null

        fun get(context: Context): CoffeeDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, CoffeeDatabase::class.java, "coffee-run.db")
                .addCallback(SeedMenu)
                .addMigrations(PickupMigration, CatalogMigration)
                .build()
                .also { instance = it }
        }
    }
}

private object PickupMigration : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS pickup_preferences (id INTEGER NOT NULL, pickupId INTEGER NOT NULL, PRIMARY KEY(id))")
    }
}

private object CatalogMigration : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE cart_new (productId INTEGER NOT NULL, variant INTEGER NOT NULL, quantity INTEGER NOT NULL, PRIMARY KEY(productId, variant), FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE NO ACTION)")
        db.execSQL("INSERT INTO cart_new (productId, variant, quantity) SELECT productId, 0, quantity FROM cart")
        db.execSQL("DROP TABLE cart")
        db.execSQL("ALTER TABLE cart_new RENAME TO cart")
        db.execSQL("CREATE TABLE order_lines_new (orderId INTEGER NOT NULL, productId INTEGER NOT NULL, variant INTEGER NOT NULL, configuration TEXT, name TEXT NOT NULL, price INTEGER NOT NULL, quantity INTEGER NOT NULL, PRIMARY KEY(orderId, productId, variant), FOREIGN KEY(orderId) REFERENCES orders(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("INSERT INTO order_lines_new (orderId, productId, variant, name, price, quantity) SELECT orderId, productId, 0, name, price, quantity FROM order_lines")
        db.execSQL("DROP TABLE order_lines")
        db.execSQL("ALTER TABLE order_lines_new RENAME TO order_lines")
        db.execSQL("CREATE TABLE favorites (productId INTEGER NOT NULL, PRIMARY KEY(productId), FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
        menuProducts.forEach { product ->
            db.execSQL("UPDATE products SET description = ? WHERE id = ?", arrayOf(product.description, product.id))
        }
    }
}

private val menuProducts = listOf(
    Product(1, "Капучино", coffee, "Эспрессо с густой молочной пеной и мягким послевкусием.", "250 мл", 220),
    Product(2, "Флэт уайт", coffee, "Двойной эспрессо с тонкой шелковистой пеной. Вкус кофе выражен сильнее, чем в латте.", "200 мл", 260),
    Product(3, "Латте", coffee, "Мягкий молочный кофе с лёгкой пеной и сливочным вкусом.", "350 мл", 250),
    Product(4, "Американо", coffee, "Чёрный кофе на основе эспрессо. Вкус легче, чем у эспрессо, с лёгкой горчинкой.", "250 мл", 170),
    Product(5, "Круассан", pastry, "Хрустящее слоёное тесто на сливочном масле.", "75 г", 190),
    Product(6, "Булочка с корицей", pastry, "Мягкая сдоба с пряной корицей и сливочной глазурью.", "110 г", 230),
    Product(7, "Шоколадный маффин", pastry, "Мягкий маффин с насыщенным вкусом какао и кусочками шоколада.", "95 г", 210),
    Product(8, "Миндальный круассан", pastry, "Слоёный круассан с миндальным кремом и хрустящими лепестками миндаля.", "110 г", 270)
)

private object SeedMenu : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        menuProducts.forEach { product ->
            db.execSQL(
                "INSERT INTO products (id, name, category, description, serving, price) VALUES (?, ?, ?, ?, ?, ?)",
                arrayOf(product.id, product.name, product.category, product.description, product.serving, product.price)
            )
        }
    }
}

data class RepeatResult(val added: Int, val requested: Int)

class CoffeeRepository(private val database: CoffeeDatabase) {
    private val dao = database.coffeeDao()
    val products = dao.products()
    val cart = dao.cart()
    val orders = dao.orders()
    val favoriteIds = dao.favoriteIds()
    val selectedPickupId = dao.selectedPickupId()
    fun order(id: Long) = dao.order(id)

    suspend fun selectPickup(id: Int) {
        require(pickupPoints.any { it.id == id })
        dao.selectPickup(PickupPreference(pickupId = id))
    }

    suspend fun toggleFavorite(productId: Int) = database.withTransaction {
        if (dao.isFavorite(productId)) dao.deleteFavorite(productId) else dao.insertFavorite(Favorite(productId))
    }

    suspend fun changeQuantity(productId: Int, variant: DrinkVariant, delta: Int) = database.withTransaction {
        val product = checkNotNull(dao.product(productId))
        require(product.supports(variant))
        updateCartQuantity(productId, variant.id, delta)
    }

    private suspend fun updateCartQuantity(productId: Int, variant: Int, delta: Int): Int {
        val current = dao.quantity(productId, variant) ?: 0
        val quantity = (current + delta).coerceIn(0, maxQuantity)
        if (quantity == 0) dao.deleteLine(productId, variant) else dao.upsert(CartItem(productId, variant, quantity))
        return quantity - current
    }

    suspend fun repeatOrder(id: Long): RepeatResult = database.withTransaction {
        val lines = dao.orderLines(id)
        var added = 0
        for (line in lines) {
            val product = dao.product(line.productId) ?: continue
            val variant = DrinkVariant.fromId(line.variant)
            if (product.supports(variant)) added += updateCartQuantity(line.productId, line.variant, line.quantity)
        }
        RepeatResult(added, lines.sumOf { it.quantity })
    }

    suspend fun checkout(pickupAt: Long, pickup: PickupPoint): Long? = database.withTransaction {
        val cart = dao.cartSnapshot()
        if (cart.isEmpty()) return@withTransaction null
        val now = System.currentTimeMillis()
        require(isPickupTimeAvailable(pickupAt, now))
        val id = dao.insertOrder(
            CoffeeOrder(
                createdAt = now,
                pickupAt = pickupAt,
                pickupAddress = pickup.address,
                total = cart.sumOf { it.subtotal }
            )
        )
        dao.insertLines(cart.map {
            OrderLine(id, it.product.id, it.variant, it.configuration, it.product.name, it.unitPrice, it.quantity)
        })
        dao.clearCart()
        id
    }
}

fun rubles(value: Int) = "$value ₽"

private val dateFormat = DateTimeFormatter.ofPattern("d MMMM, HH:mm", Locale.forLanguageTag("ru"))
fun pickupDate(timestamp: Long): String =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(dateFormat)
