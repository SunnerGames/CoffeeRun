package ru.coffeerun.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

private val LocalMenuCatalog = staticCompositionLocalOf<ImageBitmap> { error("Menu catalog not loaded") }

@Composable
fun MenuCatalog(content: @Composable () -> Unit) {
    val catalog = ImageBitmap.imageResource(R.drawable.menu_catalog)
    CompositionLocalProvider(LocalMenuCatalog provides catalog, content = content)
}

@Composable
fun ProductPhoto(product: Product, modifier: Modifier) {
    val catalog = LocalMenuCatalog.current
    val painter = remember(catalog, product.id) {
        val index = product.id - 1
        val column = index % 4
        val row = index / 4
        val left = catalog.width * column / 4
        val top = catalog.height * row / 2
        val right = catalog.width * (column + 1) / 4
        val bottom = catalog.height * (row + 1) / 2
        BitmapPainter(catalog, IntOffset(left, top), IntSize(right - left, bottom - top))
    }
    Image(
        painter = painter,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(16.dp))
    )
}
