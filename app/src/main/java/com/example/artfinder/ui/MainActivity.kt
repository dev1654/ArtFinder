package com.example.artfinder.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.artfinder.data.Artwork
import com.example.artfinder.ui.theme.*
import com.example.artfinder.viewmodel.ArtViewModel
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    private val viewModel: ArtViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ArtFinderTheme {
                MainScreen(
                    viewModel = viewModel,
                    onArtworkClick = { artwork ->
                        val intent = Intent(this, DetailActivity::class.java).apply {
                            putExtra("id", artwork.id)
                            putExtra("title", artwork.title)
                            putExtra("artist", artwork.artistDisplay)
                            putExtra("type", artwork.type)
                            putExtra("origin", artwork.origin)
                            putExtra("imageUrl", artwork.getImageUrl(viewModel.imageUrlBase.value))
                            putExtra("imageId", artwork.imageId)
                            putExtra("latitude", artwork.latitude ?: 0.0)
                            putExtra("longitude", artwork.longitude ?: 0.0)
                        }
                        startActivity(intent)
                    },
                    onVisitedClick = {
                        val intent = Intent(this, VisitedActivity::class.java)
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
                    }
                )
            }
        }
        viewModel.fetchArt()
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: ArtViewModel,
    onArtworkClick: (Artwork) -> Unit,
    onVisitedClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLogout: () -> Unit
) {
    val artList    by viewModel.artList.observeAsState(emptyList())
    val imageBase  by viewModel.imageUrlBase.observeAsState("")
    val isLoading  by viewModel.loading.observeAsState(false)

    var searchQuery    by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val gridState = rememberLazyStaggeredGridState()

    val shouldLoadMore = remember {
        derivedStateOf {
            val total   = gridState.layoutInfo.totalItemsCount
            val lastVis = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVis >= total - 4 && !isLoading && searchQuery.isEmpty()
        }
    }
    LaunchedEffect(shouldLoadMore.value) {
        if (shouldLoadMore.value) viewModel.fetchArt()
    }

    Scaffold(
        containerColor = Black,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Black)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment   = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text  = "ARTFINDER",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize      = 10.sp,
                                letterSpacing = 5.sp
                            ),
                            color = Gold
                        )
                        Text(
                            text  = "Gallery",
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 24.sp),
                            color = TextPrimary
                        )
                    }

                    IconButton(
                        onClick  = { isSearchActive = !isSearchActive },
                        modifier = Modifier
                            .size(42.dp)
                            .background(CardSurface, RoundedCornerShape(10.dp))
                            .border(
                                width = 0.5.dp,
                                color = if (isSearchActive) Gold.copy(alpha = 0.5f) else CardBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                    ) {
                        Icon(
                            imageVector        = Icons.Default.Search,
                            contentDescription = "Search",
                            tint               = if (isSearchActive) Gold else TextMuted,
                            modifier           = Modifier.size(20.dp)
                        )
                    }
                }

                if (isSearchActive) {
                    OutlinedTextField(
                        value         = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier      = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 12.dp),
                        placeholder = { Text("Search artworks...", color = TextMuted) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = Gold)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    viewModel.searchArt("")
                                }) {
                                    Icon(Icons.Default.Clear, contentDescription = null, tint = TextMuted)
                                }
                            }
                        },
                        singleLine    = true,
                        shape         = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            if (searchQuery.isNotEmpty()) viewModel.searchArt(searchQuery)
                            keyboard?.hide()
                        }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor   = Gold,
                            unfocusedBorderColor = CardBorder,
                            focusedTextColor     = TextPrimary,
                            unfocusedTextColor   = TextPrimary,
                            cursorColor          = Gold,
                            focusedContainerColor   = CardSurface,
                            unfocusedContainerColor = CardSurface
                        )
                    )
                }

                HorizontalDivider(color = DividerLine, thickness = 0.5.dp)
            }
        },
        bottomBar = {
            ArtFinderBottomNav(
                selectedTab    = NavTab.GALLERY,
                onTabSelected  = { tab ->
                    when (tab) {
                        NavTab.VISITED -> onVisitedClick()
                        NavTab.PROFILE -> onProfileClick()
                        else           -> { /* already on gallery */ }
                    }
                },
                onLogout = onLogout
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                state   = gridState,
                contentPadding = PaddingValues(
                    top    = padding.calculateTopPadding() + 16.dp,
                    start  = 14.dp,
                    end    = 14.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing   = 10.dp
            ) {
                items(artList) { artwork ->
                    ArtworkCard(
                        artwork   = artwork,
                        imageBase = imageBase,
                        onClick   = { onArtworkClick(artwork) }
                    )
                }

                if (isLoading) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Box(
                            modifier         = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color       = Gold,
                                strokeWidth = 1.5.dp,
                                modifier    = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArtworkCard(
    artwork: Artwork,
    imageBase: String,
    onClick: () -> Unit
) {
    Card(
        modifier  = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape     = RoundedCornerShape(10.dp),
        colors    = CardDefaults.cardColors(containerColor = CardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border    = BorderStroke(0.5.dp, CardBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
            ) {
                val imageUrl = artwork.getImageUrl(imageBase)
                if (imageUrl.isNotEmpty()) {
                    AsyncImage(
                        model              = imageUrl,
                        contentDescription = artwork.title,
                        contentScale       = ContentScale.Crop,
                        modifier           = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(GoldDim.copy(alpha = 0.2f), Black))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("◈", fontSize = 28.sp, color = GoldDim.copy(alpha = 0.4f))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(70.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, CardSurface))
                        )
                )

                artwork.type?.let { type ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Black.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                            .border(0.5.dp, Gold.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text  = type.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize      = 7.sp,
                                letterSpacing = 1.sp
                            ),
                            color    = Gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                Text(
                    text     = artwork.title,
                    style    = MaterialTheme.typography.titleLarge.copy(fontSize = 12.sp),
                    color    = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!artwork.artistDisplay.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text     = artwork.artistDisplay,
                        style    = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                        color    = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}