package com.colorboom.game

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

private const val N = 7
private val gems = listOf(
    Color(0xFFFF477E), Color(0xFF39C6FF),
    Color(0xFFFFC542), Color(0xFF9B6BFF),
    Color(0xFF42D6A4), Color(0xFFFF8748)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ColorBoom() }
    }
}

@Composable
fun ColorBoom() {
    var board by remember { mutableStateOf(makeBoard()) }
    var level by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var moves by remember { mutableIntStateOf(25) }
    var selected by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var sound by remember { mutableStateOf(true) }
    var won by remember { mutableStateOf(false) }
    var lost by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("¡Combina 3 o más joyas!") }

    val target = 300 + (level - 1) * 100
    val progress = (score.toFloat() / target).coerceIn(0f, 1f)
    val haptic = LocalHapticFeedback.current
    val audio = remember { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }

    DisposableEffect(Unit) {
        onDispose { audio.release() }
    }

    fun play(type: Int, duration: Int = 150) {
        if (sound) audio.startTone(type, duration)
    }

    fun restart(nextLevel: Int = level) {
        level = nextLevel
        score = 0
        moves = 25 + (nextLevel - 1) / 10
        board = makeBoard()
        selected = null
        won = false
        lost = false
        message = "¡Nivel $nextLevel! Objetivo: ${300 + (nextLevel - 1) * 100}"
        play(ToneGenerator.TONE_PROP_BEEP)
    }

    fun tap(r: Int, c: Int) {
        if (won || lost) return

        val first = selected
        if (first == null) {
            selected = r to c
            play(ToneGenerator.TONE_PROP_BEEP, 60)
            return
        }

        if (kotlin.math.abs(first.first - r) + kotlin.math.abs(first.second - c) != 1) {
            selected = r to c
            return
        }

        val temp = board.map { it.toMutableList() }.toMutableList()
        val value = temp[first.first][first.second]
        temp[first.first][first.second] = temp[r][c]
        temp[r][c] = value

        var matches = findMatches(temp)
        if (matches.isEmpty()) {
            selected = null
            message = "¡Ese movimiento no combina!"
            play(ToneGenerator.TONE_PROP_NACK)
            return
        }

        var combo = 0
        var gained = 0
        var biggest = 0

        while (matches.isNotEmpty()) {
            combo++
            biggest = maxOf(biggest, matches.size)

            val multiplier = when {
                matches.size >= 5 -> 3
                matches.size >= 4 -> 2
                else -> 1
            }

            gained += matches.size * 10 * multiplier

            matches.forEach { (mr, mc) ->
                temp[mr][mc] = -1
            }

            for (col in 0 until N) {
                val remaining = (0 until N)
                    .map { temp[it][col] }
                    .filter { it >= 0 }

                val fill = List(N - remaining.size) {
                    Random.nextInt(6)
                }

                val result = fill + remaining
                for (row in 0 until N) {
                    temp[row][col] = result[row]
                }
            }

            matches = findMatches(temp)
        }

        board = temp.map { it.toList() }
        score += gained
        moves--
        selected = null

        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        if (score >= target) {
            won = true
            message = "🏆 ¡NIVEL SUPERADO!"
            play(ToneGenerator.TONE_PROP_ACK, 450)
        } else if (moves <= 0) {
            lost = true
            message = "¡Se acabaron los movimientos!"
            play(ToneGenerator.TONE_PROP_NACK, 350)
        } else {
            message = when {
                biggest >= 5 -> "💥 ¡MEGA COMBO x3! +$gained"
                biggest >= 4 -> "🔥 ¡COMBO x2! +$gained"
                combo > 1 -> "✨ ¡CASCADA x$combo! +$gained"
                else -> "💎 ¡BOOM! +$gained puntos"
            }

            play(
                if (biggest >= 4 || combo > 1) {
                    ToneGenerator.TONE_PROP_ACK
                } else {
                    ToneGenerator.TONE_PROP_BEEP
                },
                200
            )
        }
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color(0xFF17113B), Color(0xFF39206C))
            )
        )
    ) {
        Column(
            Modifier.fillMaxSize().padding(15.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "COLORBOOM",
                        color = Color.White,
                        fontSize = 29.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "¡El desafío de las joyas!",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }

                Button(onClick = {
                    sound = !sound
                    if (sound) play(ToneGenerator.TONE_PROP_ACK)
                }) {
                    Text(if (sound) "🔊 SONIDO" else "🔇 MUDO")
                }
            }

            Spacer(Modifier.height(15.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Stat("NIVEL", "$level", Modifier.weight(1f))
                Stat("PUNTOS", "$score", Modifier.weight(1f))
                Stat("MOVIMIENTOS", "$moves", Modifier.weight(1f))
            }

            Spacer(Modifier.height(15.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("OBJETIVO", color = Color.White)
                Text("$score / $target", color = Color(0xFFFFC542))
            }

            Spacer(Modifier.height(6.dp))

            Box(
                Modifier.fillMaxWidth().height(10.dp)
                    .background(Color.DarkGray, RoundedCornerShape(8.dp))
            ) {
                Box(
                    Modifier.fillMaxWidth(progress).fillMaxHeight()
                        .background(Color(0xFFFFC542), RoundedCornerShape(8.dp))
                )
            }

            Spacer(Modifier.height(18.dp))

            Column(
                Modifier.fillMaxWidth()
                    .background(Color(0xFF21164B), RoundedCornerShape(16.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(N) { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(N) { c ->
                            val active = selected == (r to c)
                            val scale by animateFloatAsState(
                                if (active) 1.12f else 1f,
                                label = "gem"
                            )

                            Box(
                                Modifier.weight(1f).aspectRatio(1f)
                                    .graphicsLayer(
                                        scaleX = scale,
                                        scaleY = scale
                                    )
                                    .background(
                                        if (active) Color.White
                                        else Color(0xFF382765),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { tap(r, c) }
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    Modifier.fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    gems[board[r][c]],
                                                    gems[board[r][c]].copy(alpha = 0.6f)
                                                )
                                            ),
                                            RoundedCornerShape(7.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "◆",
                                        color = Color.White,
                                        fontSize = 20.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                message,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            Spacer(Modifier.height(12.dp))

            if (won) {
                Button(onClick = {
                    restart(if (level < 100) level + 1 else 1)
                }) {
                    Text(if (level < 100) "SIGUIENTE NIVEL ▶" else "VOLVER A EMPEZAR")
                }
            } else if (lost) {
                Button(onClick = { restart() }) {
                    Text("REPETIR NIVEL")
                }
            } else {
                OutlinedButton(onClick = { restart() }) {
                    Text("REINICIAR", color = Color.White)
                }
            }

            Spacer(Modifier.weight(1f))

            Text(
                "💎 100 NIVELES · COLORBOOM 2.0",
                color = Color.LightGray,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun Stat(label: String, value: String, modifier: Modifier) {
    Column(
        modifier.background(Color(0xFF2A1D59), RoundedCornerShape(12.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = Color.LightGray, fontSize = 9.sp)
        Text(
            value,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

fun makeBoard(): List<List<Int>> =
    List(N) { List(N) { Random.nextInt(6) } }

fun findMatches(board: List<List<Int>>): Set<Pair<Int, Int>> {
    val result = mutableSetOf<Pair<Int, Int>>()

    for (r in 0 until N) {
        for (c in 0 until N - 2) {
            val v = board[r][c]
            if (v >= 0 && board[r][c + 1] == v &&
                board[r][c + 2] == v
            ) {
                var end = c
                while (end < N && board[r][end] == v) {
                    result.add(r to end)
                    end++
                }
            }
        }
    }

    for (c in 0 until N) {
        for (r in 0 until N - 2) {
            val v = board[r][c]
            if (v >= 0 && board[r + 1][c] == v &&
                board[r + 2][c] == v
            ) {
                var end = r
                while (end < N && board[end][c] == v) {
                    result.add(end to c)
                    end++
                }
            }
        }
    }

    return result
}
