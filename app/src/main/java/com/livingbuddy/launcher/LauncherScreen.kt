package com.livingbuddy.launcher

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LauncherScreen(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    // Rectangles of the dock and every visible icon: these are the "platforms" the buddies walk and jump on.
    val platforms = remember { mutableStateMapOf<String, Rect>() }

    val dockApps = vm.apps.take(4)
    val gridApps = vm.apps.drop(4)

    Box(
        Modifier
            .fillMaxSize()
            // observe the finger without consuming anything, so buddies can follow / try to catch it
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val c = ev.changes.firstOrNull()
                        vm.world.finger = if (c != null && c.pressed) c.position else null
                    }
                }
            }
    ) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .pointerInput(Unit) { detectTapGestures(onLongPress = { vm.panelOpen = true }) },
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(gridApps, key = { it.packageName }) { app ->
                    DisposableEffect(app.packageName) { onDispose { platforms.remove(app.packageName) } }
                    AppIcon(app, vm.world, onClick = { AppRepository.launch(ctx, app) }) { platforms[app.packageName] = it }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .background(Color(0x55000000), RoundedCornerShape(28.dp))
                    .padding(vertical = 10.dp)
                    .onGloballyPositioned { platforms["dock"] = it.boundsInRoot() },
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                dockApps.forEach { app -> AppIcon(app, null, onClick = { AppRepository.launch(ctx, app) }, onBounds = null) }
            }
        }

        // settings entry point
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(8.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0x66000000))
                .clickable { vm.panelOpen = true },
            contentAlignment = Alignment.Center,
        ) { Text("⚙", color = Color.White, fontSize = 20.sp) }

        if (vm.settings.enabled.value) BuddyLayer(vm) { platforms.toMap() }

        RocketHud(vm)
        ActionMenu(vm)
        ChatSheet(vm)
        if (vm.panelOpen) ControlPanel(vm)
    }
}

@Composable
private fun AppIcon(app: AppInfo, world: BuddyWorld?, onClick: () -> Unit, onBounds: ((Rect) -> Unit)?) {
    Column(
        Modifier
            // buddies can push an icon (springy slide) or pick it up (it vanishes from the grid while carried)
            .offset {
                val sh = world?.iconShift?.get(app.packageName)
                if (sh == null) IntOffset.Zero else IntOffset(sh.x.roundToInt(), sh.y.roundToInt())
            }
            .graphicsLayer { alpha = if (world != null && world.carried.containsValue(app.packageName)) 0f else 1f }
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier.size(56.dp).then(
                if (onBounds != null) Modifier.onGloballyPositioned { onBounds(it.boundsInRoot()) } else Modifier
            ),
        )
        Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
