package br.com.gla.wiki.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import br.com.gla.wiki.R
import java.io.File
import kotlin.random.Random

@Composable
fun WikiBackground(
    darkTheme: Boolean,
    snowEnabled: Boolean,
    context: android.content.Context,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var foreground by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> foreground = true
                Lifecycle.Event.ON_PAUSE -> foreground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val bundleRoot = context.filesDir.resolve("wiki-data")
    val backgroundFile = remember(bundleRoot.path) {
        bundleRoot.resolve("assets/background.png").takeIf(File::exists)
            ?: bundleRoot.resolve("assets/background.webp").takeIf(File::exists)
    }
    val decorationFile = remember(bundleRoot.path) {
        bundleRoot.resolve("assets/seasonal-decoration.png").takeIf(File::exists)
            ?: bundleRoot.resolve("assets/seasonal-decoration.webp").takeIf(File::exists)
    }
    val backgroundBitmap = remember(backgroundFile?.path) {
        backgroundFile?.let { BitmapFactory.decodeFile(it.absolutePath) }
    }
    val decorationBitmap = remember(decorationFile?.path) {
        decorationFile?.let { BitmapFactory.decodeFile(it.absolutePath) }
    }

    Box(modifier.fillMaxSize()) {
        if (backgroundBitmap != null) {
            Image(
                bitmap = backgroundBitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = androidx.compose.ui.res.painterResource(R.drawable.gla_background),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(0.dp)
                .then(
                    Modifier
                        .fillMaxSize()
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    Brush.verticalGradient(
                        colors = listOf(
                            if (darkTheme) Color(0xA817191C) else Color(0x99C4CED8),
                            if (darkTheme) Color(0xCC17191C) else Color(0xCCC4CED8)
                        )
                    )
                )
            }
        }
        decorationBitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 72.dp, end = 8.dp)
                    .size(96.dp),
                contentScale = ContentScale.Fit,
                alpha = 0.8f
            )
        }
        if (snowEnabled && foreground) {
            WikiSnow()
        }
    }
}

@Composable
private fun WikiSnow() {
    val transition = rememberInfiniteTransition(label = "wiki-snow")
    val fall by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wiki-snow-fall"
    )
    val flakes = remember {
        List(24) {
            val random = Random(it * 997)
            Triple(random.nextFloat(), random.nextFloat(), 2f + random.nextFloat() * 3f)
        }
    }
    Canvas(modifier = Modifier.fillMaxSize()) {
        flakes.forEachIndexed { index, (x, startY, radius) ->
            val y = ((startY + fall + index * 0.031f) % 1f) * size.height
            val drift = (index % 5 - 2) * 7f
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = radius,
                center = Offset(x * size.width + drift * fall, y)
            )
        }
    }
}
