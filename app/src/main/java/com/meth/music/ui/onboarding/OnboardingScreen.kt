package com.meth.music.ui.onboarding

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meth.music.R
import com.meth.music.data.listentogether.ListenTogether
import com.meth.music.data.model.Provider
import com.meth.music.data.settings.AppSettings
import com.meth.music.data.stats.Backup
import com.meth.music.extension.ExtensionHost
import com.meth.music.ui.components.SourceMark
import com.meth.music.ui.components.languageDisplayNameRes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private const val PAGE_START = 0
private const val PAGE_NAME = 4
private const val PAGE_MUSIC = 5
private const val PAGE_EXTENSION = 6
private const val NAME_LIMIT = 20

private val Sub = Color.White.copy(alpha = 0.64f)
private val Green = Color(0xFF34C759)

@Composable
fun OnboardingScreen(
    signedIn: Boolean,
    /** The YouTube account's name, offered when no name was saved before. */
    accountName: String?,
    /** Opens the Google sign-in over this screen. */
    onSignIn: () -> Unit,
    /** Opens the added extension's own sign-in (Spotify's) over this screen. */
    onExtensionSignIn: () -> Unit,
    /** Opens the app's language picker over this screen. */
    onPickLanguage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var savedPage by rememberSaveable { mutableIntStateOf(PAGE_START) }
    val page = if (savedPage in 1..3) PAGE_NAME else savedPage.coerceIn(PAGE_START, PAGE_EXTENSION)
    var name by rememberSaveable {
        mutableStateOf(ListenTogether.nickname().ifBlank { accountName.orEmpty() }.take(NAME_LIMIT))
    }
    var lastMove by remember { mutableLongStateOf(0L) }
    val view = LocalView.current
    val focusManager = LocalFocusManager.current

    fun go(target: Int) {
        val now = System.currentTimeMillis()
        if (now - lastMove < 450) return
        lastMove = now
        focusManager.clearFocus()
        if (page == PAGE_NAME && target > page && name.isNotBlank()) ListenTogether.setNickname(name.trim())
        savedPage = target
    }
    fun next() {
        view.welcomeTick()
        when (page) {
            PAGE_START -> go(PAGE_NAME)
            PAGE_EXTENSION -> AppSettings.setOnboardingComplete()
            else -> go(page + 1)
        }
    }

    BackHandler(enabled = page > PAGE_START) {
        go(if (page == PAGE_NAME) PAGE_START else page - 1)
    }

    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF253849), Color(0xFF16152A), Color(0xFF07080D))),
            )
            // Swallows the touches the pages don't take, and a tap on the backdrop puts the
            // keyboard away.
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
    ) {
        val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
        if (page == PAGE_START) {
            Image(
                painter = painterResource(R.drawable.meth_welcome_poster),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (!reduceMotion) {
                val video = rememberWelcomeVideo(R.raw.meth_welcome_bg)
                VideoCover(video, aspect = 9f / 16f, modifier = Modifier.fillMaxSize())
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
        }

        AnimatedContent(
            targetState = page,
            transitionSpec = { fadeIn(tween(if (reduceMotion) 0 else 220, easing = WelcomeSmooth)) togetherWith fadeOut(tween(if (reduceMotion) 0 else 220, easing = WelcomeSmooth)) },
            label = "welcomePage",
            modifier = Modifier.fillMaxSize(),
        ) { shown ->
            when (shown) {
                PAGE_START -> StartPage(
                    onStart = ::next,
                    onPickLanguage = {
                        view.welcomeTick()
                        onPickLanguage()
                    },
                    onRestored = AppSettings::setOnboardingComplete,
                )
                PAGE_NAME -> NamePage(name, { name = it.take(NAME_LIMIT) }, ::next)
                PAGE_MUSIC -> MusicPage(signedIn, onSignIn, ::next)
                else -> ExtensionPage(onExtensionSignIn, ::next)
            }
        }

    }
}

/** A page's column: under the bars, 24 dp from the sides, kept narrow on a tablet. */
@Composable
private fun WelcomeColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().systemBarsPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(start = 24.dp, end = 24.dp, top = 60.dp, bottom = 34.dp),
            content = content,
        )
    }
}

@Composable
private fun riseValue(step: Int, start: Long): Float {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(start + step * 35L)
        progress.animateTo(1f, tween(300, easing = WelcomeSmooth))
    }
    return progress.value
}

