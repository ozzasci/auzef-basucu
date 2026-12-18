package com.auzef.basucu

import android.Manifest
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import java.io.File
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.auzef.basucu.alarm.AlarmHelper
import com.auzef.basucu.data.*
import com.auzef.basucu.ui.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var notifTrigger = mutableStateOf(0)
    private var notifCountState = mutableStateOf(5)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AlarmHelper.EXTRA_FROM_NOTIFICATION, false)) {
            notifCountState.value = intent.getIntExtra(AlarmHelper.EXTRA_QUESTION_COUNT, 5)
            notifTrigger.value++
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AlarmHelper.createNotificationChannel(this)

        val db = AppDatabase.getInstance(this)
        val dao = db.dao()

        val fromNotif = intent?.getBooleanExtra(AlarmHelper.EXTRA_FROM_NOTIFICATION, false) ?: false
        val notifQCount = intent?.getIntExtra(AlarmHelper.EXTRA_QUESTION_COUNT, 5) ?: 5

        val currentVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0.1"
        } catch (_: Exception) {
            "1.0.1"
        }

        val prefs = getSharedPreferences(AlarmHelper.PREFS_NAME, Context.MODE_PRIVATE)

        setContent {
            var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "system") ?: "system") }
            var themePalette by remember { mutableStateOf(prefs.getString("theme_palette", "bordo") ?: "bordo") }
            var fontScale by remember { mutableStateOf(prefs.getString("font_scale", "normal") ?: "normal") }
            var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound_enabled", true)) }
            var hapticEnabled by remember { mutableStateOf(prefs.getBoolean("haptic_enabled", true)) }
            var shuffleOptions by remember { mutableStateOf(prefs.getBoolean("shuffle_options", false)) }

            val isDark = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            val auzefLightColors = lightColorScheme(
                primary = Color(0xFF6D1A2B),
                onPrimary = Color(0xFFF5ECD7),
                primaryContainer = Color(0xFF8C2D3E),
                onPrimaryContainer = Color(0xFFF5ECD7),
                secondary = Color(0xFF9C7A3C),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFEADBC0),
                onSecondaryContainer = Color(0xFF4A101C),
                background = Color(0xFFFAF5EA),
                onBackground = Color(0xFF2B181B),
                surface = Color(0xFFFAF5EA),
                onSurface = Color(0xFF2B181B),
                surfaceVariant = Color(0xFFEFE6D5),
                onSurfaceVariant = Color(0xFF5A3E42)
            )

            val auzefDarkColors = darkColorScheme(
                primary = Color(0xFFE3B878),
                onPrimary = Color(0xFF3E0F19),
                primaryContainer = Color(0xFF6D1A2B),
                onPrimaryContainer = Color(0xFFF5ECD7),
                secondary = Color(0xFFD4AF6A),
                onSecondary = Color(0xFF2C1600),
                secondaryContainer = Color(0xFF4A1D27),
                onSecondaryContainer = Color(0xFFF5ECD7),
                background = Color(0xFF1A1113),
                onBackground = Color(0xFFF5ECD7),
                surface = Color(0xFF1A1113),
                onSurface = Color(0xFFF5ECD7),
                surfaceVariant = Color(0xFF2A1B1E),
                onSurfaceVariant = Color(0xFFE2D3BF)
            )

                        val auzefTurkuazLight = lightColorScheme(
                primary = Color(0xFF0E5A6D),
                onPrimary = Color(0xFFF4F8F9),
                primaryContainer = Color(0xFF1A7A8C),
                onPrimaryContainer = Color(0xFFF4F8F9),
                secondary = Color(0xFFC29B38),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFD8EDF1),
                onSecondaryContainer = Color(0xFF083945),
                background = Color(0xFFF4F8F9),
                onBackground = Color(0xFF13262B),
                surface = Color(0xFFF4F8F9),
                onSurface = Color(0xFF13262B),
                surfaceVariant = Color(0xFFE0ECEF),
                onSurfaceVariant = Color(0xFF335259)
            )

            val auzefTurkuazDark = darkColorScheme(
                primary = Color(0xFF56C2D6),
                onPrimary = Color(0xFF003640),
                primaryContainer = Color(0xFF0E5A6D),
                onPrimaryContainer = Color(0xFFE0F4F7),
                secondary = Color(0xFFE0C068),
                onSecondary = Color(0xFF2B2000),
                secondaryContainer = Color(0xFF14424E),
                onSecondaryContainer = Color(0xFFE0F4F7),
                background = Color(0xFF0F181A),
                onBackground = Color(0xFFE8F1F2),
                surface = Color(0xFF0F181A),
                onSurface = Color(0xFFE8F1F2),
                surfaceVariant = Color(0xFF1B2B2E),
                onSurfaceVariant = Color(0xFFB5CBD0)
            )

            val auzefZeytinLight = lightColorScheme(
                primary = Color(0xFF2D4F3E),
                onPrimary = Color(0xFFF5F2E9),
                primaryContainer = Color(0xFF426B56),
                onPrimaryContainer = Color(0xFFF5F2E9),
                secondary = Color(0xFFA67C52),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFE2E8DD),
                onSecondaryContainer = Color(0xFF1D362A),
                background = Color(0xFFF5F2E9),
                onBackground = Color(0xFF1F2622),
                surface = Color(0xFFF5F2E9),
                onSurface = Color(0xFF1F2622),
                surfaceVariant = Color(0xFFE6E2D5),
                onSurfaceVariant = Color(0xFF46524B)
            )

            val auzefZeytinDark = darkColorScheme(
                primary = Color(0xFF8CC2A5),
                onPrimary = Color(0xFF0E2B1D),
                primaryContainer = Color(0xFF2D4F3E),
                onPrimaryContainer = Color(0xFFE6F0EA),
                secondary = Color(0xFFD1A97E),
                onSecondary = Color(0xFF2E1E0D),
                secondaryContainer = Color(0xFF223B2F),
                onSecondaryContainer = Color(0xFFE6F0EA),
                background = Color(0xFF121714),
                onBackground = Color(0xFFECEAE2),
                surface = Color(0xFF121714),
                onSurface = Color(0xFFECEAE2),
                surfaceVariant = Color(0xFF202924),
                onSurfaceVariant = Color(0xFFC2CCC6)
            )

            val activeColors = when (themePalette) {
                "turkuaz" -> if (isDark) auzefTurkuazDark else auzefTurkuazLight
                "zeytin"  -> if (isDark) auzefZeytinDark else auzefZeytinLight
                else      -> if (isDark) auzefDarkColors else auzefLightColors
            }

            MaterialTheme(
                colorScheme = activeColors
            ) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()

                var showSplash by remember { mutableStateOf(true) }
                var profilePhotoVersion by remember { mutableIntStateOf(0) }
                val headerAvatarBitmap = remember(profilePhotoVersion) {
                    val f = File(context.filesDir, "profile_photo.jpg")
                    if (f.exists() && f.length() > 0L) BitmapFactory.decodeFile(f.absolutePath) else null
                }
                var userProfileName by remember {
                    mutableStateOf(
                        context.getSharedPreferences("user_profile_prefs", Context.MODE_PRIVATE)
                            .getString("user_name", "") ?: ""
                    )
                }
                var aktifSekme by remember { mutableStateOf(0) }
                var bekleyenKategori by remember { mutableStateOf("vize") }
                var seciliSoruLimiti by remember { mutableStateOf(20) }
                var sinavModuAktif by remember { mutableStateOf(false) }

                var examName by remember { mutableStateOf(prefs.getString("exam_name", "AUZEF Final") ?: "AUZEF Final") }
                var examDay by remember { mutableStateOf(prefs.getInt("exam_day", 10)) }
                var examMonth by remember { mutableStateOf(prefs.getInt("exam_month", 1)) }
                var examYear by remember { mutableStateOf(prefs.getInt("exam_year", 2027)) }
                var examSet by remember { mutableStateOf(prefs.getBoolean("exam_set", false)) }

                var starredIds by remember { mutableStateOf(StudyStateHelper.getStarredIds(context)) }
                var savedSession by remember { mutableStateOf(StudyStateHelper.loadSession(context)) }
                var dailyGoal by remember { mutableStateOf(DailyGoalHelper.getState(context)) }

                var aktifQuizBaslik by remember { mutableStateOf<String?>(null) }
                var aktifQuizSorular by remember { mutableStateOf<List<SoruEntity>>(emptyList()) }
                var aktifQuizKategori by remember { mutableStateOf("deneme") }
                var aktifQuizStartIndex by remember { mutableStateOf(0) }
                var aktifQuizStartDogru by remember { mutableStateOf(0) }
                var aktifQuizStartYanlis by remember { mutableStateOf(0) }

                var showResultScreen by remember { mutableStateOf(false) }
                var resultBaslik by remember { mutableStateOf("") }
                var resultToplam by remember { mutableStateOf(0) }
                var resultDogru by remember { mutableStateOf(0) }
                var resultYanlis by remember { mutableStateOf(0) }
                var resultYanlisList by remember { mutableStateOf<List<Pair<SoruEntity, String>>>(emptyList()) }

                val toplamSoru by dao.observeToplamSoruSayisi().collectAsState(initial = 0)
                val vizeSayisi by dao.observeKategoriSoruSayisi("vize").collectAsState(initial = 0)
                val finalSayisi by dao.observeKategoriSoruSayisi("final").collectAsState(initial = 0)
                val denemeSayisi by dao.observeKategoriSoruSayisi("deneme").collectAsState(initial = 0)
                val yanlisSorular by dao.observeYanlisSorular().collectAsState(initial = emptyList())
                val paketler by dao.getAllPaketler().collectAsState(initial = emptyList())
                val gecmis by dao.observeTestGecmisi().collectAsState(initial = emptyList())
                val manuelSorular by dao.observeManuelSorular().collectAsState(initial = emptyList())

                val notifPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) {}

                fun startQuiz(
                    baslik: String,
                    kategori: String,
                    liste: List<SoruEntity>,
                    startIndex: Int = 0,
                    startD: Int = 0,
                    startY: Int = 0
                ) {
                    showResultScreen = false
                    aktifQuizBaslik = baslik
                    aktifQuizKategori = kategori
                    aktifQuizSorular = liste
                    aktifQuizStartIndex = startIndex
                    aktifQuizStartDogru = startD
                    aktifQuizStartYanlis = startY
                }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    if (fromNotif) {
                        val liste = dao.getRandomSorular(notifQCount)
                        if (liste.isNotEmpty()) {
                            startQuiz("Günlük Mini Test", "bildirim", liste)
                        }
                    }
                }

                LaunchedEffect(notifTrigger.value) {
                    if (notifTrigger.value > 0) {
                        val liste = dao.getRandomSorular(notifCountState.value)
                        if (liste.isNotEmpty()) {
                            startQuiz("Günlük Mini Test", "bildirim", liste)
                        }
                    }
                }

                val exportBackupLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    uri?.let {
                        scope.launch {
                            try {
                                val json = BackupHelper.createBackupJson(context, dao)
                                context.contentResolver.openOutputStream(it)?.bufferedWriter()?.use { w -> w.write(json) }
                                Toast.makeText(context, "Yedek başarıyla dışa aktarıldı!", Toast.LENGTH_LONG).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Yedekleme hatası: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }

                val importBackupLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let {
                        scope.launch {
                            try {
                                val json = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { r -> r.readText() } ?: ""
                                val res = BackupHelper.restoreFromBackupJson(context, dao, json)
                                res.onSuccess { restored ->
                                    themeMode = restored.themeMode
                                    fontScale = restored.fontScale
                                    soundEnabled = restored.soundEnabled
                                    hapticEnabled = restored.hapticEnabled
                                    examName = restored.examName
                                    examDay = restored.examDay
                                    examMonth = restored.examMonth
                                    examYear = restored.examYear
                                    examSet = restored.examSet
                                    starredIds = restored.starredIds.toSet()
                                    Toast.makeText(context, "Yedek başarıyla geri yüklendi!", Toast.LENGTH_LONG).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Geri yükleme hatası: ${err.message}", Toast.LENGTH_LONG).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Dosya okunamadı: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }

                val jsonPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let {
                        scope.launch {
                            try {
                                val text = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { r -> r.readText() } ?: ""
                                val sonuc = JsonImporter.importFromJson(dao, text, bekleyenKategori)
                                sonuc.onSuccess { adet ->
                                    Toast.makeText(context, "$adet soru eksiksiz yüklendi!", Toast.LENGTH_LONG).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Hata: ${err.message}", Toast.LENGTH_LONG).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Dosya okunamadı: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }

                Surface(color = MaterialTheme.colorScheme.background) {
                    if (showSplash) {
                        SplashScreen(
                            userName = userProfileName,
                            onTimeout = { showSplash = false }
                        )
                    } else if (showResultScreen) {
                        QuizResultScreen(
                            baslik = resultBaslik,
                            toplamSoru = resultToplam,
                            dogru = resultDogru,
                            yanlis = resultYanlis,
                            yanlisListesi = resultYanlisList,
                            onRetryWrongs = {
                                val retryList = resultYanlisList.map { it.first }
                                showResultScreen = false
                                if (retryList.isNotEmpty()) {
                                    startQuiz("Yanlış Tekrarı", "yanlislar", retryList)
                                }
                            },
                            onGoStats = {
                                showResultScreen = false
                                aktifSekme = 2
                            },
                            onGoHome = {
                                showResultScreen = false
                                aktifSekme = 0
                            }
                        )
                    } else if (aktifQuizSorular.isNotEmpty() && aktifQuizBaslik != null) {
                        QuizScreen(
                            baslik = aktifQuizBaslik!!,
                            sorular = aktifQuizSorular,
                            initialIndex = aktifQuizStartIndex,
                            initialDogru = aktifQuizStartDogru,
                            initialYanlis = aktifQuizStartYanlis,
                            fontScale = fontScale,
                            shuffleOptions = shuffleOptions,
                            timeLimitSeconds = if (sinavModuAktif) aktifQuizSorular.size * 90 else 0,
                            starredIds = starredIds,
                            onToggleStar = { id ->
                                starredIds = StudyStateHelper.toggleStar(context, id)
                            },
                            onProgressSave = { idx, d, y ->
                                val session = SavedQuizSession(
                                    baslik = aktifQuizBaslik ?: "Test",
                                    kategori = aktifQuizKategori,
                                    index = idx,
                                    dogruSayisi = d,
                                    yanlisSayisi = y,
                                    soruIds = aktifQuizSorular.map { it.id }
                                )
                                StudyStateHelper.saveSession(context, session)
                                savedSession = session
                            },
                            onAnswer = { soru, dogruMu ->
                                dailyGoal = DailyGoalHelper.recordQuestionAnswered(context)
                                SmartQuizHelper.markSeen(context, soru.id)
                                scope.launch {
                                    if (dogruMu) {
                                        SoundHelper.playCorrect(context, soundEnabled, hapticEnabled)
                                        dao.isaretleDogru(soru.id)
                                    } else {
                                        SoundHelper.playWrong(context, soundEnabled, hapticEnabled)
                                        dao.isaretleYanlis(soru.id)
                                    }
                                }
                            },
                            onFinish = { dogru, yanlis, yanlisListesi ->
                                scope.launch {
                                    StudyStateHelper.clearSession(context)
                                    savedSession = null
                                    SoundHelper.playFinish(context, soundEnabled, hapticEnabled)
                                    dao.insertTestGecmisi(
                                        TestGecmisiEntity(
                                            kategori = aktifQuizKategori,
                                            ders = aktifQuizBaslik ?: "Karışık",
                                            toplamSoru = dogru + yanlis,
                                            dogruSayisi = dogru,
                                            yanlisSayisi = yanlis
                                        )
                                    )
                                    resultBaslik = aktifQuizBaslik ?: "Test"
                                    resultToplam = aktifQuizSorular.size
                                    resultDogru = dogru
                                    resultYanlis = yanlis
                                    resultYanlisList = yanlisListesi
                                    aktifQuizSorular = emptyList()
                                    aktifQuizBaslik = null
                                    showResultScreen = true
                                }
                            },
                            onExit = {
                                aktifQuizSorular = emptyList()
                                aktifQuizBaslik = null
                            }
                        )
                    } else {
                        Scaffold(
                            topBar = {
                                TopAppBar(
                                    title = { Text("AUZEF Tarih Asistanı", fontWeight = FontWeight.Bold) },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    actions = {
                                        IconButton(onClick = { aktifSekme = 5 }) {
                                            if (headerAvatarBitmap != null) {
                                                Image(
                                                    bitmap = headerAvatarBitmap.asImageBitmap(),
                                                    contentDescription = "Profil",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .border(1.5.dp, MaterialTheme.colorScheme.onPrimaryContainer, CircleShape)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.AccountCircle,
                                                    contentDescription = "Profil",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                )
                            },
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ) {
                                    val navColors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        indicatorColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                        unselectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                    )
                                    NavigationBarItem(
                                        selected = aktifSekme == 0,
                                        onClick = { aktifSekme = 0 },
                                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                        label = { Text("Ana", maxLines = 1, softWrap = false) },
                                        colors = navColors
                                    )
                                    NavigationBarItem(
                                        selected = aktifSekme == 1,
                                        onClick = { aktifSekme = 1 },
                                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                        label = { Text("JSON", maxLines = 1, softWrap = false) },
                                        colors = navColors
                                    )
                                    NavigationBarItem(
                                        selected = aktifSekme == 2,
                                        onClick = { aktifSekme = 2 },
                                        icon = { Icon(Icons.Default.List, contentDescription = null) },
                                        label = { Text("Rapor", maxLines = 1, softWrap = false) },
                                        colors = navColors
                                    )
                                    NavigationBarItem(
                                        selected = aktifSekme == 3,
                                        onClick = { aktifSekme = 3 },
                                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                        label = { Text("Ayar", maxLines = 1, softWrap = false) },
                                        colors = navColors
                                    )
                                    NavigationBarItem(
                                        selected = aktifSekme == 4,
                                        onClick = { aktifSekme = 4 },
                                        icon = { Icon(Icons.Default.Headphones, contentDescription = null) },
                                        label = { Text("Sesli", maxLines = 1, softWrap = false) },
                                        colors = navColors
                                    )
                                }}
                        ) { padding ->
                            Box(modifier = Modifier.padding(padding)) {
                                when (aktifSekme) {
                                    0 -> HomeScreen(
                                        toplamSoru = toplamSoru,
                                        seciliSoruLimiti = seciliSoruLimiti,
                                        onSoruLimitiDegistir = { seciliSoruLimiti = it },
                                        sinavModuAktif = sinavModuAktif,
                                        onSinavModuDegistir = { sinavModuAktif = it },
                                        sinavAdi = examName,
                                        sinavKalanGun = if (examSet) hesaplaKalanGun(examDay, examMonth, examYear) else null,
                                        vizeSayisi = vizeSayisi,
                                        finalSayisi = finalSayisi,
                                        denemeSayisi = denemeSayisi,
                                        yanlisSayisi = yanlisSorular.size,
                                        yildizSayisi = starredIds.size,
                                        savedSession = savedSession,
                                        onResumeSession = {
                                            val s = savedSession ?: return@HomeScreen
                                            scope.launch {
                                                val allMap = (dao.getSorularByKategori("vize") + dao.getSorularByKategori("final") + dao.getSorularByKategori("deneme")).associateBy { it.id }
                                                val restored = s.soruIds.mapNotNull { allMap[it] }
                                                if (restored.isNotEmpty()) {
                                                    startQuiz(s.baslik, s.kategori, restored, s.index, s.dogruSayisi, s.yanlisSayisi)
                                                } else {
                                                    StudyStateHelper.clearSession(context)
                                                    savedSession = null
                                                    Toast.makeText(context, "Kayıtlı sorular artık mevcut değil.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        onDiscardSession = {
                                            StudyStateHelper.clearSession(context)
                                            savedSession = null
                                        },
                                        paketler = paketler,
                                        onStartKategori = { kat ->
                                            scope.launch {
                                                val liste = dao.getSorularByKategori(kat).let { SmartQuizHelper.selectSmart(context, it, seciliSoruLimiti) }
                                                if (liste.isEmpty()) Toast.makeText(context, "Bu kategoride henüz soru yok.", Toast.LENGTH_SHORT).show()
                                                else startQuiz("${kat.uppercase()} Testi", kat, liste)
                                            }
                                        },
                                        onStartPaket = { paket ->
                                            scope.launch {
                                                val liste = dao.getSorularByPaket(paket.id).let { SmartQuizHelper.selectSmart(context, it, seciliSoruLimiti) }
                                                if (liste.isEmpty()) Toast.makeText(context, "Bu pakette soru bulunamadı.", Toast.LENGTH_SHORT).show()
                                                else startQuiz(paket.ders, paket.kategori, liste)
                                            }
                                        },
                                        onStartYanlislar = {
                                            scope.launch {
                                                val liste = dao.getYanlisSorular().let { SmartQuizHelper.selectSmart(context, it, seciliSoruLimiti) }
                                                if (liste.isEmpty()) Toast.makeText(context, "Tekrar bekleyen yanlış soru yok.", Toast.LENGTH_SHORT).show()
                                                else startQuiz("Yanlışlarım", "yanlislar", liste)
                                            }
                                        },
                                        onStartYildizlar = {
                                            scope.launch {
                                                val ids = starredIds
                                                if (ids.isEmpty()) {
                                                    Toast.makeText(context, "Henüz yıldızlı soru eklemedin.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    val all = dao.getSorularByKategori("vize") + dao.getSorularByKategori("final") + dao.getSorularByKategori("deneme")
                                                    val liste = all.filter { it.id in ids }.let { SmartQuizHelper.selectSmart(context, it, seciliSoruLimiti) }
                                                    if (liste.isEmpty()) Toast.makeText(context, "Yıldızlı sorular bulunamadı.", Toast.LENGTH_SHORT).show()
                                                    else startQuiz("Yıldızlı Sorularım", "yildizlar", liste)
                                                }
                                            }
                                        },
                                        dailyGoal = dailyGoal,
                                        onChangeDailyTarget = { newTarget ->
                                            dailyGoal = DailyGoalHelper.setTarget(context, newTarget)
                                        },
                                        onSearchQuestions = { q ->
                                            scope.launch {
                                                val lower = q.lowercase()
                                                val all = dao.getSorularByKategori("vize") + dao.getSorularByKategori("final") + dao.getSorularByKategori("deneme")
                                                val liste = all.filter {
                                                    it.soruMetni.lowercase().contains(lower) || it.ders.lowercase().contains(lower)
                                                }.let { if (seciliSoruLimiti > 0) it.take(seciliSoruLimiti) else it }
                                                if (liste.isEmpty()) Toast.makeText(context, "\"$q\" için soru bulunamadı.", Toast.LENGTH_SHORT).show()
                                                else startQuiz("Arama: $q", "arama", liste)
                                            }
                                        }
                                    )
                                    1 -> JsonManagerScreen(
                                        paketler = paketler,
                                        onPickJson = { kat ->
                                            bekleyenKategori = kat
                                            jsonPicker.launch(arrayOf("application/json", "*/*"))
                                        },
                                        onDeletePaket = { id ->
                                            scope.launch {
                                                dao.deleteSorularByPaket(id)
                                                dao.deletePaket(id)
                                                Toast.makeText(context, "Paket silindi.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        manuelSorular = manuelSorular,
                                        onUpdateManualQuestion = { guncelSoru ->
                                            scope.launch {
                                                dao.updateSoru(guncelSoru)
                                                Toast.makeText(context, "Soru güncellendi!", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onDeleteManualQuestion = { soruId ->
                                            scope.launch {
                                                dao.deleteSoruById(soruId)
                                                Toast.makeText(context, "Soru silindi.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onAddManualQuestion = { kat, ders, donem, soru, a, b, c, d, e, dogru, aciklama ->
                                            scope.launch {
                                                val res = ManualQuestionHelper.addManualQuestion(
                                                    dao = dao,
                                                    kategori = kat,
                                                    ders = ders,
                                                    donem = donem,
                                                    soruMetni = soru,
                                                    secenekA = a,
                                                    secenekB = b,
                                                    secenekC = c,
                                                    secenekD = d,
                                                    secenekE = e,
                                                    dogruCevap = dogru,
                                                    aciklama = aciklama
                                                )
                                                res.onSuccess {
                                                    Toast.makeText(context, "Soru havuza eklendi!", Toast.LENGTH_SHORT).show()
                                                }.onFailure { err ->
                                                    Toast.makeText(context, "Eklenemedi: ${err.message}", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }
                                    )
                                    2 -> StatsScreen(
                                        gecmis = gecmis,
                                        yanlisSayisi = yanlisSorular.size,
                                        yildizSayisi = starredIds.size,
                                        onClearHistory = {
                                            scope.launch {
                                                dao.clearTestGecmisi()
                                                Toast.makeText(context, "Test geçmişi sıfırlandı.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onClearWrong = {
                                            scope.launch {
                                                dao.clearYanlislar()
                                                Toast.makeText(context, "Yanlışlarım havuzu temizlendi.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onClearStars = {
                                            StudyStateHelper.clearAllStars(context)
                                            starredIds = emptySet()
                                            Toast.makeText(context, "Yıldızlı sorular temizlendi.", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    4 -> SesliDerslerScreen()
                                    5 -> ProfileScreen(
                                        gecmis = gecmis,
                                        yanlisSayisi = yanlisSorular.size,
                                        yildizSayisi = starredIds.size,
                                        onNameChanged = { userProfileName = it },
                                        onPhotoChanged = { profilePhotoVersion++ },
                                        onBack = { aktifSekme = 0 }
                                    )
                                    3 -> SettingsScreen(
                                        themeMode = themeMode,
                                        themePalette = themePalette,
                                        onPaletteChange = { newPal ->
                                            themePalette = newPal
                                            prefs.edit().putString("theme_palette", newPal).apply()
                                        },
                                        onThemeChange = { newMode ->
                                            themeMode = newMode
                                            prefs.edit().putString("theme_mode", newMode).apply()
                                        },
                                        fontScale = fontScale,
                            onFontScaleChange = { newScale ->
                                            fontScale = newScale
                                            prefs.edit().putString("font_scale", newScale).apply()
                                        },
                                        soundEnabled = soundEnabled,
                                        onSoundChange = { newVal ->
                                            soundEnabled = newVal
                                            prefs.edit().putBoolean("sound_enabled", newVal).apply()
                                        },
                                        hapticEnabled = hapticEnabled,
                                        shuffleOptions = shuffleOptions,
                                        onShuffleChange = { newVal ->
                                            shuffleOptions = newVal
                                            prefs.edit().putBoolean("shuffle_options", newVal).apply()
                                        },
                                        onHapticChange = { newVal ->
                                            hapticEnabled = newVal
                                            prefs.edit().putBoolean("haptic_enabled", newVal).apply()
                                        },
                                        initialExamName = examName,
                                        initialExamDay = examDay,
                                        initialExamMonth = examMonth,
                                        initialExamYear = examYear,
                                        onSaveExamDate = { name, d, m, y ->
                                            examName = name
                                            examDay = d
                                            examMonth = m
                                            examYear = y
                                            examSet = true
                                            prefs.edit()
                                                .putString("exam_name", name)
                                                .putInt("exam_day", d)
                                                .putInt("exam_month", m)
                                                .putInt("exam_year", y)
                                                .putBoolean("exam_set", true)
                                                .apply()
                                            Toast.makeText(context, "Sınav sayacı kaydedildi!", Toast.LENGTH_SHORT).show()
                                        },
                                        initialSlots = AlarmHelper.getSlotConfigs(context),
                                        initialCount = prefs.getInt("alarm_q_count", 5),
                                        currentVersion = currentVersion,
                                        onSaveAlarms = { slots, c ->
                                            AlarmHelper.saveAndScheduleAll(context, slots, c)
                                            Toast.makeText(context, "Sabah / Öğle / Akşam bildirimleri kaydedildi!", Toast.LENGTH_SHORT).show()
                                        },
                                        onCheckUpdate = {
                                            val url = "https://github.com/ozzasci/auzef-basucu/releases/latest"
                                            try {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "Bağlantı açılamadı: ${e.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onExportBackup = {
                                            exportBackupLauncher.launch("auzef_yedek.json")
                                        },
                                        onImportBackup = {
                                            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}