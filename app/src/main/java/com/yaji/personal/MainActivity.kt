package com.yaji.personal

import android.os.Bundle
import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "yaji_memory")
private val LEDGER_KEY = stringPreferencesKey("ledger")
private val TASKS_KEY = stringPreferencesKey("tasks")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { YajiApp(this) }
    }
}

data class Entry(val person: String, val amount: Int, val note: String, val paid: Boolean = false)
data class TaskItem(val title: String, val done: Boolean = false)

@Composable
fun YajiApp(context: Context) {
    val scope = rememberCoroutineScope()
    val prefs by context.dataStore.data.collectAsState(initial = null)
    var page by remember { mutableStateOf("home") }
    var ledger by remember { mutableStateOf(listOf<Entry>()) }
    var tasks by remember { mutableStateOf(listOf<TaskItem>()) }
    var showAddLedger by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }

    LaunchedEffect(prefs) {
        prefs?.let { p ->
            ledger = decodeLedger(p[LEDGER_KEY] ?: "[]")
            tasks = decodeTasks(p[TASKS_KEY] ?: "[]")
        }
    }
    fun saveLedger(list: List<Entry>) {
        ledger = list
        scope.launch { context.dataStore.edit { it[LEDGER_KEY] = encodeLedger(list) } }
    }
    fun saveTasks(list: List<TaskItem>) {
        tasks = list
        scope.launch { context.dataStore.edit { it[TASKS_KEY] = encodeTasks(list) } }
    }

    val bg = Color(0xFF07111F)
    val panel = Color(0xFF102238)
    val cyan = Color(0xFF42D9E8)

    MaterialTheme(colorScheme = darkColorScheme(
        primary = cyan, background = bg, surface = panel,
        onPrimary = Color(0xFF001015), onBackground = Color(0xFFEAF6FF),
        onSurface = Color(0xFFEAF6FF)
    )) {
        Scaffold(
            containerColor = bg,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF0B1A2B)) {
                    NavigationBarItem(selected = page == "home", onClick = { page = "home" },
                        icon = { Icon(Icons.Default.Dashboard, null) }, label = { Text("होम") })
                    NavigationBarItem(selected = page == "ledger", onClick = { page = "ledger" },
                        icon = { Icon(Icons.Default.AccountBalanceWallet, null) }, label = { Text("उधार") })
                    NavigationBarItem(selected = page == "tasks", onClick = { page = "tasks" },
                        icon = { Icon(Icons.Default.TaskAlt, null) }, label = { Text("काम") })
                    NavigationBarItem(selected = page == "memory", onClick = { page = "memory" },
                        icon = { Icon(Icons.Default.Psychology, null) }, label = { Text("मेमोरी") })
                }
            }
        ) { padding ->
            when (page) {
                "home" -> HomeScreen(Modifier.padding(padding), ledger, tasks, panel, cyan,
                    onLedger = { page = "ledger" }, onTasks = { page = "tasks" })
                "ledger" -> LedgerScreen(Modifier.padding(padding), ledger, panel,
                    add = { showAddLedger = true }, onPaid = { idx ->
                        val updated = ledger.toMutableList()
                        updated[idx] = updated[idx].copy(paid = !updated[idx].paid)
                        saveLedger(updated)
                    })
                "tasks" -> TasksScreen(Modifier.padding(padding), tasks, panel,
                    add = { showAddTask = true }, onToggle = { idx ->
                        val updated = tasks.toMutableList()
                        updated[idx] = updated[idx].copy(done = !updated[idx].done)
                        saveTasks(updated)
                    })
                else -> MemoryScreen(Modifier.padding(padding), panel)
            }
        }
        if (showAddLedger) AddLedgerDialog(
            onDismiss = { showAddLedger = false },
            onSave = { e -> saveLedger(ledger + e); showAddLedger = false }
        )
        if (showAddTask) AddTaskDialog(
            onDismiss = { showAddTask = false },
            onSave = { t -> saveTasks(tasks + t); showAddTask = false }
        )
    }
}

