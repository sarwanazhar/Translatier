package com.example.translatier.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
// import android.net.http.SslCertificate.saveState // Unused import
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.translatier.DataStoreManager
import com.example.translatier.ui.theme.*
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import java.util.Locale


@Composable
fun SpeakTextWithLanguage(
    text: String,
    languageName: String,
    languageCodes: Map<String, String>,
    fallbackLanguageName: String = "English",
    rate: Float = 1.0f,
    pitch: Float = 1.0f,
    onSpeechDone: () -> Unit
) {
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var localeToUse by remember { mutableStateOf(Locale.US) } // Default, will be updated
    var ttsInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(languageName, languageCodes, fallbackLanguageName) {
        val code = languageCodes[languageName]
        localeToUse = if (code != null) {
            val parts = code.split('-')
            if (parts.size >= 2) Locale(parts[0], parts[1]) else Locale(parts[0])
        } else {
            Log.w("TTS", "Language code for '$languageName' not found. Using fallback '$fallbackLanguageName'.")
            val fbCode = languageCodes[fallbackLanguageName] ?: "en-US" // Default to en-US if fallback also not found
            val parts = fbCode.split('-')
            if (parts.size >= 2) Locale(parts[0], parts[1]) else Locale(parts[0])
        }
    }

    LaunchedEffect(context) { // TTS Initialization
        Log.d("TTS", "Initializing TextToSpeech...")
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                Log.d("TTS", "Initialization SUCCESS")
                ttsInitialized = true
            } else {
                Log.e("TTS", "TextToSpeech initialization failed with status: $status")
                ttsInitialized = false
                MainScope().launch { onSpeechDone() }
            }
        }
    }

    LaunchedEffect(ttsInitialized, localeToUse, rate, pitch, text) { // Speaking Logic
        if (!ttsInitialized || tts == null || text.isBlank()) {
            if (text.isBlank() && ttsInitialized) {
                // Consider if onSpeechDone() should be called here if blank text means "speaking is done/cancelled"
            }
            return@LaunchedEffect
        }

        val currentTts = tts ?: return@LaunchedEffect

        Log.d("TTS", "Attempting to set language to: $localeToUse (for language: $languageName)")
        val availability = currentTts.isLanguageAvailable(localeToUse)
        var languageSetSuccess = false

        if (availability == TextToSpeech.LANG_AVAILABLE ||
            availability == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
            availability == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE) {
            currentTts.language = localeToUse
            languageSetSuccess = true
            Log.i("TTS", "Language set to: $languageName ($localeToUse)")
        } else {
            Log.w("TTS", "Language $languageName ($localeToUse) not available. Trying fallback $fallbackLanguageName.")
            val fbCode = languageCodes[fallbackLanguageName] ?: "en-US"
            val parts = fbCode.split('-')
            val fbLocale = if (parts.size >= 2) Locale(parts[0], parts[1]) else Locale(parts[0])
            val fbAvailability = currentTts.isLanguageAvailable(fbLocale)

            if (fbAvailability == TextToSpeech.LANG_AVAILABLE ||
                fbAvailability == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                fbAvailability == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE) {
                currentTts.language = fbLocale
                languageSetSuccess = true
                Log.i("TTS", "Using fallback language: $fallbackLanguageName ($fbLocale)")
            } else {
                Log.e("TTS", "Fallback language $fallbackLanguageName ($fbLocale) also not available. Using device default (Locale.US).")
                if (currentTts.isLanguageAvailable(Locale.US) >= TextToSpeech.LANG_AVAILABLE) {
                    currentTts.language = Locale.US
                    languageSetSuccess = true
                } else {
                    Log.e("TTS", "Locale.US also not available. Speech may fail.")
                }
            }
        }

        if (languageSetSuccess) {
            currentTts.setSpeechRate(rate)
            currentTts.setPitch(pitch)
            val utteranceId = "utterance_${text.hashCode()}_${System.currentTimeMillis()}"

            currentTts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    Log.d("TTS", "Speech started for ID: $id")
                }
                override fun onDone(id: String?) {
                    if (id == utteranceId) {
                        Log.d("TTS", "Speech done for ID: $id")
                        MainScope().launch { onSpeechDone() }
                    }
                }
                @Deprecated("Deprecated in Java", ReplaceWith("onError(id, TextToSpeech.ERROR)"))
                override fun onError(id: String?) {
                    if (id == utteranceId) {
                        Log.e("TTS", "Speech error (deprecated) for ID: $id")
                        MainScope().launch { onSpeechDone() }
                    }
                }
                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId) {
                        Log.e("TTS", "Speech error for ID: $id, Code: $errorCode")
                        MainScope().launch { onSpeechDone() }
                    }
                }
            })
            Log.d("TTS", "Speaking text: '$text' with ID: $utteranceId, Lang: ${currentTts.language}")
            currentTts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        } else {
            Log.e("TTS", "Could not set any valid language. Speech skipped for text: '$text'")
            MainScope().launch { onSpeechDone() }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            Log.d("TTS", "Disposing TTS instance: ${tts?.hashCode()}")
            tts?.stop()
            tts?.shutdown()
            tts = null
            ttsInitialized = false
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController, dataStore: DataStoreManager = DataStoreManager(LocalContext.current)) {

    val scope = rememberCoroutineScope()

    // Collect initial values from DataStore. These will be used to initialize rememberSaveable states.
    val initialInputText by dataStore.inputText.collectAsState(initial = "")
    val initialSourceLang by dataStore.sourceLang.collectAsState(initial = "English")
    val initialTargetLang by dataStore.targetLang.collectAsState(initial = "Hindi")

    // UI State managed by rememberSaveable.
    // Initialized from DataStore values IF there's no previously saved instance state.
    var inputText by rememberSaveable(initialInputText, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialInputText))
    }
    var currentLanguageSelected by rememberSaveable(initialSourceLang) {
        mutableStateOf(initialSourceLang)
    }
    var currentLanguageSelectedToTranslate by rememberSaveable(initialTargetLang) {
        mutableStateOf(initialTargetLang)
    }
    var textToSpeak by rememberSaveable { mutableStateOf<String?>(null) }


    // Update rememberSaveable states if DataStore values change AFTER initial composition
    // This handles cases where DataStore might load/update asynchronously.
    LaunchedEffect(initialInputText) {
        if (inputText.text != initialInputText) {
            inputText = TextFieldValue(initialInputText)
        }
    }
    LaunchedEffect(initialSourceLang) {
        if (currentLanguageSelected != initialSourceLang) {
            currentLanguageSelected = initialSourceLang
        }
    }
    LaunchedEffect(initialTargetLang) {
        if (currentLanguageSelectedToTranslate != initialTargetLang) {
            currentLanguageSelectedToTranslate = initialTargetLang
        }
    }


    val selectedItem = 0 // For bottom navigation, assuming "Translate" is always selected for this screen
    val items = listOf("Translate", "History", "Settings")
    val icons = listOf(Icons.Filled.Translate, Icons.Filled.History, Icons.Filled.Settings)

    val availableLanguages = listOf(
        "English", "Urdu", "Hindi", "Spanish", "French", "German", "Chinese", "Japanese", "Korean", "Arabic"
    )
    val languageCodes = mapOf(
        "English" to "en-US", "Urdu" to "ur-PK", "Hindi" to "hi-IN",
        "Spanish" to "es-ES", "French" to "fr-FR", "German" to "de-DE",
        "Chinese" to "zh-CN", "Japanese" to "ja-JP", "Korean" to "ko-KR",
        "Arabic" to "ar-SA"
    )
    val mlKitLanguageCodes = mapOf(
        "English" to TranslateLanguage.ENGLISH, "Urdu" to TranslateLanguage.URDU, "Hindi" to TranslateLanguage.HINDI,
        "Spanish" to TranslateLanguage.SPANISH, "French" to TranslateLanguage.FRENCH, "German" to TranslateLanguage.GERMAN,
        "Chinese" to TranslateLanguage.CHINESE, "Japanese" to TranslateLanguage.JAPANESE, "Korean" to TranslateLanguage.KOREAN,
        "Arabic" to TranslateLanguage.ARABIC
    )

    fun translateText(
        sourceLang: String,
        targetLang: String,
        text: String,
        onTranslated: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(mlKitLanguageCodes[sourceLang] ?: TranslateLanguage.ENGLISH)
            .setTargetLanguage(mlKitLanguageCodes[targetLang] ?: TranslateLanguage.HINDI) // Defaulting to Hindi if not found
            .build()
        val translator = Translation.getClient(options)
        val conditions = DownloadConditions.Builder().requireWifi().build()
        translator.downloadModelIfNeeded(conditions)
            .addOnSuccessListener {
                Log.d("MLKit", "Model downloaded or available: $sourceLang -> $targetLang")
                translator.translate(text)
                    .addOnSuccessListener { result ->
                        onTranslated(result)
                        // Consider closing translator here if it's single use per call
                    }
                    .addOnFailureListener { e ->
                        onError(e)
                    }
                    .addOnCompleteListener { // Always close translator
                        translator.close()
                    }
            }
            .addOnFailureListener { e ->
                onError(e)
                translator.close() // Close if model download fails
            }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull() ?: ""

            if (spoken.isNotBlank()) {
                // Set the spoken text to inputText, which will then be translated
                // inputText = TextFieldValue(spoken) // This would put spoken text in the output box
                // If you want to translate spoken text and show it:
                translateText(
                    sourceLang = currentLanguageSelected, // Assuming speech is in the source language
                    targetLang = currentLanguageSelectedToTranslate,
                    text = spoken,
                    onTranslated = { translatedResult ->
                        inputText = TextFieldValue(translatedResult) // Update the output/translation box
                    },
                    onError = { e -> Log.e("MLKit", "Translation failed for spoken text", e) }
                )
            }
        }
    }

    if (textToSpeak != null) {
        SpeakTextWithLanguage(
            text = textToSpeak!!,
            languageName = currentLanguageSelectedToTranslate, // Speak in the target language
            languageCodes = languageCodes,
            onSpeechDone = {
                Log.d("HomeScreen", "Speech done callback received. Resetting textToSpeak.")
                textToSpeak = null
            }
        )
    }

    // Save to DataStore when relevant rememberSaveable states change
    LaunchedEffect(inputText.text) { // React to text changes specifically
        // Avoid saving initial empty string if it's the default from DataStore
        if (inputText.text != initialInputText || initialInputText.isNotEmpty()) {
            scope.launch {
                Log.d("DataStore", "Saving inputText to DataStore: ${inputText.text}")
                dataStore.saveInputText(inputText.text)
            }
        }
    }

    LaunchedEffect(currentLanguageSelected, currentLanguageSelectedToTranslate) {
        // Avoid saving initial values if they haven't changed from what DataStore loaded
        if (currentLanguageSelected != initialSourceLang || currentLanguageSelectedToTranslate != initialTargetLang || initialSourceLang != "English" || initialTargetLang != "Hindi" ) {
            scope.launch {
                Log.d("DataStore", "Saving languages to DataStore: Source: $currentLanguageSelected, Target: $currentLanguageSelectedToTranslate")
                dataStore.saveLanguages(currentLanguageSelected, currentLanguageSelectedToTranslate)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BackgroundLight,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Translate", style = AppTypography.headlineSmall.copy(color = TextPrimary)) },
                actions = { Spacer(modifier = Modifier.width(32.dp)) }, // Original was 32.dp, not 48.dp
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = White,
                    scrolledContainerColor = White,
                    navigationIconContentColor = TextSecondary,
                    titleContentColor = TextPrimary,
                ),
                modifier = Modifier.shadow(elevation = 1.dp)
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = White,
                modifier = Modifier
                    .height(80.dp)
                    .shadow(elevation = 1.dp) // Original had shadow
            ) {
                items.forEachIndexed { index, item ->
                    NavigationBarItem(
                        icon = { Icon(icons[index], contentDescription = item, modifier = Modifier.size(30.dp)) },
                        label = { Text(item, style = AppTypography.labelSmall) },
                        selected = selectedItem == index,
                        onClick = {
                            if (selectedItem != index) {
                                navController.navigate(items[index]){
                                    popUpTo(navController.graph.startDestinationId)
                                    launchSingleTop = true
                                    restoreState = true // Important for navigation state
                                }
                                Log.d("NAV", "Clicked ${items[index]}")
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = PrimaryColor,
                            selectedTextColor = PrimaryColor,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = White // Original was White
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    // inputText = TextFieldValue("") // Original - Clears the translated text field.
                    // If you want to clear input before speech, do it here.
                    val code = languageCodes[currentLanguageSelected]?.let {
                        Locale.forLanguageTag(it).toLanguageTag()
                    } ?: Locale.getDefault().toLanguageTag()
                    Log.d("Speech", "Launching recognizer with locale: $code for language $currentLanguageSelected")
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, code)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, code)
                        putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true) // Important for forcing language
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in $currentLanguageSelected")
                        // putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true) // You had this, keep if needed
                    }
                    try {
                        speechLauncher.launch(intent)
                    } catch (e: ActivityNotFoundException) {
                        Log.e("Speech", "Speech recognizer not available", e)
                        // TODO: Show a Toast or message to the user
                    }
                },
                shape = CircleShape,
                containerColor = PrimaryColor,
                contentColor = White,
                modifier = Modifier
                    .size(80.dp) // Original size
                    .offset(y = (-16).dp) // Original offset
            ) {
                Icon(imageVector = Icons.Filled.Mic, contentDescription = "Microphone", modifier = Modifier.size(36.dp))
            }
        },
        floatingActionButtonPosition = FabPosition.Center
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LanguageSelectorRow(
                modifier = Modifier, // Pass any specific modifier if needed from here
                availableLanguages = availableLanguages,
                currentSourceLang = currentLanguageSelected, // Pass state down
                currentTargetLang = currentLanguageSelectedToTranslate, // Pass state down
                onSourceLangChanged = { newLang ->
                    currentLanguageSelected = newLang
                },
                onTargetLangChanged = { newLang ->
                    currentLanguageSelectedToTranslate = newLang
                },
                onSwapLanguages = {
                    val temp = currentLanguageSelected
                    currentLanguageSelected = currentLanguageSelectedToTranslate
                    currentLanguageSelectedToTranslate = temp
                }
            )
            Spacer(modifier = Modifier.height(24.dp))
            TranslationInputCard(
                modifier = Modifier.weight(1f),
                value = inputText,
                onValueChange = { inputText = it }, // This allows editing if readOnly is false
                onFocusChanged = { /* Your focus logic if any */ },
                TextToSpeechAndCopy = inputText.text,
                onSpeakClicked = { textToActuallySpeak ->
                    if (textToActuallySpeak.isNotBlank()) {
                        Log.d("HomeScreen", "VolumeUp clicked. Text: '$textToActuallySpeak', Target Lang for TTS: $currentLanguageSelectedToTranslate")
                        textToSpeak = textToActuallySpeak
                    } else {
                        Log.d("HomeScreen", "VolumeUp clicked, but no text to speak.")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectorRow(
    modifier: Modifier = Modifier,
    availableLanguages: List<String>,
    currentSourceLang: String, // State is passed from parent
    currentTargetLang: String, // State is passed from parent
    onSourceLangChanged: (String) -> Unit,
    onTargetLangChanged: (String) -> Unit,
    onSwapLanguages: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(White)
            .border(BorderStroke(1.dp, BorderColor), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        LanguageDropdown(
            languages = availableLanguages,
            selectedLanguage = currentSourceLang, // Use passed state
            onLanguageSelected = { newLang ->
                onSourceLangChanged(newLang) // Notify parent of change
            },
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = {
                onSwapLanguages() // Notify parent to swap
            },
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                Icons.Filled.SwapHoriz,
                contentDescription = "Swap Languages",
                tint = PrimaryColor,
                modifier = Modifier.size(36.dp)
            )
        }
        LanguageDropdown(
            languages = availableLanguages,
            selectedLanguage = currentTargetLang, // Use passed state
            onLanguageSelected = { newLang ->
                onTargetLangChanged(newLang) // Notify parent of change
            },
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageDropdown(
    languages: List<String>,
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) } // This remember is fine for transient UI state

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedLanguage,
            onValueChange = { /* Read-only */ },
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            textStyle = AppTypography.titleLarge.copy(fontWeight = FontWeight.Medium), // Your typography
            colors = OutlinedTextFieldDefaults.colors( // Your colors
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
            ),
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
                .height(IntrinsicSize.Min) // Your height
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 150.dp) // Your heightIn
        ) {
            languages.forEach { lang ->
                DropdownMenuItem(
                    text = { Text(lang, style = AppTypography.titleLarge.copy(fontWeight = FontWeight.Medium)) }, // Your style
                    onClick = {
                        onLanguageSelected(lang)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslationInputCard(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    TextToSpeechAndCopy: String,
    onSpeakClicked: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(White)
            .border(BorderStroke(1.dp, BorderColor), RoundedCornerShape(12.dp))
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(16.dp)
                .onFocusChanged { focusState -> onFocusChanged(focusState.isFocused) },
            textStyle = AppTypography.bodyLarge.copy(color = Gray800, fontSize = 40.sp), // Your style
            readOnly = true, // As per your original code for this field. If it should be editable, set to false.
            decorationBox = { innerTextField ->
                Box(modifier = Modifier.fillMaxSize()) { // Your decoration
                    if (value.text.isEmpty()) {
                        Text(
                            "Translated Text", // Your placeholder
                            style = AppTypography.bodyLarge.copy(color = Gray500.copy(alpha = 0.6f))
                        )
                    }
                    innerTextField()
                }
            }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    BorderStroke(1.dp, BorderColor),
                    shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { // Your spacing
                IconButton(onClick = {
                    onSpeakClicked(TextToSpeechAndCopy)
                }) {
                    Icon(Icons.Filled.VolumeUp, "Volume Up", tint = Gray500, modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = {
                    clipboardManager.setText(AnnotatedString(TextToSpeechAndCopy))
                }) {
                    Icon(Icons.Filled.ContentCopy, "Copy", tint = Gray500, modifier = Modifier.size(30.dp))
                }
            }
            IconButton(onClick = { /* TODO: Star */ }) {
                Icon(Icons.Filled.StarOutline, "Star", tint = Gray500, modifier = Modifier.size(30.dp))
            }
        }
    }
}
