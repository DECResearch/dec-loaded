
package com.decloaded.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DeepTeal = Color(0xFF073F43)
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
        setContent {
            DECLoadedApp()
        }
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
                    val tabs = listOf("Home", "Files", "DEC Eraser")
                    val symbols = listOf("⌂", "▤", "✦")

                    tabs.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = {
                                Text(symbols[index], fontSize = 21.sp)
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> HomeScreen(Modifier.padding(padding))
                1 -> FileManagerScreen(Modifier.padding(padding))
                2 -> EraserScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                "DEC LOADED",
                color = DeepTeal,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Your files. Your space. Your control.",
                color = Color.Gray,
                fontSize = 14.sp
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = DeepTeal
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(22.dp)) {
                    Text(
                        "WELCOME TO DEC LOADED",
                        color = Orange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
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
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp
                    )
                }
            }
        }

        item {
            Text(
                "YOUR TOOLS",
                color = DeepTeal,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        item {
            FeatureCard(
                "DEC File Manager",
                "Browse, organise, copy, move and manage your files.",
                "▤"
            )
        }

        item {
            FeatureCard(
                "DEC Eraser",
                "Review photos and videos to decide what stays or goes.",
                "✦"
            )
        }

        item {
            FeatureCard(
                "Storage Insights",
                "Understand your storage usage and find large files.",
                "◉"
            )
        }

        item {
            Text(
                "DEC Research Hub",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
            )
        }
    }
}

@Composable
fun FeatureCard(title: String, description: String, symbol: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(symbol, color = Orange, fontSize = 27.sp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    title,
                    color = DeepTeal,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(description, color = Color.Gray, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun FileManagerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    var selectedFilter by remember { mutableStateOf("All") }
    var mediaFiles by remember { mutableStateOf(emptyList<MediaFile>()) }
    var permissionGranted by remember {
        mutableStateOf(hasMediaPermission(context))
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

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {
            permissionGranted = hasMediaPermission(context)
        }

    LaunchedEffect(Unit) {
        if (!permissionGranted) {
            permissionLauncher.launch(permissions)
        }
    }

    LaunchedEffect(permissionGranted, selectedFilter) {
        if (permissionGranted) {
            mediaFiles = loadMediaFiles(context, selectedFilter)
        } else {
            mediaFiles = emptyList()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "DEC FILE MANAGER",
            color = DeepTeal,
            fontSize = 23.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(Modifier.height(5.dp))

        Text(
            "Browse your phone's media files.",
            color = Color.Gray,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(16.dp))

        if (!permissionGranted) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "Media access required",
                        color = DeepTeal,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Allow DEC Loaded to access your photos, videos and audio files.",
                        color = Color.Gray
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            permissionLauncher.launch(permissions)
                        }
                    ) {
                        Text("Grant permission")
                    }
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("All", "Images", "Videos", "Audio").forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${mediaFiles.size} files found",
                    color = DeepTeal,
                    fontWeight = FontWeight.Bold
                )

                TextButton(
                    onClick = {
                        mediaFiles = loadMediaFiles(context, selectedFilter)
                    }
                ) {
                    Text("Refresh")
                }
            }

            if (mediaFiles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No files found in this category.",
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(mediaFiles) { file ->
                        MediaFileCard(file) {
                            openMediaFile(context, file)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MediaFileCard(file: MediaFile, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        shape = RoundedCornerShape(13.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                when (file.category) {
                    "Images" -> "▧"
                    "Videos" -> "▶"
                    else -> "♫"
                },
                color = Orange,
                fontSize = 26.sp
            )

            Spacer(Modifier.width(13.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    file.name,
                    color = DeepTeal,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )

                Text(
                    "${formatFileSize(file.size)}  •  ${formatDate(file.date)}",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }

            Text("›", color = DeepTeal, fontSize = 25.sp)
        }
    }
}

fun hasMediaPermission(context: Context): Boolean {
    val requiredPermissions =
        if (Build.VERSION.SDK_INT >= 33) {
            listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    return requiredPermissions.any {
        ContextCompat.checkSelfPermission(
            context,
            it
        ) == PackageManager.PERMISSION_GRANTED
    }
}

fun loadMediaFiles(
    context: Context,
    filter: String
): List<MediaFile> {
    val resolver = context.contentResolver
    val results = mutableListOf<MediaFile>()

    val collections = when (filter) {
        "Images" -> listOf(
            Triple(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                "Images",
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            )
        )
        "Videos" -> listOf(
            Triple(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                "Videos",
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            )
        )
        "Audio" -> listOf(
            Triple(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                "Audio",
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            )
        )
        else -> listOf(
            Triple(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                "Images",
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            ),
            Triple(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                "Videos",
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            ),
            Triple(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                "Audio",
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            )
        )
    }

    val projection = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_MODIFIED,
        MediaStore.MediaColumns.MIME_TYPE
    )

    for ((_, category, collectionUri) in collections) {
        try {
            resolver.query(
                collectionUri,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->

                val idColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.MediaColumns._ID
                )
                val nameColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.MediaColumns.DISPLAY_NAME
                )
                val sizeColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.MediaColumns.SIZE
                )
                val dateColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.MediaColumns.DATE_MODIFIED
                )
                val mimeColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.MediaColumns.MIME_TYPE
                )

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn) ?: "Unknown file"
                    val size = cursor.getLong(sizeColumn)
                    val date = cursor.getLong(dateColumn)
                    val mime = cursor.getString(mimeColumn) ?: "*/*"

                    val uri = Uri.withAppendedPath(collectionUri, id.toString())

                    results.add(
                        MediaFile(
                            name = name,
                            size = size,
                            date = date,
                            uri = uri,
                            mimeType = mime,
                            category = category
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Continue loading other available media categories.
        }
    }

    return results.sortedByDescending { it.date }
}

fun openMediaFile(context: Context, file: MediaFile) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(file.uri, file.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            "No compatible app found to open this file.",
            Toast.LENGTH_LONG
        ).show()
    } catch (_: Exception) {
        Toast.makeText(
            context,
            "Unable to open this file.",
            Toast.LENGTH_LONG
        ).show()
    }
}

fun formatFileSize(size: Long): String {
    return when {
        size < 1024 -> "$size B"
        size < 1024 * 1024 -> "%.1f KB".format(size / 1024.0)
        size < 1024L * 1024L * 1024L ->
            "%.1f MB".format(size / (1024.0 * 1024.0))
        else ->
            "%.2f GB".format(size / (1024.0 * 1024.0 * 1024.0))
    }
}

fun formatDate(timestamp: Long): String {
    return SimpleDateFormat(
        "dd MMM yyyy",
        Locale.getDefault()
    ).format(Date(timestamp * 1000))
}

@Composable
fun EraserScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "DEC ERASER",
            color = DeepTeal,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(Modifier.height(12.dp))

        Text("Choose your cleaning experience.", color = Color.Gray)

        Spacer(Modifier.height(24.dp))

        FeatureCard("Sponge", "Review media one item at a time.", "◉")
        Spacer(Modifier.height(12.dp))
        FeatureCard("SwipeWipe", "Quick swipe-based media review.", "↔")
        Spacer(Modifier.height(12.dp))
        FeatureCard("SwipeLit", "Review duplicates and similar media.", "✦")
    }
}