@Composable
fun HomeScreen(modifier: Modifier, ledger: List<Entry>, tasks: List<TaskItem>, panel: Color,
               cyan: Color, onLedger: () -> Unit, onTasks: () -> Unit) {
    val due = ledger.filter { !it.paid }.sumOf { it.amount }
    val pending = tasks.count { !it.done }
    LazyColumn(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Y A J I", color = cyan, fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
            Text("PROACTIVE PERSONAL MANAGER", color = Color.LightGray, fontSize = 11.sp, letterSpacing = 2.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("नमस्ते, योगेश", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text("मैं Yaji हूँ। चलो आज के काम व्यवस्थित करते हैं।", color = Color(0xFFB8CADA))
                    Text("अभी मेरे पास ${ledger.size} उधार रिकॉर्ड और $pending बाकी काम हैं।", color = cyan)
                }
            }
        }
        item { Text("आज का सारांश", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("बाकी उधार", "₹$due", panel, Modifier.weight(1f))
                StatCard("बाकी काम", "$pending", panel, Modifier.weight(1f))
            }
        }
        item {
            ActionCard("दुकान का हिसाब", "उधार और भुगतान दर्ज करें", Icons.Default.AccountBalanceWallet, panel, onLedger)
        }
        item {
            ActionCard("मेरे काम", "काम जोड़ें और पूरा होने पर टिक करें", Icons.Default.TaskAlt, panel, onTasks)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Yaji की सलाह", color = cyan, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("नियमित रूप से उधार और काम दर्ज करें। रिकॉर्ड बढ़ने पर Yaji बेहतर सारांश और उपयोगी सुझाव दे सकेगा।")
                }
            }
        }
        item { Text("संस्करण 0.1 • डेटा इसी फोन में सुरक्षित", color = Color.Gray, fontSize = 11.sp) }
    }
}

@Composable
fun StatCard(title: String, value: String, panel: Color, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(15.dp)) {
            Text(title, color = Color.LightGray, fontSize = 12.sp)
            Text(value, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ActionCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
               panel: Color, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Color(0xFF42D9E8), modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(subtitle, color = Color.LightGray, fontSize = 12.sp)
            }
            Icon(Icons.Default.ChevronRight, null)
        }
    }
}

@Composable
fun LedgerScreen(modifier: Modifier, entries: List<Entry>, panel: Color, add: () -> Unit, onPaid: (Int) -> Unit) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("दुकान का उधार", fontSize = 23.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = add) { Icon(Icons.Default.Add, null); Text("जोड़ें") }
        }
        Text("बाकी राशि: ₹${entries.filter { !it.paid }.sumOf { it.amount }}", color = Color(0xFF42D9E8))
        Spacer(Modifier.height(12.dp))
        if (entries.isEmpty()) Text("अभी कोई रिकॉर्ड नहीं। + जोड़ें दबाकर पहला उधार दर्ज करें।", color = Color.LightGray)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(entries.size) { i ->
                val e = entries[i]
                Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                    Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.person, fontWeight = FontWeight.Bold)
                            Text(e.note, color = Color.LightGray, fontSize = 12.sp)
                            Text("₹${e.amount}", color = Color(0xFF42D9E8))
                        }
                        TextButton(onClick = { onPaid(i) }) { Text(if (e.paid) "भुगतान हुआ" else "बाकी") }
                    }
                }
            }
        }
    }
}

