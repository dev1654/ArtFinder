package com.example.artfinder.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.artfinder.ui.theme.*
import com.example.artfinder.viewmodel.ArtRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileActivity : ComponentActivity() {
    private val repository = ArtRepository()
    private val auth       = FirebaseAuth.getInstance()
    private val db         = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ArtFinderTheme {
                ProfileScreen(
                    repository     = repository,
                    auth           = auth,
                    db             = db,
                    onGalleryClick = {
                        val intent = Intent(this, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        startActivity(intent)
                    },
                    onVisitedClick = {
                        val intent = Intent(this, VisitedActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        startActivity(intent)
                    },
                    onLogout = {
                        FirebaseAuth.getInstance().signOut()
                        val intent = Intent(this, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    },
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
fun ProfileScreen(
    repository: ArtRepository,
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    onGalleryClick: () -> Unit,
    onVisitedClick: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    var email        by remember { mutableStateOf("") }
    var totalPoints  by remember { mutableStateOf(0) }
    var badge        by remember { mutableStateOf("Explorer") }
    var visitedCount by remember { mutableStateOf(0) }
    var photoCount   by remember { mutableStateOf(0) }
    var isLoading    by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        repository.getUserProfile { e, pts, b ->
            email       = e
            totalPoints = pts
            badge       = b
            isLoading   = false
        }

        val userId = auth.currentUser?.uid ?: return@LaunchedEffect
        db.collection("users").document(userId).collection("visited").get()
            .addOnSuccessListener { docs ->
                visitedCount = docs.size()
                photoCount   = docs.sumOf { doc ->
                    @Suppress("UNCHECKED_CAST")
                    (doc.get("photos") as? List<String>)?.size ?: 0
                }
            }
    }

    val badgeScale by animateFloatAsState(
        targetValue = if (!isLoading) 1f else 0.5f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "badgeScale"
    )

    Scaffold(
        containerColor = Black,
        bottomBar = {
            ArtFinderBottomNav(
                selectedTab   = NavTab.PROFILE,
                onTabSelected = { tab ->
                    when (tab) {
                        NavTab.GALLERY -> onGalleryClick()
                        NavTab.VISITED -> onVisitedClick()
                        else           -> { /* already here */ }
                    }
                },
                onLogout = onLogout
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Black)
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MY PROFILE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp, letterSpacing = 4.sp
                        ),
                        color = Gold
                    )
                    Text(
                        text  = "Collection",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }
            }

            HorizontalDivider(color = DividerLine, thickness = 0.5.dp)

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(400.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Gold, strokeWidth = 2.dp)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(32.dp))

                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(
                                Brush.radialGradient(listOf(GoldDim.copy(alpha = 0.4f), CardSurface)),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Profile avatar",
                            tint = Gold,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text  = email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    BadgeCard(badge = badge, scale = badgeScale)

                    Spacer(modifier = Modifier.height(32.dp))

                    PointsCard(totalPoints = totalPoints, badge = badge)

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(modifier = Modifier.weight(1f), value = visitedCount.toString(), label = "Artworks\nVisited")
                        StatCard(modifier = Modifier.weight(1f), value = photoCount.toString(),   label = "Photos\nUploaded")
                        StatCard(modifier = Modifier.weight(1f), value = totalPoints.toString(),  label = "Total\nPoints")
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    BadgeProgressSection(totalPoints = totalPoints)

                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }
    }
}

@Composable
fun BadgeCard(badge: String, scale: Float) {
    val (emoji, color, description) = when (badge) {
        "Curator"   -> Triple("🎨", Color(0xFF9B8FD4), "You've explored extensively")
        "Archivist" -> Triple("🏛️", Color(0xFF4CAF75), "A true art connoisseur")
        else        -> Triple("🔭", Gold,                "Your journey begins here")
    }

    Column(
        modifier = Modifier
            .scale(scale)
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(color.copy(alpha = 0.15f), CardSurface)),
                RoundedCornerShape(16.dp)
            )
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 48.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text  = badge.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 14.sp, letterSpacing = 3.sp),
            color = color
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text  = description,
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun PointsCard(totalPoints: Int, badge: String) {
    val nextBadgePoints = when (badge) {
        "Explorer" -> 101
        "Curator"  -> 251
        else       -> null
    }
    val progressMax = when (badge) {
        "Explorer" -> 100f
        "Curator"  -> 150f
        else       -> 1f
    }
    val progressValue = when (badge) {
        "Explorer" -> totalPoints.coerceIn(0, 100).toFloat()
        "Curator"  -> (totalPoints - 101).coerceIn(0, 150).toFloat()
        else       -> 1f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSurface, RoundedCornerShape(12.dp))
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("POINTS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text("$totalPoints pts", style = MaterialTheme.typography.displayMedium, color = Gold)
        }

        if (nextBadgePoints != null) {
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress  = { (progressValue / progressMax).coerceIn(0f, 1f) },
                modifier  = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).height(6.dp),
                color     = Gold,
                trackColor = DividerLine
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text  = "$totalPoints / $nextBadgePoints pts to next badge",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextMuted
            )
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Maximum badge achieved! 🏛️", style = MaterialTheme.typography.labelSmall, color = GreenVisited)
        }
    }
}

@Composable
fun StatCard(modifier: Modifier, value: String, label: String) {
    Column(
        modifier = modifier
            .background(CardSurface, RoundedCornerShape(12.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp), color = Gold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextMuted, textAlign = TextAlign.Center)
    }
}

@Composable
fun BadgeProgressSection(totalPoints: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSurface, RoundedCornerShape(12.dp))
            .padding(20.dp)
    ) {
        Text("BADGE ROADMAP", style = MaterialTheme.typography.labelSmall, color = Gold)
        Spacer(modifier = Modifier.height(16.dp))

        listOf(
            Triple("🔭", "Explorer",  "0 – 100 pts"),
            Triple("🎨", "Curator",   "101 – 250 pts"),
            Triple("🏛️", "Archivist", "251 – 500 pts")
        ).forEach { (emoji, name, range) ->
            val isEarned = when (name) {
                "Explorer"  -> totalPoints >= 0
                "Curator"   -> totalPoints >= 101
                "Archivist" -> totalPoints >= 251
                else        -> false
            }
            val isCurrent = when (name) {
                "Explorer"  -> totalPoints in 0..100
                "Curator"   -> totalPoints in 101..250
                "Archivist" -> totalPoints >= 251
                else        -> false
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(emoji, fontSize = 24.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text  = name,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isCurrent) Gold else if (isEarned) GreenVisited else TextMuted
                    )
                    Text(range, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextMuted)
                }
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .background(Gold.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("CURRENT", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Gold)
                    }
                } else if (isEarned) {
                    Text("✓", color = GreenVisited, fontSize = 18.sp)
                }
            }
            if (name != "Archivist") Divider(color = DividerLine)
        }
    }
}