/** The mock's `.in` rise: each part fades up 16 dp, one after another (step × 80 ms). */
@Composable
private fun Modifier.risen(step: Int, start: Long = 0L): Modifier {
    val progress = riseValue(step, start)
    val density = LocalDensity.current
    return graphicsLayer {
        alpha = progress
        translationY = with(density) { 16.dp.toPx() } * (1f - progress)
    }
}

@Composable
private fun Heading(text: String, modifier: Modifier = Modifier, size: Int = 32, align: TextAlign = TextAlign.Start) {
    Text(
        text,
        style = TextStyle(
            fontSize = size.sp,
            lineHeight = (size * 1.08f).sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
            color = Color.White,
            textAlign = align,
        ),
        modifier = modifier,
    )
}

@Composable
private fun Lede(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = TextStyle(fontSize = 16.sp, lineHeight = 22.4.sp, color = Sub),
        modifier = modifier.padding(top = 10.dp),
    )
}

/** The mock's white pill: 54 dp, black type, shrinks a little while pressed. */
@Composable
private fun WhiteButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(stiffness = 900f), label = "pillScale")
    Row(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Color.White)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun ButtonText(text: String) {
    Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.Black, maxLines = 1)
}

@Composable
private fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.White.copy(alpha = 0.7f),
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(14.dp),
    )
}

@Composable
private fun Spinner() {
    CircularProgressIndicator(
        color = Color.Black,
        trackColor = Color.Black.copy(alpha = 0.2f),
        strokeWidth = 2.5.dp,
        modifier = Modifier.size(18.dp),
    )
}

@Composable
private fun SignedInLabel() {
    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Green, modifier = Modifier.size(20.dp))
    ButtonText(stringResource(R.string.meth_welcome_signed_in))
}

/** The dark fade at the foot of a page over clear video, so the buttons read. */
@Composable
private fun BoxScope.FootFade(fraction: Float) {
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .fillMaxHeight(fraction)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)))),
    )
}

// ---- 1. Start ----

