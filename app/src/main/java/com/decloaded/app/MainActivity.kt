package com.decloaded.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DeepTeal = Color(0xFF073F43)
private val Orange = Color(0xFFFFA726)
private val PageBackground = Color(0xFFF3F6F5)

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
                NavigationBar(
                    containerColor = Color.White
                ) {
                    val tabs = listOf("Home", "Files", "DEC Eraser")
                    val symbols = listOf("⌂", "▤", "✦")

                    tabs.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = {
                                Text(
                                    symbols[index],
                                    fontSize = 21.sp
                                )
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> HomeScreen(Modifier.padding(padding))
                1 -> FeatureScreen(
                    "DEC File Manager",
                    "Your files, organised in one place.",
                    Modifier.padding(padding)
                )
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
            Text(
                symbol,
                color = Orange,
                fontSize = 27.sp
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    title,
                    color = DeepTeal,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    description,
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun FeatureScreen(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, fontSize = 25.sp, color = DeepTeal, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(description, color = Color.Gray)
        Spacer(Modifier.height(18.dp))
        Text(
            "This module is being developed.",
            color = DeepTeal,
            fontWeight = FontWeight.Medium
        )
    }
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
        Text("DEC ERASER", color = DeepTeal, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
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
