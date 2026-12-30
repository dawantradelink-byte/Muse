package com.dawan.muse

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val MUSE_URL = "https://muse.ai/"
private val Ink = Color(0xFF102B4F)
private val InkSoft = Color(0xFF21466D)
private val Lime = Color(0xFFB8EA45)
private val Canvas = Color(0xFFF3F6EA)
private val Muted = Color(0xFF718092)
private val Mint = Color(0xFFE5F6EC)
private val White = Color(0xFFFFFFFF)

private enum class AppTab { HOME, ACCOUNTS, GRID, MORE }

private data class MuseAccount(
    val id: String,
    val name: String,
    val profileName: String,
    val selected: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Ink,
                    onPrimary = White,
                    secondary = Lime,
                    onSecondary = Ink,
                    background = Canvas,
                    onBackground = Ink,
                    surface = White,
                    onSurface = Ink
                )
            ) {
                MuseApp()
            }
        }
    }
}

private object AccountStore {
    private const val PREFS = "muse_studio_local"
    private const val KEY_ACCOUNTS = "accounts_v1"

    fun load(context: Context): List<MuseAccount> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ACCOUNTS, null)
        if (raw != null) {
            return try {
                val array = JSONArray(raw)
                (0 until array.length()).mapNotNull { index ->
                    val item = array.optJSONObject(index) ?: return@mapNotNull null
                    MuseAccount(
                        id = item.optString("id"),
                        name = item.optString("name"),
                        profileName = item.optString("profileName"),
                        selected = item.optBoolean("selected")
                    ).takeIf { it.id.isNotBlank() && it.profileName.isNotBlank() }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
        return (1..4).map { index ->
            MuseAccount(
                id = UUID.randomUUID().toString(),
                name = "Muse Account " + index.toString().padStart(2, '0'),
                profileName = "muse_" + UUID.randomUUID().toString().replace("-", ""),
                selected = index <= 2
            )
        }.also { save(context, it) }
    }

    fun save(context: Context, accounts: List<MuseAccount>) {
        val array = JSONArray()
        accounts.forEach { account ->
            array.put(
                JSONObject()
                    .put("id", account.id)
                    .put("name", account.name)
                    .put("profileName", account.profileName)
                    .put("selected", account.selected)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACCOUNTS, array.toString())
            .apply()
    }
}

@Composable
private fun MuseApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var accounts by remember { mutableStateOf(AccountStore.load(context)) }
    var tab by remember { mutableStateOf(AppTab.ACCOUNTS) }
    var browserAccount by remember { mutableStateOf<MuseAccount?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MuseAccount?>(null) }
    var pendingDelete by remember { mutableStateOf<MuseAccount?>(null) }
    val profilesSupported = remember {
        WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
    }

    fun updateAccounts(next: List<MuseAccount>) {
        accounts = next
        AccountStore.save(context, next)
    }

    if (browserAccount != null) {
        IsolatedBrowser(
            account = browserAccount!!,
            profilesSupported = profilesSupported,
            onClose = { browserAccount = null }
        )
        return
    }

    Scaffold(
        containerColor = Canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                containerColor = White,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = tab == AppTab.HOME,
                    onClick = { tab = AppTab.HOME },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = tab == AppTab.ACCOUNTS,
                    onClick = { tab = AppTab.ACCOUNTS },
                    icon = { Icon(Icons.Filled.AccountCircle, contentDescription = "Accounts") },
                    label = { Text("Accounts") }
                )
                NavigationBarItem(
                    selected = tab == AppTab.GRID,
                    onClick = { tab = AppTab.GRID },
                    icon = { Icon(Icons.Filled.GridView, contentDescription = "Grid") },
                    label = { Text("Grid") }
                )
                NavigationBarItem(
                    selected = tab == AppTab.MORE,
                    onClick = { tab = AppTab.MORE },
                    icon = { Icon(Icons.Filled.MoreHoriz, contentDescription = "More") },
                    label = { Text("More") }
                )
            }
        }
    ) { padding ->
        when (tab) {
            AppTab.HOME -> HomeScreen(
                accounts = accounts,
                profilesSupported = profilesSupported,
                onAccounts = { tab = AppTab.ACCOUNTS },
                onGrid = { tab = AppTab.GRID },
                onRun = { browserAccount = it },
                modifier = Modifier.padding(padding)
            )
            AppTab.ACCOUNTS -> AccountsScreen(
                accounts = accounts,
                profilesSupported = profilesSupported,
                onAdd = { showAdd = true },
                onRun = { browserAccount = it },
                onGrid = { tab = AppTab.GRID },
                onToggle = { account ->
                    updateAccounts(accounts.map {
                        if (it.id == account.id) it.copy(selected = !it.selected) else it
                    })
                },
                onRename = { editing = it },
                onDelete = { pendingDelete = it },
                modifier = Modifier.padding(padding)
            )
            AppTab.GRID -> GridScreen(
                accounts = accounts.filter { it.selected }.take(4),
                profilesSupported = profilesSupported,
                onBack = { tab = AppTab.ACCOUNTS },
                onOpen = { browserAccount = it },
                modifier = Modifier.padding(padding)
            )
            AppTab.MORE -> MoreScreen(
                profilesSupported = profilesSupported,
                accountCount = accounts.size,
                modifier = Modifier.padding(padding)
            )
        }
    }

    if (showAdd) {
        AccountDialog(
            title = "Add account",
            initialName = "Muse Account " + (accounts.size + 1).toString().padStart(2, '0'),
            confirmLabel = "Add account",
            onDismiss = { showAdd = false },
            onConfirm = { name ->
                val account = MuseAccount(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    profileName = "muse_" + UUID.randomUUID().toString().replace("-", ""),
                    selected = accounts.count { it.selected } < 4
                )
                updateAccounts(accounts + account)
                showAdd = false
            }
        )
    }

    editing?.let { account ->
        AccountDialog(
            title = "Rename account",
            initialName = account.name,
            confirmLabel = "Save name",
            onDismiss = { editing = null },
            onConfirm = { name ->
                updateAccounts(accounts.map { if (it.id == account.id) it.copy(name = name) else it })
                editing = null
            }
        )
    }

    pendingDelete?.let { account ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove account slot?") },
            text = {
                Text("This removes the account from Muse Studio. The WebView profile data may remain on this device; this action does not guarantee secure erasure of session data.")
            },
            confirmButton = {
                TextButton(onClick = {
                    updateAccounts(accounts.filterNot { it.id == account.id })
                    pendingDelete = null
                }) { Text("Remove", color = Color(0xFFB3261E)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun HomeScreen(
    accounts: List<MuseAccount>,
    profilesSupported: Boolean,
    onAccounts: () -> Unit,
    onGrid: () -> Unit,
    onRun: (MuseAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            BrandHeader()
        }
        item {
            HeroBanner(profilesSupported)
        }
        item {
            Text("Your workspace", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Ink)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickAction(
                    modifier = Modifier.weight(1f),
                    title = "Accounts",
                    subtitle = accounts.size.toString() + " spaces",
                    icon = { Icon(Icons.Filled.AccountCircle, null) },
                    onClick = onAccounts
                )
                QuickAction(
                    modifier = Modifier.weight(1f),
                    title = "Grid view",
                    subtitle = accounts.count { it.selected }.toString() + " selected",
                    icon = { Icon(Icons.Filled.GridView, null) },
                    onClick = onGrid
                )
            }
        }
        item {
            Text("Recently used", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
        }
        items(accounts.take(2), key = { it.id }) { account ->
            AccountCard(
                account = account,
                profilesSupported = profilesSupported,
                onToggle = {},
                onRun = { onRun(account) },
                onRename = {},
                onDelete = {}
            )
        }
    }
}

@Composable
private fun AccountsScreen(
    accounts: List<MuseAccount>,
    profilesSupported: Boolean,
    onAdd: () -> Unit,
    onRun: (MuseAccount) -> Unit,
    onGrid: () -> Unit,
    onToggle: (MuseAccount) -> Unit,
    onRename: (MuseAccount) -> Unit,
    onDelete: (MuseAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { BrandHeader() }
        item { HeroBanner(profilesSupported) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Your accounts", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(
                        accounts.size.toString() + " spaces  ·  " + accounts.count { it.selected } + " selected for Grid",
                        fontSize = 12.sp,
                        color = Muted
                    )
                }
                TextButton(onClick = onGrid) {
                    Text("Open Grid")
                    Icon(Icons.Filled.GridView, null, modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
        items(accounts, key = { it.id }) { account ->
            AccountCard(
                account = account,
                profilesSupported = profilesSupported,
                onToggle = { onToggle(account) },
                onRun = { onRun(account) },
                onRename = { onRename(account) },
                onDelete = { onDelete(account) }
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAdd,
                    modifier = Modifier.weight(1.2f).height(58.dp),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Ink)
                ) {
                    Icon(Icons.Filled.Add, null)
                    Text("Add account", modifier = Modifier.padding(start = 6.dp), fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onGrid,
                    modifier = Modifier.weight(0.8f).height(58.dp),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink)
                ) {
                    Icon(Icons.Filled.GridView, null)
                    Text("Grid", modifier = Modifier.padding(start = 6.dp), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(Ink),
            contentAlignment = Alignment.Center
        ) {
            Text("M", color = Lime, fontSize = 24.sp, fontWeight = FontWeight.Black)
        }
        Column(modifier = Modifier.padding(start = 11.dp).weight(1f)) {
            Text("MUSE STUDIO", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Ink, letterSpacing = 1.1.sp)
            Text("Your accounts, neatly separated", fontSize = 11.sp, color = Muted)
        }
        Surface(color = White, shape = CircleShape) {
            Icon(Icons.Filled.Tune, contentDescription = "Workspace", tint = Ink, modifier = Modifier.padding(11.dp).size(19.dp))
        }
    }
}

@Composable
private fun HeroBanner(profilesSupported: Boolean) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Ink),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Color(0x26FFFFFF), shape = CircleShape) {
                    Icon(Icons.Filled.GridView, null, tint = Lime, modifier = Modifier.padding(12.dp).size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Separate isolated sessions", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("One account per space. Cookies stay in their profile.", color = Color(0xFFDCE7F0), fontSize = 12.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = if (profilesSupported) Lime else Color(0xFFFFD7A3), shape = CircleShape) {
                    Text(
                        if (profilesSupported) "● Multi-profile ready" else "● Update WebView required",
                        color = Ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
                Surface(color = Color(0x334F83B4), shape = CircleShape) {
                    Text("PERSONAL", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
        }
    }
}

@Composable
private fun AccountCard(
    account: MuseAccount,
    profilesSupported: Boolean,
    onToggle: () -> Unit,
    onRun: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember(account.id) { mutableStateOf(false) }
    val borderScale by animateFloatAsState(
        targetValue = if (account.selected) 1f else 0.98f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "cardScale"
    )
    Card(
        modifier = Modifier.fillMaxWidth().scale(borderScale).animateContentSize(),
        shape = RoundedCornerShape(25.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(52.dp).border(2.dp, if (account.selected) InkSoft else Lime, CircleShape).padding(4.dp).clip(CircleShape).background(Canvas),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AccountCircle, null, tint = Ink, modifier = Modifier.size(38.dp))
                }
                Column(modifier = Modifier.weight(1f).padding(start = 11.dp)) {
                    Text(account.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Separate browser profile", color = Muted, fontSize = 11.sp)
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreHoriz, contentDescription = "Account actions", tint = Ink)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("Rename") }, onClick = { menuOpen = false; onRename() })
                        DropdownMenuItem(text = { Text("Remove") }, onClick = { menuOpen = false; onDelete() })
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Mint, shape = CircleShape) {
                    Text("● Isolated session", color = Color(0xFF167D5A), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp))
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onToggle, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 5.dp)) {
                    Icon(if (account.selected) Icons.Filled.Check else Icons.Filled.Add, null, modifier = Modifier.size(15.dp))
                    Text(if (account.selected) "Grid" else "Select", modifier = Modifier.padding(start = 4.dp), fontSize = 12.sp)
                }
                Button(
                    onClick = onRun,
                    enabled = profilesSupported,
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Ink)
                ) {
                    Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(17.dp))
                    Text("Run", modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun QuickAction(
    modifier: Modifier,
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(color = Mint, shape = RoundedCornerShape(13.dp)) {
                Box(Modifier.padding(9.dp)) { icon() }
            }
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun GridScreen(
    accounts: List<MuseAccount>,
    profilesSupported: Boolean,
    onBack: () -> Unit,
    onOpen: (MuseAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Ink) }
            Column(modifier = Modifier.weight(1f)) {
                Text("Live Grid", fontWeight = FontWeight.Bold, fontSize = 21.sp, color = Ink)
                Text(accounts.size.toString() + " selected sessions", color = Muted, fontSize = 12.sp)
            }
            Surface(color = Lime, shape = CircleShape) {
                Text("2 × 2", color = Ink, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }
        if (!profilesSupported) {
            IsolationWarning()
        } else if (accounts.isEmpty()) {
            EmptyGrid()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(accounts.chunked(2), key = { row -> row.joinToString { it.id } }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { account ->
                            key(account.id) {
                                GridSessionCard(
                                    account = account,
                                    modifier = Modifier.weight(1f),
                                    onOpen = { onOpen(account) }
                                )
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun GridSessionCard(account: MuseAccount, modifier: Modifier, onOpen: () -> Unit) {
    val webRef = remember(account.id) { mutableStateOf<WebView?>(null) }
    DisposableEffect(account.id) {
        onDispose {
            webRef.value?.let {
                it.stopLoading()
                it.destroy()
            }
            webRef.value = null
        }
    }
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(account.name, modifier = Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = onOpen, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Filled.OpenInFull, "Open full screen", tint = Ink, modifier = Modifier.size(17.dp))
                }
            }
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(245.dp).clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)),
                factory = { ctx ->
                    createProfileWebView(ctx, account.profileName).also { view ->
                        webRef.value = view
                        view.loadUrl(MUSE_URL)
                    }
                }
            )
        }
    }
}

@Composable
private fun IsolatedBrowser(
    account: MuseAccount,
    profilesSupported: Boolean,
    onClose: () -> Unit
) {
    if (!profilesSupported) {
        Column(Modifier.fillMaxSize().background(Canvas).padding(24.dp).windowInsetsPadding(WindowInsets.safeDrawing)) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.ArrowBack, null) }
            IsolationWarning()
        }
        return
    }
    val webRef = remember(account.id) { mutableStateOf<WebView?>(null) }
    DisposableEffect(account.id) {
        onDispose {
            webRef.value?.let {
                it.stopLoading()
                it.destroy()
            }
            webRef.value = null
        }
    }
    BackHandler {
        val view = webRef.value
        if (view != null && view.canGoBack()) view.goBack() else onClose()
    }
    Column(Modifier.fillMaxSize().background(Canvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(White).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.ArrowBack, "Back", tint = Ink) }
            Column(modifier = Modifier.weight(1f)) {
                Text(account.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Private profile · muse.ai", fontSize = 10.sp, color = Muted)
            }
            IconButton(onClick = { webRef.value?.reload() }) { Icon(Icons.Filled.Refresh, "Refresh", tint = Ink) }
            IconButton(onClick = { webRef.value?.goForward() }) { Icon(Icons.Filled.PlayArrow, "Forward", tint = Ink) }
        }
        Divider(color = Canvas)
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                createProfileWebView(ctx, account.profileName).also { view ->
                    webRef.value = view
                    view.loadUrl(MUSE_URL)
                }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createProfileWebView(context: Context, profileName: String): WebView {
    return WebView(context).apply {
        WebViewCompat.setProfile(this, profileName)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.loadsImagesAutomatically = true
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.setSupportMultipleWindows(false)
        settings.mediaPlaybackRequiresUserGesture = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
        WebViewCompat.getProfile(this).cookieManager.setAcceptThirdPartyCookies(this, true)
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val scheme = request?.url?.scheme?.lowercase() ?: return true
                return scheme != "https" && scheme != "http"
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
            }
        }
        webChromeClient = WebChromeClient()
    }
}

