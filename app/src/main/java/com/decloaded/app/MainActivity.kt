package com.decloaded.app

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "DECLoaded"
private val DeepTeal = Color(0xFF073F43)
private val Navy = Color(0xFF071B55)
private val Orange = Color(0xFFFFA726)
private val PageBackground = Color(0xFFF3F6F5)
private val DarkBackground = Color(0xFF10191A)
private val DarkSurface = Color(0xFF1B292A)

data class MediaFile(
    val name: String,
    val size: Long,
    val date: Long,
    val uri: Uri,
    val mimeType: String,
    val category: String,
    val isDirectory: Boolean = false,
    val source: String = "media"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DECLoadedApp() }
    }
}

@Composable
fun DECLoadedApp() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("dec_loaded_settings", Context.MODE_PRIVATE)
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    var themeMode by remember { mutableStateOf(preferences.getString("theme_mode", "System") ?: "System") }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        "Dark" -> true
        "Light" -> false
        else -> systemDark
    }
    val colors = if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF80CBC4),
            secondary = Orange,
            background = DarkBackground,
            surface = DarkSurface,
            onBackground = Color(0xFFE8F0EF),
            onSurface = Color(0xFFE8F0EF)
        )
    } else {
        lightColorScheme(
            primary = DeepTeal,
            secondary = Orange,
            background = PageBackground,
            surface = Color.White,
            onBackground = Color(0xFF172323),
            onSurface = Color(0xFF172323)
        )
    }

    MaterialTheme(colorScheme = colors) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    val tabs = listOf("Home", "Files", "Eraser", "Insights", "Settings")
                    val icons = listOf("⌂", "▤", "✦", "◉", "⚙")
                    tabs.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Text(icons[index], fontSize = 21.sp) },
                            label = { Text(label, fontSize = 10.sp) }
                        )
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> HomeScreen(
                    Modifier.padding(padding),
                    onFiles = { selectedTab = 1 },
                    onEraser = { selectedTab = 2 },
                    onInsights = { selectedTab = 3 }
                )
                1 -> FileManagerScreen(Modifier.padding(padding))
                2 -> EraserScreen(Modifier.padding(padding))
                3 -> InsightsScreen(Modifier.padding(padding))
                4 -> SettingsScreen(
                    modifier = Modifier.padding(padding),
                    themeMode = themeMode,
                    onThemeModeChange = {
                        themeMode = it
                        preferences.edit().putString("theme_mode", it).apply()
                    },
                    onOpenFiles = { selectedTab = 1 }
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onFiles: () -> Unit,
    onEraser: () -> Unit,
    onInsights: () -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        item {
            Text(
                "DEC LOADED",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text("Your files. Your space. Your control.", color = Color.Gray)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepTeal),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(22.dp)) {
                    Text("DEC RESEARCH HUB", color = Orange, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Take control of your storage.",
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Manage files and clean your multimedia library with confidence.",
                        color = Color.White
                    )
                }
            }
        }

        item {
            Text("YOUR TOOLS", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }

        item {
            FeatureCard(
                "DEC File Manager",
                "Browse and organise your files.",
                "▤",
                onFiles
            )
        }
        item {
            FeatureCard(
                "DEC Eraser",
                "Review photos and videos.",
                "✦",
                onEraser
            )
        }
        item {
            FeatureCard(
                "Storage Insights",
                "Explore your media storage.",
                "◉",
                onInsights
            )
        }
        item {
            Text(
                "DEC Research Hub",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}

@Composable
fun FeatureCard(
    title: String,
    description: String,
    symbol: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(symbol, color = Orange, fontSize = 27.sp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(description, color = Color.Gray, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun FileManagerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("dec_loaded_settings", Context.MODE_PRIVATE)
    }
    val dualPane = preferences.getBoolean("dual_pane_enabled", false)
    if (dualPane) DualPaneFileManagerScreen(modifier) else SinglePaneFileManagerScreen(modifier)
}

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    onOpenFiles: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("dec_loaded_settings", Context.MODE_PRIVATE)
    }
    var dualPane by remember { mutableStateOf(preferences.getBoolean("dual_pane_enabled", false)) }
    var rememberFolders by remember { mutableStateOf(preferences.getBoolean("remember_folders", true)) }
    var showHidden by remember { mutableStateOf(preferences.getBoolean("show_hidden", false)) }
    var showExtensions by remember { mutableStateOf(preferences.getBoolean("show_extensions", true)) }
    var defaultSort by remember { mutableStateOf(preferences.getString("sort_by", "Date") ?: "Date") }

    Column(
        modifier = modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SETTINGS", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Personalise DEC Loaded", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Appearance", fontWeight = FontWeight.Bold)
                        Text("Choose how DEC Loaded looks.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 12.sp)
                        listOf("System", "Light", "Dark").forEach { option ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onThemeModeChange(option) }) {
                                RadioButton(selected = themeMode == option, onClick = { onThemeModeChange(option) })
                                Text(when (option) { "System" -> "Follow device setting"; else -> "$option mode" })
                            }
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("File manager", fontWeight = FontWeight.Bold)
                        SettingSwitch("Dual-pane layout", "Browse two folders side by side.", dualPane) {
                            dualPane = it
                            preferences.edit().putBoolean("dual_pane_enabled", it).apply()
                        }
                        SettingSwitch("Remember folder locations", "Restore the last folder in each pane when you reopen DEC Loaded.", rememberFolders) {
                            rememberFolders = it
                            val editor = preferences.edit().putBoolean("remember_folders", it)
                            if (!it) editor.remove("folder_tree_uri").remove("last_folder_uri")
                                .remove("left_tree_uri").remove("left_folder_uri")
                                .remove("right_tree_uri").remove("right_folder_uri")
                            editor.apply()
                        }
                        SettingSwitch("Show hidden files", "Include files and folders whose names begin with a dot.", showHidden) {
                            showHidden = it
                            preferences.edit().putBoolean("show_hidden", it).apply()
                        }
                        SettingSwitch("Show file extensions", "Keep extensions visible in file names.", showExtensions) {
                            showExtensions = it
                            preferences.edit().putBoolean("show_extensions", it).apply()
                        }
                        Text("Default sorting", fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Name", "Date", "Size").forEach { option ->
                                FilterChip(selected = defaultSort == option, onClick = {
                                    defaultSort = option
                                    preferences.edit().putString("sort_by", option).apply()
                                }, label = { Text(option) })
                            }
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("About DEC Loaded", fontWeight = FontWeight.Bold)
                        Text("DEC Loaded • Developed by DEC Research Hub", fontSize = 13.sp)
                        Text("Your files. Your space. Your control.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 12.sp)
                        OutlinedButton(onClick = onOpenFiles) { Text("Open file manager") }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingSwitch(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun DualPaneFileManagerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val preferences = remember { context.getSharedPreferences("dec_loaded_settings", Context.MODE_PRIVATE) }
    var leftTree by remember { mutableStateOf<Uri?>(null) }
    var leftFolder by remember { mutableStateOf<Uri?>(null) }
    var rightTree by remember { mutableStateOf<Uri?>(null) }
    var rightFolder by remember { mutableStateOf<Uri?>(null) }
    var leftFiles by remember { mutableStateOf(emptyList<MediaFile>()) }
    var rightFiles by remember { mutableStateOf(emptyList<MediaFile>()) }
    var leftSelected by remember { mutableStateOf(setOf<Uri>()) }
    var rightSelected by remember { mutableStateOf(setOf<Uri>()) }
    var activePane by remember { mutableStateOf("LEFT") }
    var refresh by remember { mutableIntStateOf(0) }
    var sortMenu by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf(preferences.getString("sort_by", "Date") ?: "Date") }
    val scope = rememberCoroutineScope()

    val transferController = remember { TransferController() }

    fun savePane(side: String, tree: Uri, folder: Uri) {
        if (preferences.getBoolean("remember_folders", true)) {
            preferences.edit().putString("${side}_tree_uri", tree.toString())
                .putString("${side}_folder_uri", folder.toString()).apply()
        }
    }
    fun restorePane(side: String): Pair<Uri?, Uri?> {
        if (!preferences.getBoolean("remember_folders", true)) return null to null
        val tree = preferences.getString("${side}_tree_uri", null)?.let(Uri::parse)
        val folder = preferences.getString("${side}_folder_uri", null)?.let(Uri::parse)
        val granted = tree != null && resolver.persistedUriPermissions.any { it.uri == tree && it.isReadPermission }
        return if (granted) tree to folder else null to null
    }
    val leftPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            val folder = DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
            leftTree = uri; leftFolder = folder; leftSelected = emptySet(); activePane = "LEFT"
            savePane("left", uri, folder); refresh++
        } catch (_: Exception) { Toast.makeText(context, "Could not access left folder.", Toast.LENGTH_SHORT).show() }
    }
    val rightPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            val folder = DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
            rightTree = uri; rightFolder = folder; rightSelected = emptySet(); activePane = "RIGHT"
            savePane("right", uri, folder); refresh++
        } catch (_: Exception) { Toast.makeText(context, "Could not access right folder.", Toast.LENGTH_SHORT).show() }
    }
    LaunchedEffect(Unit) {
        val l = restorePane("left"); leftTree = l.first; leftFolder = l.second
        val r = restorePane("right"); rightTree = r.first; rightFolder = r.second
    }
    LaunchedEffect(leftTree, leftFolder, rightTree, rightFolder, refresh, sortBy) {
        val loadedLeft = withContext(Dispatchers.IO) { if (leftTree != null && leftFolder != null) loadFolderFiles(context, leftTree!!, leftFolder!!, "All") else emptyList() }
        val loadedRight = withContext(Dispatchers.IO) { if (rightTree != null && rightFolder != null) loadFolderFiles(context, rightTree!!, rightFolder!!, "All") else emptyList() }
        leftFiles = sortFiles(loadedLeft, sortBy)
        rightFiles = sortFiles(loadedRight, sortBy)
        leftSelected = leftSelected.intersect(leftFiles.map { it.uri }.toSet())
        rightSelected = rightSelected.intersect(rightFiles.map { it.uri }.toSet())
    }

    fun goUp(fromLeft: Boolean) {
        val tree = if (fromLeft) leftTree else rightTree
        val folder = if (fromLeft) leftFolder else rightFolder
        if (tree == null || folder == null) return
        try {
            val rootId = DocumentsContract.getTreeDocumentId(tree)
            val currentId = DocumentsContract.getDocumentId(folder)
            if (currentId == rootId) return
            val parentId = currentId.substringBeforeLast('/', rootId).ifBlank { rootId }
            val parent = DocumentsContract.buildDocumentUriUsingTree(tree, parentId)
            if (fromLeft) { leftFolder = parent; leftSelected = emptySet() }
            else { rightFolder = parent; rightSelected = emptySet() }
            savePane(if (fromLeft) "left" else "right", tree, parent)
            activePane = if (fromLeft) "LEFT" else "RIGHT"
            refresh++
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open parent folder.", Toast.LENGTH_SHORT).show()
        }
    }

    fun transfer(fromLeft: Boolean, move: Boolean) {
        val selected = if (fromLeft) leftSelected else rightSelected
        val sources = if (fromLeft) leftFiles.filter { it.uri in selected && !it.isDirectory }
                      else rightFiles.filter { it.uri in selected && !it.isDirectory }
        val sourceParent = if (fromLeft) leftFolder else rightFolder
        val destFolder = if (fromLeft) rightFolder else leftFolder
        val destTree = if (fromLeft) rightTree else leftTree
        if (sources.isEmpty() || sourceParent == null || destFolder == null || destTree == null) {
            Toast.makeText(context, "Select one or more files and open both folders.", Toast.LENGTH_SHORT).show()
            return
        }
        transferController.begin(scope, context, TransferRequest(sources, sourceParent, destTree, destFolder, move)) {
            if (fromLeft) leftSelected = emptySet() else rightSelected = emptySet()
            refresh++
        }
    }

    val leftPath = remember(leftFolder, leftTree) {
        try { if (leftFolder == null) "No folder selected" else DocumentsContract.getDocumentId(leftFolder!!).substringAfterLast('/') }
        catch (_: Exception) { "Left folder" }
    }
    val rightPath = remember(rightFolder, rightTree) {
        try { if (rightFolder == null) "No folder selected" else DocumentsContract.getDocumentId(rightFolder!!).substringAfterLast('/') }
        catch (_: Exception) { "Right folder" }
    }

    TransferDialogs(transferController)

    Column(modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("DEC FILE MANAGER", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text("Two locations • select and transfer files", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            }
            Box {
                TextButton(onClick = { sortMenu = true }) { Text("Sort: $sortBy", fontSize = 11.sp) }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    listOf("Name", "Date", "Size").forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = {
                            sortBy = option
                            preferences.edit().putString("sort_by", option).apply()
                            sortMenu = false
                        })
                    }
                }
            }
            IconButton(onClick = { refresh++ }) { Text("↻", fontSize = 22.sp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Button(onClick = { activePane = "LEFT"; leftPicker.launch(leftTree) }, modifier = Modifier.weight(1f)) { Text("Open left folder", fontSize = 10.sp) }
            Button(onClick = { activePane = "RIGHT"; rightPicker.launch(rightTree) }, modifier = Modifier.weight(1f)) { Text("Open right folder", fontSize = 10.sp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { scope.launch { transfer(true, false) } }, enabled = leftSelected.isNotEmpty() && rightFolder != null, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 3.dp)) { Text("Copy →", fontSize = 10.sp) }
            OutlinedButton(onClick = { scope.launch { transfer(true, true) } }, enabled = leftSelected.isNotEmpty() && rightFolder != null, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 3.dp)) { Text("Move →", fontSize = 10.sp) }
            OutlinedButton(onClick = { scope.launch { transfer(false, false) } }, enabled = rightSelected.isNotEmpty() && leftFolder != null, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 3.dp)) { Text("← Copy", fontSize = 10.sp) }
            OutlinedButton(onClick = { scope.launch { transfer(false, true) } }, enabled = rightSelected.isNotEmpty() && leftFolder != null, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 3.dp)) { Text("← Move", fontSize = 10.sp) }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DualPaneColumn("LEFT", leftPath, leftFiles, leftSelected, activePane == "LEFT", { activePane = "LEFT" }, { uri -> leftSelected = if (uri in leftSelected) leftSelected - uri else leftSelected + uri }, { file ->
                activePane = "LEFT"
                if (file.isDirectory && leftTree != null) { leftFolder = file.uri; savePane("left", leftTree!!, file.uri); leftSelected = emptySet(); refresh++ }
                else openMediaFile(context, file)
            }, { activePane = "LEFT"; goUp(true) }, Modifier.weight(1f), onSetSelection = { leftSelected = it })
            VerticalDivider()
            DualPaneColumn("RIGHT", rightPath, rightFiles, rightSelected, activePane == "RIGHT", { activePane = "RIGHT" }, { uri -> rightSelected = if (uri in rightSelected) rightSelected - uri else rightSelected + uri }, { file ->
                activePane = "RIGHT"
                if (file.isDirectory && rightTree != null) { rightFolder = file.uri; savePane("right", rightTree!!, file.uri); rightSelected = emptySet(); refresh++ }
                else openMediaFile(context, file)
            }, { activePane = "RIGHT"; goUp(false) }, Modifier.weight(1f), onSetSelection = { rightSelected = it })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${leftSelected.size} selected on left", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            TextButton(onClick = { if (activePane == "LEFT") leftSelected = emptySet() else rightSelected = emptySet() }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("Clear active selection", fontSize = 10.sp) }
            Text("${rightSelected.size} selected on right", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
        }
        Text("Tap a folder to open it. Tap files to select multiple items, then use the transfer arrows. Some Android folder providers restrict copy or move.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
    }
}

