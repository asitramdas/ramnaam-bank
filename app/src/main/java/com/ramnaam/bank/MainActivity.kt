package com.ramnaam.bank

import android.content.Context
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Saffron = Color(0xFFE65100)
private val Cream = Color(0xFFFFF8E7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ledger = Ledger(applicationContext)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Saffron, background = Cream)) {
                App(ledger)
            }
        }
    }
}

@Composable
fun App(ledger: Ledger) {
    var tab by remember { mutableIntStateOf(0) }
    var entries by remember { mutableStateOf(ledger.entries()) }
    val context = LocalContext.current
    var deposits by remember { mutableIntStateOf(0) }
    var canUndo by remember { mutableStateOf(false) }
    val deposit = {
        ledger.deposit()
        entries = ledger.entries()
        deposits++
        canUndo = true
        val count = entries[java.time.LocalDate.now()] ?: 0
        if (count % 108 == 0) vibrateMala(context)
    }
    // The undo button stays for a few seconds after the last deposit
    LaunchedEffect(deposits) {
        delay(5000)
        canUndo = false
    }
    val today = entries[java.time.LocalDate.now()] ?: 0
    val total = entries.values.sum()

    Scaffold(
        bottomBar = {
            NavigationBar {
                listOf("✍️" to "लिखें", "📿" to "जाप", "📒" to "पासबुक").forEachIndexed { i, (icon, label) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Text(icon) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("कुल जमा: $total", fontSize = 28.sp, color = Saffron)
            Text("आज: $today / ${ledger.dailyGoal}   •   लगातार ${streak(entries)} दिन")
            LinearProgressIndicator(
                progress = { (today.toFloat() / ledger.dailyGoal).coerceAtMost(1f) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
            )
            // Fixed height, so the screen below does not jump
            Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                if (canUndo) {
                    Text("+1 जमा ✓", color = Saffron, fontSize = 20.sp)
                    TextButton(onClick = {
                        ledger.undo()
                        entries = ledger.entries()
                        canUndo = false
                    }) { Text("वापस लें") }
                }
            }
            when (tab) {
                0 -> WriteScreen(deposit)
                1 -> JaapScreen(today, deposit)
                else -> PassbookScreen(ledger, entries, total)
            }
        }
    }
}

/** Two long buzzes when a mala of 108 is complete. */
private fun vibrateMala(context: Context) {
    context.getSystemService(Vibrator::class.java)
        .vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400), -1))
}

/** Finger writing. It checks that enough was drawn; it does not read the letters. */
@Composable
fun WriteScreen(onDeposit: () -> Unit) {
    var strokes by remember { mutableStateOf(listOf<List<Offset>>()) }
    var inkLength by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableFloatStateOf(1f) }
    var drawing by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val deposit by rememberUpdatedState(onDeposit)

    // Deposit automatically once the finger has been off the pad for a moment
    LaunchedEffect(drawing, strokes.size) {
        if (!drawing && strokes.size >= 2 && inkLength > width * 0.8f) {
            delay(1000)
            deposit()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            strokes = emptyList()
            inkLength = 0f
        }
    }

    Text("नीचे \"राम\" लिखें और रुकें, अपने आप जमा होगा")
    Spacer(Modifier.height(8.dp))
    Box(
        Modifier.fillMaxWidth().height(240.dp).background(Color.White),
        contentAlignment = Alignment.Center
    ) {
    // Faint guide to trace over
    Text("राम", fontSize = 120.sp, color = Saffron.copy(alpha = 0.15f))
    Canvas(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(Unit) {
                width = size.width.toFloat()
                detectDragGestures(
                    onDragStart = { drawing = true; strokes = strokes + listOf(listOf(it)) },
                    onDragEnd = { drawing = false },
                    onDragCancel = { drawing = false },
                    onDrag = { change, drag ->
                        change.consume()
                        strokes = strokes.dropLast(1) + listOf(strokes.last() + change.position)
                        inkLength += drag.getDistance()
                    }
                )
            }
    ) {
        strokes.forEach { points ->
            val path = Path()
            path.moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { path.lineTo(it.x, it.y) }
            drawPath(path, Saffron, style = Stroke(14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
    }
    Spacer(Modifier.height(12.dp))
    OutlinedButton(onClick = { strokes = emptyList(); inkLength = 0f }) { Text("मिटाएँ") }
}

@Composable
fun JaapScreen(today: Int, onDeposit: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Text("माला: ${today / 108}   •   मनका: ${today % 108} / 108")
    Spacer(Modifier.height(32.dp))
    Box(
        Modifier
            .size(240.dp)
            .clip(CircleShape)
            .background(Saffron)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDeposit()
            },
        contentAlignment = Alignment.Center
    ) {
        Text("राम", fontSize = 72.sp, color = Color.White)
    }
}

@Composable
fun PassbookScreen(ledger: Ledger, entries: Map<java.time.LocalDate, Int>, total: Int) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(ledger.name) }
    var goal by remember { mutableStateOf(ledger.dailyGoal.toString()) }

    OutlinedTextField(
        value = name,
        onValueChange = { name = it; ledger.name = it },
        label = { Text("आपका नाम") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = goal,
        onValueChange = { text ->
            goal = text.filter { it.isDigit() }.take(6)
            goal.toIntOrNull()?.takeIf { it > 0 }?.let { ledger.dailyGoal = it }
        },
        label = { Text("दैनिक लक्ष्य") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    // Passbook rows with a running balance, newest first
    var balance = 0
    val rows = entries.toSortedMap().map { (date, count) ->
        balance += count
        Triple(date, count, balance)
    }.reversed()
    val reached = MILESTONES.lastOrNull { total >= it }

    if (reached != null) {
        Button(
            enabled = name.isNotBlank(),
            onClick = { shareCertificate(context, name.trim(), reached) },
            modifier = Modifier.padding(top = 8.dp)
        ) { Text("$reached का प्रमाण पत्र") }
    } else {
        Text("पहला प्रमाण पत्र ${MILESTONES.first()} पर मिलेगा", Modifier.padding(top = 8.dp))
    }

    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("तारीख")
        Text("जमा")
        Text("शेष")
    }
    HorizontalDivider()
    LazyColumn(Modifier.fillMaxWidth()) {
        items(rows) { (date, count, running) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(date.toString())
                Text("+$count")
                Text("$running")
            }
        }
    }
}
