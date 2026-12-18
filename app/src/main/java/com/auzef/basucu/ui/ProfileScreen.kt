package com.auzef.basucu.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auzef.basucu.data.TestGecmisiEntity
import java.io.File
import java.io.FileOutputStream

private object ProfilePrefs {
    private const val PREF = "user_profile_prefs"

    fun getName(context: Context): String =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("user_name", "") ?: ""

    fun saveName(context: Context, name: String) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString("user_name", name.trim()).apply()
    }

    fun getPhotoFile(context: Context): File =
        File(context.filesDir, "profile_photo.jpg")

    fun savePhotoFromUri(context: Context, uri: Uri): Boolean {
        return try {
            val dest = getPhotoFile(context)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getCompletedAudioCount(context: Context): Int =
        context.getSharedPreferences("sesli_ders_prefs", Context.MODE_PRIVATE)
            .getStringSet("completed_ids", emptySet())?.size ?: 0
}

@Composable
fun ProfileScreen(
    gecmis: List<TestGecmisiEntity>,
    yanlisSayisi: Int,
    yildizSayisi: Int,
    onNameChanged: (String) -> Unit,
    onPhotoChanged: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var userName by remember { mutableStateOf(ProfilePrefs.getName(context)) }
    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(userName) }
    var photoVersion by remember { mutableIntStateOf(0) }

    val photoFile = remember(photoVersion) { ProfilePrefs.getPhotoFile(context) }
    val bitmap = remember(photoVersion) {
        if (photoFile.exists() && photoFile.length() > 0L) {
            BitmapFactory.decodeFile(photoFile.absolutePath)
        } else null
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            if (ProfilePrefs.savePhotoFromUri(context, it)) {
                photoVersion++
                onPhotoChanged()
                Toast.makeText(context, "Profil fotoğrafı güncellendi!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Fotoğraf kaydedilemedi.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val toplamCozulen = gecmis.sumOf { it.toplamSoru }
    val toplamDogru = gecmis.sumOf { it.dogruSayisi }
    val genelBasari = if (toplamCozulen > 0) (toplamDogru * 100) / toplamCozulen else 0
    val bitenSesli = remember { ProfilePrefs.getCompletedAudioCount(context) }

    // Ders bazli gruplama ve basari oranlari
    val dersIstatistikleri = remember(gecmis) {
        gecmis.groupBy { it.ders }
            .map { (ders, liste) ->
                val t = liste.sumOf { it.toplamSoru }
                val d = liste.sumOf { it.dogruSayisi }
                val y = liste.sumOf { it.yanlisSayisi }
                val oran = if (t > 0) (d * 100) / t else 0
                Triple(ders, Triple(t, d, y), oran)
            }
            .sortedByDescending { it.third }
    }

    if (editingName) {
        AlertDialog(
            onDismissRequest = { editingName = false },
            title = { Text("smini Düzenle") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Ad Soyad") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    userName = nameDraft.trim()
                    ProfilePrefs.saveName(context, userName)
                    onNameChanged(userName)
                    editingName = false
                }) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { editingName = false }) { Text("ptal") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profil Karti
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f))
                            .border(2.dp, MaterialTheme.colorScheme.onPrimaryContainer, CircleShape)
                            .clickable { photoPicker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Profil fotoğrafı",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Fotoğraf seçmek için dokun",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (userName.isNotBlank()) userName else "Öğrenci",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        IconButton(onClick = {
                            nameDraft = userName
                            editingName = true
                        }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "smi düzenle",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = "AUZEF Tarih Bölümü • 4. Sınıf",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Ozet Istatistikler (2x2)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OzetKutu("Genel Başarı", "%$genelBasari", Icons.Default.TrendingUp, Modifier.weight(1f))
                OzetKutu("Çözülen Soru", "$toplamCozulen", Icons.Default.Quiz, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OzetKutu("Sesli Dersler", "$bitenSesli / 40", Icons.Default.Headphones, Modifier.weight(1f))
                OzetKutu("Yanlış / Yıldız", "$yanlisSayisi / $yildizSayisi", Icons.Default.Star, Modifier.weight(1f))
            }
        }

        // Ders Bazli Basari Oranlari Basligi
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Ders Bazlı Başarı Oranları",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (dersIstatistikleri.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Henüz çözülmüş test kaydı yok. Test çözdükçe ders bazlı başarı oranların burada görünecek.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(dersIstatistikleri) { (ders, sayilar, oran) ->
                val (toplam, dogru, yanlis) = sayilar
                val barRenk = when {
                    oran >= 70 -> Color(0xFF2E7D32)
                    oran >= 50 -> Color(0xFFF9A825)
                    else -> Color(0xFFC62828)
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ders,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "%$oran",
                                fontWeight = FontWeight.Bold,
                                color = barRenk
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (oran / 100f).coerceIn(0f, 1f) },
                            color = barRenk,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Toplam: $toplam • Doğru: $dogru • Yanlış: $yanlis",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Ana Sayfaya Dön")
            }
        }
    }
}

@Composable
private fun OzetKutu(baslik: String, deger: String, ikon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(ikon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(deger, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(baslik, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}