@Composable
fun DualPaneColumn(
    label: String,
    path: String,
    files: List<MediaFile>,
    selected: Set<Uri>,
    active: Boolean,
    onActivate: () -> Unit,
    onSelect: (Uri) -> Unit,
    onOpen: (MediaFile) -> Unit,
    onUp: () -> Unit,
    modifier: Modifier = Modifier,
    onSetSelection: (Set<Uri>) -> Unit = {}
) {
    Column(
        modifier.fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
            .padding(5.dp)
            .clickable { onActivate() }
    ) {
        Column(
            Modifier.fillMaxWidth()
                .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(7.dp))
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (active) "● $label" else label, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                TextButton(onClick = onUp, contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp)) { Text("↑ Up", fontSize = 10.sp) }
            }
            Text(path, fontSize = 9.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            Text("${files.size} items • ${selected.size} selected", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        }
        if (files.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Open a folder", fontSize = 11.sp, color = Color.Gray) }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                items(files, key = { it.uri.toString() }) { file ->
                    val isSelected = file.uri in selected
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onActivate()
                            if (file.isDirectory) onOpen(file) else onSelect(file.uri)
                        },
                        shape = RoundedCornerShape(7.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(Modifier.padding(horizontal = 5.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (file.isDirectory) "📁" else when (file.category) { "Images" -> "🖼"; "Videos" -> "▶"; "Audio" -> "♫"; else -> "📄" }, fontSize = 17.sp)
                            Spacer(Modifier.width(5.dp))
                            Column(Modifier.weight(1f)) {
                                Text(displayFileName(LocalContext.current, file.name), fontSize = 10.sp, maxLines = 2, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                                if (!file.isDirectory) Text(formatFileSize(file.size), fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                            }
                            if (isSelected) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
            val selectable = files.filterNot { it.isDirectory }.map { it.uri }.toSet()
            val allSelected = selectable.isNotEmpty() && selected.containsAll(selectable)
            TextButton(onClick = { onSetSelection(if (allSelected) emptySet() else selectable) }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 1.dp)) {
                Text(if (allSelected) "Clear selection" else "Select all files", fontSize = 9.sp)
            }
        }
    }
}

@Composable
fun SinglePaneFileManagerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val preferences = remember {
        context.getSharedPreferences("dec_loaded_settings", Context.MODE_PRIVATE)
    }

    var selectedFilter by remember { mutableStateOf("All") }
    var selectedFiles by remember { mutableStateOf(setOf<Uri>()) }
    var displayedFiles by remember { mutableStateOf(emptyList<MediaFile>()) }
    var permissionGranted by remember { mutableStateOf(hasMediaPermission(context)) }
    var accessKey by remember { mutableIntStateOf(0) }
    val fullMediaAccess = remember(accessKey) { grantedMediaCategories(context).size == 3 }
    var pendingDelete by remember { mutableStateOf<List<MediaFile>?>(null) }
    var sortBy by remember { mutableStateOf("Date") }
    var sortMenu by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var treeUri by remember { mutableStateOf<Uri?>(null) }
    var currentFolderUri by remember { mutableStateOf<Uri?>(null) }
    var renameTarget by remember { mutableStateOf<MediaFile?>(null) }
    var renameText by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val transferController = remember { TransferController() }
    val selectedFolderFiles = displayedFiles.filter {
        it.uri in selectedFiles && it.source == "folder" && !it.isDirectory
    }

    val permissions = remember { requiredMediaPermissions() }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionGranted = hasMediaPermission(context)
        accessKey++
    }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { pickedUri ->
        if (pickedUri != null) {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(pickedUri, flags)

                val rootDocumentId = DocumentsContract.getTreeDocumentId(pickedUri)
                val rootDocumentUri = DocumentsContract.buildDocumentUriUsingTree(
                    pickedUri,
                    rootDocumentId
                )

                treeUri = pickedUri
                currentFolderUri = rootDocumentUri
                selectedFiles = emptySet()

                if (preferences.getBoolean("remember_folders", true)) {
                    preferences.edit()
                        .putString("folder_tree_uri", pickedUri.toString())
                        .putString("last_folder_uri", rootDocumentUri.toString())
                        .apply()
                }

                reloadKey++
                Toast.makeText(context, "Folder access granted.", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    "Unable to save access to that folder.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val destinationPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { destinationTree ->
        if (destinationTree != null) {
            val operation = preferences.getString("pending_file_operation", null)
            val sources = displayedFiles.filter {
                it.uri in selectedFiles && it.source == "folder" && !it.isDirectory
            }
            val sourceParent = currentFolderUri
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                resolver.takePersistableUriPermission(destinationTree, flags)
                val destinationId = DocumentsContract.getTreeDocumentId(destinationTree)
                val destinationDocument = DocumentsContract.buildDocumentUriUsingTree(
                    destinationTree,
                    destinationId
                )

                if (sources.isEmpty() || sourceParent == null || operation == null) {
                    Toast.makeText(context, "Select accessible files first.", Toast.LENGTH_SHORT).show()
                } else {
                    preferences.edit().remove("pending_file_operation").apply()
                    transferController.begin(
                        coroutineScope,
                        context,
                        TransferRequest(sources, sourceParent, destinationTree, destinationDocument, operation == "Move")
                    ) {
                        selectedFiles = emptySet()
                        reloadKey++
                    }
                }
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    "Could not access the destination folder.",
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            preferences.edit().remove("pending_file_operation").apply()
        }
    }

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedFiles = emptySet()
            reloadKey++
            Toast.makeText(context, "Android confirmed the deletion.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Deletion cancelled. No files were changed.", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        sortBy = preferences.getString("sort_by", "Date") ?: "Date"

        val savedTree = if (preferences.getBoolean("remember_folders", true)) preferences.getString("folder_tree_uri", null) else null
        val savedFolder = if (preferences.getBoolean("remember_folders", true)) preferences.getString("last_folder_uri", null) else null

        if (savedTree != null && savedFolder != null) {
            try {
                val candidateTree = Uri.parse(savedTree)
                val candidateFolder = Uri.parse(savedFolder)
                val hasGrant = context.contentResolver.persistedUriPermissions.any {
                    it.uri == candidateTree && it.isReadPermission
                }
                if (hasGrant) {
                    treeUri = candidateTree
                    currentFolderUri = candidateFolder
                }
            } catch (_: Exception) {
                treeUri = null
                currentFolderUri = null
            }
        }

        if (!permissionGranted && !preferences.getBoolean("media_permission_prompted", false)) {
            preferences.edit().putBoolean("media_permission_prompted", true).apply()
            permissionLauncher.launch(permissions)
        }
    }

    LaunchedEffect(
        permissionGranted,
        accessKey,
        selectedFilter,
        sortBy,
        reloadKey,
        currentFolderUri
    ) {
        val loaded = withContext(Dispatchers.IO) {
            val combined = mutableListOf<MediaFile>()

            if (selectedFilter in listOf("All", "Images", "Videos", "Audio")) {
                if (permissionGranted) {
                    combined.addAll(loadMediaFiles(context, selectedFilter))
                }
            }

            val activeTree = treeUri
            val activeFolder = currentFolderUri
            if (activeTree != null && activeFolder != null) {
                combined.addAll(loadFolderFiles(context, activeTree, activeFolder, selectedFilter))
            }

            val unique = combined.distinctBy { it.uri.toString() }

            sortFiles(unique, sortBy)
        }

        displayedFiles = loaded
    }

    fun goUpOneFolder() {
        val activeTree = treeUri ?: return
        val activeFolder = currentFolderUri ?: return
        try {
            val rootId = DocumentsContract.getTreeDocumentId(activeTree)
            val currentId = DocumentsContract.getDocumentId(activeFolder)
            if (currentId == rootId) return

            val parentId = currentId.substringBeforeLast('/', rootId)
                .ifBlank { rootId }
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(activeTree, parentId)

            currentFolderUri = parentUri
            if (preferences.getBoolean("remember_folders", true)) {
                preferences.edit().putString("last_folder_uri", parentUri.toString()).apply()
            }
            selectedFiles = emptySet()
            reloadKey++
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to go to the parent folder.", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun requestMediaDeletion(mediaTargets: List<MediaFile>) {
        val uris = mediaTargets.map { it.uri }
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                val request = MediaStore.createDeleteRequest(resolver, uris)
                deleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            } else {
                val deleted = withContext(Dispatchers.IO) {
                    uris.count { uri ->
                        try {
                            resolver.delete(uri, null, null) > 0
                        } catch (e: SecurityException) {
                            Log.w(TAG, "Delete refused for $uri: ${e.message}")
                            false
                        }
                    }
                }
                selectedFiles = emptySet()
                reloadKey++
                val blocked = uris.size - deleted
                Toast.makeText(
                    context,
                    "$deleted of ${uris.size} media file(s) deleted." +
                        if (blocked > 0) " Android blocked $blocked file(s) that belong to other apps." else "",
                    Toast.LENGTH_LONG
                ).show()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Media deletion request failed", e)
            Toast.makeText(context, "Unable to delete selected media: ${e.message ?: "unknown error"}", Toast.LENGTH_LONG).show()
        }
    }

    fun performDelete(targets: List<MediaFile>) {
        val folderTargets = targets.filter { it.source == "folder" }
        val mediaTargets = targets.filter { it.source == "media" }
        coroutineScope.launch {
            if (folderTargets.isNotEmpty()) {
                val failed = withContext(Dispatchers.IO) {
                    folderTargets.filterNot { file ->
                        try {
                            DocumentsContract.deleteDocument(resolver, file.uri)
                        } catch (e: Exception) {
                            Log.w(TAG, "Provider refused deletion of ${file.name}: ${e.message}")
                            false
                        }
                    }
                }
                val deleted = folderTargets.size - failed.size
                Toast.makeText(
                    context,
                    "$deleted file(s) deleted." +
                        if (failed.isNotEmpty()) " ${failed.size} could not be deleted by the storage provider." else "",
                    Toast.LENGTH_LONG
                ).show()
            }
            if (mediaTargets.isEmpty()) {
                selectedFiles = emptySet()
                reloadKey++
            } else {
                requestMediaDeletion(mediaTargets)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(14.dp)
    ) {
        Text(
            "DEC FILE MANAGER",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text("Browse and organise your files.", color = Color.Gray, fontSize = 13.sp)

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = { folderPicker.launch(treeUri) }) {
                Text(if (treeUri == null) "Choose folder" else "Change folder")
            }
            if (currentFolderUri != null) {
                OutlinedButton(onClick = { goUpOneFolder() }) {
                    Text("Up")
                }
            }
        }

        if (currentFolderUri != null) {
            Text(
                "Folder access is active • showing this folder's contents",
                color = Color.Gray,
                fontSize = 11.sp
            )
        } else {
            Text(
                "Choose a folder to browse documents and other files.",
                color = Color.Gray,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf(
                "All", "Images", "Videos", "Audio",
                "Documents", "Archives", "APKs"
            ).forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = {
                        selectedFilter = filter
                        selectedFiles = emptySet()
                    },
                    label = { Text(filter, fontSize = 11.sp) }
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "${displayedFiles.size} items",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Box {
                TextButton(onClick = { sortMenu = true }) {
                    Text("Sort: $sortBy")
                }
                DropdownMenu(
                    expanded = sortMenu,
                    onDismissRequest = { sortMenu = false }
                ) {
                    listOf("Date", "Name", "Size").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                sortBy = option
                                preferences.edit().putString("sort_by", option).apply()
                                sortMenu = false
                            }
                        )
                    }
                }
            }
        }

        if (!fullMediaAccess) {
            TextButton(onClick = { permissionLauncher.launch(permissions) }) {
                Text(
                    if (permissionGranted) "Some media types are not accessible. Tap to review media access."
                    else "Grant media access to include phone photos, videos and audio"
                )
            }
        }

        if (displayedFiles.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = {
                        val selectable = displayedFiles
                            .filterNot { it.isDirectory }
                            .map { it.uri }
                            .toSet()
                        selectedFiles =
                            if (selectedFiles.containsAll(selectable)) emptySet()
                            else selectable
                    }
                ) {
                    Text(
                        if (selectedFiles.isNotEmpty() &&
                            selectedFiles.containsAll(
                                displayedFiles.filterNot { it.isDirectory }.map { it.uri }
                            )
                        ) "Clear selection" else "Select all"
                    )
                }

                if (selectedFiles.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${selectedFiles.size} selected", color = MaterialTheme.colorScheme.primary)
                        if (selectedFolderFiles.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    if (selectedFolderFiles.size == 1 && selectedFiles.size == 1) {
                                        renameTarget = selectedFolderFiles.first()
                                        renameText = selectedFolderFiles.first().name
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Select exactly one folder-access file to rename.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                enabled = selectedFolderFiles.size == 1 && selectedFiles.size == 1
                            ) {
                                Text("Rename")
                            }
                            TextButton(onClick = {
                                preferences.edit().putString("pending_file_operation", "Copy").apply()
                                destinationPicker.launch(null)
                            }) {
                                Text("Copy")
                            }
                            TextButton(onClick = {
                                preferences.edit().putString("pending_file_operation", "Move").apply()
                                destinationPicker.launch(null)
                            }) {
                                Text("Move")
                            }
                        }
                        TextButton(onClick = {
                            pendingDelete = displayedFiles.filter { it.uri in selectedFiles && !it.isDirectory }
                        }) {
                            Text("Delete", color = Color.Red)
                        }
                    }
                    if (selectedFiles.size > selectedFolderFiles.size) {
                        Text(
                            "Copy, move and rename apply to files opened through your chosen folder. MediaStore selections are not included.",
                            color = Color.Gray,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        if (displayedFiles.isEmpty()) {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (currentFolderUri == null && selectedFilter !in
                        listOf("All", "Images", "Videos", "Audio")
                    ) {
                        "Choose a folder to browse this file category."
                    } else {
                        "No files found in this category."
                    },
                    color = Color.Gray
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayedFiles, key = { it.uri.toString() }) { file ->
                    MediaFileCard(
                        file = file,
                        selected = file.uri in selectedFiles,
                        onSelect = { checked ->
                            selectedFiles =
                                if (checked) selectedFiles + file.uri
                                else selectedFiles - file.uri
                        },
                        onOpen = {
                            if (file.isDirectory) {
                                currentFolderUri = file.uri
                                if (preferences.getBoolean("remember_folders", true)) {
                                    preferences.edit().putString("last_folder_uri", file.uri.toString()).apply()
                                }
                                selectedFiles = emptySet()
                                reloadKey++
                            } else {
                                openMediaFile(context, file)
                            }
                        }
                    )
                }
            }
        }
    }

    TransferDialogs(transferController)

    val deleteTargets = pendingDelete
    if (deleteTargets != null) {
        val folderCount = deleteTargets.count { it.source == "folder" }
        val mediaCount = deleteTargets.size - folderCount
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${deleteTargets.size} file(s)?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Total size: ${formatFileSize(deleteTargets.sumOf { it.size })}")
                    if (folderCount > 0) {
                        Text("$folderCount file(s) opened through folder access will be deleted permanently. DEC Loaded cannot recover them.")
                    }
                    if (mediaCount > 0) {
                        Text("$mediaCount media file(s) will be sent to Android, which will ask you to confirm.")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    performDelete(deleteTargets)
                }) { Text("Delete", color = Color.Red) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }

    val targetToRename = renameTarget
    if (targetToRename != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename file") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("New name") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newName = renameText.trim()
                        if (newName.isBlank() || newName == targetToRename.name) {
                            renameTarget = null
                        } else {
                            coroutineScope.launch {
                                val renamed = withContext(Dispatchers.IO) {
                                    try {
                                        DocumentsContract.renameDocument(
                                            resolver,
                                            targetToRename.uri,
                                            newName
                                        ) != null
                                    } catch (_: Exception) {
                                        false
                                    }
                                }
                                renameTarget = null
                                selectedFiles = emptySet()
                                reloadKey++
                                Toast.makeText(
                                    context,
                                    if (renamed) "File renamed." else "Android could not rename this file.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                ) {
                    Text("Rename")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun MediaFileCard(
    file: MediaFile,
    selected: Boolean,
    onSelect: (Boolean) -> Unit,
    onOpen: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(13.dp)
    ) {
        Row(
            modifier = Modifier.padding(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (file.isDirectory) {
                Spacer(Modifier.width(8.dp))
            } else {
                Checkbox(checked = selected, onCheckedChange = onSelect)
            }

            MediaThumbnail(file)

            Spacer(Modifier.width(10.dp))

            Column(
                Modifier.weight(1f).clickable { onOpen() }
            ) {
                Text(
                    displayFileName(context, file.name),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    if (file.isDirectory) {
                        "Folder"
                    } else {
                        "${formatFileSize(file.size)} • ${formatDate(file.date)}"
                    },
                    color = Color.Gray,
                    fontSize = 11.sp
                )
                Text(file.category, color = Orange, fontSize = 10.sp)
            }

            TextButton(onClick = onOpen) {
                Text(if (file.isDirectory) "Open" else "View")
            }
        }
    }
}

@Composable
fun MediaThumbnail(file: MediaFile) {
    val context = LocalContext.current

    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = file.uri
    ) {
        value = withContext(Dispatchers.IO) {
            try {
                if (!file.isDirectory &&
                    file.category == "Images" &&
                    Build.VERSION.SDK_INT >= 29
                ) {
                    context.contentResolver.loadThumbnail(
                        file.uri,
                        android.util.Size(120, 120),
                        null
                    )
                } else null
            } catch (_: Exception) {
                null
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = file.name,
            modifier = Modifier.size(58.dp)
        )
    } else {
        val symbol = when {
            file.isDirectory -> "📁"
            file.category == "Images" -> "▧"
            file.category == "Videos" -> "▶"
            file.category == "Audio" -> "♫"
            file.category == "Documents" -> "▤"
            file.category == "Archives" -> "▣"
            file.category == "APKs" -> "⬇"
            else -> "•"
        }

        Box(
            modifier = Modifier
                .size(58.dp)
                .background(
                    if (file.isDirectory) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Orange.copy(alpha = 0.18f),
                    RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(symbol, color = MaterialTheme.colorScheme.primary, fontSize = 25.sp)
        }
    }
}

private const val PERMISSION_VISUAL_USER_SELECTED = "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"

fun requiredMediaPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_AUDIO,
        PERMISSION_VISUAL_USER_SELECTED
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_AUDIO
    )
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

/** Media categories ("Images", "Videos", "Audio") this app may currently read through MediaStore. */
fun grantedMediaCategories(context: Context): Set<String> {
    fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    return when {
        Build.VERSION.SDK_INT >= 33 -> buildSet {
            val partialVisual = Build.VERSION.SDK_INT >= 34 && granted(PERMISSION_VISUAL_USER_SELECTED)
            if (granted(Manifest.permission.READ_MEDIA_IMAGES) || partialVisual) add("Images")
            if (granted(Manifest.permission.READ_MEDIA_VIDEO) || partialVisual) add("Videos")
            if (granted(Manifest.permission.READ_MEDIA_AUDIO)) add("Audio")
        }
        granted(Manifest.permission.READ_EXTERNAL_STORAGE) -> setOf("Images", "Videos", "Audio")
        else -> emptySet()
    }
}

fun hasMediaPermission(context: Context): Boolean = grantedMediaCategories(context).isNotEmpty()

fun loadMediaFiles(context: Context, filter: String): List<MediaFile> {
    val resolver = context.contentResolver
    val results = mutableListOf<MediaFile>()

    val collections = when (filter) {
        "Images" -> listOf(MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "Images")
        "Videos" -> listOf(MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "Videos")
        "Audio" -> listOf(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to "Audio")
        "All" -> listOf(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "Images",
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "Videos",
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to "Audio"
        )
        else -> emptyList()
    }

    val projection = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_MODIFIED,
        MediaStore.MediaColumns.MIME_TYPE
    )

    val allowedCategories = grantedMediaCategories(context)

    for ((collectionUri, category) in collections) {
        if (category !in allowedCategories) continue
        try {
            resolver.query(
                collectionUri,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val mimeColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val uri = Uri.withAppendedPath(collectionUri, id.toString())

                    results.add(
                        MediaFile(
                            name = cursor.getString(nameColumn) ?: "Unknown file",
                            size = cursor.getLong(sizeColumn),
                            date = cursor.getLong(dateColumn),
                            uri = uri,
                            mimeType = cursor.getString(mimeColumn) ?: "*/*",
                            category = category,
                            source = "media"
                        )
                    )
                }
            }
        } catch (e: Exception) {
            // Continue loading other media categories, but leave a trace for debugging.
            Log.w(TAG, "MediaStore query failed for $category: ${e.message}")
        }
    }

    return results
}

fun loadFolderFiles(
    context: Context,
    treeUri: Uri,
    folderUri: Uri,
    filter: String
): List<MediaFile> {
    val results = mutableListOf<MediaFile>()
    val showHidden = context.getSharedPreferences("dec_loaded_settings", Context.MODE_PRIVATE)
        .getBoolean("show_hidden", false)

    try {
        val parentDocumentId = DocumentsContract.getDocumentId(folderUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            parentDocumentId
        )

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        context.contentResolver.query(
            childrenUri,
            projection,
            null,
            null,
            null
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            val dateColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

            while (cursor.moveToNext()) {
                val documentId = cursor.getString(idColumn) ?: continue
                val name = cursor.getString(nameColumn) ?: "Unknown file"
                val mime = cursor.getString(mimeColumn) ?: "*/*"
                val isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR
                val category = if (isDirectory) "Folders" else classifyFile(name, mime)
                if (!showHidden && name.startsWith(".")) continue

                if (filter != "All" && filter != category) continue

                val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)

                results.add(
                    MediaFile(
                        name = name,
                        size = if (isDirectory) 0L else cursor.getLong(sizeColumn).coerceAtLeast(0L),
                        date = (cursor.getLong(dateColumn).coerceAtLeast(0L) / 1000L),
                        uri = uri,
                        mimeType = mime,
                        category = category,
                        isDirectory = isDirectory,
                        source = "folder"
                    )
                )
            }
        }
    } catch (e: Exception) {
        // A provider may restrict a folder or return incomplete metadata.
        Log.w(TAG, "Folder listing failed: ${e.message}")
    }

    return results
}

fun classifyFile(name: String, mimeType: String): String {
    val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)

    return when {
        mimeType.startsWith("image/") -> "Images"
        mimeType.startsWith("video/") -> "Videos"
        mimeType.startsWith("audio/") -> "Audio"
        extension in setOf(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "rtf", "odt", "ods", "odp", "csv"
        ) -> "Documents"
        extension in setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz") -> "Archives"
        extension == "apk" -> "APKs"
        mimeType == "application/vnd.android.package-archive" -> "APKs"
        else -> "Other"
    }
}

fun openMediaFile(context: Context, file: MediaFile) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(file.uri, file.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No compatible app found.", Toast.LENGTH_LONG).show()
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open this file.", Toast.LENGTH_LONG).show()
    }
}