@Composable
fun TasksScreen(modifier: Modifier, tasks: List<TaskItem>, panel: Color, add: () -> Unit, onToggle: (Int) -> Unit) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("मेरे काम", fontSize = 23.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = add) { Icon(Icons.Default.Add, null); Text("जोड़ें") }
        }
        Spacer(Modifier.height(12.dp))
        if (tasks.isEmpty()) Text("आज का पहला काम जोड़ें।", color = Color.LightGray)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tasks.size) { i ->
                val t = tasks[i]
                Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                    Row(Modifier.fillMaxWidth().clickable { onToggle(i) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = t.done, onCheckedChange = { onToggle(i) })
                        Text(t.title, modifier = Modifier.weight(1f),
                            color = if (t.done) Color.Gray else Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun MemoryScreen(modifier: Modifier, panel: Color) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val engine = remember(context) { MemoryEngine(context) }
    var memories by remember { mutableStateOf(engine.readAll()) }
    var draft by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var voiceError by remember { mutableStateOf("") }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                draft = if (draft.isBlank()) spoken else "$draft $spoken"
                voiceError = ""
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Yaji के लिए बोलिए")
                }
                speechLauncher.launch(intent)
            } catch (_: ActivityNotFoundException) {
                voiceError = "फोन में Voice Recognition सेवा उपलब्ध नहीं है।"
            }
        } else {
            voiceError = "आवाज़ सुनने के लिए माइक्रोफोन की अनुमति जरूरी है।"
        }
    }

    val filtered = memories.filter {
        it.text.contains(query.trim(), ignoreCase = true)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Yaji Memory", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("अपनी जरूरी बातें Yaji को याद करवाएँ।", color = Color.LightGray)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("नई याद सेव करें", color = Color(0xFF42D9E8), fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Yaji को क्या याद रखना है?") },
                        minLines = 2
                    )
                    OutlinedButton(
                        onClick = {
                            voiceError = ""
                            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                                == PackageManager.PERMISSION_GRANTED) {
                                try {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Yaji के लिए बोलिए")
                                    }
                                    speechLauncher.launch(intent)
                                } catch (_: ActivityNotFoundException) {
                                    voiceError = "फोन में Voice Recognition सेवा उपलब्ध नहीं है।"
                                }
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Mic, null)
                        Spacer(Modifier.width(8.dp))
                        Text("बोलकर लिखें")
                    }
                    if (voiceError.isNotBlank()) {
                        Text(voiceError, color = Color(0xFFFF8080))
                    }
                    Button(
                        onClick = {
                            if (engine.save(draft)) {
                                memories = engine.readAll()
                                draft = ""
                            }
                        },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("याद सेव करें")
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("पुरानी याद खोजें") },
                singleLine = true
            )
            Text("कुल यादें: ${memories.size}", color = Color.LightGray)
        }
        if (filtered.isEmpty()) {
            item { Text("अभी कोई याद नहीं मिली।", color = Color.LightGray) }
        }
        items(filtered, key = { it.id }) { memory ->
            Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(memory.text)
                    Text(
                        java.text.DateFormat.getDateTimeInstance().format(java.util.Date(memory.createdAt)),
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                    TextButton(onClick = {
                        if (engine.delete(memory.id)) memories = engine.readAll()
                    }) {
                        Text("डिलीट करें", color = Color(0xFFFF8080))
                    }
                }
            }
        }
    }
}

@Composable
fun AddLedgerDialog(onDismiss: () -> Unit, onSave: (Entry) -> Unit) {
    var person by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("उधार दर्ज करें") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(person, { person = it }, label = { Text("ग्राहक का नाम") }, singleLine = true)
            OutlinedTextField(amount, { amount = it }, label = { Text("राशि ₹") }, singleLine = true)
            OutlinedTextField(note, { note = it }, label = { Text("विवरण") }, singleLine = true)
        } },
        confirmButton = { TextButton(onClick = {
            val a = amount.toIntOrNull()
            if (person.isNotBlank() && a != null && a > 0) onSave(Entry(person.trim(), a, note.trim().ifBlank { "उधार" }))
        }) { Text("सहेजें") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("रद्द करें") } })
}

@Composable
fun AddTaskDialog(onDismiss: () -> Unit, onSave: (TaskItem) -> Unit) {
    var title by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("नया काम") },
        text = { OutlinedTextField(title, { title = it }, label = { Text("क्या करना है?") }) },
        confirmButton = { TextButton(onClick = { if (title.isNotBlank()) onSave(TaskItem(title.trim())) }) { Text("सहेजें") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("रद्द करें") } })
}

fun encodeLedger(list: List<Entry>): String = JSONArray().apply {
    list.forEach { put(JSONObject().put("person", it.person).put("amount", it.amount).put("note", it.note).put("paid", it.paid)) }
}.toString()

fun decodeLedger(raw: String): List<Entry> = try {
    val a = JSONArray(raw); (0 until a.length()).map { i ->
        val o = a.getJSONObject(i); Entry(o.optString("person"), o.optInt("amount"), o.optString("note"), o.optBoolean("paid"))
    }
} catch (_: Exception) { emptyList() }

fun encodeTasks(list: List<TaskItem>): String = JSONArray().apply {
    list.forEach { put(JSONObject().put("title", it.title).put("done", it.done)) }
}.toString()

fun decodeTasks(raw: String): List<TaskItem> = try {
    val a = JSONArray(raw); (0 until a.length()).map { i ->
        val o = a.getJSONObject(i); TaskItem(o.optString("title"), o.optBoolean("done"))
    }
} catch (_: Exception) { emptyList() }
