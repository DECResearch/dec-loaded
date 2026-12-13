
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
    val category: String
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

    var selectedFilter by remember { mutableStateOf("All") }
    var selectedFiles by remember { mutableStateOf(setOf<Uri>()) }
    var mediaFiles by remember { mutableStateOf(emptyList<MediaFile>()) }
    var permissionGranted by remember { mutableStateOf(hasMediaPermission(context)) }
    var sortBy by remember { mutableStateOf("Date") }
    var sortMenu by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }

    val preferences = remember {
        context.getSharedPreferences("dec_loaded_settings", Context.MODE_PRIVATE)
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

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedFiles = emptySet()
            reloadKey++
            Toast.makeText(context, "Selected files deleted.", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        sortBy = preferences.getString("sort_by", "Date") ?: "Date"
        if (!permissionGranted) permissionLauncher.launch(permissions)
    }

    LaunchedEffect(permissionGranted, selectedFilter, sortBy, reloadKey) {
        if (permissionGranted) {
            mediaFiles = withContext(Dispatchers.IO) {
                loadMediaFiles(context, selectedFilter).let { files ->
                    when (sortBy) {
                        "Name" -> files.sortedBy { it.name.lowercase(Locale.getDefault()) }
                        "Size" -> files.sortedByDescending { it.size }
                        else -> files.sortedByDescending { it.date }
                    }
                }
            }
        } else {
            mediaFiles = emptyList()
        }
    }

    fun deleteSelected() {
        val targets = mediaFiles.filter { it.uri in selectedFiles }
        if (targets.isEmpty()) return

        try {
            if (Build.VERSION.SDK_INT >= 30) {
                val request = MediaStore.createDeleteRequest(
                    resolver,
                    targets.map { it.uri }
                )
                deleteLauncher.launch(
                    IntentSenderRequest.Builder(request.intentSender).build()
                )
            } else {
                targets.forEach { resolver.delete(it.uri, null, null) }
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
        Text("Browse and organise your media.", color = Color.Gray, fontSize = 13.sp)

        Spacer(Modifier.height(12.dp))

        if (!permissionGranted) {
            Button(onClick = { permissionLauncher.launch(permissions) }) {
                Text("Grant media access")
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("All", "Images", "Videos", "Audio").forEach { filter ->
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
                Text("${mediaFiles.size} files", color = DeepTeal, fontWeight = FontWeight.Bold)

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

            if (mediaFiles.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = {
                            selectedFiles =
                                if (selectedFiles.size == mediaFiles.size) emptySet()
                                else mediaFiles.map { it.uri }.toSet()
                        }
                    ) {
                        Text(if (selectedFiles.size == mediaFiles.size) "Clear selection" else "Select all")
                    }

                    if (selectedFiles.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${selectedFiles.size} selected", color = DeepTeal)
                            TextButton(onClick = { deleteSelected() }) {
                                Text("Delete", color = Color.Red)
                            }
                        }
                    }
                }
            }

            if (mediaFiles.isEmpty()) {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No files found in this category.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(mediaFiles, key = { it.uri.toString() }) { file ->
                        MediaFileCard(
                            file = file,
                            selected = file.uri in selectedFiles,
                            onSelect = { checked ->
                                selectedFiles =
                                    if (checked) selectedFiles + file.uri
                                    else selectedFiles - file.uri
                            },
                            onOpen = { openMediaFile(context, file) }
                        )
                    }
                }
            }
        }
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
            Checkbox(checked = selected, onCheckedChange = onSelect)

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
                    "${formatFileSize(file.size)} • ${formatDate(file.date)}",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
                Text(file.category, color = Orange, fontSize = 10.sp)
            }

            TextButton(onClick = onOpen) {
                Text("Open")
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
                if (Build.VERSION.SDK_INT >= 29) {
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
        Box(
            modifier = Modifier
                .size(58.dp)
                .background(
                    if (file.category == "Images") Color(0xFFE5F0EF)
                    else Color(0xFFFFF0D9),
                    RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                when (file.category) {
                    "Images" -> "▧"
                    "Videos" -> "▶"
                    else -> "♫"
                },
                color = DeepTeal,
                fontSize = 25.sp
            )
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
        else -> listOf(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "Images",
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "Videos",
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to "Audio"
        )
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
                            category = category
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

fun openMediaFile(context: Context, file: MediaFile) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(file.uri, file.mimeType)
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