@Composable
fun EraserScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("DEC ERASER", color = MaterialTheme.colorScheme.primary, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(12.dp))
        Text("Three cleaning modes are in development.", color = Color.Gray)
        Spacer(Modifier.height(24.dp))
        ComingSoonCard("Sponge", "Review media one item at a time.", "◉")
        Spacer(Modifier.height(12.dp))
        ComingSoonCard("SwipeWipe", "Category-based media cleaning.", "↔")
        Spacer(Modifier.height(12.dp))
        ComingSoonCard("SwipeLit", "Duplicates and similar media.", "✦")
    }
}

@Composable
fun ComingSoonCard(title: String, description: String, symbol: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(symbol, color = Orange.copy(alpha = 0.5f), fontSize = 27.sp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(description, color = Color.Gray, fontSize = 13.sp)
            }
            Text("In development", color = Orange, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun InsightsScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("STORAGE INSIGHTS", color = MaterialTheme.colorScheme.primary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(
            "Storage analysis and large-file discovery will be added in a later update.",
            color = Color.Gray
        )
    }
}

fun displayFileName(context: Context, name: String): String {
    val showExtensions = context.getSharedPreferences("dec_loaded_settings", Context.MODE_PRIVATE)
        .getBoolean("show_extensions", true)
    return if (showExtensions || (name.startsWith(".") && name.indexOf('.', 1) < 0)) name
    else name.substringBeforeLast('.', name)
}

fun formatFileSize(size: Long): String {
    return when {
        size < 1024 -> "$size B"
        size < 1024 * 1024 -> "%.1f KB".format(size / 1024.0)
        size < 1024L * 1024L * 1024L ->
            "%.1f MB".format(size / (1024.0 * 1024.0))
        else -> "%.2f GB".format(size / (1024.0 * 1024.0 * 1024.0))
    }
}

fun formatDate(timestamp: Long): String {
    if (timestamp <= 0L) return "Unknown date"
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        .format(Date(timestamp * 1000))
}

// ---------------------------------------------------------------------------
// Shared sorting
// ---------------------------------------------------------------------------

/** Folders always come first; then the chosen key. */
fun sortFiles(files: List<MediaFile>, sortBy: String): List<MediaFile> {
    val foldersFirst = compareBy<MediaFile> { !it.isDirectory }
    return when (sortBy) {
        "Name" -> files.sortedWith(foldersFirst.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        "Size" -> files.sortedWith(foldersFirst.thenByDescending { it.size })
        else -> files.sortedWith(foldersFirst.thenByDescending { it.date })
    }
}

// ---------------------------------------------------------------------------
// Transfer engine: copy / move with conflict handling, progress, cancellation
// and an honest report. Uses the provider's native copy/move when available and
// falls back to a verified stream copy (e.g. between different storage providers).
// ---------------------------------------------------------------------------

enum class ConflictPolicy { SKIP, REPLACE, KEEP_BOTH }

data class TransferRequest(
    val sources: List<MediaFile>,
    val sourceParent: Uri,
    val destTree: Uri,
    val destFolder: Uri,
    val move: Boolean
)

data class TransferReport(
    val succeeded: Int,
    val skipped: Int,
    val failed: List<String>,
    val cancelled: Boolean,
    val move: Boolean,
    val total: Int
)

private class TransferCancelledException : Exception()

private const val COPY_BUFFER_BYTES = 64 * 1024

class TransferController {
    var pending by mutableStateOf<TransferRequest?>(null)
        private set
    var conflictCount by mutableIntStateOf(0)
        private set
    var progress by mutableStateOf<Pair<Int, Int>?>(null)
        private set
    var report by mutableStateOf<TransferReport?>(null)
        private set

    private var onFinished: () -> Unit = {}
    private val cancelFlag = AtomicBoolean(false)

    fun begin(scope: CoroutineScope, context: Context, request: TransferRequest, onFinished: () -> Unit) {
        if (progress != null) return
        this.onFinished = onFinished
        scope.launch {
            val conflicts = withContext(Dispatchers.IO) { countConflicts(context, request) }
            if (conflicts == 0) {
                // Nothing can be overwritten, so keeping both is always safe.
                start(scope, context, request, ConflictPolicy.KEEP_BOTH)
            } else {
                conflictCount = conflicts
                pending = request
            }
        }
    }

    fun start(scope: CoroutineScope, context: Context, request: TransferRequest, policy: ConflictPolicy) {
        pending = null
        cancelFlag.set(false)
        val total = request.sources.size
        progress = 0 to total
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                transferDocuments(context, request, policy, { cancelFlag.get() }) { done -> progress = done to total }
            }
            progress = null
            report = result
            onFinished()
        }
    }

    fun cancel() = cancelFlag.set(true)
    fun dismissPending() { pending = null }
    fun dismissReport() { report = null }
}

