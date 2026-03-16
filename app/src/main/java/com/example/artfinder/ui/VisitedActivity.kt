package com.example.artfinder.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.artfinder.data.Artwork
import com.example.artfinder.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class VisitedActivity : ComponentActivity() {
    private val db   = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ArtFinderTheme {
                VisitedScreen(
                    db = db,
                    auth = auth,
                    onArtworkClick = { artwork ->
                        val intent = Intent(this, DetailActivity::class.java).apply {
                            putExtra("id", artwork.id)
                            putExtra("title", artwork.title)
                            putExtra("artist", artwork.artistDisplay)
                            putExtra("type", artwork.type)
                            putExtra("origin", artwork.origin)
                            putExtra("imageUrl", artwork.getImageUrl("https://www.artic.edu/iiif/2"))
                            putExtra("imageId", artwork.imageId)
                            putExtra("latitude", artwork.latitude ?: 0.0)
                            putExtra("longitude", artwork.longitude ?: 0.0)
                        }
                        startActivity(intent)
                    },
                    onGalleryClick = {
                        val intent = Intent(this, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        startActivity(intent)
                    },
                    onProfileClick = {
                        val intent = Intent(this, ProfileActivity::class.java)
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
                    onBack = { finish() },
                    onShowToast = { msg ->
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VisitedScreen(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    onArtworkClick: (Artwork) -> Unit,
    onGalleryClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit
) {
    var visitedList by remember { mutableStateOf<List<Pair<Artwork, Long>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            isLoading = false
            onShowToast("Error: Not logged in - uid is null")
            return@LaunchedEffect
        }
        db.collection("users").document(userId).collection("visited")
            .get()
            .addOnSuccessListener { documents ->
                val list = documents.mapNotNull { doc ->
                    val art = Artwork(
                        id = doc.getLong("id")?.toInt() ?: return@mapNotNull null,
                        title = doc.getString("title") ?: "Unknown",
                        artistDisplay = doc.getString("artist"),
                        type = doc.getString("type"),
                        origin = doc.getString("origin"),
                        imageId = doc.getString("image_id"),
                        latitude = doc.getDouble("latitude"),
                        longitude = doc.getDouble("longitude")
                    )
                    val visitDate = doc.getLong("visited_date") ?: 0L
                    Pair(art, visitDate)
                }.sortedByDescending { it.second }
                visitedList = list
                isLoading = false
            }
            .addOnFailureListener {
                isLoading = false
                onShowToast("Error: ${it.message}")            }
    }

    fun deleteVisited(artId: Int) {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId).collection("visited")
            .document(artId.toString()).delete()
            .addOnSuccessListener {
                visitedList = visitedList.filter { it.first.id != artId }
                onShowToast("Removed from Visited")
            }
    }

    Scaffold(
        containerColor = Black,
        bottomBar = {
            ArtFinderBottomNav(
                selectedTab   = NavTab.VISITED,
                onTabSelected = { tab ->
                    when (tab) {
                        NavTab.GALLERY -> onGalleryClick()
                        NavTab.PROFILE -> onProfileClick()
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
                        text = "MY COLLECTION",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 4.sp
                        ),
                        color = Gold
                    )
                    Text(
                        text = "Visited",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (visitedList.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .background(GoldDim.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${visitedList.size} works",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold
                        )
                    }
                }
            }

            HorizontalDivider(color = DividerLine, thickness = 0.5.dp)

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Gold, strokeWidth = 2.dp)
                    }
                }
                visitedList.isEmpty() -> {
                    EmptyVisitedState()
                }
                else -> {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalItemSpacing = 12.dp
                    ) {
                        items(visitedList) { (artwork, visitDate) ->
                            VisitedArtworkCard(
                                artwork = artwork,
                                visitDate = visitDate,
                                onClick = { onArtworkClick(artwork) },
                                onDelete = { deleteVisited(artwork.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VisitedArtworkCard(
    artwork: Artwork,
    visitDate: Long,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatted = remember(visitDate) {
        if (visitDate > 0L) {
            SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(visitDate))
        } else "Unknown date"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f)
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            ) {
                val imageUrl = artwork.getImageUrl("https://www.artic.edu/iiif/2")
                if (imageUrl.isNotEmpty()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = artwork.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(GoldDim.copy(alpha = 0.3f), Black))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("◈", fontSize = 28.sp, color = GoldDim.copy(alpha = 0.5f))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, CardSurface)))
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(GreenVisited.copy(alpha = 0.9f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Color.White
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(28.dp)
                        .background(ErrorRed.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = artwork.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 13.sp),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dateFormatted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Gold
                )
            }
        }
    }
}

@Composable
private fun EmptyVisitedState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("◈", fontSize = 48.sp, color = GoldDim.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No visited artworks yet",
                style = MaterialTheme.typography.headlineMedium,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Start exploring the gallery",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted.copy(alpha = 0.6f)
            )
        }
    }
}