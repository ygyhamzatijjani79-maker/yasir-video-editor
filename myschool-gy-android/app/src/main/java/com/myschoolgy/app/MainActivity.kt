package com.myschoolgy.app

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private val Bg = Color(0xFF050408)
private val Panel = Color(0xFF191320)
private val Purple = Color(0xFF9412F5)
private val Pink = Color(0xFFF0189A)
private val Ink = Color(0xFFF8F5FC)
private val Dim = Color(0xFFB9B2C2)
private val Subjects = listOf("English Language","Mathematics","Basic Science","Basic Technology","Social Studies","Civic Education","Computer Studies","Physical and Health Education","Agricultural Science","Home Economics","Creative Arts","Christian Religious Studies","Islamic Religious Studies","Hausa Language","Yoruba Language","Igbo Language","French","Arabic","Business Studies","Security Education","National Values","Cultural and Creative Arts","Verbal Reasoning","Quantitative Reasoning","Handwriting","Phonics","Reading","Spelling","History","Geography","Music","Environmental Studies","Health Habits")

data class Mark(var ca: String = "", var exam: String = "")
data class Learner(var name: String = "", var marks: MutableMap<String, Mark> = mutableMapOf())
data class Work(
    var id: Long = System.currentTimeMillis(), var kind: String = "subject", var projectName: String = "",
    var school: String = "", var klass: String = "", var teacher: String = "",
    var date: String = "", var count: String = "", var session: String = "",
    var term: String = "First Term", var subjects: MutableList<String> = mutableListOf(),
    var options: MutableSet<String> = mutableSetOf(), var rows: Int = 30,
    var learners: MutableList<Learner> = mutableListOf()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MySchoolGy() }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MySchoolGy() {
    val ctx = LocalContext.current
    val works = remember { mutableStateListOf<Work>().apply { addAll(readWorks(ctx)) } }
    var work by remember { mutableStateOf<Work?>(null) }
    var step by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var customSubject by remember { mutableStateOf("") }
    var customDialog by remember { mutableStateOf(false) }
    var learnerDialog by remember { mutableStateOf(false) }
    var learnerIndex by remember { mutableIntStateOf(-1) }
    var learnerDraft by remember { mutableStateOf(Learner()) }
    var revision by remember { mutableIntStateOf(0) }
    var isDark by remember { mutableStateOf(ctx.getSharedPreferences("myschoolgy", Context.MODE_PRIVATE).getBoolean("dark", true)) }
    var aboutDialog by remember { mutableStateOf(false) }
    var projectDialog by remember { mutableStateOf(false) }
    var projectTarget by remember { mutableStateOf<Work?>(null) }
    var projectNameDraft by remember { mutableStateOf("") }
    var deleteConfirm by remember { mutableStateOf(false) }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val w = work
        if (uri != null && w != null) ctx.contentResolver.openOutputStream(uri)?.use { it.write(pdfBytes(w)) }
    }
    val xlsx = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) { uri ->
        val w = work
        if (uri != null && w != null) ctx.contentResolver.openOutputStream(uri)?.use { it.write(xlsxBytes(w)) }
    }
    fun persist(w: Work) {
        if (works.none { it.id == w.id }) works.add(0, w)
        saveWorks(ctx, works)
        revision++
    }
    val pageBg = if (isDark) Bg else Color.White
    val panelBg = if (isDark) Panel else Color(0xFFF4F1F7)
    val textInk = if (isDark) Ink else Color(0xFF17131C)
    val mutedInk = if (isDark) Dim else Color(0xFF625B69)
    val palette = if (isDark) darkColorScheme(primary = Purple, secondary = Pink, background = pageBg, surface = panelBg, onBackground = textInk, onSurface = textInk) else lightColorScheme(primary = Purple, secondary = Pink, background = pageBg, surface = panelBg, onBackground = textInk, onSurface = textInk)
    MaterialTheme(colorScheme = palette) {
        Surface(Modifier.fillMaxSize(), color = pageBg) {
            Text(revision.toString(), Modifier.size(0.dp), color = pageBg)
            if (work == null) {
                Column(Modifier.fillMaxSize().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("MySchool GY", color = textInk, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.weight(1f))
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, null, tint = textInk) }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(text = { Text(if (isDark) "Light appearance" else "Dark appearance") }, onClick = { isDark = !isDark; ctx.getSharedPreferences("myschoolgy", Context.MODE_PRIVATE).edit().putBoolean("dark", isDark).apply(); menu = false })
                                DropdownMenuItem(text = { Text("About MySchool GY") }, onClick = { aboutDialog = true; menu = false })
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), placeholder = { Text("Search...") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(24.dp))
                    Spacer(Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Tile("Subject\nScore Sheet", Purple, Modifier.weight(1f), textInk, panelBg) { work = Work(kind = "subject"); step = 0 }
                        Tile("Students’ Result\nBroadsheet", Pink, Modifier.weight(1f), textInk, panelBg) { work = Work(kind = "broadsheet"); step = 0 }
                    }
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(8.dp)).background(Brush.horizontalGradient(listOf(Purple, Pink))))
                    Spacer(Modifier.height(22.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.History, null, tint = textInk, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Recent Activities", color = textInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("View All  ›", color = Purple, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                    val recent = works.filter { it.school.contains(search, true) || it.projectName.contains(search, true) || (if (it.kind == "subject") "Subject Score Sheet" else "Students’ Result Broadsheet").contains(search, true) }
                    if (recent.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Your saved work will appear here.", color = mutedInk) }
                    } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(recent) { _, w ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(panelBg).border(1.dp, if (w.kind == "subject") Purple.copy(.45f) else Pink.copy(.45f), RoundedCornerShape(20.dp)).combinedClickable(onClick = { work = w; step = 4 }, onLongClick = { projectTarget = w; projectNameDraft = w.projectName; projectDialog = true }).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(52.dp).clip(RoundedCornerShape(13.dp)).background(if (w.kind == "subject") Purple else Pink), contentAlignment = Alignment.Center) {
                                    Icon(if (w.kind == "subject") Icons.Default.Description else Icons.Default.BarChart, null, tint = textInk)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(w.projectName.ifBlank { if (w.kind == "subject") "Subject Score Sheet" else "Students’ Result Broadsheet" }, color = textInk, fontWeight = FontWeight.Bold)
                                    Text(w.school.ifBlank { "Draft" } + " • " + w.learners.size + " students", color = mutedInk, fontSize = 12.sp)
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = textInk)
                            }
                        }
                    }
                    if (aboutDialog) AlertDialog(onDismissRequest = { aboutDialog = false }, title = { Text("About MySchool GY") }, text = { Text("MySchool GY is an offline school score sheet and students’ result broadsheet application. Your projects are stored on this device.") }, confirmButton = { TextButton(onClick = { aboutDialog = false }) { Text("OK") } })
                    if (projectDialog && projectTarget != null) AlertDialog(
                        onDismissRequest = { projectDialog = false },
                        title = { Text("Manage project") },
                        text = { OutlinedTextField(projectNameDraft, { projectNameDraft = it }, label = { Text("Project name (app only)") }, singleLine = true) },
                        confirmButton = { Row { TextButton(onClick = { projectTarget?.let { target -> target.projectName = projectNameDraft.trim(); persist(target) }; projectDialog = false }) { Text("Rename") }; TextButton(onClick = { projectTarget?.let { target -> works.removeAll { it.id == target.id }; saveWorks(ctx, works); revision++ }; projectDialog = false }) { Text("Delete") } } },
                        dismissButton = { TextButton(onClick = { projectDialog = false }) { Text("Cancel") } }
                    )
                }
            } else {
                val w = work!!
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (step > 0) step-- else { persist(w); work = null } }) { Icon(Icons.Default.ArrowBack, null, tint = textInk) }
                        Text(if (w.kind == "subject") "Subject Score Sheet" else "Students’ Result Broadsheet", color = textInk, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, null, tint = textInk) }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(text = { Text(if (isDark) "Light appearance" else "Dark appearance") }, onClick = { isDark = !isDark; ctx.getSharedPreferences("myschoolgy", Context.MODE_PRIVATE).edit().putBoolean("dark", isDark).apply(); menu = false })
                                DropdownMenuItem(text = { Text("About MySchool GY") }, onClick = { aboutDialog = true; menu = false })
                                DropdownMenuItem(text = { Text("Preview") }, onClick = { persist(w); step = 5; menu = false })
                                DropdownMenuItem(text = { Text("Export as PDF") }, onClick = { persist(w); pdf.launch("MySchool-GY-Result.pdf"); menu = false })
                                DropdownMenuItem(text = { Text("Export as Excel (.xlsx)") }, onClick = { persist(w); xlsx.launch("MySchool-GY-Result.xlsx"); menu = false })
                            }
                        }
                    }
                    Text("Step " + (step + 1) + " of 7", color = mutedInk, fontSize = 12.sp)
                    LinearProgressIndicator(progress = { (step + 1) / 7f }, modifier = Modifier.fillMaxWidth(), color = Purple)
                    Spacer(Modifier.height(16.dp))
                    when (step) {
                        0 -> {
                            Text("School information", color = textInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            EditField("School name", w.school) { w.school = it; persist(w) }
                            EditField("Class / arm", w.klass) { w.klass = it; persist(w) }
                            EditField("Teacher's name", w.teacher) { w.teacher = it; persist(w) }
                            EditField("Date", w.date) { w.date = it; persist(w) }
                            EditField("Number of students", w.count) { w.count = it; persist(w) }
                            EditField("Academic session", w.session) { w.session = it; persist(w) }
                            Text("Term", color = textInk, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("First Term","Second Term","Third Term").forEach { t ->
                                    FilterChip(w.term == t, { w.term = t; persist(w) }, label = { Text(t) })
                                }
                            }
                        }
                        1 -> {
                            if (w.kind == "subject") {
                                Text("Subject name", color = textInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                EditField("Enter one subject name", w.subjects.firstOrNull().orEmpty()) { value ->
                                    w.subjects.clear()
                                    if (value.isNotBlank()) w.subjects.add(value.trim())
                                    persist(w)
                                }
                                Text("Only one subject is used in this sheet.", color = mutedInk)
                            } else {
                                Text("Select subjects", color = textInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Text("Selected: " + w.subjects.size, color = Purple, fontWeight = FontWeight.Bold)
                                OutlinedTextField(filter, { filter = it }, Modifier.fillMaxWidth(), placeholder = { Text("Search subjects...") }, singleLine = true)
                                TextButton(onClick = { customDialog = true }) { Text("+ Add custom subject") }
                                key(revision) {
                                    LazyColumn(Modifier.weight(1f)) {
                                        itemsIndexed((Subjects + w.subjects).distinct().filter { it.contains(filter, true) }) { _, s ->
                                        Row(Modifier.fillMaxWidth().clickable { if (w.subjects.contains(s)) w.subjects.remove(s) else w.subjects.add(s); persist(w) }.padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(w.subjects.contains(s), { checked -> if (checked) { if (!w.subjects.contains(s)) w.subjects.add(s) } else w.subjects.remove(s); persist(w) })
                                            Text(s, color = textInk, modifier = Modifier.weight(1f))
                                            if (w.subjects.contains(s)) Icon(Icons.Default.CheckCircle, null, tint = Purple)
                                        }
                                    }
                                }
                                }
                                if (customDialog) AlertDialog(onDismissRequest = { customDialog = false }, title = { Text("Add custom subject") }, text = { OutlinedTextField(customSubject, { customSubject = it }, label = { Text("Subject name") }) }, confirmButton = { TextButton(onClick = { val s = customSubject.trim(); if (s.isNotBlank() && !w.subjects.contains(s)) w.subjects.add(s); filter = ""; customSubject = ""; persist(w); customDialog = false }) { Text("Add") } }, dismissButton = { TextButton(onClick = { customDialog = false }) { Text("Cancel") } })
                            }
                        }
                        2 -> {
                            Text("Result columns", color = textInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("All optional columns are off by default.", color = mutedInk)
                            val opts = if (w.kind == "subject") listOf("Grade","Percentage","Total","Average","Points") else listOf("Grade","Percentage","Total","Average","Points","Position","Remark")
                            opts.forEach { opt ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(opt, color = textInk, modifier = Modifier.weight(1f))
                                    Switch(w.options.contains(opt), { on -> if (on) w.options.add(opt) else w.options.remove(opt); persist(w) })
                                }
                                HorizontalDivider(color = mutedInk.copy(.2f))
                            }
                        }
                        3 -> {
                            Text("Rows per printed page", color = textInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            listOf(20,25,30,35).forEach { n ->
                                Row(Modifier.fillMaxWidth().clickable { w.rows = n; persist(w) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(n.toString() + " students per page", color = textInk, modifier = Modifier.weight(1f))
                                    RadioButton(w.rows == n, { w.rows = n; persist(w) })
                                }
                            }
                            Text("Serial numbers continue across pages.", color = mutedInk)
                        }
                        4 -> {
                            Text("Student scores", color = textInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("Student count: " + w.learners.size + " • Autosaved on each change", color = mutedInk)
                            Button(onClick = { learnerIndex = -1; learnerDraft = Learner(marks = w.subjects.associateWith { Mark() }.toMutableMap()); learnerDialog = true }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                                Icon(Icons.Default.Add, null); Text("  Add student")
                            }
                            Spacer(Modifier.height(8.dp))
                            key(revision) {
                                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(w.learners) { i, l ->
                                    Row(Modifier.fillMaxWidth().background(panelBg, RoundedCornerShape(14.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text((i + 1).toString() + ".", color = Purple, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(l.name, color = textInk, fontWeight = FontWeight.Bold)
                                            Text("Total: " + totalFor(w, l).toInt(), color = mutedInk, fontSize = 12.sp)
                                        }
                                        IconButton(onClick = { learnerIndex = i; learnerDraft = cloneLearner(l); learnerDialog = true }) { Icon(Icons.Default.Edit, null, tint = Purple) }
                                        IconButton(onClick = { w.learners.removeAt(i); persist(w) }) { Icon(Icons.Default.DeleteOutline, null, tint = Pink) }
                                    }
                                }
                            }
                            }
                            if (learnerDialog) {
                                AlertDialog(onDismissRequest = { learnerDialog = false }, title = { Text(if (learnerIndex < 0) "Add student" else "Edit student") }, text = {
                                    Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                                        OutlinedTextField(learnerDraft.name, { value -> learnerDraft = cloneLearner(learnerDraft).apply { name = value } }, Modifier.fillMaxWidth(), label = { Text("Student name") })
                                        w.subjects.forEach { s ->
                                            Text(s, color = Purple, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OutlinedTextField(learnerDraft.marks[s]?.ca ?: "", { value -> learnerDraft = cloneLearner(learnerDraft).apply { marks.getOrPut(s) { Mark() }.ca = value } }, Modifier.weight(1f), label = { Text("CA") })
                                                OutlinedTextField(learnerDraft.marks[s]?.exam ?: "", { value -> learnerDraft = cloneLearner(learnerDraft).apply { marks.getOrPut(s) { Mark() }.exam = value } }, Modifier.weight(1f), label = { Text("Exam") })
                                            }
                                        }
                                    }
                                }, confirmButton = { TextButton(onClick = { if (learnerDraft.name.isNotBlank()) { if (learnerIndex < 0) w.learners.add(learnerDraft) else w.learners[learnerIndex] = learnerDraft; persist(w) }; learnerDialog = false }) { Text("Save") } }, dismissButton = { TextButton(onClick = { learnerDialog = false }) { Text("Cancel") } })
                            }
                        }
                        5 -> {
                            Text("Preview", color = textInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(w.school + " • " + w.klass + " • " + w.teacher + " • " + w.date, color = mutedInk)
                            Text(w.session + " • " + w.term + " • " + w.learners.size + " students", color = mutedInk)
                            Text("A4 Portrait • " + w.learners.size + " students • " + w.rows + " students per page", color = mutedInk, fontSize = 12.sp)
                            Text("Check the complete table before exporting. Use Next to continue to the export page.", color = mutedInk, fontSize = 12.sp)
                            val headers = exportHeaders(w)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).background(Color.Black).padding(vertical = 9.dp)) {
                                headers.forEachIndexed { index, h -> Text(h, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.width(if (index == 0) 48.dp else if (index == 1) 160.dp else 100.dp).padding(horizontal = 5.dp)) }
                            }
                            LazyColumn(Modifier.weight(1f)) {
                                itemsIndexed(w.learners) { i, l ->
                                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 7.dp)) {
                                        exportRow(w, i, l).forEachIndexed { index, value -> Text(value, color = textInk, modifier = Modifier.width(if (index == 0) 48.dp else if (index == 1) 160.dp else 100.dp).padding(horizontal = 5.dp)) }
                                    }
                                    HorizontalDivider(color = mutedInk.copy(.2f))
                                }
                            }
                        }
                        6 -> {
                            Text("Export result", color = textInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("Choose the document format. Both files are created on this device.", color = mutedInk)
                            Spacer(Modifier.height(18.dp))
                            Button(onClick = { pdf.launch("MySchool-GY-Result.pdf") }, Modifier.fillMaxWidth().height(58.dp), colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                                Icon(Icons.Default.PictureAsPdf, null); Text("  Export as PDF")
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { xlsx.launch("MySchool-GY-Result.xlsx") }, Modifier.fillMaxWidth().height(58.dp), colors = ButtonDefaults.buttonColors(containerColor = Pink)) {
                                Icon(Icons.Default.TableChart, null); Text("  Export as Excel (.xlsx)")
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("PDF page size: A4 Portrait. Excel columns have separate widths and formatted headings.", color = mutedInk)
                        }
                    }
                    if (aboutDialog) AlertDialog(onDismissRequest = { aboutDialog = false }, title = { Text("About MySchool GY") }, text = { Text("MySchool GY is an offline school score sheet and students’ result broadsheet application. Your projects are stored on this device.") }, confirmButton = { TextButton(onClick = { aboutDialog = false }) { Text("OK") } })
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (step > 0) OutlinedButton(onClick = { step--; persist(w) }, Modifier.weight(1f)) { Text("Back") }
                        Button(onClick = { persist(w); if (step < 6) step++ else work = null }, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text(if (step == 6) "Done" else if (step == 5) "Export" else "Next") }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tile(text: String, color: Color, modifier: Modifier, ink: Color, panel: Color, click: () -> Unit) {
    Column(modifier.aspectRatio(1f).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(color, panel, color.copy(.75f)))).border(1.5.dp, color, RoundedCornerShape(26.dp)).clickable { click() }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.Description, null, tint = ink, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(12.dp))
        Text(text, color = ink, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 21.sp)
    }
}
@Composable
private fun EditField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth().padding(bottom = 7.dp), label = { Text(label) }, singleLine = true)
}
private fun cloneLearner(l: Learner) = Learner(l.name, l.marks.mapValues { Mark(it.value.ca,it.value.exam) }.toMutableMap())
private fun score(l: Learner, s: String) = (l.marks[s]?.ca?.toDoubleOrNull() ?: 0.0) + (l.marks[s]?.exam?.toDoubleOrNull() ?: 0.0)
private fun total(l: Learner) = l.marks.values.sumOf { (it.ca.toDoubleOrNull() ?: 0.0) + (it.exam.toDoubleOrNull() ?: 0.0) }
private fun totalFor(w: Work, l: Learner): Double = if (w.kind == "subject") score(l, w.subjects.firstOrNull().orEmpty()) else w.subjects.sumOf { score(l, it) }