@Composable
fun TransferDialogs(controller: TransferController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pending = controller.pending
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { controller.dismissPending() },
            title = { Text("Name conflicts") },
            text = {
                Column {
                    Text("${controller.conflictCount} of ${pending.sources.size} file(s) already exist in the destination folder.")
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { controller.start(scope, context, pending, ConflictPolicy.SKIP) }) { Text("Skip existing files") }
                    TextButton(onClick = { controller.start(scope, context, pending, ConflictPolicy.REPLACE) }) {
                        Text("Replace existing files", color = Color.Red)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { controller.start(scope, context, pending, ConflictPolicy.KEEP_BOTH) }) { Text("Keep both") }
            },
            dismissButton = { TextButton(onClick = { controller.dismissPending() }) { Text("Cancel") } }
        )
    }

    val progress = controller.progress
    if (progress != null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Transferring files") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${progress.first} of ${progress.second} file(s) processed")
                    LinearProgressIndicator(
                        progress = { if (progress.second == 0) 0f else progress.first.toFloat() / progress.second },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { controller.cancel() }) { Text("Cancel") } }
        )
    }

    val report = controller.report
    if (report != null) {
        val verb = if (report.move) "moved" else "copied"
        AlertDialog(
            onDismissRequest = { controller.dismissReport() },
            title = { Text(if (report.cancelled) "Transfer cancelled" else "Transfer finished") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${report.succeeded} of ${report.total} file(s) $verb.")
                    if (report.skipped > 0) Text("${report.skipped} skipped.")
                    if (report.failed.isNotEmpty()) {
                        Text("${report.failed.size} failed:", color = Color.Red)
                        report.failed.take(5).forEach { Text("• $it", fontSize = 12.sp) }
                        if (report.failed.size > 5) Text("…and ${report.failed.size - 5} more.", fontSize = 12.sp)
                    }
                    if (report.cancelled) Text("Files already transferred were kept.", fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = { controller.dismissReport() }) { Text("OK") } }
        )
    }
}

