package com.rizrizi.quranulkareem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF071F20)
private val DeepTeal = Color(0xFF0D3432)
private val Panel = Color(0xFF164441)
private val Gold = Color(0xFFE4C77E)
private val Cream = Color(0xFFF4EEDC)
private val Muted = Color(0xFFB4C5BD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { QuranApp() }
    }
}

private enum class Tab(val label: String) {
    Quran("Quran"), Tafseer("Tafseer"), Rewards("Reward Count"), More("More")
}

@Composable
private fun QuranApp() {
    var selected by remember { mutableStateOf(Tab.Quran) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Gold, onPrimary = Ink, background = Ink, surface = DeepTeal, onSurface = Cream, secondary = Muted)) {
        Scaffold(containerColor = Ink, bottomBar = {
            NavigationBar(containerColor = Color(0xFF0A2929), tonalElevation = 0.dp) {
                Tab.entries.forEach { tab ->
                    val icon = when (tab) {
                        Tab.Quran -> Icons.Rounded.MenuBook
                        Tab.Tafseer -> Icons.Rounded.AutoStories
                        Tab.Rewards -> Icons.Rounded.Stars
                        Tab.More -> Icons.Rounded.GridView
                    }
                    NavigationBarItem(selected = selected == tab, onClick = { selected = tab },
                        icon = { Icon(icon, contentDescription = tab.label) }, label = { Text(tab.label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, unselectedIconColor = Muted, unselectedTextColor = Muted, indicatorColor = Panel))
                }
            }
        }) { padding ->
            when (selected) {
                Tab.Quran -> HomeScreen(Modifier.padding(padding))
                Tab.Tafseer -> SimpleSection("Tafseer", "Explore verified Urdu and classical Arabic tafseer sources.")
                Tab.Rewards -> RewardsScreen()
                Tab.More -> SimpleSection("Your Quran companion", "Bookmarks • Notes • Reading history • Audio • Settings")
            }
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF123B38), Ink, Ink))),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("السلام عليكم", color = Gold, fontSize = 17.sp)
                    Text("Quran ul Kareem", color = Cream, fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
                    Text("A moment with the words of Allah", color = Muted, fontSize = 13.sp)
                }
                Box(Modifier.size(46.dp).border(1.dp, Gold.copy(alpha = .55f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.BookmarkBorder, null, tint = Gold)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("CONTINUE READING", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text("سورة الفاتحة", color = Cream, fontSize = 30.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    Text("Al-Fatihah  •  Ayah 1", color = Muted, fontSize = 13.sp)
                    LinearProgressIndicator(progress = { 0.08f }, modifier = Modifier.fillMaxWidth(), color = Gold, trackColor = Cream.copy(alpha = .12f))
                    Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.MenuBook, null); Spacer(Modifier.width(8.dp)); Text("Open Quran")
                    }
                }
            }
        }
        item {
            Text("Your daily journey", color = Cream, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("0", "Words read", Modifier.weight(1f))
                MetricCard("0", "Letters read", Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF102F2D)), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Stars, null, tint = Gold, modifier = Modifier.size(34.dp)); Spacer(Modifier.width(14.dp))
                    Column { Text("Reward Count", color = Cream, fontWeight = FontWeight.SemiBold, fontSize = 17.sp); Text("Track Arabic words, letters and reading goals", color = Muted, fontSize = 12.sp) }
                }
            }
        }
        item {
            Text("Explore", color = Cream, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExploreRow(Icons.Rounded.AutoStories, "Surah & Juz", "Browse all 114 surahs and 30 juz")
                ExploreRow(Icons.Rounded.Headphones, "Listen", "Qari recitations and playback")
                ExploreRow(Icons.Rounded.Search, "Search", "Find ayahs and topics")
            }
        }
        item { Text("Quranic content will be connected to verified text sources before release.", color = Muted, fontSize = 11.sp) }
    }
}

@Composable
private fun MetricCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color(0xFF103330)), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) { Text(value, color = Gold, fontSize = 27.sp, fontWeight = FontWeight.SemiBold); Text(label, color = Muted, fontSize = 12.sp) }
    }
}

@Composable
private fun ExploreRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().background(DeepTeal, RoundedCornerShape(16.dp)).clickable {}.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Gold); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) { Text(title, color = Cream, fontWeight = FontWeight.Medium); Text(subtitle, color = Muted, fontSize = 12.sp) }
        Icon(Icons.Rounded.ChevronRight, null, tint = Muted)
    }
}

@Composable
private fun RewardsScreen() {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DeepTeal, Ink))).padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text("Reward Count", color = Cream, fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
        Text("Your Quran reading journey", color = Muted)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text("ESTIMATED LETTER REWARD", color = Gold, fontSize = 11.sp, letterSpacing = 1.sp)
                Text("0", color = Cream, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                Text("Estimated from Arabic Quran reading only", color = Muted, fontSize = 12.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("0", "Arabic words", Modifier.weight(1f)); MetricCard("0", "Arabic letters", Modifier.weight(1f))
        }
        Text("Reading statistics", color = Cream, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Today", "This week", "Lifetime").forEach { Text(it, color = Gold, modifier = Modifier.background(Panel, RoundedCornerShape(30.dp)).padding(horizontal = 13.dp, vertical = 9.dp), fontSize = 12.sp) }
        }
        Text("This counter is an informational estimate, not a guaranteed tally of divine reward. Translation reading is recorded separately from Quranic Arabic recitation.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun SimpleSection(title: String, subtitle: String) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DeepTeal, Ink))).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = Cream, fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = Muted, fontSize = 14.sp)
        Text("This section is being prepared with verified Quranic sources.", color = Gold, fontSize = 13.sp)
    }
}