private fun saveWorks(ctx: Context, list: List<Work>) {
    val a = JSONArray()
    list.forEach { w ->
        val o = JSONObject().put("id",w.id).put("kind",w.kind).put("projectName",w.projectName).put("school",w.school).put("klass",w.klass).put("teacher",w.teacher).put("date",w.date).put("count",w.count).put("session",w.session).put("term",w.term).put("rows",w.rows)
        val ss=JSONArray(); w.subjects.forEach { ss.put(it) }; o.put("subjects",ss)
        val oo=JSONArray(); w.options.forEach { oo.put(it) }; o.put("options",oo)
        val pp=JSONArray(); w.learners.forEach { l -> val lo=JSONObject().put("name",l.name); val mm=JSONObject(); l.marks.forEach { (s,m) -> mm.put(s,JSONObject().put("ca",m.ca).put("exam",m.exam)) }; lo.put("marks",mm); pp.put(lo) }; o.put("learners",pp); a.put(o)
    }
    ctx.getSharedPreferences("myschoolgy",Context.MODE_PRIVATE).edit().putString("works",a.toString()).apply()
}
private fun readWorks(ctx: Context): List<Work> = try {
    val a=JSONArray(ctx.getSharedPreferences("myschoolgy",Context.MODE_PRIVATE).getString("works","[]"))
    (0 until a.length()).map { i ->
        val o=a.getJSONObject(i); val w=Work(id=o.optLong("id"),kind=o.optString("kind"),projectName=o.optString("projectName"),school=o.optString("school"),klass=o.optString("klass"),teacher=o.optString("teacher"),date=o.optString("date"),count=o.optString("count"),session=o.optString("session"),term=o.optString("term"),rows=o.optInt("rows",30))
        val ss=o.optJSONArray("subjects")?:JSONArray(); for(j in 0 until ss.length()) w.subjects.add(ss.getString(j))
        val oo=o.optJSONArray("options")?:JSONArray(); for(j in 0 until oo.length()) w.options.add(oo.getString(j))
        val pp=o.optJSONArray("learners")?:JSONArray(); for(j in 0 until pp.length()) { val lo=pp.getJSONObject(j); val l=Learner(lo.optString("name")); val mm=lo.optJSONObject("marks")?:JSONObject(); mm.keys().forEach { k -> val m=mm.getJSONObject(k); l.marks[k]=Mark(m.optString("ca"),m.optString("exam")) }; w.learners.add(l) }; w
    }
} catch (_: Exception) { emptyList() }

