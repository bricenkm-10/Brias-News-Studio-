package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PathEffect
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.api.BoosterResponse
import com.example.data.database.BoostDraft
import com.example.ui.theme.*
import com.example.ui.viewmodel.BoosterViewModel
import com.example.ui.viewmodel.TrendingUiState
import com.example.ui.viewmodel.SuggestionsUiState
import androidx.compose.ui.text.font.FontStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoosterMainScreen(
    viewModel: BoosterViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    val tabs = listOf(
        TabItem("Optimiser", Icons.Default.Add),
        TabItem("Heures", Icons.Default.PlayArrow),
        TabItem("Historique", Icons.Default.Star)
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = TikTokBlack,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Tok",
                            color = TikTokWhite,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Boost",
                            color = TikTokPink,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black
                        )
                        Box(
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(TikTokCyan)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "AI",
                                color = TikTokBlack,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = TikTokBlack,
                    titleContentColor = TikTokWhite
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = TikTokDarkGray,
                tonalElevation = 8.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        label = { 
                            Text(
                                text = tab.title, 
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) TikTokWhite else TikTokLightGray
                            ) 
                        },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title,
                                tint = if (selectedTab == index) TikTokPink else TikTokLightGray
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = TikTokGray
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(TikTokBlack, TikTokBlack, TikTokDarkGray)
                    )
                )
        ) {
            // Glow effect background decoration
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = TikTokPink.copy(alpha = 0.04f),
                    radius = size.width * 0.6f,
                    center = Offset(size.width * 0.1f, size.height * 0.2f)
                )
                drawCircle(
                    color = TikTokCyan.copy(alpha = 0.04f),
                    radius = size.width * 0.6f,
                    center = Offset(size.width * 0.9f, size.height * 0.8f)
                )
            }

            when (selectedTab) {
                0 -> OptimizeTab(viewModel)
                1 -> HoursTab(viewModel)
                2 -> HistoryTab(viewModel)
            }
        }
    }
}

