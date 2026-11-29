package com.example.quartzevents.AdminFunctions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.quartzevents.Classes.Campsite
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.ui.layout.ContentScale


/**
 * Screen for admins to view all campsite images.
 * Pulls campsites from Firestore and shows a grid of the ones that have images.
 */
@Composable
fun AdminBrowseImagesScreen(back: () -> Unit) {
    var campsitesWithImages by remember { mutableStateOf<List<Campsite>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        FirebaseFirestore.getInstance().collection("campsites")
            .get()
            .addOnSuccessListener { result ->
                val list = result.toObjects(Campsite::class.java)
                //only need campsites that have images
                campsitesWithImages = list.filter { !it.imageUrl.isNullOrBlank() }
                isLoading = false
            }
            .addOnFailureListener {
                isLoading = false
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F6ED))

    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(Color(0xFF254D3C)),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = back) {
                    Text(
                        text = "<",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
                Text(
                    text = "Manage Images",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Uploaded Campsite Images",
            color = Color(0xFF244D3D),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading", color = Color(0xFF244D3D))
            }
        } else if (campsitesWithImages.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No images found", color = Color.Gray)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(campsitesWithImages) { campsite ->
                    Box(
                        modifier = Modifier
                            .padding(8.dp)
                            .fillMaxWidth()
                            .height(150.dp)
                            .background(Color(0xFFD9D9D9), shape = RoundedCornerShape(10.dp))
                    ) {
                        AsyncImage(
                            model = campsite.imageUrl,
                            contentDescription = "Campsite Image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))

                        )
                        // gets rid of URL and deletes images
                        Button(
                            onClick = {
                                FirebaseFirestore.getInstance().collection("campsites")
                                    .document(campsite.id)
                                    .update("imageUrl", com.google.firebase.firestore.FieldValue.delete())
                                    .addOnSuccessListener {
                                        campsitesWithImages = campsitesWithImages.filter { it.id != campsite.id }
                                    }
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = Color.Red
                            )
                        ) {
                            Text("Remove", fontSize = 12.sp)
                        }
                        Text(
                            text = campsite.name,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .background(Color(0x88000000), RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                                .fillMaxWidth()
                                .padding(5.dp)
                        )
                    }
                }
            }
        }
    }
}