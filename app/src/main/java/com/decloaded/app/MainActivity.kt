package com.decloaded.app

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DeepTeal = Color(0xFF073F43)
private val Navy = Color(0xFF071B55)
private val Orange = Color(0xFFFFA726)
private val PageBackground = Color(0xFFF3F6F5)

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
    var selectedTab by remember { mutableIntStateOf(0) }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = DeepTeal,
            secondary = Orange,
            background = PageBackground
        )
    ) {
        Scaffold(
            containerColor = PageBackground,
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    val tabs = listOf("Home", "Files", "DEC Eraser", "Insights")
                    val icons = listOf("⌂", "▤", "✦", "◉")

                    tabs.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Text(icons[index], fontSize = 21.sp) },
                            label = { Text(label) }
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
                color = DeepTeal,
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
            Text("YOUR TOOLS", color = DeepTeal, fontWeight = FontWeight.Bold)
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
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(symbol, color = Orange, fontSize = 27.sp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, color = DeepTeal, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(description, color = Color.Gray, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun FileManagerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val preferences = remember {
        context.getSharedPreferences("dec_loaded_settings", Context.MODE_PRIVATE)
    }

    var selectedFilter by remember { mutableStateOf("All") }
    var selectedFiles by remember { mutableStateOf(setOf<Uri>()) }
    var displayedFiles by remember { mutableStateOf(emptyList<MediaFile>()) }
    var permissionGranted by remember { mutableStateOf(hasMediaPermission(context)) }
    var sortBy by remember { mutableStateOf("Date") }
    var sortMenu by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var treeUri by remember { mutableStateOf<Uri?>(null) }
    var currentFolderUri by remember { mutableStateOf<Uri?>(null) }
    var renameTarget by remember { mutableStateOf<MediaFile?>(null) }
    var renameText by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val selectedFolderFiles = displayedFiles.filter {
        it.uri in selectedFiles && it.source == "folder" && !it.isDirectory
    }

    val permissions = remember {
        if (Build.VERSION.SDK_INT >= 33) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionGranted = hasMediaPermission(context)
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

                preferences.edit()
                    .putString("folder_tree_uri", pickedUri.toString())
                    .putString("last_folder_uri", rootDocumentUri.toString())
                    .apply()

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
                    coroutineScope.launch {
                        val completed = withContext(Dispatchers.IO) {
                            var count = 0
                            for (file in sources) {
                                try {
                                    val result = if (operation == "Move") {
                                        DocumentsContract.moveDocument(
                                            resolver,
                                            file.uri,
                                            sourceParent,
                                            destinationDocument
                                        )
                                    } else {
                                        DocumentsContract.copyDocument(
                                            resolver,
                                            file.uri,
                                            destinationDocument
                                        )
                                    }
                                    if (result != null) count++
                                } catch (_: Exception) {
                                    // Providers can refuse copy or move for protected files.
                                }
                            }
                            count
                        }
                        selectedFiles = emptySet()
                        reloadKey++
                        preferences.edit().remove("pending_file_operation").apply()
                        Toast.makeText(
                            context,
                            "$operation completed for $completed of ${sources.size} file(s).",
                            Toast.LENGTH_LONG
                        ).show()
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
            Toast.makeText(context, "Selected media deleted.", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        sortBy = preferences.getString("sort_by", "Date") ?: "Date"

        val savedTree = preferences.getString("folder_tree_uri", null)
        val savedFolder = preferences.getString("last_folder_uri", null)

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

        if (!permissionGranted) permissionLauncher.launch(permissions)
    }

    LaunchedEffect(
        permissionGranted,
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

            when (sortBy) {
                "Name" -> unique.sortedWith(
                    compareBy<MediaFile> { !it.isDirectory }
                        .thenBy { it.name.lowercase(Locale.getDefault()) }
                )
                "Size" -> unique.sortedByDescending { it.size }
                else -> unique.sortedWith(
                    compareBy<MediaFile> { !it.isDirectory }
                        .thenByDescending { it.date }
                )
            }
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
            preferences.edit().putString("last_folder_uri", parentUri.toString()).apply()
            selectedFiles = emptySet()
            reloadKey++
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to go to the parent folder.", Toast.LENGTH_SHORT).show()
        }
    }

    fun deleteSelected() {
        val targets = displayedFiles.filter {
            it.uri in selectedFiles && !it.isDirectory
        }
        if (targets.isEmpty()) return

        val folderTargets = targets.filter { it.source == "folder" }
        val mediaTargets = targets.filter { it.source == "media" }

        var folderDeleted = 0
        folderTargets.forEach { file ->
            try {
                if (DocumentsContract.deleteDocument(resolver, file.uri)) folderDeleted++
            } catch (_: Exception) {
                // A provider may refuse deletion; keep processing other selected files.
            }
        }

        if (mediaTargets.isEmpty()) {
            selectedFiles = emptySet()
            reloadKey++
            Toast.makeText(
                context,
                "$folderDeleted folder item(s) deleted.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= 30) {
                val request = MediaStore.createDeleteRequest(
                    resolver,
                    mediaTargets.map { it.uri }
                )
                deleteLauncher.launch(
                    IntentSenderRequest.Builder(request.intentSender).build()
                )
            } else {
                mediaTargets.forEach { resolver.delete(it.uri, null, null) }
                selectedFiles = emptySet()
                reloadKey++
                Toast.makeText(context, "Delete request completed.", Toast.LENGTH_SHORT).show()
            }
        } catch (_: SecurityException) {
            Toast.makeText(
                context,
                "Android could not authorise deletion. Please try again.",
                Toast.LENGTH_LONG
            ).show()
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to delete selected files.", Toast.LENGTH_LONG).show()
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(14.dp)
    ) {
        Text(
            "DEC FILE MANAGER",
            color = DeepTeal,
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
                color = DeepTeal,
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

        if (!permissionGranted) {
            TextButton(onClick = { permissionLauncher.launch(permissions) }) {
                Text("Grant media access to include phone photos, videos and audio")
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
                        Text("${selectedFiles.size} selected", color = DeepTeal)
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
                        TextButton(onClick = { deleteSelected() }) {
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
                                preferences.edit()
                                    .putString("last_folder_uri", file.uri.toString())
                                    .apply()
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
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
                    file.name,
                    color = DeepTeal,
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
                    if (file.isDirectory) Color(0xFFE5F0EF) else Color(0xFFFFF0D9),
                    RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(symbol, color = DeepTeal, fontSize = 25.sp)
        }
    }
}

fun hasMediaPermission(context: Context): Boolean {
    val permissions =
        if (Build.VERSION.SDK_INT >= 33) {
            listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    return permissions.any {
        ContextCompat.checkSelfPermission(context, it) ==
            PackageManager.PERMISSION_GRANTED
    }
}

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

    for ((collectionUri, category) in collections) {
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
        } catch (_: Exception) {
            // Continue loading other media categories.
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
    } catch (_: Exception) {
        // A provider may restrict a folder or return incomplete metadata.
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
    val context = LocalContext.current
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("DEC ERASER", color = DeepTeal, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(12.dp))
        Text("Choose your cleaning experience.", color = Color.Gray)
        Spacer(Modifier.height(24.dp))
        FeatureCard("Sponge", "Review media one item at a time.", "◉") {
            Toast.makeText(context, "Sponge is being developed.", Toast.LENGTH_SHORT).show()
        }
        Spacer(Modifier.height(12.dp))
        FeatureCard("SwipeWipe", "Quick swipe-based media review.", "↔") {
            Toast.makeText(context, "SwipeWipe is being developed.", Toast.LENGTH_SHORT).show()
        }
        Spacer(Modifier.height(12.dp))
        FeatureCard("SwipeLit", "Review duplicates and similar media.", "✦") {
            Toast.makeText(context, "SwipeLit is being developed.", Toast.LENGTH_SHORT).show()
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
        Text("STORAGE INSIGHTS", color = DeepTeal, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(
            "Storage analysis and large-file discovery will be added in a later update.",
            color = Color.Gray
        )
    }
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
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        .format(Date(timestamp * 1000))
}
