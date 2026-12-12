package fr.habitudes.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Ink = Color(0xFF18263A)
private val Muted = Color(0xFF6D7B8C)
private val Blue = Color(0xFF3569D4)
private val Canvas = Color(0xFFF3F6FB)
private val Mint = Color(0xFFE7F7F1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Blue, background = Canvas)) {
                HabitsScreen()
            }
        }
    }
}

@Composable
private fun HabitsScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val habits = remember { mutableStateListOf<Habit>().apply { addAll(HabitStore.load(context)) } }
    var showAddDialog by remember { mutableStateOf(false) }
    var remindersOn by remember { mutableStateOf(HabitStore.remindersEnabled(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            remindersOn = true
            HabitStore.setRemindersEnabled(context, true)
            ReminderScheduler.schedule(context)
        } else {
            Toast.makeText(context, "Autorise les notifications pour activer le rappel.", Toast.LENGTH_SHORT).show()
        }
    }

    val today = LocalDate.now()
    val todayKey = today.toString()
    val doneToday = habits.count { todayKey in it.completedDates }
    val dateLabel = today.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH))
        .replaceFirstChar { it.titlecase(Locale.FRENCH) }

    Scaffold(
        containerColor = Canvas,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = Blue,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Ajouter une habitude")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp, end = 20.dp, top = 20.dp, bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(dateLabel, color = Muted, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text("Mes habitudes", color = Ink, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                }
            }
            item {
                ProgressCard(done = doneToday, total = habits.size)
            }
            item {
                ReminderCard(
                    enabled = remindersOn,
                    onToggle = { enabled ->
                        if (!enabled) {
                            remindersOn = false
                            HabitStore.setRemindersEnabled(context, false)
                            ReminderScheduler.cancel(context)
                        } else if (Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            remindersOn = true
                            HabitStore.setRemindersEnabled(context, true)
                            ReminderScheduler.schedule(context)
                        }
                    }
                )
            }
            item {
                Text("Aujourd’hui", color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            if (habits.isEmpty()) {
                item { EmptyHabitsCard(onAdd = { showAddDialog = true }) }
            } else {
                items(habits, key = { it.id }) { habit ->
                    HabitCard(
                        habit = habit,
                        done = todayKey in habit.completedDates,
                        onToggle = {
                            val index = habits.indexOfFirst { it.id == habit.id }
                            if (index >= 0) {
                                val current = habits[index]
                                val updatedDates = current.completedDates.toMutableSet().apply {
                                    if (todayKey in this) remove(todayKey) else add(todayKey)
                                }
                                habits[index] = current.copy(completedDates = updatedDates)
                                HabitStore.save(context, habits)
                            }
                        }
                    )
                }
            }
            item {
                WeeklyCard(habits = habits, today = today)
            }
        }
    }

    if (showAddDialog) {
        AddHabitDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, emoji ->
                habits.add(Habit(System.currentTimeMillis(), name, emoji))
                HabitStore.save(context, habits)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun ProgressCard(done: Int, total: Int) {
    val progress = if (total == 0) 0 else done * 100 / total
    Card(
        colors = CardDefaults.cardColors(containerColor = Blue),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Ton rythme du jour", color = Color.White.copy(alpha = 0.78f))
                Spacer(Modifier.height(8.dp))
                Text("$done sur $total terminée${if (done == 1) "" else "s"}", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(if (total > 0 && done == total) "Bravo, belle régularité !" else "Chaque petit pas compte.", color = Color.White.copy(alpha = 0.86f))
            }
            Box(
                modifier = Modifier.size(72.dp).background(Color.White.copy(alpha = 0.17f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("$progress%", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ReminderCard(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(42.dp).background(if (enabled) Mint else Canvas, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (enabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                    contentDescription = null,
                    tint = if (enabled) Color(0xFF23876A) else Muted
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Rappel quotidien", color = Ink, fontWeight = FontWeight.SemiBold)
                Text("Chaque jour à 20 h", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedTrackColor = Blue)
            )
        }
    }
}

@Composable
private fun HabitCard(habit: Habit, done: Boolean, onToggle: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(Canvas, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(habit.emoji, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(habit.name, color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                val streak = habit.currentStreak()
                Text(if (streak > 0) "🔥 $streak jour${if (streak == 1) "" else "s"} de suite" else "Commence ta série aujourd’hui", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Checkbox(
                checked = done,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = Blue, uncheckedColor = Color(0xFFABB7C6))
            )
        }
    }
}

@Composable
private fun WeeklyCard(habits: List<Habit>, today: LocalDate) {
    val weekDates = (0..6).map { today.minusDays((6 - it).toLong()).toString() }
    val total = habits.sumOf { habit -> weekDates.count { it in habit.completedDates } }
    val bestStreak = habits.maxOfOrNull { it.currentStreak(today) } ?: 0
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Text("Cette semaine", color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                weekDates.forEach { date ->
                    val count = habits.count { date in it.completedDates }
                    val active = count > 0
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier.size(32.dp).background(if (active) Blue else Canvas, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                        Spacer(Modifier.height(5.dp))
                        val weekday = LocalDate.parse(date)
                            .format(DateTimeFormatter.ofPattern("EEEEE", Locale.FRENCH))
                            .replaceFirstChar { it.titlecase(Locale.FRENCH) }
                        Text(weekday, color = Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("$total habitude${if (total == 1) "" else "s"} cochée${if (total == 1) "" else "s"} · série actuelle : $bestStreak j", color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EmptyHabitsCard(onAdd: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Pas encore d’habitude", color = Ink, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(5.dp))
            Text("Ajoute-en une pour commencer.", color = Muted)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
                Text("Ajouter")
            }
        }
    }
}

@Composable
private fun AddHabitDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("✨") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle habitude", color = Ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom de l’habitude") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it.take(2) },
                    label = { Text("Emoji") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onAdd(name.trim(), emoji.ifBlank { "✨" }) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) { Text("Ajouter") }
        },
        dismissButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = Muted)) {
                Text("Annuler")
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(28.dp)
    )
}