data class TabItem(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

// --- TAB 1: OPTIMIZE ---
@Composable
fun OptimizeTab(viewModel: BoosterViewModel) {
    val niche by viewModel.niche.collectAsStateWithLifecycle()
    val mood by viewModel.mood.collectAsStateWithLifecycle()
    val audienceRegion by viewModel.audienceRegion.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val lastGenerated by viewModel.lastGenerated.collectAsStateWithLifecycle()

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val niches = listOf(
        "Cuisine & Recettes", "Gaming & Jeux", "Humour & Fun", "Beauté & Mode", 
        "Sport & Fitness", "Lifestyle & Vlogs", "Éducation & Science", 
        "Business & Argent", "Musique & Danse", "High-Tech & IA"
    )

    val moods = listOf(
        "Tendance & Viral", "Éducatif & Tuto", "Funny & Drôle", 
        "Esthétique & Chill", "Storytime & Récit", "Conseils & Pro"
    )

    val regions = listOf(
        "France", "Europe", "États-Unis", "Canada", "Global"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp, top = 8.dp)
    ) {
        item {
            Text(
                text = "Booster votre vidéo",
                style = MaterialTheme.typography.titleLarge,
                color = TikTokWhite,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Générez des descriptions magnétiques, des hashtags optimisés et trouvez le créneau horaire parfait grâce à l'IA.",
                style = MaterialTheme.typography.bodyMedium,
                color = TikTokLightGray,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
        }

        item {
            TrendingNichesWidget(viewModel)
        }

        // Niche Input & Selection
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Sujet ou niche de la vidéo",
                        color = TikTokWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    OutlinedTextField(
                        value = niche,
                        onValueChange = { viewModel.setNiche(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("niche_input"),
                        placeholder = { Text("Ex: Recette de lasagnes faciles") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TikTokPink,
                            unfocusedBorderColor = TikTokGray,
                            focusedTextColor = TikTokWhite,
                            unfocusedTextColor = TikTokWhite,
                            focusedContainerColor = TikTokBlack,
                            unfocusedContainerColor = TikTokBlack
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(niches) { predefined ->
                            val isSelected = predefined == niche
                            SuggestionChip(
                                onClick = { 
                                    viewModel.setNiche(predefined)
                                    focusManager.clearFocus()
                                },
                                label = { Text(predefined) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (isSelected) TikTokPink else TikTokBlack,
                                    labelColor = if (isSelected) TikTokWhite else TikTokLightGray
                                ),
                                border = SuggestionChipDefaults.suggestionChipBorder(
                                    enabled = true,
                                    borderColor = if (isSelected) TikTokPink else TikTokGray
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Button to get ideas
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = { viewModel.fetchVideoSuggestions() },
                            colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = TikTokBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Suggérer 3 idées de vidéos",
                                color = TikTokBlack,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Display Suggestions State
                    val suggestionsState by viewModel.suggestionsState.collectAsStateWithLifecycle()
                    
                    when (val state = suggestionsState) {
                        is SuggestionsUiState.Idle -> {}
                        is SuggestionsUiState.Loading -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(
                                    color = TikTokPink,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 3.dp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Génération d'idées de vidéos créatives...",
                                    color = TikTokWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        is SuggestionsUiState.Success -> {
                            Column(
                                modifier = Modifier.padding(top = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Idées de contenu proposées par l'IA :",
                                    color = TikTokWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                                
                                state.data.ideas.forEachIndexed { index, idea ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = TikTokBlack),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(TikTokPink)
                                                        .wrapContentSize(Alignment.Center)
                                                ) {
                                                    Text(
                                                        text = (index + 1).toString(),
                                                        color = TikTokWhite,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = idea.concept,
                                                    color = TikTokWhite,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                            
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Accroche (Hook) :",
                                                color = TikTokCyan,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = idea.hook,
                                                color = TikTokWhite,
                                                fontSize = 12.sp,
                                                fontStyle = FontStyle.Italic,
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            )
                                            
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Description / Scénario :",
                                                color = TikTokLightGray,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = idea.description,
                                                color = TikTokLightGray,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp
                                            )
                                            
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Recommandation Audio :",
                                                color = TikTokLightGray,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = idea.audioRecommendation,
                                                color = TikTokLightGray,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }
                                
                                TextButton(
                                    onClick = { viewModel.resetSuggestions() },
                                    colors = ButtonDefaults.textButtonColors(contentColor = TikTokLightGray),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Effacer les suggestions", fontSize = 11.sp)
                                }
                            }
                        }
                        is SuggestionsUiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = state.message,
                                    color = TikTokPink,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = { viewModel.fetchVideoSuggestions() },
                                    colors = ButtonDefaults.buttonColors(containerColor = TikTokPink),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Réessayer", color = TikTokWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mood & Style Selection
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Style / Ambiance de la vidéo",
                        color = TikTokWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(moods) { currentMood ->
                            val isSelected = currentMood == mood
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setMood(currentMood) },
                                label = { Text(currentMood) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = TikTokBlack,
                                    selectedContainerColor = TikTokPink,
                                    labelColor = TikTokLightGray,
                                    selectedLabelColor = TikTokWhite
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = TikTokGray,
                                    selectedBorderColor = TikTokPink
                                )
                            )
                        }
                    }
                }
            }
        }

        // Target Region Selector
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Audience / Région cible",
                        color = TikTokWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(regions) { region ->
                            val isSelected = region == audienceRegion
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setAudienceRegion(region) },
                                label = { Text(region) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = TikTokBlack,
                                    selectedContainerColor = TikTokCyan,
                                    labelColor = TikTokLightGray,
                                    selectedLabelColor = TikTokBlack
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = TikTokGray,
                                    selectedBorderColor = TikTokCyan
                                )
                            )
                        }
                    }
                }
            }
        }

        // Action Button
        item {
            Button(
                onClick = { 
                    focusManager.clearFocus()
                    viewModel.generateBoost() 
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("generate_button"),
                colors = ButtonDefaults.buttonColors(containerColor = TikTokPink),
                shape = RoundedCornerShape(14.dp),
                enabled = !isLoading && niche.isNotBlank()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = TikTokWhite,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Analyse algorithmique en cours...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Optimiser")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Générer la stratégie virale", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Error message card
        if (errorMessage != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0x22FF3B30)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFFF3B30), RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Erreur",
                                tint = Color(0xFFFF3B30)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Oups ! Une erreur est survenue",
                                color = Color(0xFFFF3B30),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMessage!!,
                            color = TikTokWhite,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // Results Card
        if (lastGenerated != null) {
            item {
                ResultDisplay(
                    response = lastGenerated!!,
                    onCopyCaption = { captionText ->
                        clipboardManager.setText(AnnotatedString(captionText))
                        Toast.makeText(context, "Accroche copiée !", Toast.LENGTH_SHORT).show()
                    },
                    onCopyHashtags = {
                        val tagsString = lastGenerated!!.hashtags.joinToString(" ") { "#$it" }
                        clipboardManager.setText(AnnotatedString(tagsString))
                        Toast.makeText(context, "Hashtags copiés !", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@Composable
fun ResultDisplay(
    response: BoosterResponse,
    onCopyCaption: (String) -> Unit,
    onCopyHashtags: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Brush.horizontalGradient(listOf(TikTokPink, TikTokCyan)), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TikTokPink.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Success",
                        tint = TikTokPink,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Stratégie optimisée",
                        color = TikTokWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Prête à l'emploi pour booster vos vues",
                        color = TikTokLightGray,
                        fontSize = 12.sp
                    )
                }
            }

            Divider(color = TikTokGray, modifier = Modifier.padding(vertical = 16.dp))

            // Legende/Caption
            Text(
                text = "Accroches Virales de l'IA (3 Hooks)",
                color = TikTokCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            response.captions.forEachIndexed { idx, caption ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = TikTokBlack),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(TikTokPink.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                color = TikTokPink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = caption,
                            color = TikTokWhite,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onCopyCaption(caption) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Copier",
                                tint = TikTokLightGray,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hashtags
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Hashtags Optimisés",
                    color = TikTokCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                IconButton(onClick = onCopyHashtags, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Copier les hashtags",
                        tint = TikTokLightGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Flowing layout of Tags
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TikTokBlack)
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = response.hashtags.joinToString(" ") { "#$it" },
                        color = TikTokPink,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Horaires
            Text(
                text = "Heures de publication idéales",
                color = TikTokCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                response.bestHours.forEach { hour ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TikTokGray)
                            .border(1.dp, TikTokCyan.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Heure",
                                tint = TikTokCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = hour,
                                color = TikTokWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Explanation
            Text(
                text = "Explication de la stratégie",
                color = TikTokCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = response.explanation,
                color = TikTokWhite,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}


// --- TAB 2: POSTING HOURS GUIDELINES & INTERACTIVE CHART ---
@Composable
fun HoursTab(viewModel: BoosterViewModel) {
    var selectedRegion by remember { mutableStateOf("France") }
    val regions = listOf("France", "Europe", "États-Unis", "Canada", "Global")

    // Custom audience peaks simulated data based on Region
    val peaks = when (selectedRegion) {
        "France" -> listOf(0.1f, 0.15f, 0.45f, 0.75f, 0.5f, 0.6f, 0.85f, 0.95f, 0.8f, 0.3f)
        "Europe" -> listOf(0.12f, 0.2f, 0.5f, 0.7f, 0.55f, 0.65f, 0.8f, 0.9f, 0.75f, 0.35f)
        "États-Unis" -> listOf(0.08f, 0.12f, 0.4f, 0.65f, 0.6f, 0.7f, 0.9f, 0.98f, 0.85f, 0.4f)
        "Canada" -> listOf(0.09f, 0.13f, 0.42f, 0.68f, 0.58f, 0.68f, 0.88f, 0.96f, 0.82f, 0.38f)
        else -> listOf(0.15f, 0.25f, 0.55f, 0.72f, 0.62f, 0.7f, 0.88f, 0.92f, 0.8f, 0.45f)
    }

    val hoursLabels = listOf("08h", "10h", "12h", "14h", "16h", "17h", "18h", "19h", "21h", "23h")
    val savedTimes by viewModel.allSavedTimes.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp, top = 8.dp)
    ) {
        item {
            Text(
                text = "Pics d'Audience TikTok",
                style = MaterialTheme.typography.titleLarge,
                color = TikTokWhite,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Découvrez quand votre audience est la plus active. Publier pendant ces pics permet de maximiser l'engagement initial, crucial pour l'algorithme.",
                style = MaterialTheme.typography.bodyMedium,
                color = TikTokLightGray,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
        }

        // Region selector row
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(regions) { region ->
                    val isSelected = region == selectedRegion
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) TikTokPink else TikTokDarkGray)
                            .clickable { selectedRegion = region }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = region,
                            color = if (isSelected) TikTokWhite else TikTokLightGray,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // Visual Peak Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Activité moyenne de l'audience ($selectedRegion)",
                            color = TikTokWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(TikTokCyan.copy(alpha = 0.2f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Heure Locale",
                                color = TikTokCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Bar graph using Row and Canvas/Box heights
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        peaks.forEachIndexed { i, peak ->
                            val percentage = (peak * 100).toInt()
                            val barColor = when {
                                peak > 0.85f -> TikTokPink
                                peak > 0.6f -> TikTokCyan
                                else -> TikTokGray
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$percentage%",
                                    color = if (peak > 0.6f) TikTokWhite else TikTokLightGray,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight(peak)
                                        .fillMaxWidth(0.6f)
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                        .background(barColor)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = hoursLabels[i],
                                    color = TikTokLightGray,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            OptimalReachDashboard(viewModel)
        }

        // Daily Posting Schedule (My saved times)
        item {
            Text(
                text = "Mon Planning de Publication",
                style = MaterialTheme.typography.titleMedium,
                color = TikTokWhite,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (savedTimes.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = TikTokLightGray,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Aucun créneau enregistré",
                            color = TikTokWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        Text(
                            text = "Sélectionnez une heure sur le graphique ci-dessous et cliquez sur le bouton de planification pour enregistrer vos meilleurs créneaux.",
                            color = TikTokLightGray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        } else {
            items(savedTimes) { time ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(TikTokPink.copy(alpha = 0.15f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = String.format("%02dh00", time.hour),
                                    color = TikTokPink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = time.title,
                                    color = TikTokWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = time.daysOfWeek,
                                    color = TikTokCyan,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }

                        IconButton(onClick = { viewModel.deletePostingTime(time.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Supprimer",
                                tint = TikTokLightGray
                            )
                        }
                    }
                }
            }

            item {
                TextButton(
                    onClick = { viewModel.clearPostingTimes() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(contentColor = TikTokPink)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Vider mon planning", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Pro Tips for boosting video performance
        item {
            Text(
                text = "Conseils de Pro pour l'Algorithme",
                style = MaterialTheme.typography.titleMedium,
                color = TikTokWhite,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            ProTipCard(
                title = "La Règle des 3 Secondes",
                desc = "Les 3 premières secondes déterminent si la vidéo sera poussée dans le feed 'Pour Toi'. Insérez un hook visuel marquant ou une question choc d'entrée de jeu.",
                color = TikTokPink
            )
        }

        item {
            ProTipCard(
                title = "Le Ratio d'Engagement initial",
                desc = "Dès la publication, répondez activement à tous les commentaires dans les 30 premières minutes. Cela indique à l'algorithme une forte activité communautaire.",
                color = TikTokCyan
            )
        }

        item {
            ProTipCard(
                title = "Les Boucles Parfaites (Seamless Loop)",
                desc = "Montez votre vidéo de sorte que la fin s'enchaîne de manière invisible avec le début. Un taux de complétion supérieur à 100% fait exploser l'algorithme TikTok !",
                color = TikTokWhite
            )
        }
    }
}

@Composable
fun ProTipCard(title: String, desc: String, color: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = TikTokWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = desc,
                    color = TikTokLightGray,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}


// --- TAB 3: HISTORY ---
@Composable
fun HistoryTab(viewModel: BoosterViewModel) {
    val drafts by viewModel.allDrafts.collectAsStateWithLifecycle()
    val bookmarkedOnly = remember { mutableStateOf(false) }
    val searchQuery = remember { mutableStateOf("") }

    val filteredDrafts = drafts.filter { draft ->
        val matchesBookmark = !bookmarkedOnly.value || draft.isBookmarked
        val matchesQuery = draft.niche.contains(searchQuery.value, ignoreCase = true) ||
                draft.hashtags.contains(searchQuery.value, ignoreCase = true) ||
                draft.mood.contains(searchQuery.value, ignoreCase = true)
        matchesBookmark && matchesQuery
    }

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 32.dp, top = 8.dp)
    ) {
        item {
            Text(
                text = "Historique des Stratégies",
                style = MaterialTheme.typography.titleLarge,
                color = TikTokWhite,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Retrouvez et copiez rapidement vos anciennes descriptions et hashtags optimisés.",
                style = MaterialTheme.typography.bodyMedium,
                color = TikTokLightGray,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
        }

        // Search and Filter controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery.value,
                    onValueChange = { searchQuery.value = it },
                    placeholder = { Text("Rechercher niche/hashtag...") },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TikTokCyan,
                        unfocusedBorderColor = TikTokGray,
                        focusedTextColor = TikTokWhite,
                        unfocusedTextColor = TikTokWhite,
                        focusedContainerColor = TikTokDarkGray,
                        unfocusedContainerColor = TikTokDarkGray
                    ),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = TikTokLightGray)
                    }
                )

                IconButton(
                    onClick = { bookmarkedOnly.value = !bookmarkedOnly.value },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (bookmarkedOnly.value) TikTokPink else TikTokDarkGray)
                ) {
                    Icon(
                        imageVector = if (bookmarkedOnly.value) Icons.Default.Star else Icons.Default.Star,
                        contentDescription = "Favoris",
                        tint = if (bookmarkedOnly.value) TikTokWhite else TikTokLightGray
                    )
                }
            }
        }

        if (filteredDrafts.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Vide",
                            tint = TikTokGray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.value.isNotEmpty() || bookmarkedOnly.value) "Aucun résultat trouvé" else "Aucune stratégie enregistrée",
                            color = TikTokLightGray,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (searchQuery.value.isNotEmpty() || bookmarkedOnly.value) "Essayez d'ajuster vos filtres de recherche." else "Allez sur l'onglet 'Optimiser' pour créer votre première stratégie !",
                            color = TikTokLightGray.copy(alpha = 0.6f),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp)
                        )
                    }
                }
            }
        } else {
            items(filteredDrafts, key = { it.id }) { draft ->
                HistoryItemRow(
                    draft = draft,
                    onToggleBookmark = { viewModel.toggleBookmark(draft) },
                    onDelete = { viewModel.deleteDraft(draft.id) },
                    onCopyAll = {
                        val tagsString = draft.getHashtagList().joinToString(" ") { "#$it" }
                        val fullText = "${draft.caption}\n\n$tagsString\n\nHeures de publication recommandées: ${draft.bestTimes}"
                        clipboardManager.setText(AnnotatedString(fullText))
                        Toast.makeText(context, "Stratégie complète copiée !", Toast.LENGTH_SHORT).show()
                    }
                )
            }
            
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.clearHistory() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0x33FF3B30), RoundedCornerShape(10.dp))
                ) {
                    Text("Effacer tout l'historique", color = Color(0xFFFF3B30))
                }
            }
        }
    }
}