private fun isSameFolder(a: Uri, b: Uri): Boolean = try {
    a.authority == b.authority && DocumentsContract.getDocumentId(a) == DocumentsContract.getDocumentId(b)
} catch (_: IllegalArgumentException) {
    false
}

private fun queryChildNames(resolver: android.content.ContentResolver, tree: Uri, folder: Uri): Map<String, Uri> {
    val result = mutableMapOf<String, Uri>()
    try {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(folder))
        resolver.query(
            children,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME
            ),
            null, null, null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                result[name] = DocumentsContract.buildDocumentUriUsingTree(tree, id)
            }
        }
    } catch (e: Exception) {
        Log.w(TAG, "Could not list destination folder: ${e.message}")
    }
    return result
}

private fun countConflicts(context: Context, request: TransferRequest): Int {
    if (isSameFolder(request.sourceParent, request.destFolder)) return 0 // handled safely by the engine
    val names = queryChildNames(context.contentResolver, request.destTree, request.destFolder).keys
    return request.sources.count { it.name in names }
}

fun uniqueName(name: String, taken: Set<String>): String {
    if (name !in taken) return name
    val dot = name.lastIndexOf('.')
    val base = if (dot > 0) name.substring(0, dot) else name
    val extension = if (dot > 0) name.substring(dot) else ""
    var index = 1
    while ("$base ($index)$extension" in taken) index++
    return "$base ($index)$extension"
}

