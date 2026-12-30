package com.dawan.muse

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.view.ViewGroup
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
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
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.launch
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
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = preferences.getString(KEY_ACCOUNTS, null)
        if (raw == null) {
            return AccountRules.defaultAccounts().also { save(context, it) }
        }

        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val id = item.optString("id")
                val name = item.optString("name")
                val profileName = item.optString("profileName")
                if (id.isBlank() || name.isBlank() || profileName.isBlank()) {
                    null
                } else {
                    MuseAccount(
                        id = id,
                        name = name,
                        profileName = profileName,
                        selected = item.optBoolean("selected")
                    )
                }
            }.distinctBy { it.id }.take(AccountRules.MAX_ACCOUNTS)
        }.getOrElse {
            AccountRules.defaultAccounts().also { save(context, it) }
        }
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val profilesSupported = remember {
        runCatching {
            WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
        }.getOrDefault(false)
    }

    fun updateAccounts(next: List<MuseAccount>) {
        accounts = next
        AccountStore.save(context, next)
    }

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(containerColor = White, windowInsets = WindowInsets.navigationBars) {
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
                onAdd = {
                    if (accounts.size >= AccountRules.MAX_ACCOUNTS) {
                        showMessage("You can keep up to 20 account spaces.")
                    } else {
                        showAdd = true
                    }
                },
                onRun = { browserAccount = it },
                onGrid = { tab = AppTab.GRID },
                onToggle = { account ->
                    val updated = AccountRules.toggleGridSelection(accounts, account.id)
                    if (updated == null) {
                        showMessage("Grid mode supports up to 4 accounts at once.")
                    } else {
                        updateAccounts(updated)
                    }
                },
                onRename = { editing = it },
                onDelete = { pendingDelete = it },
                modifier = Modifier.padding(padding)
            )
            AppTab.GRID -> GridScreen(
                accounts = accounts.filter { it.selected }.take(AccountRules.MAX_GRID_ACCOUNTS),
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
                val updated = AccountRules.addAccount(accounts, name)
                if (updated == null) {
                    showMessage("Account limit reached. Remove a space before adding another.")
                } else {
                    updateAccounts(updated)
                    showMessage("Account space added. Sign in manually when you run it.")
                }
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
                showMessage("Account name updated.")
            }
        )
    }

    pendingDelete?.let { account ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove account space?") },
            text = {
                Text(
                    "This removes the space and requests deletion of its WebView profile. WebView may delete some stored data asynchronously; it is not a forensic secure-erasure guarantee."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    updateAccounts(AccountRules.removeAccount(accounts, account.id))
                    pendingDelete = null
                    val profileDeleted = if (profilesSupported) {
                        runCatching {
                            ProfileStore.getInstance().deleteProfile(account.profileName)
                        }.getOrDefault(false)
                    } else {
                        false
                    }
                    showMessage(
                        if (profileDeleted) "Account removed. WebView profile cleanup was requested."
                        else "Account removed. No profile cleanup confirmation was returned."
                    )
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item { BrandHeader() }
        item { HeroBanner(profilesSupported) }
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
        item { Text("Recently used", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink) }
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item { BrandHeader() }
        item { HeroBanner(profilesSupported) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Your accounts", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(
                        accounts.size.toString() + " spaces · " + accounts.count { it.selected } + " selected for Grid",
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
                    modifier = Modifier.weight(1.2f).height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Ink)
                ) {
                    Icon(Icons.Filled.Add, null)
                    Text("Add account", modifier = Modifier.padding(start = 6.dp), fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onGrid,
                    modifier = Modifier.weight(0.8f).height(56.dp),
                    shape = RoundedCornerShape(28.dp),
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
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Ink),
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
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Ink),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Color(0x26FFFFFF), shape = CircleShape) {
                    Icon(Icons.Filled.GridView, null, tint = Lime, modifier = Modifier.padding(12.dp).size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Separate browser profiles", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("One account per space. Cookies stay in its WebView profile.", color = Color(0xFFDCE7F0), fontSize = 12.sp)
                }
            }
            Surface(
                color = if (profilesSupported) Lime else Color(0xFFFFD7A3),
                shape = CircleShape
            ) {
                Text(
                    if (profilesSupported) "● Multi-profile supported" else "● Update Android System WebView",
                    color = Ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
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
    val cardScale by animateFloatAsState(
        targetValue = if (account.selected) 1f else 0.99f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "accountCardScale"
    )
    Card(
        modifier = Modifier.fillMaxWidth().scale(cardScale).animateContentSize(),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(52.dp)
                        .border(2.dp, if (account.selected) InkSoft else Lime, CircleShape)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(Canvas),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AccountCircle, null, tint = Ink, modifier = Modifier.size(38.dp))
                }
                Column(modifier = Modifier.weight(1f).padding(start = 11.dp)) {
                    Text(account.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Independent WebView profile", color = Muted, fontSize = 11.sp)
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
                    Text(
                        if (profilesSupported) "● Profile slot" else "● Profile unavailable",
                        color = Color(0xFF167D5A),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onToggle, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Icon(if (account.selected) Icons.Filled.Check else Icons.Filled.Add, null, modifier = Modifier.size(15.dp))
                    Text(if (account.selected) "Grid" else "Select", modifier = Modifier.padding(start = 4.dp), fontSize = 12.sp)
                }
                Button(
                    onClick = onRun,
                    enabled = profilesSupported,
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 15.dp, vertical = 9.dp),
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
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
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Ink) }
            Column(modifier = Modifier.weight(1f)) {
                Text("Live Grid", fontWeight = FontWeight.Bold, fontSize = 21.sp, color = Ink)
                Text(accounts.size.toString() + " selected sessions · maximum 4", color = Muted, fontSize = 12.sp)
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
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(account.name, modifier = Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = onOpen) {
                    Icon(Icons.Filled.OpenInFull, "Open full screen", tint = Ink, modifier = Modifier.size(17.dp))
                }
            }
            ProfileWebView(
                profileName = account.profileName,
                modifier = Modifier.fillMaxWidth().height(232.dp).clip(RoundedCornerShape(bottomStart = 19.dp, bottomEnd = 19.dp))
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
        Column(
            Modifier.fillMaxSize().background(Canvas).windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp)
        ) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.ArrowBack, null) }
            IsolationWarning()
        }
        return
    }

    val webRef = remember(account.id) { mutableStateOf<WebView?>(null) }
    BackHandler {
        val view = webRef.value
        if (view != null && view.canGoBack()) view.goBack() else onClose()
    }

    Column(
        Modifier.fillMaxSize()
            .background(Canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().background(White).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close session", tint = Ink) }
            Column(modifier = Modifier.weight(1f)) {
                Text(account.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Private browser profile · muse.ai", fontSize = 10.sp, color = Muted)
            }
            IconButton(onClick = { webRef.value?.goBack() }, enabled = webRef.value?.canGoBack() == true) {
                Icon(Icons.Filled.ArrowBack, "Back", tint = Ink)
            }
            IconButton(onClick = { webRef.value?.reload() }) { Icon(Icons.Filled.Refresh, "Refresh", tint = Ink) }
            IconButton(onClick = { webRef.value?.goForward() }, enabled = webRef.value?.canGoForward() == true) {
                Icon(Icons.Filled.PlayArrow, "Forward", tint = Ink)
            }
        }
        Divider(color = Canvas)
        ProfileWebView(
            profileName = account.profileName,
            onWebViewCreated = { webRef.value = it },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun ProfileWebView(
    profileName: String,
    modifier: Modifier = Modifier,
    onWebViewCreated: (WebView) -> Unit = {}
) {
    var progress by remember(profileName) { mutableIntStateOf(0) }
    var loadError by remember(profileName) { mutableStateOf(false) }
    val webRef = remember(profileName) { mutableStateOf<WebView?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, profileName) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> webRef.value?.onResume()
                Lifecycle.Event.ON_PAUSE -> webRef.value?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            webRef.value?.let { webView ->
                runCatching {
                    webView.stopLoading()
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    webView.removeAllViews()
                    webView.destroy()
                }
            }
            webRef.value = null
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                createProfileWebView(
                    context = ctx,
                    profileName = profileName,
                    onProgress = { value ->
                        progress = value
                        if (value > 0) loadError = false
                    },
                    onLoadError = { loadError = true }
                ).also { webView ->
                    webRef.value = webView
                    onWebViewCreated(webView)
                    webView.loadUrl(MUSE_URL)
                }
            }
        )
        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = progress / 100f,
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                color = Lime
            )
        }
        AnimatedVisibility(
            visible = loadError,
            modifier = Modifier.align(Alignment.Center)
        ) {
            Card(
                modifier = Modifier.padding(18.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = White)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Muse couldn't load", fontWeight = FontWeight.Bold, color = Ink)
                    Text("Check your connection, then try again.", color = Muted, fontSize = 12.sp)
                    Button(
                        onClick = {
                            loadError = false
                            progress = 0
                            webRef.value?.reload()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Ink)
                    ) {
                        Icon(Icons.Filled.Refresh, null)
                        Text("Retry", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createProfileWebView(
    context: Context,
    profileName: String,
    onProgress: (Int) -> Unit,
    onLoadError: () -> Unit
): WebView {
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
        settings.setSafeBrowsingEnabled(true)

        WebViewCompat.getProfile(this).cookieManager.setAcceptThirdPartyCookies(this, true)

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return true
                return !uri.scheme.equals("https", ignoreCase = true)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                onProgress(5)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                onProgress(100)
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: android.webkit.WebResourceError?
            ) {
                if (request?.isForMainFrame == true) onLoadError()
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgress(newProgress)
            }
        }
    }
}

@Composable
private fun IsolationWarning() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0D9)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Multi-profile isn't available", fontWeight = FontWeight.Bold, color = Ink)
            Text(
                "This Android System WebView does not report support for separate profiles. Session launch is blocked to protect account separation. Update Android System WebView and reopen Muse Studio.",
                color = Color(0xFF75521F),
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun EmptyGrid() {
    Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(19.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.GridView, null, tint = Muted, modifier = Modifier.size(32.dp))
            Text("No accounts selected", fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 10.dp))
            Text("Select up to four account spaces from the Accounts tab.", color = Muted, fontSize = 12.sp)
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
        Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Settings, null, tint = Ink)
                    Text("Workspace status", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
                }
                Divider(color = Canvas)
                InfoRow("Account spaces", accountCount.toString() + " / " + AccountRules.MAX_ACCOUNTS)
                InfoRow("Grid capacity", "4 sessions")
                InfoRow("WebView profiles", if (profilesSupported) "Supported" else "Not supported")
                InfoRow("Account names", "Stored on this device")
                InfoRow("Passwords", "Never stored by Muse Studio")
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("About Muse Studio", fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    "A personal multi-account launcher for muse.ai. Each account uses its own AndroidX WebKit profile when the installed WebView supports Multi-Profile.",
                    fontSize = 13.sp,
                    color = Muted
                )
                Text(
                    "Sign in manually on the official Muse website. Some sign-in providers may restrict embedded browsers. Muse Studio does not bypass those restrictions.",
                    fontSize = 12.sp,
                    color = Muted
                )
                Text(
                    "Removing a space requests WebView profile deletion. WebView may delete stored data asynchronously.",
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
                label = { Text("Account name") },
                supportingText = { Text("Up to 36 characters") }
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