@Composable
private fun StartPage(
    onStart: () -> Unit,
    onPickLanguage: () -> Unit,
    onRestored: () -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var restoring by remember { mutableStateOf(false) }
    var restoreError by remember { mutableStateOf<String?>(null) }
    val failed = stringResource(R.string.meth_welcome_backup_failed)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        restoring = true
        scope.launch {
            Backup.importFrom(context, uri)
                .onSuccess {
                    view.welcomeTick(success = true)
                    onRestored()
                }
                .onFailure { restoreError = failed.format(it.message.orEmpty()) }
            restoring = false
        }
    }
    val language = AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag() ?: Locale.getDefault().toLanguageTag()

    Box(Modifier.fillMaxSize()) {
        FootFade(0.46f)
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    LogoMark(Modifier.size(144.dp))
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "BODHI MUSIC",
                        style = TextStyle(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.2.sp,
                            color = Color.White,
                        ),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Made With Heart in India",
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.6.sp,
                            color = Color(0xFFE5C158).copy(alpha = 0.92f),
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Dhamma Edition",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.4.sp,
                            color = Color.White.copy(alpha = 0.56f),
                        ),
                    )
                }
            }
            Column(
                Modifier
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier
                        .padding(bottom = 6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        .clickable(onClick = onPickLanguage)
                        .padding(horizontal = 15.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(Icons.Rounded.Language, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(stringResource(languageDisplayNameRes(language)), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
                WhiteButton(onClick = onStart) { ButtonText(stringResource(R.string.meth_welcome_get_started)) }
                if (restoring) {
                    Box(Modifier.padding(14.dp)) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    }
                } else {
                    QuietButton(stringResource(R.string.meth_welcome_backup), onClick = {
                        view.welcomeTick()
                        restoreError = null
                        picker.launch(arrayOf("application/json", "*/*"))
                    })
                }
                restoreError?.let {
                    Text(it, fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun NamePage(name: String, onNameChange: (String) -> Unit, onNext: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val border by animateFloatAsState(if (focused) 0.55f else 0.16f, tween(300), label = "nameBorder")
    val shown = name.trim()
    WelcomeColumn {
        Heading(stringResource(R.string.meth_welcome_name_title), Modifier.risen(0))
        Lede(stringResource(R.string.meth_welcome_name_body), Modifier.risen(1))
        Box(
            Modifier
                .padding(top = 28.dp)
                .risen(2)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.1f))
                .border(1.dp, Color.White.copy(alpha = border), RoundedCornerShape(22.dp))
                .padding(horizontal = 12.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            val style = TextStyle(
                fontSize = 38.sp,
                lineHeight = 45.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            if (name.isEmpty()) {
                Text(stringResource(R.string.meth_welcome_name_hint), style = style.copy(color = Color.White.copy(alpha = 0.3f)), maxLines = 1)
            }
            BasicTextField(
                value = name,
                onValueChange = onNameChange,
                singleLine = true,
                textStyle = style,
                cursorBrush = SolidColor(Color.White),
                interactionSource = interaction,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(onNext = { onNext() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(
            Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 16.dp)
                .risen(3)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.3f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                .padding(start = 7.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Text(
                    (shown.firstOrNull()?.toString() ?: "?").uppercase(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.Black,
                )
            }
            Text(greeting(shown), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
        }
        Spacer(Modifier.weight(1f).height(8.dp))
        WhiteButton(onClick = onNext, modifier = Modifier.risen(4)) {
            ButtonText(stringResource(R.string.meth_welcome_continue))
        }
    }
}

@Composable
private fun greeting(name: String): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> if (name.isEmpty()) stringResource(R.string.meth_welcome_morning) else stringResource(R.string.meth_welcome_morning_name, name)
        hour < 17 -> if (name.isEmpty()) stringResource(R.string.meth_welcome_afternoon) else stringResource(R.string.meth_welcome_afternoon_name, name)
        else -> if (name.isEmpty()) stringResource(R.string.meth_welcome_evening) else stringResource(R.string.meth_welcome_evening_name, name)
    }
}

// ---- 6. YouTube Music ----

@Composable
private fun MusicPage(signedIn: Boolean, onSignIn: () -> Unit, onNext: () -> Unit) {
    val view = LocalView.current
    var opening by remember { mutableStateOf(false) }
    // Signed in while on this page: a firm tick, "Signed in", then on to the next step.
    var wasSignedIn by remember { mutableStateOf(signedIn) }
    LaunchedEffect(signedIn) {
        if (signedIn && !wasSignedIn) {
            wasSignedIn = true
            view.welcomeTick(success = true)
            delay(900)
            onNext()
        }
    }
    LaunchedEffect(opening) {
        if (opening) {
            // The sign-in page covers this one; the spinner is only the tap's answer.
            delay(1_300)
            opening = false
        }
    }
    Box(Modifier.fillMaxSize()) {
        FootFade(0.6f)
        WelcomeColumn {
            Spacer(Modifier.weight(1f))
            Heading(stringResource(R.string.meth_welcome_music_title), Modifier.risen(0), size = 36)
            Lede(stringResource(R.string.meth_welcome_music_body), Modifier.risen(1))
            Spacer(Modifier.height(22.dp))
            WhiteButton(
                modifier = Modifier.risen(2),
                onClick = {
                    when {
                        signedIn -> onNext()
                        !opening -> {
                            view.welcomeTick()
                            opening = true
                            onSignIn()
                        }
                    }
                },
            ) {
                when {
                    signedIn -> SignedInLabel()
                    opening -> Spinner()
                    else -> {
                        SourceMark(Provider.YOUTUBE_MUSIC, size = 22.dp)
                        ButtonText(stringResource(R.string.meth_welcome_youtube))
                    }
                }
            }
            QuietButton(stringResource(R.string.meth_welcome_not_now), onClick = onNext, modifier = Modifier.risen(3))
        }
    }
}

// ---- 7. Extension ----

@Composable
private fun ExtensionPage(onExtensionSignIn: () -> Unit, onNext: () -> Unit) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val extensions by ExtensionHost.extensions.collectAsStateWithLifecycle()
    val extension = extensions.firstOrNull()
    val connected = extension?.connected == true
    var adding by remember { mutableStateOf(false) }
    var signingIn by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val token by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    // A sign-in made over this page: ask the extension again so "connected" catches up.
    LaunchedEffect(token) { ExtensionHost.refreshStatus() }

    var wasConnected by remember { mutableStateOf(connected) }
    LaunchedEffect(connected) {
        if (connected && !wasConnected) {
            wasConnected = true
            view.welcomeTick(success = true)
            delay(900)
            onNext()
        }
    }
    LaunchedEffect(signingIn) {
        if (signingIn) {
            delay(1_300)
            signingIn = false
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        adding = true
        error = null
        scope.launch {
            ExtensionHost.add(uri)
                .onSuccess { view.welcomeTick(success = true) }
                .onFailure { error = it.message }
            adding = false
        }
    }
    val name = extension?.name.orEmpty()
    WelcomeColumn {
        Heading(
            if (extension != null) stringResource(R.string.meth_welcome_ext_in, name) else stringResource(R.string.meth_welcome_ext_title),
            Modifier.risen(0),
        )
        Lede(
            if (extension != null) stringResource(R.string.meth_welcome_ext_sign_in_body, name) else stringResource(R.string.meth_welcome_ext_body),
            Modifier.risen(1),
        )
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .risen(2),
            horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogoMark(Modifier.size(width = 96.dp, height = 82.dp))
            HopDots(syncing = adding, linked = extension != null)
            Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                val linked = extension != null
                val puzzle by animateFloatAsState(if (linked) 0f else 1f, tween(500, easing = WelcomeSpring), label = "puzzle")
                val logo by animateFloatAsState(if (linked) 1f else 0f, tween(600, easing = WelcomeSpring), label = "extLogo")
                Icon(
                    Icons.Rounded.Extension,
                    null,
                    tint = Color.White.copy(alpha = 0.4f),
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            alpha = puzzle.coerceIn(0f, 1f)
                            scaleX = 0.4f + 0.6f * puzzle
                            scaleY = 0.4f + 0.6f * puzzle
                        },
                )
                if (linked) {
                    SourceMark(
                        Provider.EXTENSION,
                        sourceName = name,
                        size = 84.dp,
                        modifier = Modifier.graphicsLayer {
                            alpha = logo.coerceIn(0f, 1f)
                            scaleX = 0.4f + 0.6f * logo
                            scaleY = 0.4f + 0.6f * logo
                        },
                    )
                }
            }
        }
        Row(
            Modifier
                .padding(top = 14.dp, bottom = 16.dp)
                .risen(3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.VerifiedUser, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(15.dp))
            Text(error ?: stringResource(R.string.meth_welcome_ext_remove), fontSize = 13.sp, color = Color.White.copy(alpha = 0.55f))
        }
        if (extension == null) {
            WhiteButton(
                modifier = Modifier.risen(4),
                onClick = {
                    if (adding) return@WhiteButton
                    view.welcomeTick()
                    picker.launch(arrayOf("*/*"))
                },
            ) {
                if (adding) Spinner() else ButtonText(stringResource(R.string.meth_welcome_ext_add))
            }
        } else {
            // Comes in with a small pop, as the mock's Spotify button does.
            val pop = remember { Animatable(0.88f) }
            LaunchedEffect(Unit) { pop.animateTo(1f, tween(500, easing = WelcomeSpring)) }
            WhiteButton(
                modifier = Modifier.graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    alpha = ((pop.value - 0.88f) / 0.12f).coerceIn(0f, 1f)
                },
                onClick = {
                    when {
                        connected -> onNext()
                        !signingIn -> {
                            view.welcomeTick()
                            signingIn = true
                            onExtensionSignIn()
                        }
                    }
                },
            ) {
                when {
                    connected -> SignedInLabel()
                    signingIn -> Spinner()
                    else -> {
                        SourceMark(Provider.EXTENSION, sourceName = name, size = 22.dp)
                        ButtonText(stringResource(R.string.meth_welcome_ext_continue, name))
                    }
                }
            }
        }
        QuietButton(
            stringResource(if (extension == null) R.string.meth_welcome_later else R.string.meth_welcome_not_now),
            onClick = onNext,
            modifier = Modifier.risen(5),
        )
    }
}

/** Three dots between the two logos: they hop while the file is added, and turn white once it is. */
@Composable
private fun HopDots(syncing: Boolean, linked: Boolean) {
    val hop = rememberInfiniteTransition(label = "hop")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { index ->
            val lift by hop.animateFloat(
                0f, 0f,
                infiniteRepeatable(
                    keyframes {
                        durationMillis = 1000
                        0f at 0
                        1f at 500
                        0f at 1000
                    },
                    RepeatMode.Restart,
                    StartOffset(index * 150),
                ),
                label = "dot$index",
            )
            val up = if (syncing) lift else 0f
            Box(
                Modifier
                    .size(6.dp)
                    .graphicsLayer { translationY = -5.dp.toPx() * up }
                    .clip(CircleShape)
                    .background(
                        when {
                            linked -> Color.White
                            else -> Color.White.copy(alpha = 0.35f + 0.65f * up)
                        },
                    ),
            )
        }
    }
}
