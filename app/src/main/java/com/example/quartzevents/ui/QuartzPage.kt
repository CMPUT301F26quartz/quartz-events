package com.example.quartzevents.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quartzevents.ui.theme.Beige1
import com.example.quartzevents.ui.theme.Green1

private val pageColors = lightColorScheme(primary = Green1, surface = Beige1,
    secondaryContainer = Green1, onSecondaryContainer = Color.White)

/** Shared logout button for the bottom of the entrant and owner home screens. */
@Composable
internal fun HomeLogoutButton(onLogout: () -> Unit) {
    TextButton(
        onClick = onLogout,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp).heightIn(min = 48.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.textButtonColors(containerColor = Color(0xFFD9D9D9), contentColor = Color(0xFF244D3D))
    ) {
        Text("Log Out", fontWeight = FontWeight.Bold)
    }
}

/** Shared back arrow, title and optional actions for Quartz screens. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuartzTopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Green1, titleContentColor = Color.White,
            navigationIconContentColor = Color.White, actionIconContentColor = Color.White)
    )
}

/** Keeps the toolbar visible while the page content handles scrolling and keyboard insets. */
@Composable
internal fun QuartzPage(
    title: String,
    onBack: () -> Unit,
    contentModifier: Modifier = Modifier,
    action: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    MaterialTheme(colorScheme = pageColors, typography = MaterialTheme.typography) {
        Surface(Modifier.fillMaxSize()) {
            Column {
                QuartzTopBar(title, onBack, action)
                Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 680.dp).fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .imePadding().then(contentModifier), content = content)
            }
        }
    }
}
