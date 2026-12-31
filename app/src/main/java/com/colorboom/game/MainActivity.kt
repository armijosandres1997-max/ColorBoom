package com.colorboom.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.random.Random

private val gemColors = listOf(Color(0xFFFF477E), Color(0xFF39C6FF), Color(0xFFFFC542), Color(0xFF9B6BFF), Color(0xFF42D6A4), Color(0xFFFF8748))
private const val SIZE = 7
private const val MAX_LEVEL = 100

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { ColorBoomGame() } }
}

@Composable
fun ColorBoomGame() {
    var board by remember { mutableStateOf(newBoard()) }
    var level by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var moves by remember { mutableIntStateOf(25) }
    var selected by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var completed by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Toca una joya y después una vecina para intercambiarlas.") }
    val target = 300 + (level - 1) * 100
    val progress = (score.toFloat() / target).coerceIn(0f, 1f)

    fun startLevel(newLevel: Int) {
        level = newLevel; score = 0; moves = (25 + (newLevel - 1) / 10).coerceAtMost(35)
        board = newBoard(); selected = null; completed = false; failed = false
        message = "Nivel $newLevel: consigue ${300 + (newLevel - 1) * 100} puntos."
    }

    fun swapCells(firstR: Int, firstC: Int, secondR: Int, secondC: Int) {
        if (completed || failed) return
        val swapped = board.map { it.toMutableList() }.toMutableList()
        val tmp = swapped[firstR][firstC]; swapped[firstR][firstC] = swapped[secondR][secondC]; swapped[secondR][secondC] = tmp
        val next = swapped.map { it.toList() }
        var matches = findMatches(next)
        if (matches.isEmpty()) { message = "Ese cambio no forma un grupo. Prueba otra combinación."; selected = null; return }
        val mutable = next.map { it.toMutableList() }.toMutableList()
        var gained = 0
        while (matches.isNotEmpty()) {
            gained += matches.size * 10
            matches.forEach { (mr, mc) -> mutable[mr][mc] = -1 }
            for (col in 0 until SIZE) {
                val remaining = (0 until SIZE).map { mutable[it][col] }.filter { it >= 0 }
                val fill = List(SIZE - remaining.size) { Random.nextInt(6) }
                val combined = fill + remaining
                for (row in 0 until SIZE) mutable[row][col] = combined[row]
            }
            matches = findMatches(mutable.map { it.toList() })
        }
        board = mutable.map { it.toList() }; score += gained; moves--; selected = null
        if (score >= target) { completed = true; message = "¡Nivel superado! Has conseguido $score puntos." }
        else if (moves <= 0) { failed = true; message = "Se acabaron los movimientos. Inténtalo otra vez." }
        else message = "¡BOOM! +$gained puntos. Te faltan ${(target-score).coerceAtLeast(0)}."
    }

    fun tap(r: Int, c: Int) {
        if (completed || failed) return
        val first = selected
        if (first == null) { selected = r to c; return }
        if (abs(first.first-r) + abs(first.second-c) != 1) { selected = r to c; return }
        swapCells(first.first, first.second, r, c)
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF17113B), Color(0xFF39206C))))) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("COLORBOOM", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("¡Combina joyas y conquista los niveles!", color = Color(0xFFE5D9FF), fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("NIVEL", "$level / $MAX_LEVEL", Modifier.weight(1f))
                StatCard("PUNTOS", "$score", Modifier.weight(1f))
                StatCard("MOVIMIENTOS", "$moves", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("OBJETIVO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("$score / $target", color = Color(0xFFFFD66B), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Spacer(Modifier.height(5.dp))
            Box(Modifier.fillMaxWidth().height(10.dp).background(Color(0xFF21164B), RoundedCornerShape(8.dp))) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Color(0xFFFFC542), RoundedCornerShape(8.dp)))
            }
            Spacer(Modifier.height(14.dp))
            Column(Modifier.fillMaxWidth().background(Color(0xFF21164B), RoundedCornerShape(18.dp)).padding(7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until SIZE) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until SIZE) {
                        val isSelected = selected == (r to c)
                        val gemModifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(if (isSelected) Color.White else Color(0xFF382765), RoundedCornerShape(9.dp))
                            .clickable { tap(r, c) }
                            .pointerInput(r, c) {
                                var dx = 0f
                                var dy = 0f

                                detectDragGestures(
                                    onDragStart = {
                                        dx = 0f
                                        dy = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dx += dragAmount.x
                                        dy += dragAmount.y
                                    },
                                    onDragEnd = {
                                        val threshold = 18f
                                        if (abs(dx) + abs(dy) > threshold) {
                                            val dr = if (abs(dy) > abs(dx)) {
                                                if (dy > 0) 1 else -1
                                            } else 0
                                            val dc = if (dr == 0) {
                                                if (dx > 0) 1 else -1
                                            } else 0
                                            val nr = (r + dr).coerceIn(0, SIZE - 1)
                                            val nc = (c + dc).coerceIn(0, SIZE - 1)

                                            if (nr != r || nc != c) {
                                                swapCells(r, c, nr, nc)
                                            }
                                        }
                                    }
                                )
                            }
                            .padding(3.dp)
                        Box(gemModifier, contentAlignment = Alignment.Center) {
                            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(gemColors[board[r][c]], gemColors[board[r][c]].copy(alpha=.62f))), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                                Text("◆", color = Color.White.copy(alpha=.95f), fontSize = 21.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(message, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            if (completed) Button(onClick = { startLevel(if (level < MAX_LEVEL) level + 1 else 1) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF42D6A4))) {
                Text(if (level < MAX_LEVEL) "SIGUIENTE NIVEL  ▶" else "VOLVER AL NIVEL 1", color = Color(0xFF17213A), fontWeight = FontWeight.Black)
            } else if (failed) Button(onClick = { startLevel(level) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFC542))) {
                Text("REPETIR NIVEL", color = Color(0xFF281744), fontWeight = FontWeight.Bold)
            } else OutlinedButton(onClick = { startLevel(level) }) { Text("REINICIAR NIVEL", color = Color.White, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.weight(1f))
            Text("100 NIVELES · BETA", color = Color(0xFFBEB1E8), fontSize = 11.sp)
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Color(0xFF2A1D59), RoundedCornerShape(12.dp)).padding(vertical = 9.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color(0xFFCFC1F4), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
    }
}

private fun newBoard(): List<List<Int>> = List(SIZE) { List(SIZE) { Random.nextInt(6) } }
private fun findMatches(board: List<List<Int>>): Set<Pair<Int, Int>> {
    val found = mutableSetOf<Pair<Int, Int>>()
    for (r in 0 until SIZE) { var start = 0; while (start < SIZE) {
        var end = start + 1; while (end < SIZE && board[r][end] == board[r][start]) end++
        if (board[r][start] >= 0 && end-start >= 3) for (c in start until end) found += r to c
        start = end
    } }
    for (c in 0 until SIZE) { var start = 0; while (start < SIZE) {
        var end = start + 1; while (end < SIZE && board[end][c] == board[start][c]) end++
        if (board[start][c] >= 0 && end-start >= 3) for (r in start until end) found += r to c
        start = end
    } }
    return found
}
