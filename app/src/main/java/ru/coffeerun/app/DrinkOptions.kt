package ru.coffeerun.app

enum class DrinkVariant(val id: Int, val large: Boolean, val oatMilk: Boolean) {
    Standard(0, false, false),
    Large(1, true, false),
    Oat(2, false, true),
    LargeOat(3, true, true);

    val surcharge: Int get() = (if (large) largeSurcharge else 0) + (if (oatMilk) oatSurcharge else 0)

    companion object {
        fun fromId(id: Int) = entries.first { it.id == id }
        fun of(large: Boolean, oatMilk: Boolean) = entries.first { it.large == large && it.oatMilk == oatMilk }
    }
}

const val largeSurcharge = 40
const val oatSurcharge = 50

val Product.largeServing: String?
    get() = when (id) {
        1, 4 -> "350 мл"
        2 -> "300 мл"
        3 -> "450 мл"
        else -> null
    }

val Product.hasMilkOptions: Boolean get() = id in 1..3

fun Product.supports(variant: DrinkVariant): Boolean =
    (!variant.large || largeServing != null) && (!variant.oatMilk || hasMilkOptions)

fun Product.configuration(variant: DrinkVariant): String? {
    if (category != coffee) return null
    val volume = if (variant.large) checkNotNull(largeServing) else serving
    val milk = when {
        variant.oatMilk -> "Овсяное молоко"
        hasMilkOptions -> "Обычное молоко"
        else -> return volume
    }
    return "$volume · $milk"
}