@Composable
private fun IsolationWarning() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0D9)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Multi-profile is not available", fontWeight = FontWeight.Bold, color = Ink)
            Text(
                "This device's installed Android System WebView does not currently report support for separate profiles. Muse Studio has blocked session launch rather than risk mixing account cookies. Update Android System WebView and try again.",
                color = Color(0xFF75521F),
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun EmptyGrid() {
    Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.GridView, null, tint = Muted, modifier = Modifier.size(32.dp))
            Text("No accounts selected", fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 10.dp))
            Text("Select account spaces from the Accounts tab to see them here.", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun MoreScreen(profilesSupported: Boolean, accountCount: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BrandHeader()
        Text("Settings & privacy", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
        Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Settings, null, tint = Ink)
                    Text("Workspace status", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
                }
                Divider(color = Canvas)
                InfoRow("Account spaces", accountCount.toString())
                InfoRow("WebView multi-profile", if (profilesSupported) "Supported" else "Not supported")
                InfoRow("Storage", "On this device")
                InfoRow("Passwords", "Never stored by Muse Studio")
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("About Muse Studio", fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    "A personal multi-account launcher for muse.ai. Each account space uses its own AndroidX WebKit profile when your installed WebView supports Multi-Profile.",
                    fontSize = 13.sp,
                    color = Muted
                )
                Text(
                    "Sign in manually on the official Muse website. Meta may restrict some sign-in flows inside embedded browsers. This app does not bypass those restrictions.",
                    fontSize = 12.sp,
                    color = Muted
                )
            }
        }
        Text("Muse Studio is an independent personal utility, not an official Meta product.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AccountDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(title, initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(36) },
                singleLine = true,
                label = { Text("Account name") }
            )
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name.trim()) }, enabled = name.isNotBlank()) {
                Text(confirmLabel)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
