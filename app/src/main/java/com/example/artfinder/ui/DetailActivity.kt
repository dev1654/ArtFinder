package com.example.artfinder.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.artfinder.ui.theme.*
import com.example.artfinder.viewmodel.ArtRepository
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class DetailActivity : ComponentActivity() {
    private val db         = FirebaseFirestore.getInstance()
    private val auth       = FirebaseAuth.getInstance()
    private val repository = ArtRepository()

    // Camera URI (needs to be Activity-level so we can pass to FileProvider)
    private var cameraImageUri: Uri? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled in composable */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val artId     = intent.getIntExtra("id", 0)
        val title     = intent.getStringExtra("title")     ?: ""
        val artist    = intent.getStringExtra("artist")    ?: "Unknown"
        val type      = intent.getStringExtra("type")      ?: "Unknown"
        val origin    = intent.getStringExtra("origin")    ?: "Unknown"
        val imageUrl  = intent.getStringExtra("imageUrl")  ?: ""
        val imageId   = intent.getStringExtra("imageId")   ?: ""
        val passedLat = intent.getDoubleExtra("latitude",  0.0)
        val passedLng = intent.getDoubleExtra("longitude", 0.0)
        val artLat    = if (passedLat != 0.0) passedLat else 41.8796
        val artLng    = if (passedLng != 0.0) passedLng else -87.6237

        val hasLocation = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasLocation) requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)

        setContent {
            ArtFinderTheme {
                DetailScreen(
                    artId               = artId,
                    title               = title,
                    artist              = artist,
                    type                = type,
                    origin              = origin,
                    imageUrl            = imageUrl,
                    imageId             = imageId,
                    artLat              = artLat,
                    artLng              = artLng,
                    db                  = db,
                    auth                = auth,
                    repository          = repository,
                    onBack              = { finish() },
                    onShowToast         = { msg -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() },
                    hasLocationPermission = hasLocation,
                    createCameraUri = {
                        // Use a temp file in cache dir — Firebase Storage can read this reliably
                        val tempFile = java.io.File(cacheDir, "camera_${System.currentTimeMillis()}.jpg")
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            this,
                            "${packageName}.provider",
                            tempFile
                        )
                        cameraImageUri = uri
                        uri
                    },
                    getCameraUri = { cameraImageUri }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    artId: Int,
    title: String,
    artist: String,
    type: String,
    origin: String,
    imageUrl: String,
    imageId: String,
    artLat: Double,
    artLng: Double,
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    repository: ArtRepository,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit,
    hasLocationPermission: Boolean,
    createCameraUri: () -> Uri?,
    getCameraUri: () -> Uri?
) {
    var isVisited     by remember { mutableStateOf(false) }
    var isChecking    by remember { mutableStateOf(true) }
    var photos        by remember { mutableStateOf<List<String>>(emptyList()) }
    var isUploading   by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf(0) }
    var showPhotoDialog by remember { mutableStateOf(false) }
    var selectedPhotoUrl by remember { mutableStateOf("") }
    var showSourcePicker by remember { mutableStateOf(false) }
    var pendingCameraLaunch by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Gallery picker — supports MULTIPLE selection
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val remaining = 10 - photos.size
        val toUpload = uris.take(remaining) // never exceed 10 photos total
        if (toUpload.isEmpty()) {
            onShowToast("You've reached the 10 photo limit for this artwork")
            return@rememberLauncherForActivityResult
        }
        isUploading = true
        var uploadedCount = 0
        toUpload.forEach { uri ->
            repository.uploadPhoto(
                artworkId = artId,
                imageUri  = uri,
                onSuccess = { url ->
                    photos = photos + url
                    uploadedCount++
                    if (uploadedCount == toUpload.size) {
                        isUploading = false
                        onShowToast("${toUpload.size} photo(s) uploaded! Points updated.")
                    }
                },
                onFailure = {
                    uploadedCount++
                    if (uploadedCount == toUpload.size) isUploading = false
                    onShowToast("Upload failed: ${it.message}")
                },
                onProgress = { p -> uploadProgress = p }
            )
        }
    }

    // Camera launcher — declared BEFORE permission launcher so it can be referenced inside it
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            val uri = getCameraUri()
            uri?.let {
                isUploading = true
                repository.uploadPhoto(
                    artworkId = artId,
                    imageUri  = it,
                    onSuccess = { url ->
                        photos = photos + url
                        isUploading = false
                        onShowToast("Photo uploaded! Points updated.")
                    },
                    onFailure = { e ->
                        isUploading = false
                        onShowToast("Upload failed: ${e.message}")
                    },
                    onProgress = { p -> uploadProgress = p }
                )
            }
        }
    }

    // Camera permission launcher — requests permission, then launches camera if granted
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingCameraLaunch) {
            val uri = createCameraUri()
            if (uri != null) cameraLauncher.launch(uri)
        } else if (!granted) {
            onShowToast("Camera permission required to take photos")
        }
        pendingCameraLaunch = false
    }

    // Load visited status + photos
    LaunchedEffect(artId) {
        val userId = auth.currentUser?.uid ?: run { isChecking = false; return@LaunchedEffect }
        db.collection("users").document(userId)
            .collection("visited").document(artId.toString()).get()
            .addOnSuccessListener { doc ->
                isVisited  = doc.exists()
                isChecking = false
                if (doc.exists()) {
                    @Suppress("UNCHECKED_CAST")
                    photos = (doc.get("photos") as? List<String>) ?: emptyList()
                }
            }
            .addOnFailureListener { isChecking = false }
    }

    fun toggleVisited() {
        val userId = auth.currentUser?.uid ?: return
        val docRef = db.collection("users").document(userId)
            .collection("visited").document(artId.toString())

        if (isVisited) {
            docRef.delete().addOnSuccessListener {
                isVisited = false
                photos = emptyList()
                onShowToast("Removed from Visited")
            }
        } else {
            val data = hashMapOf(
                "id"            to artId,
                "title"         to title,
                "artist"        to artist,
                "type"          to type,
                "origin"        to origin,
                "image_id"      to imageId,
                "latitude"      to artLat,
                "longitude"     to artLng,
                "visited_date"  to System.currentTimeMillis(),
                "photos"        to emptyList<String>(),
                "artworkPoints" to 0
            )
            docRef.set(data).addOnSuccessListener {
                isVisited = true
                onShowToast("Marked as Visited!")
            }
        }
    }

    // Photo source picker — custom Dialog (no auto Cancel button clutter)
    if (showSourcePicker) {
        Dialog(onDismissRequest = { showSourcePicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardSurface)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text  = "Add Photo",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text  = "Select up to ${10 - photos.size} more photo(s)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Take Photo button
                Button(
                    onClick = {
                        // Launch FIRST, dismiss AFTER — fixes first-try open issue
                        val hasCameraPermission = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        showSourcePicker = false
                        if (hasCameraPermission) {
                            val uri = createCameraUri()
                            if (uri != null) cameraLauncher.launch(uri)
                        } else {
                            pendingCameraLaunch = true
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape  = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Black, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Take Photo", style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp), color = Black)
                }

                // Choose from Gallery button — launch FIRST then dismiss
                Button(
                    onClick = {
                        // Launch gallery BEFORE setting showSourcePicker = false
                        // This prevents recomposition killing the launcher before it fires
                        galleryLauncher.launch("image/*")
                        showSourcePicker = false
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape  = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CardSurface),
                    border = BorderStroke(1.dp, Gold)
                ) {
                    Icon(Icons.Default.AccountBox, contentDescription = null, tint = Gold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose from Gallery", style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp), color = Gold)
                }

                // Dismiss link — minimal, no big Cancel button
                TextButton(
                    onClick = { showSourcePicker = false },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text  = "Cancel",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }

    // Full-screen photo viewer dialog
    if (showPhotoDialog && selectedPhotoUrl.isNotEmpty()) {
        Dialog(onDismissRequest = { showPhotoDialog = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Black)
            ) {
                AsyncImage(
                    model = selectedPhotoUrl,
                    contentDescription = "Photo",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth()
                )
                // Delete button on full-screen view
                IconButton(
                    onClick = {
                        showPhotoDialog = false
                        repository.deletePhoto(
                            artworkId = artId,
                            photoUrl  = selectedPhotoUrl,
                            onSuccess = {
                                photos = photos.filter { it != selectedPhotoUrl }
                                onShowToast("Photo deleted")
                            },
                            onFailure = { onShowToast("Delete failed") }
                        )
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(ErrorRed.copy(alpha = 0.9f), CircleShape)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
                }
                // Close button
                IconButton(
                    onClick = { showPhotoDialog = false },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Black.copy(alpha = 0.6f), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextPrimary)
                }
            }
        }
    }

    // ── Main Screen ───────────────────────────────────────────────────────────
    Box(modifier = Modifier.fillMaxSize().background(Black)) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

            // ── Hero Image ────────────────────────────────────────────────────
            Box(modifier = Modifier.fillMaxWidth().height(380.dp)) {
                if (imageUrl.isNotEmpty()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(GoldDim.copy(alpha = 0.4f), Black))
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("◈", fontSize = 64.sp, color = GoldDim.copy(alpha = 0.4f))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth().height(160.dp).align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Black)))
                )

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .padding(top = 48.dp, start = 16.dp).size(40.dp)
                        .align(Alignment.TopStart)
                        .background(Black.copy(alpha = 0.6f), CircleShape)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }

                if (isVisited) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd).padding(top = 52.dp, end = 16.dp)
                            .background(GreenVisited.copy(alpha = 0.9f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("VISITED", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }

                Column(modifier = Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                    Text(title, style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                }
            }

            // ── Info ──────────────────────────────────────────────────────────
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Spacer(modifier = Modifier.height(20.dp))
                InfoRow(label = "ARTIST", value = artist)
                Divider(color = DividerLine, modifier = Modifier.padding(vertical = 12.dp))
                InfoRow(label = "TYPE",   value = type)
                Divider(color = DividerLine, modifier = Modifier.padding(vertical = 12.dp))
                InfoRow(label = "ORIGIN", value = origin)
                Spacer(modifier = Modifier.height(24.dp))

                // Visited toggle
                Button(
                    onClick  = { toggleVisited() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape    = RoundedCornerShape(4.dp),
                    colors   = ButtonDefaults.buttonColors(
                        containerColor = if (isVisited) ErrorRed else Gold
                    ),
                    enabled = !isChecking
                ) {
                    Icon(
                        imageVector = if (isVisited) Icons.Default.Delete else Icons.Default.Add,
                        contentDescription = null,
                        tint = if (isVisited) Color.White else Black,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text  = if (isVisited) "REMOVE FROM VISITED" else "MARK AS VISITED",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                        color = if (isVisited) Color.White else Black
                    )
                }
            }

            // ── Photos Section (only when visited) ────────────────────────────
            if (isVisited) {
                Spacer(modifier = Modifier.height(28.dp))
                PhotosSection(
                    photos       = photos,
                    isUploading  = isUploading,
                    uploadProgress = uploadProgress,
                    onAddPhoto   = { showSourcePicker = true },
                    onPhotoClick = { url ->
                        selectedPhotoUrl = url
                        showPhotoDialog  = true
                    },
                    artworkPoints = ArtRepository().calculateArtworkPoints(photos.size)
                )
            }

            // ── Location ──────────────────────────────────────────────────────
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Spacer(modifier = Modifier.height(28.dp))
                Text("LOCATION", style = MaterialTheme.typography.labelSmall, color = Gold)
                Spacer(modifier = Modifier.height(12.dp))
            }

            AndroidView(
                factory = { ctx ->
                    MapView(ctx).apply {
                        onCreate(Bundle())
                        onResume()
                        getMapAsync { googleMap ->
                            Handler(Looper.getMainLooper()).postDelayed({
                                val location = LatLng(artLat, artLng)
                                googleMap.clear()
                                googleMap.addMarker(
                                    MarkerOptions()
                                        .position(location)
                                        .title(title)
                                        .icon(
                                            BitmapDescriptorFactory.defaultMarker(
                                                if (isVisited) BitmapDescriptorFactory.HUE_GREEN
                                                else BitmapDescriptorFactory.HUE_ORANGE
                                            )
                                        )
                                )
                                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(location, 14f))
                                if (hasLocationPermission) {
                                    try { googleMap.isMyLocationEnabled = true }
                                    catch (e: SecurityException) { /* skip */ }
                                }
                            }, 300)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            )

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// ── Photos Section Composable ─────────────────────────────────────────────────
@Composable
fun PhotosSection(
    photos: List<String>,
    isUploading: Boolean,
    uploadProgress: Int,
    onAddPhoto: () -> Unit,
    onPhotoClick: (String) -> Unit,
    artworkPoints: Int
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {

        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("MY PHOTOS", style = MaterialTheme.typography.labelSmall, color = Gold)
                Text(
                    text  = "${photos.size}/10 photos",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextMuted
                )
            }

            // Points badge for this artwork
            Box(
                modifier = Modifier
                    .background(GoldDim.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text  = "$artworkPoints pts",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold
                )
            }
        }

        // Points explainer
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text  = if (photos.size < 5) "Add ${5 - photos.size} more photo(s) to earn 10 points"
            else if (photos.size < 10) "${10 - photos.size} more photo(s) to earn 20 points"
            else "Maximum points earned for this artwork!",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Upload progress bar
        if (isUploading) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Uploading...", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("$uploadProgress%", style = MaterialTheme.typography.labelSmall, color = Gold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { uploadProgress / 100f },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                    color    = Gold,
                    trackColor = DividerLine
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Photo grid horizontal scroll
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Add photo button (only if under limit and not uploading)
            if (photos.size < 10 && !isUploading) {
                item {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CardSurface)
                            .border(1.dp, DividerLine, RoundedCornerShape(8.dp))
                            .clickable { onAddPhoto() },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Add photo",
                                tint = Gold,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Add Photo",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = Gold
                            )
                        }
                    }
                }
            }

            // Existing photos
            items(photos) { photoUrl ->
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onPhotoClick(photoUrl) }
                ) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = "Artwork photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Tap hint
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Black.copy(alpha = 0.4f))
                                )
                            )
                    )
                }
            }

            // Empty state
            if (photos.isEmpty() && !isUploading) {
                item {
                    Box(
                        modifier = Modifier
                            .width(200.dp)
                            .height(100.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CardSurface)
                            .border(1.dp, DividerLine, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No photos yet.\nAdd one to earn points!",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(
            text      = value,
            style     = MaterialTheme.typography.bodyMedium,
            color     = TextPrimary,
            modifier  = Modifier.weight(1f).padding(start = 16.dp),
            textAlign = TextAlign.End
        )
    }
}