@Composable
fun HistoryItemRow(
    draft: BoostDraft,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit,
    onCopyAll: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val formattedDate = remember(draft.timestamp) {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        sdf.format(Date(draft.timestamp))
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(TikTokPink.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = draft.mood,
                                color = TikTokPink,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formattedDate,
                            color = TikTokLightGray,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = draft.niche,
                        color = TikTokWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = if (expanded) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleBookmark, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = if (draft.isBookmarked) Icons.Default.Star else Icons.Default.Star,
                            contentDescription = "Favoris",
                            tint = if (draft.isBookmarked) TikTokPink else TikTokLightGray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Supprimer",
                            tint = TikTokLightGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Quick display of tags when collapsed
            if (!expanded) {
                val briefTags = draft.getHashtagList().take(4).joinToString(" ") { "#$it" }
                if (briefTags.isNotEmpty()) {
                    Text(
                        text = briefTags,
                        color = TikTokCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // Detailed view when expanded
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Divider(color = TikTokGray, modifier = Modifier.padding(bottom = 12.dp))

                    Text(
                        text = "Accroches (Hooks)",
                        color = TikTokCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    val captionsList = draft.getCaptionList()
                    if (captionsList.isNotEmpty()) {
                        captionsList.forEachIndexed { idx, caption ->
                            Text(
                                text = "${idx + 1}. $caption",
                                color = TikTokWhite,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                            )
                        }
                    } else {
                        Text(
                            text = draft.caption,
                            color = TikTokWhite,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Hashtags",
                        color = TikTokCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = draft.getHashtagList().joinToString(" ") { "#$it" },
                        color = TikTokPink,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )

                    Text(
                        text = "Heures recommandées",
                        color = TikTokCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    ) {
                        draft.getBestTimesList().forEach { time ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(TikTokGray)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(text = time, color = TikTokWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (draft.explanation.isNotEmpty()) {
                        Text(
                            text = "Stratégie",
                            color = TikTokCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = draft.explanation,
                            color = TikTokWhite,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )
                    }

                    Button(
                        onClick = onCopyAll,
                        colors = ButtonDefaults.buttonColors(containerColor = TikTokGray),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Copier", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copier toute la stratégie", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun OptimalReachDashboard(viewModel: BoosterViewModel) {
    var selectedHour by remember { mutableIntStateOf(18) } // Default to 18h (peak)
    var showAddDialog by remember { mutableStateOf(false) }
    var scheduleTitle by remember { mutableStateOf("") }
    var scheduleDays by remember { mutableStateOf("Tous les jours") }

    val trendData = listOf(
        15, 10, 6, 4, 5, 12, 25, 40,
        58, 62, 50, 55, 76, 82, 68, 60,
        74, 86, 96, 92, 84, 70, 44, 26
    ) // 24 hours

    val selectedReach = trendData[selectedHour]
    val zoneText = when {
        selectedReach >= 80 -> "Zone Ultra-Virale 🔥 (Recommandé)"
        selectedReach >= 50 -> "Zone Active 📈 (Correct)"
        else -> "Heure Creuse 💤 (À éviter)"
    }
    val zoneColor = when {
        selectedReach >= 80 -> TikTokPink
        selectedReach >= 50 -> TikTokCyan
        else -> TikTokLightGray
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TikTokCyan.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Dashboard : Portée Optimale (24h)",
                color = TikTokWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Text(
                text = "Cliquez sur la courbe pour simuler la portée de votre vidéo selon l'heure de publication.",
                color = TikTokLightGray,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp, bottom = 16.dp)
            )

            // Canvas for drawing the trend area & line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .background(TikTokBlack, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 16.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val width = size.width
                                val segmentWidth = width / 23f
                                val clickedHour = (offset.x / segmentWidth).roundToInt().coerceIn(0, 23)
                                selectedHour = clickedHour
                            }
                        }
                ) {
                    val width = size.width
                    val height = size.height
                    val pointsCount = trendData.size
                    val segmentWidth = width / (pointsCount - 1)

                    // Draw grid lines
                    val gridLines = listOf(0.25f, 0.5f, 0.75f, 1f)
                    gridLines.forEach { ratio ->
                        val y = height * (1f - ratio)
                        drawLine(
                            color = TikTokGray.copy(alpha = 0.3f),
                            start = Offset(0f, y),
                            end = Offset(width, y),
                            strokeWidth = 1f
                        )
                    }

                    // Create Path for the fill area & line
                    val fillPath = Path()
                    val linePath = Path()

                    trendData.forEachIndexed { index, value ->
                        val x = index * segmentWidth
                        val y = height * (1f - (value / 100f))

                        if (index == 0) {
                            fillPath.moveTo(x, height)
                            fillPath.lineTo(x, y)
                            linePath.moveTo(x, y)
                        } else {
                            fillPath.lineTo(x, y)
                            linePath.lineTo(x, y)
                        }

                        if (index == pointsCount - 1) {
                            fillPath.lineTo(x, height)
                            fillPath.close()
                        }
                    }

                    // Draw filled area with gradient
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(TikTokCyan.copy(alpha = 0.35f), Color.Transparent)
                        )
                    )

                    // Draw the trend line
                    drawPath(
                        path = linePath,
                        color = TikTokCyan,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Draw selected hour vertical line indicator
                    val selectedX = selectedHour * segmentWidth
                    val selectedY = height * (1f - (selectedReach / 100f))

                    drawLine(
                        color = TikTokPink,
                        start = Offset(selectedX, 0f),
                        end = Offset(selectedX, height),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )

                    // Draw outer and inner circle for the selected data point
                    drawCircle(
                        color = TikTokPink,
                        radius = 6.dp.toPx(),
                        center = Offset(selectedX, selectedY)
                    )
                    drawCircle(
                        color = TikTokWhite,
                        radius = 3.dp.toPx(),
                        center = Offset(selectedX, selectedY)
                    )
                }
            }

            // Timeline labels below Canvas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 12.dp, end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val labels = listOf("00h", "04h", "08h", "12h", "16h", "20h", "23h")
                labels.forEach { label ->
                    Text(
                        text = label,
                        color = TikTokLightGray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Detailed Interactive Tooltip/Card
            Card(
                colors = CardDefaults.cardColors(containerColor = TikTokBlack),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Heure sélectionnée : ${String.format("%02dh00", selectedHour)}",
                                color = TikTokWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = zoneText,
                                color = zoneColor,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$selectedReach%",
                                color = TikTokPink,
                                fontWeight = FontWeight.Black,
                                fontSize = 24.sp
                            )
                            Text(
                                text = "Portée estimée",
                                color = TikTokLightGray,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            scheduleTitle = ""
                            scheduleDays = "Tous les jours"
                            showAddDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TikTokPink),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enregistrer ce créneau de post", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = {
                Text(
                    text = "Planifier à ${String.format("%02dh00", selectedHour)}",
                    color = TikTokWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Attribuez un titre et choisissez la récurrence pour ce créneau de publication optimal.",
                        color = TikTokLightGray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    OutlinedTextField(
                        value = scheduleTitle,
                        onValueChange = { scheduleTitle = it },
                        label = { Text("Titre du post / Sujet") },
                        placeholder = { Text("Ex: Vidéo Recette, Tuto Beauté") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TikTokCyan,
                            unfocusedBorderColor = TikTokGray,
                            focusedLabelColor = TikTokCyan,
                            unfocusedLabelColor = TikTokLightGray,
                            focusedTextColor = TikTokWhite,
                            unfocusedTextColor = TikTokWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "Fréquence de diffusion",
                        color = TikTokWhite,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    val daysOptions = listOf("Tous les jours", "Lundi au Vendredi", "Week-end", "Lundi", "Mercredi", "Vendredi")
                    var expanded by remember { mutableStateOf(false) }
                    
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { expanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TikTokWhite)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(scheduleDays, color = TikTokWhite, fontSize = 14.sp)
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = TikTokLightGray
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier.background(TikTokDarkGray)
                        ) {
                            daysOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option, color = TikTokWhite) },
                                    onClick = {
                                        scheduleDays = option
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.savePostingTime(
                            hour = selectedHour,
                            title = scheduleTitle.ifBlank { "Nouveau Post" },
                            daysOfWeek = scheduleDays
                        )
                        showAddDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan)
                ) {
                    Text("Enregistrer", color = TikTokBlack, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = TikTokLightGray)
                ) {
                    Text("Annuler")
                }
            },
            containerColor = TikTokDarkGray
        )
    }
}

@Composable
fun TrendingNichesWidget(viewModel: BoosterViewModel) {
    val trendingState by viewModel.trendingState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = TikTokDarkGray),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(TikTokPink.copy(alpha = 0.15f))
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = TikTokPink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Tendances en direct",
                            color = TikTokWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Google Search Grounding",
                            color = TikTokCyan,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    }
                }
                
                IconButton(onClick = { isExpanded = !isExpanded }) {
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = if (isExpanded) "Réduire" else "Développer",
                        tint = TikTokLightGray,
                        modifier = Modifier.rotate(if (isExpanded) 180f else 0f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Découvrez les 3 thématiques virales du jour sur TikTok basées sur des recherches en temps réel.",
                color = TikTokLightGray,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            AnimatedVisibility(visible = isExpanded) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    Divider(color = TikTokGray)
                    Spacer(modifier = Modifier.height(12.dp))

                    when (val state = trendingState) {
                        is TrendingUiState.Idle -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Button(
                                    onClick = { viewModel.fetchTrendingTrends() },
                                    colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = TikTokBlack,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Analyser les tendances d'aujourd'hui",
                                        color = TikTokBlack,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                        is TrendingUiState.Loading -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(
                                    color = TikTokPink,
                                    modifier = Modifier.size(32.dp),
                                    strokeWidth = 3.dp
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Recherche en direct via Google...",
                                    color = TikTokWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Extraction des hashtags TikTok et sujets chauds...",
                                    color = TikTokLightGray,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                        is TrendingUiState.Success -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Top Niches & Hashtags",
                                        color = TikTokWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(TikTokPink.copy(alpha = 0.15f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = state.data.lastUpdated,
                                            color = TikTokPink,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                state.data.trends.forEachIndexed { index, trend ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = TikTokBlack),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(TikTokPink)
                                                            .wrapContentSize(Alignment.Center)
                                                    ) {
                                                        Text(
                                                            text = (index + 1).toString(),
                                                            color = TikTokWhite,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Black
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = trend.title,
                                                        color = TikTokWhite,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp
                                                    )
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(TikTokCyan.copy(alpha = 0.15f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "${trend.score}% Viral",
                                                        color = TikTokCyan,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = trend.description,
                                                color = TikTokLightGray,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp
                                            )

                                            Spacer(modifier = Modifier.height(10.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                trend.hashtags.forEach { ht ->
                                                    val displayHt = if (ht.startsWith("#")) ht else "#$ht"
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(TikTokDarkGray)
                                                            .clickable {
                                                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                                val clip = android.content.ClipData.newPlainText("hashtag", displayHt)
                                                                clipboard.setPrimaryClip(clip)
                                                                Toast.makeText(context, "Copié : $displayHt", Toast.LENGTH_SHORT).show()
                                                                
                                                                // Pre-fill the niche input
                                                                viewModel.setNiche(trend.title.replace("#", ""))
                                                            }
                                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = displayHt,
                                                            color = TikTokCyan,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Cliquez sur un hashtag pour le copier & pré-remplir le sujet !",
                                        color = TikTokLightGray,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(start = 4.dp)
                                    )
                                    TextButton(
                                        onClick = { viewModel.fetchTrendingTrends() },
                                        colors = ButtonDefaults.textButtonColors(contentColor = TikTokCyan)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Actualiser", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        is TrendingUiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = state.message,
                                    color = TikTokPink,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                                Button(
                                    onClick = { viewModel.fetchTrendingTrends() },
                                    colors = ButtonDefaults.buttonColors(containerColor = TikTokPink),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Réessayer", color = TikTokWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