private fun providerTransfer(resolver: android.content.ContentResolver, request: TransferRequest, file: MediaFile): Uri? =
    try {
        if (request.move) {
            DocumentsContract.moveDocument(resolver, file.uri, request.sourceParent, request.destFolder)
        } else {
            DocumentsContract.copyDocument(resolver, file.uri, request.destFolder)
        }
    } catch (e: Exception) {
        Log.w(TAG, "Provider transfer unavailable for ${file.name}: ${e.message}")
        null
    }

private fun streamTransfer(
    resolver: android.content.ContentResolver,
    request: TransferRequest,
    file: MediaFile,
    isCancelled: () -> Boolean
): Uri {
    val mime = if (file.mimeType.isBlank() || file.mimeType == "*/*") "application/octet-stream" else file.mimeType
    val destination = DocumentsContract.createDocument(resolver, request.destFolder, mime, file.name)
        ?: throw IOException("The destination refused to create the file")
    var copied = 0L
    try {
        val input = resolver.openInputStream(file.uri) ?: throw IOException("Cannot open the source file")
        val output = resolver.openOutputStream(destination, "w") ?: throw IOException("Cannot open the destination file")
        input.use { source ->
            output.use { sink ->
                val buffer = ByteArray(COPY_BUFFER_BYTES)
                while (true) {
                    if (isCancelled()) throw TransferCancelledException()
                    val read = source.read(buffer)
                    if (read < 0) break
                    sink.write(buffer, 0, read)
                    copied += read
                }
                sink.flush()
            }
        }
        if (file.size > 0 && copied != file.size) {
            throw IOException("Size mismatch: copied $copied of ${file.size} bytes")
        }
    } catch (e: Exception) {
        // Remove the incomplete destination file so no corrupt copy is left behind.
        try {
            DocumentsContract.deleteDocument(resolver, destination)
        } catch (cleanup: Exception) {
            Log.w(TAG, "Could not remove partial file: ${cleanup.message}")
        }
        throw e
    }
    if (request.move && !DocumentsContract.deleteDocument(resolver, file.uri)) {
        throw IOException("Copied, but the original could not be removed")
    }
    return destination
}

