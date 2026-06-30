package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.api.BoosterResponse
import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.GenerationConfig
import com.example.data.api.Part
import com.example.data.api.RetrofitClient
import com.example.data.database.AppDatabase
import com.example.data.database.BoostDraft
import com.example.data.database.BoostDraftRepository
import com.example.data.database.SavedPostingTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BoosterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BoostDraftRepository

    val allDrafts: StateFlow<List<BoostDraft>>
    val bookmarkedDrafts: StateFlow<List<BoostDraft>>
    val allSavedTimes: StateFlow<List<SavedPostingTime>>

    init {
        val database = AppDatabase.getDatabase(application)
        repository = BoostDraftRepository(database.boostDraftDao(), database.savedPostingTimeDao())
        
        allDrafts = repository.allDrafts.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        
        bookmarkedDrafts = repository.bookmarkedDrafts.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allSavedTimes = repository.allSavedTimes.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    // Input States
    private val _niche = MutableStateFlow("Cuisine & Recettes")
    val niche = _niche.asStateFlow()

    private val _mood = MutableStateFlow("Tendance & Viral")
    val mood = _mood.asStateFlow()

    private val _audienceRegion = MutableStateFlow("France")
    val audienceRegion = _audienceRegion.asStateFlow()

    // UI States
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val _lastGenerated = MutableStateFlow<BoosterResponse?>(null)
    val lastGenerated = _lastGenerated.asStateFlow()

    fun setNiche(value: String) { _niche.value = value }
    fun setMood(value: String) { _mood.value = value }
    fun setAudienceRegion(value: String) { _audienceRegion.value = value }
    fun clearError() { _errorMessage.value = null }
    fun clearLastGenerated() { _lastGenerated.value = null }

    fun generateBoost() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            val currentNiche = _niche.value
            val currentMood = _mood.value
            val currentRegion = _audienceRegion.value

            val prompt = """
                Tu es un expert en croissance organique TikTok de renommée mondiale.
                Génère une stratégie d'optimisation de vidéo TikTok pour les critères suivants :
                - Niche/Sujet : $currentNiche
                - Style/Mood de la vidéo : $currentMood
                - Région cible de l'audience : $currentRegion

                Renvoie uniquement un objet JSON valide contenant exactement les clés suivantes :
                1. "captions" : Une liste d'exactement 3 légendes/accroches (hook captions) différentes, courtes (maximum 150 caractères chacune), captivantes et prêtes à devenir virales sur TikTok (rédigées en français avec un fort "hook" d'entrée accrocheur, adaptées au mood demandé).
                2. "hashtags" : Une liste d'au moins 10 hashtags TikTok ultra-optimisés pour ce sujet, classés par pertinence (par exemple : ["recettefacile", "cuisine", "fyp", ...]). Ne mets pas le symbole '#' dans les éléments du tableau JSON, écris juste le mot (par exemple: ["recettefacile", "cuisine", "fyp"]).
                3. "bestHours" : Une liste des 3 meilleures heures de publication idéales (format HH:MM, heure locale de la région cible comme par exemple : ["12:30", "17:30", "19:00"]) basées sur les pics d'audience pour cette niche.
                4. "explanation" : Une explication détaillée et engageante (en français) expliquant pourquoi ces hashtags et ces heures de publication ont été choisis pour cette niche et cette audience.

                IMPORTANT : Ta réponse doit être uniquement l'objet JSON brut. Ne l'entoure pas de balises de code markdown comme ```json ... ```, ne mets aucune phrase avant ou après l'objet JSON. Le JSON doit être parfaitement formaté pour pouvoir être analysé en Kotlin.
            """.trimIndent()

            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
                    throw IllegalStateException("API Key is missing! Please configure GEMINI_API_KEY in the Secrets panel.")
                }

                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                    generationConfig = GenerationConfig(
                        responseMimeType = "application/json",
                        temperature = 0.7
                    )
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(apiKey, request)
                }

                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (rawText != null) {
                    val cleanJson = extractJson(rawText)
                    val adapter = RetrofitClient.moshi.adapter(BoosterResponse::class.java)
                    val result = withContext(Dispatchers.Default) {
                        adapter.fromJson(cleanJson)
                    }
                    if (result != null) {
                        _lastGenerated.value = result
                        // Auto-save to local database history
                        saveToHistory(
                            niche = currentNiche,
                            mood = currentMood,
                            caption = result.captions.joinToString("|||"),
                            hashtags = result.hashtags.joinToString(","),
                            bestTimes = result.bestHours.joinToString(","),
                            explanation = result.explanation
                        )
                    } else {
                        throw IllegalStateException("Impossible d'analyser la réponse JSON de l'IA.")
                    }
                } else {
                    throw IllegalStateException("L'IA a retourné une réponse vide.")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = e.message ?: "Une erreur inconnue est survenue."
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun extractJson(raw: String): String {
        var clean = raw.trim()
        if (clean.startsWith("```")) {
            clean = clean.substringAfter("```")
            if (clean.startsWith("json")) {
                clean = clean.substringAfter("json")
            }
            if (clean.endsWith("```")) {
                clean = clean.substringBeforeLast("```")
            }
        }
        return clean.trim()
    }

    private fun saveToHistory(
        niche: String,
        mood: String,
        caption: String,
        hashtags: String,
        bestTimes: String,
        explanation: String
    ) {
        viewModelScope.launch {
            val draft = BoostDraft(
                niche = niche,
                mood = mood,
                caption = caption,
                hashtags = hashtags,
                bestTimes = bestTimes,
                explanation = explanation,
                isBookmarked = false
            )
            repository.insert(draft)
        }
    }

    fun toggleBookmark(draft: BoostDraft) {
        viewModelScope.launch {
            val updated = draft.copy(isBookmarked = !draft.isBookmarked)
            repository.update(updated)
        }
    }

    fun deleteDraft(draftId: Int) {
        viewModelScope.launch {
            repository.deleteById(draftId)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun savePostingTime(hour: Int, title: String, daysOfWeek: String) {
        viewModelScope.launch {
            val savedTime = SavedPostingTime(
                hour = hour,
                title = title,
                daysOfWeek = daysOfWeek
            )
            repository.insertSavedTime(savedTime)
        }
    }

    fun deletePostingTime(id: Int) {
        viewModelScope.launch {
            repository.deleteSavedTimeById(id)
        }
    }

    fun clearPostingTimes() {
        viewModelScope.launch {
            repository.clearAllSavedTimes()
        }
    }

    // --- GOOGLE SEARCH GROUNDING: TRENDING NICHE FETCHING ---
    private val _trendingState = MutableStateFlow<TrendingUiState>(TrendingUiState.Idle)
    val trendingState = _trendingState.asStateFlow()

    fun fetchTrendingTrends() {
        viewModelScope.launch {
            _trendingState.value = TrendingUiState.Loading
            
            val prompt = """
                Effectue une recherche sur le web avec l'outil Google Search pour identifier exactement les 3 grandes niches ou hashtags les plus tendance (trending) sur TikTok aujourd'hui (date actuelle: 2026-06-30).
                Renvoie uniquement un objet JSON valide contenant exactement les clés suivantes :
                1. "trends" : Une liste d'exactement 3 objets de tendances, chacun contenant :
                   - "title" : Le nom précis de la niche ou du hashtag (ex: "#BookTok", "Cuisine Esthétique")
                   - "description" : Une explication détaillée, sourcée et convaincante de pourquoi c'est tendance aujourd'hui (fais référence à des faits réels trouvés sur le web)
                   - "hashtags" : Une liste de 3 hashtags populaires associés à cette tendance
                   - "score" : Un score de viralité estimé sur 100 (entre 50 et 100)
                2. "lastUpdated" : La date d'aujourd'hui formatée joliment (ex: "30 Juin 2026")

                IMPORTANT : Ta réponse doit être uniquement l'objet JSON brut. Ne l'entoure pas de balises de code markdown comme ```json ... ```, ne mets aucune phrase avant ou après l'objet JSON. Le JSON doit être parfaitement formaté pour pouvoir être analysé en Kotlin.
            """.trimIndent()

            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
                    throw IllegalStateException("La clé API est absente ! Veuillez configurer GEMINI_API_KEY dans le panneau Secrets.")
                }

                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                    generationConfig = GenerationConfig(
                        responseMimeType = "application/json",
                        temperature = 0.5
                    ),
                    tools = listOf(com.example.data.api.Tool(googleSearch = emptyMap()))
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(apiKey, request)
                }

                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (rawText != null) {
                    val cleanJson = extractJson(rawText)
                    val adapter = RetrofitClient.moshi.adapter(com.example.data.api.TrendingResponse::class.java)
                    val result = withContext(Dispatchers.Default) {
                        adapter.fromJson(cleanJson)
                    }
                    if (result != null) {
                        _trendingState.value = TrendingUiState.Success(result)
                    } else {
                        throw IllegalStateException("Impossible d'analyser la réponse JSON de tendance de l'IA.")
                    }
                } else {
                    throw IllegalStateException("L'IA a retourné une réponse de tendance vide.")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _trendingState.value = TrendingUiState.Error(e.message ?: "Une erreur est survenue lors de la recherche des tendances.")
            }
        }
    }

    // --- GEMINI CONTENT IDEAS SUGGESTIONS ---
    private val _suggestionsState = MutableStateFlow<SuggestionsUiState>(SuggestionsUiState.Idle)
    val suggestionsState = _suggestionsState.asStateFlow()

    fun fetchVideoSuggestions() {
        val currentNiche = _niche.value
        if (currentNiche.isBlank()) {
            _suggestionsState.value = SuggestionsUiState.Error("Veuillez sélectionner ou saisir un sujet ou une niche d'abord.")
            return
        }

        viewModelScope.launch {
            _suggestionsState.value = SuggestionsUiState.Loading

            val prompt = """
                Propose exactement 3 idées de vidéos TikTok uniques, créatives et captivantes basées sur la niche ou le sujet suivant : "$currentNiche".
                
                Pour chaque idée, fournis :
                1. Un concept accrocheur (le titre de la vidéo)
                2. Une accroche d'entrée (le "hook" textuel ou vocal de départ pour retenir l'utilisateur)
                3. Une description narrative détaillée et structurée décrivant ce qu'il faut faire pas à pas dans la vidéo.
                4. Une recommandation précise sur le type d'audio ou de musique de fond à associer.

                Renvoie uniquement un objet JSON valide contenant exactement les clés suivantes :
                - "ideas" : Une liste d'exactement 3 objets d'idées de contenu, chacun contenant :
                   - "concept" : Le titre court et punchy du concept (ex: "Le mythe du secret")
                   - "hook" : Le hook textuel/vocal exact à l'écran (ex: "Arrêtez de faire ça si vous voulez réussir...")
                   - "description" : Les étapes précises à filmer et scénariser (explication pas à pas).
                   - "audioRecommendation" : Recommandation d'ambiance sonore ou de style musical.

                IMPORTANT : Ta réponse doit être uniquement l'objet JSON brut. Ne l'entoure pas de balises de code markdown comme ```json ... ```, ne mets aucune phrase avant ou après l'objet JSON. Le JSON doit être parfaitement formaté pour pouvoir être analysé en Kotlin.
            """.trimIndent()

            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
                    throw IllegalStateException("La clé API est absente ! Veuillez configurer GEMINI_API_KEY dans le panneau Secrets.")
                }

                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                    generationConfig = GenerationConfig(
                        responseMimeType = "application/json",
                        temperature = 0.8
                    )
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(apiKey, request)
                }

                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (rawText != null) {
                    val cleanJson = extractJson(rawText)
                    val adapter = RetrofitClient.moshi.adapter(com.example.data.api.ContentIdeasResponse::class.java)
                    val result = withContext(Dispatchers.Default) {
                        adapter.fromJson(cleanJson)
                    }
                    if (result != null) {
                        _suggestionsState.value = SuggestionsUiState.Success(result)
                    } else {
                        throw IllegalStateException("Impossible d'analyser les idées de contenu suggérées par l'IA.")
                    }
                } else {
                    throw IllegalStateException("L'IA a retourné une réponse vide.")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _suggestionsState.value = SuggestionsUiState.Error(e.message ?: "Une erreur est survenue lors de la suggestion d'idées.")
            }
        }
    }

    fun resetSuggestions() {
        _suggestionsState.value = SuggestionsUiState.Idle
    }
}

sealed class TrendingUiState {
    object Idle : TrendingUiState()
    object Loading : TrendingUiState()
    data class Success(val data: com.example.data.api.TrendingResponse) : TrendingUiState()
    data class Error(val message: String) : TrendingUiState()
}

sealed class SuggestionsUiState {
    object Idle : SuggestionsUiState()
    object Loading : SuggestionsUiState()
    data class Success(val data: com.example.data.api.ContentIdeasResponse) : SuggestionsUiState()
    data class Error(val message: String) : SuggestionsUiState()
}