private fun grade(mark: Double): String = when {
    mark >= 70.0 -> "A"
    mark >= 60.0 -> "B"
    mark >= 50.0 -> "C"
    mark >= 45.0 -> "D"
    mark >= 40.0 -> "E"
    else -> "F"
}
private fun remark(mark: Double): String = when {
    mark >= 70.0 -> "Excellent"
    mark >= 60.0 -> "Very Good"
    mark >= 50.0 -> "Good"
    mark >= 40.0 -> "Pass"
    else -> "Needs Improvement"
}
private fun rankFor(w: Work, learnerIndex: Int): Int {
    val target = totalFor(w, w.learners[learnerIndex])
    return 1 + w.learners.count { totalFor(w, it) > target }
}
private fun exportHeaders(w: Work): List<String> {
    val h = mutableListOf("S/N", "Student Name")
    if (w.kind == "subject") {
        h.add("CA")
        h.add("Exam")
        if ("Total" in w.options) h.add("Total")
    } else {
        w.subjects.forEach { h.add(it) }
        if ("Total" in w.options) h.add("Grand Total")
    }
    if ("Percentage" in w.options) h.add("Percentage")
    if ("Average" in w.options) h.add("Average")
    if ("Grade" in w.options) h.add("Grade")
    if ("Points" in w.options) h.add("Points")
    if ("Position" in w.options && w.kind == "broadsheet") h.add("Position")
    if ("Remark" in w.options && w.kind == "broadsheet") h.add("Remark")
    return h
}
private fun exportRow(w: Work, i: Int, l: Learner): List<String> {
    val row = mutableListOf((i + 1).toString(), l.name)
    if (w.kind == "subject") {
        val s = w.subjects.firstOrNull().orEmpty()
        row.add(l.marks[s]?.ca.orEmpty())
        row.add(l.marks[s]?.exam.orEmpty())
        if ("Total" in w.options) row.add(score(l, s).toInt().toString())
    } else {
        w.subjects.forEach { s ->
            val m = l.marks[s]
            row.add(if (m == null) "" else "${m.ca}/${m.exam}/${score(l, s).toInt()}")
        }
        if ("Total" in w.options) row.add(total(l).toInt().toString())
    }
    val sum = totalFor(w, l)
    val max = if (w.kind == "subject") 100.0 else (w.subjects.size * 100.0).coerceAtLeast(1.0)
    val pct = sum * 100.0 / max
    if ("Percentage" in w.options) row.add("%.1f%%".format(java.util.Locale.US, pct))
    if ("Average" in w.options) row.add("%.1f".format(java.util.Locale.US, if (w.kind == "subject" || w.subjects.isEmpty()) sum else sum / w.subjects.size))
    if ("Grade" in w.options) row.add(grade(pct))
    if ("Points" in w.options) row.add("%.1f".format(java.util.Locale.US, pct / 10.0))
    if ("Position" in w.options && w.kind == "broadsheet") row.add(rankFor(w, i).toString())
    if ("Remark" in w.options && w.kind == "broadsheet") row.add(remark(pct))
    return row
}
private fun pdfBytes(w: Work): ByteArray {
    val doc = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 24f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK; textSize = 7f }
    val pages = w.learners.chunked(w.rows).ifEmpty { listOf(emptyList()) }
    pages.forEachIndexed { pageNo, group ->
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo + 1).create())
        val canvas = page.canvas
        paint.textSize = 15f; paint.isFakeBoldText = true
        canvas.drawText(w.school.ifBlank { "School name" }, margin,  thirty(30f), paint)
        paint.textSize = 8f; paint.isFakeBoldText = false
        val info = "Class: ${w.klass}   Teacher: ${w.teacher}   Date: ${w.date}"
        canvas.drawText(info.take(105), margin, 48f, paint)
        canvas.drawText("Students: ${w.learners.size}   Session: ${w.session}   ${w.term}", margin, 61f, paint)
        val headers = exportHeaders(w)
        val weights = headers.mapIndexed { index, _ -> when {
            index == 0 -> 26f
            index == 1 -> 112f
            else -> 1f
        } }
        val fixed = weights.sum()
        val flexible = (pageWidth - margin * 2 - fixed).coerceAtLeast(1f)
        val totalWeight = headers.size - 2
        val widths = weights.mapIndexed { index, weight -> if (index < 2) weight else flexible / totalWeight.coerceAtLeast(1) }
        var x = margin
        var y = 88f
        val headerHeight = 28f
        paint.textSize = 6.5f; paint.isFakeBoldText = true
        headers.forEachIndexed { index, label ->
            val width = widths[index]
            canvas.drawRect(x, y, x + width, y + headerHeight, Paint().apply { color = android.graphics.Color.WHITE; style = Paint.Style.FILL })
            canvas.drawRect(x, y, x + width, y + headerHeight, Paint().apply { color = android.graphics.Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 0.45f })
            val txt = if (label.length > 16) label.take(15) else label
            canvas.drawText(txt, x + 2f, y + 17f, paint)
            x += width
        }
        y += headerHeight
        val rowHeight = ((pageHeight - y - 35f) / w.rows.coerceAtLeast(1)).coerceIn(12f, 25f)
        paint.isFakeBoldText = false
        group.forEachIndexed { localIndex, learner ->
            val values = exportRow(w, pageNo * w.rows + localIndex, learner)
            x = margin
            values.forEachIndexed { index, value ->
                val width = widths.getOrElse(index) { 20f }
                canvas.drawRect(x, y, x + width, y + rowHeight, Paint().apply { color = android.graphics.Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 0.35f })
                val maxChars = (width / 3.2f).toInt().coerceAtLeast(1)
                val lines = value.chunked(maxChars).take(2)
                paint.textSize = minOf(7f, (width / 3.4f).coerceAtLeast(4f))
                lines.forEachIndexed { line, txt -> canvas.drawText(txt, x + 2f, y + 8f + line * 7f, paint) }
                x += width
            }
            y += rowHeight
        }
        paint.textSize = 8f
        canvas.drawText("Page ${pageNo + 1} of ${pages.size}", pageWidth - 80f, pageHeight - 16f, paint)
        doc.finishPage(page)
    }
    val out = ByteArrayOutputStream()
    doc.writeTo(out); doc.close()
    return out.toByteArray()
}
private fun thirty(value: Float) = value
private fun xlsxBytes(w: Work): ByteArray {
    val data = mutableListOf<List<String>>()
    data.add(listOf(w.school, "Class: " + w.klass, "Teacher: " + w.teacher, "Date: " + w.date, "Session: " + w.session, w.term, "Students: " + w.learners.size))
    data.add(exportHeaders(w))
    w.learners.forEachIndexed { i, l -> data.add(exportRow(w, i, l)) }
    fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    fun col(n: Int): String {
        var x = n; var r = ""
        while (x > 0) { val k = (x - 1) % 26; r = ('A'.code + k).toChar() + r; x = (x - 1) / 26 }
        return r
    }
    val maxCols = data.maxOfOrNull { it.size } ?: 1
    val sheet = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetViews><sheetView workbookViewId="0"><pane ySplit="2" topLeftCell="A3" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews><cols>""")
        for (i in 1..maxCols) {
            val width = when (i) { 1 -> 7.0; 2 -> 30.0; else -> if (w.kind == "broadsheet" && i <= w.subjects.size + 2) 18.0 else 14.0 }
            append("<col min=\"" + i + "\" max=\"" + i + "\" width=\"" + width + "\" customWidth=\"1\"/>")
        }
        append("</cols><sheetData>")
        data.forEachIndexed { ri, row ->
            append("<row r=\"" + (ri + 1) + "\"")
            if (ri == 0) append(" ht=\"24\" customHeight=\"1\"")
            append(">")
            row.forEachIndexed { ci, v ->
                val cell = col(ci + 1) + (ri + 1)
                val style = if (ri == 0) 2 else if (ri == 1) 1 else 0
                append("<c r=\"" + cell + "\" s=\"" + style + "\" t=\"inlineStr\"><is><t xml:space=\"preserve\">" + esc(v) + "</t></is></c>")
            }
            append("</row>")
        }
        append("</sheetData><autoFilter ref=\"A2:" + col(maxCols) + data.size + "\"/></worksheet>")
    }
    val styles = """<?xml version="1.0" encoding="UTF-8"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="3"><font><sz val="10"/><name val="Arial"/></font><font><b/><color rgb="FFFFFFFF"/><sz val="10"/><name val="Arial"/></font><font><b/><sz val="14"/><name val="Arial"/></font></fonts><fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF000000"/><bgColor indexed="64"/></patternFill></fill><fill><patternFill patternType="solid"><fgColor rgb="FFFFFFFF"/><bgColor indexed="64"/></patternFill></fill></fills><borders count="2"><border/><border><left style="thin"><color rgb="FFB7AFC2"/></left><right style="thin"><color rgb="FFB7AFC2"/></right><top style="thin"><color rgb="FFB7AFC2"/></top><bottom style="thin"><color rgb="FFB7AFC2"/></bottom></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="3"><xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/><xf numFmtId="0" fontId="1" fillId="1" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/><xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>"""
    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { z ->
        fun put(n: String, s: String) { z.putNextEntry(ZipEntry(n)); z.write(s.toByteArray(Charsets.UTF_8)); z.closeEntry() }
        put("[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>""")
        put("_rels/.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
        put("xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Result" sheetId="1" r:id="rId1"/></sheets></workbook>""")
        put("xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>""")
        put("xl/styles.xml", styles)
        put("xl/worksheets/sheet1.xml", sheet)
    }
    return out.toByteArray()
}