fun transferDocuments(
    context: Context,
    request: TransferRequest,
    policy: ConflictPolicy,
    isCancelled: () -> Boolean,
    onProgress: (Int) -> Unit
): TransferReport {
    val resolver = context.contentResolver
    val existing = queryChildNames(resolver, request.destTree, request.destFolder).toMutableMap()
    val sameFolder = isSameFolder(request.sourceParent, request.destFolder)
    var succeeded = 0
    var skipped = 0
    var cancelled = false
    val failed = mutableListOf<String>()

    for ((index, file) in request.sources.withIndex()) {
        if (isCancelled()) {
            cancelled = true
            break
        }
        try {
            // Transferring into the folder a file already lives in must never overwrite the source.
            val effective = when {
                sameFolder && request.move -> ConflictPolicy.SKIP
                sameFolder -> ConflictPolicy.KEEP_BOTH
                else -> policy
            }
            var targetName: String? = null
            var replaceTarget: Uri? = null
            val clash = existing[file.name]
            if (clash != null) {
                when (effective) {
                    ConflictPolicy.SKIP -> {
                        skipped++
                        continue
                    }
                    // The old file is removed only after the new one has been transferred safely.
                    ConflictPolicy.REPLACE -> replaceTarget = clash
                    ConflictPolicy.KEEP_BOTH -> targetName = uniqueName(file.name, existing.keys)
                }
            }

            val newUri = providerTransfer(resolver, request, file) ?: streamTransfer(resolver, request, file, isCancelled)

            var finalName = file.name
            if (replaceTarget != null) {
                if (!DocumentsContract.deleteDocument(resolver, replaceTarget)) {
                    throw IOException("Transferred, but the existing file could not be replaced")
                }
                existing.remove(file.name)
                try {
                    DocumentsContract.renameDocument(resolver, newUri, file.name)
                } catch (e: Exception) {
                    Log.w(TAG, "Could not restore the original name of ${file.name}: ${e.message}")
                }
            } else if (targetName != null && targetName != file.name) {
                try {
                    DocumentsContract.renameDocument(resolver, newUri, targetName)
                    finalName = targetName
                } catch (e: Exception) {
                    Log.w(TAG, "Could not rename ${file.name} to $targetName: ${e.message}")
                }
            }
            existing[finalName] = newUri
            succeeded++
        } catch (_: TransferCancelledException) {
            cancelled = true
            break
        } catch (e: Exception) {
            failed.add("${file.name}: ${e.message ?: e.javaClass.simpleName}")
        } finally {
            onProgress(index + 1)
        }
    }
    return TransferReport(succeeded, skipped, failed, cancelled, request.move, request.sources.size)
}
