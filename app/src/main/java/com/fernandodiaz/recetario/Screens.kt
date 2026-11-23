package com.fernandodiaz.recetario

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlin.math.roundToInt

// ======================= RAÍZ =======================

@Composable
fun App() {
    val p = palFor(Repo.theme)
    val view = LocalView.current
    SideEffect {
        val w = (view.context as? Activity)?.window
        if (w != null) {
            w.statusBarColor = p.bg.toArgb()
            w.navigationBarColor = p.bg.toArgb()
            val c = WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = !p.dark
            c.isAppearanceLightNavigationBars = !p.dark
        }
    }
    CompositionLocalProvider(LocalPal provides p) {
        Box(Modifier.fillMaxSize().background(p.bg)) {
            when (val s = Repo.screen) {
                is Screen.Home -> HomeScreen()
                is Screen.Detail -> DetailScreen(s.id)
                is Screen.Edit -> EditScreen(s.id)
                is Screen.Manage -> ManageScreen(s.ings)
            }
        }
        BackHandler(enabled = Repo.screen !is Screen.Home) { Repo.back() }
    }
}

// ======================= LISTA =======================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen() {
    val p = LocalPal.current
    var q by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    var imp by remember { mutableStateOf(false) }
    val t = tag
    val list = Repo.recipes.filter { (t == null || t in it.tags) && nrm(it.name).contains(nrm(q)) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                left = { AppIcon() },
                title = "Recetas",
                credit = "Fernando Javier Díaz - 2026",
                right = { IconBtn(Icons.Filled.Settings, "Menú") { menu = true } }
            )
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp)
            ) {
                item {
                    Column {
                        Field(q, { q = it }, "Buscar receta", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Chip("Todas", t == null) { tag = null }
                            Repo.tags.forEach { g -> Chip(g.name, t == g.id) { tag = g.id } }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                items(list, key = { it.id }) { r -> RecipeCard(r) }
                if (list.isEmpty()) item { Txt("No hay recetas.", color = p.mu) }
            }
        }
        Fab(Modifier.align(Alignment.BottomEnd).padding(20.dp)) { Repo.screen = Screen.Edit(null) }
        if (menu) SettingsDialog(onDismiss = { menu = false }, onImport = { menu = false; imp = true })
        if (imp) ImportDialog { imp = false }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeCard(r: Recipe) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(14.dp)
    val inc = if (r.subs.isEmpty()) "" else " · incluye ${r.subs.size} receta" + (if (r.subs.size > 1) "s" else "")
    Column(
        Modifier.padding(vertical = 5.dp).fillMaxWidth().clip(shape).background(p.sf).border(1.dp, p.ln, shape)
            .clickable { Repo.screen = Screen.Detail(r.id) }.padding(14.dp)
    ) {
        Txt(r.name, bold = true)
        Meta(r)
        Txt("${r.portions} porciones$inc", color = p.mu, size = 14)
        if (r.tags.isNotEmpty()) {
            FlowRow(
                Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) { r.tags.forEach { SmallTag(Repo.tagName(it)) } }
        }
    }
}

@Composable
fun SettingsDialog(onDismiss: () -> Unit, onImport: () -> Unit) {
    val p = LocalPal.current
    Sheet(onDismiss) {
        MenuItem("Ingredientes") { onDismiss(); Repo.screen = Screen.Manage(true) }
        MenuItem("Etiquetas") { onDismiss(); Repo.screen = Screen.Manage(false) }
        MenuItem("Importar receta") { onImport() }
        Spacer(Modifier.height(8.dp))
        Txt("Tema", color = p.mu, size = 14, modifier = Modifier.padding(start = 12.dp))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            ThemeSwatch("rose", "Rosa")
            ThemeSwatch("dark", "Oscuro")
            ThemeSwatch("light", "Claro")
        }
    }
}

@Composable
fun ThemeSwatch(key: String, name: String) {
    val p = LocalPal.current
    val sel = Repo.theme == key
    val c = when (key) {
        "rose" -> Color(0xFFEC7AA3)
        "light" -> Color(0xFFFAF8F5)
        else -> Color(0xFF211F1C)
    }
    val shape = RoundedCornerShape(10.dp)
    Column(
        Modifier.clip(shape).border(1.dp, if (sel) p.ac else Color.Transparent, shape)
            .clickable { Repo.changeTheme(key) }.padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(c).border(1.dp, p.ln, CircleShape))
        Txt(name, color = if (sel) p.ac else p.mu, size = 13)
    }
}

@Composable
fun ImportDialog(onDismiss: () -> Unit) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            importUri(ctx, uri)
            onDismiss()
        }
    }
    Sheet(onDismiss) {
        Txt("Importar receta", size = 18, bold = true)
        Spacer(Modifier.height(10.dp))
        Btn("Elegir archivo de receta", Modifier.fillMaxWidth(), filled = false) { picker.launch("*/*") }
        Spacer(Modifier.height(12.dp))
        Txt("o pegá el código", color = p.mu, size = 14)
        Spacer(Modifier.height(6.dp))
        Field(text, { text = it }, "Código de la receta", Modifier.fillMaxWidth(), singleLine = false, minLines = 3)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("Importar") { if (importText(ctx, text)) onDismiss() }
            Btn("Cancelar", filled = false) { onDismiss() }
        }
    }
}

// ======================= DETALLE =======================

fun ingText(x: Pair<String, String>): AnnotatedString = buildAnnotatedString {
    if (x.first.isNotEmpty()) {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(x.first) }
        append(" ")
    }
    append(x.second)
}

@Composable
fun ItemRow(key: String, text: AnnotatedString, done: MutableMap<String, Boolean>) {
    val d = done[key] == true
    CheckRow(d, text) { done[key] = !d }
}

@Composable
fun TitledBox(title: String, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPal.current
    Column(
        Modifier.padding(vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.ac2)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Txt(title, color = p.ac, size = 15, bold = true, modifier = Modifier.padding(top = 6.dp))
        content()
    }
}

@Composable
fun BlockView(b: Block, bi: Int, multi: Boolean, done: MutableMap<String, Boolean>) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(16.dp)
    val mod = if (multi) {
        Modifier.padding(vertical = 8.dp).fillMaxWidth().clip(shape).background(p.sf).border(1.dp, p.ln, shape)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    } else Modifier.fillMaxWidth()
    Column(mod) {
        if (multi) {
            Txt(
                if (b.main) "RECETA PRINCIPAL" else "RECETA INCLUIDA",
                color = p.mu, size = 11, modifier = Modifier.padding(top = 6.dp)
            )
            Txt(b.title, size = 20, bold = true)
        }
        if (b.items.isNotEmpty()) {
            SectionTitle("Ingredientes")
            b.items.forEachIndexed { j, x -> ItemRow("i${bi}_$j", ingText(x), done) }
        }
        if (b.prep.isNotEmpty()) {
            SectionTitle("Preparación")
            b.prep.forEachIndexed { j, x -> ItemRow("p${bi}_$j", AnnotatedString(x), done) }
        }
        if (b.cook.isNotEmpty()) {
            SectionTitle("Cocción")
            b.cook.forEach { x -> Txt(x, modifier = Modifier.padding(vertical = 4.dp)) }
        }
    }
}

@Composable
fun GroupedView(bl: List<Block>, done: MutableMap<String, Boolean>) {
    if (bl.any { it.items.isNotEmpty() }) {
        SectionTitle("Ingredientes")
        bl.forEachIndexed { i, b ->
            if (b.items.isNotEmpty()) TitledBox(b.title) {
                b.items.forEachIndexed { j, x -> ItemRow("i${i}_$j", ingText(x), done) }
            }
        }
    }
    if (bl.any { it.prep.isNotEmpty() }) {
        SectionTitle("Preparación")
        bl.forEachIndexed { i, b ->
            if (b.prep.isNotEmpty()) TitledBox(b.title) {
                b.prep.forEachIndexed { j, x -> ItemRow("p${i}_$j", AnnotatedString(x), done) }
            }
        }
    }
    if (bl.any { it.cook.isNotEmpty() }) {
        SectionTitle("Cocción")
        bl.forEach { b ->
            if (b.cook.isNotEmpty()) TitledBox(b.title) {
                b.cook.forEach { x -> Txt(x, modifier = Modifier.padding(vertical = 4.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(id: String) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val r = Repo.recipe(id)
    if (r == null) {
        LaunchedEffect(Unit) { Repo.screen = Screen.Home }
        return
    }
    var cur by remember(id) { mutableStateOf(r.portions) }
    var grouped by remember { mutableStateOf(false) }
    var share by remember { mutableStateOf(false) }
    val done = remember(id) { mutableStateMapOf<String, Boolean>() }
    val k = cur.toDouble() / r.portions
    val bl = blocks(r, k)
    val multi = bl.size > 1

    Column(Modifier.fillMaxSize()) {
        TopBar(
            left = { IconBtn(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Volver") { Repo.back() } },
            title = "",
            credit = null,
            right = {
                IconBtn(Icons.Filled.Share, "Compartir") { share = true }
                IconBtn(Icons.Filled.Edit, "Editar") { Repo.screen = Screen.Edit(id) }
            }
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(r.name, modifier = Modifier.weight(1f), size = 26, bold = true)
                if (multi) ViewToggle(grouped) { grouped = !grouped }
            }
            Meta(r)
            if (r.tags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    r.tags.forEach { SmallTag(Repo.tagName(it)) }
                }
            }
            Row(
                Modifier.padding(vertical = 12.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.ac2)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Txt("Porciones")
                    Row {
                        Txt("Original: ${r.portions}", color = p.mu, size = 14)
                        if (cur != r.portions) {
                            Txt(" · ", color = p.mu, size = 14)
                            Txt("restablecer", color = p.ac, size = 14, modifier = Modifier.clickable { cur = r.portions })
                        }
                    }
                }
                RoundBtn("−") { if (cur > 1) cur = cur - 1 }
                Txt("$cur", modifier = Modifier.width(44.dp), size = 20, bold = true, align = TextAlign.Center)
                RoundBtn("+") { cur = cur + 1 }
            }
            if (multi && grouped) GroupedView(bl, done)
            else bl.forEachIndexed { i, b -> BlockView(b, i, multi, done) }
        }
    }

    if (share) {
        Sheet({ share = false }) {
            MenuItem("Copiar como texto") { share = false; copyText(ctx, plainText(r, cur)) }
            MenuItem("Compartir como archivo") { share = false; shareFile(ctx, r) }
        }
    }
}

// ======================= EDICIÓN =======================

class DItem(ing0: String?, txt0: String, qty0: String, unit0: String) {
    var ing by mutableStateOf<String?>(ing0)
    var txt by mutableStateOf(txt0)
    var qty by mutableStateOf(qty0)
    var unit by mutableStateOf(unit0)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditScreen(id: String?) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    val orig = remember(id) { if (id == null) null else Repo.recipe(id) }
    var name by remember(id) { mutableStateOf(orig?.name ?: "") }
    var portions by remember(id) { mutableStateOf((orig?.portions ?: 4).toString()) }
    var dif by remember(id) { mutableStateOf((orig?.dif ?: 3).toFloat()) }
    var hours by remember(id) { mutableStateOf(((orig?.time ?: 30) / 60).toString()) }
    var mins by remember(id) { mutableStateOf(((orig?.time ?: 30) % 60).toString()) }
    var rate by remember(id) { mutableStateOf(orig?.rate ?: 0.0) }
    val tags = remember(id) {
        mutableStateListOf<String>().also { l -> if (orig != null) l.addAll(orig.tags) }
    }
    val items = remember(id) {
        mutableStateListOf<DItem>().also { l ->
            if (orig == null) l.add(DItem(null, "", "1", "g"))
            else orig.items.forEach { i -> l.add(DItem(i.ing, Repo.ing(i.ing)?.name ?: "", fmtQty(i.qty), i.unit)) }
        }
    }
    val subs = remember(id) {
        mutableStateListOf<String>().also { l -> if (orig != null) l.addAll(orig.subs) }
    }
    var prep by remember(id) { mutableStateOf(orig?.prep ?: "") }
    var cook by remember(id) { mutableStateOf(orig?.cook ?: "") }
    var newTag by remember { mutableStateOf("") }
    var focused by remember { mutableStateOf(-1) }
    var unitFor by remember { mutableStateOf(-1) }
    var pickSub by remember { mutableStateOf(false) }
    var confirmDel by remember { mutableStateOf(false) }

    fun save() {
        val nm = name.trim()
        if (nm.isEmpty()) {
            toast(ctx, "Falta el nombre")
            return
        }
        val pt = portions.toIntOrNull() ?: 0
        if (pt <= 0) {
            toast(ctx, "Indicá las porciones")
            return
        }
        val its = items.mapNotNull { d ->
            val g = d.ing?.let { Repo.ing(it) } ?: (if (d.txt.isNotBlank()) Repo.ensureIng(d.txt, d.unit) else null)
            if (g == null) null else Item(g.id, d.qty.replace(',', '.').toDoubleOrNull() ?: 0.0, d.unit)
        }
        val total = (hours.toIntOrNull() ?: 0) * 60 + (mins.toIntOrNull() ?: 0)
        val rid = id ?: newId()
        Repo.saveRecipe(
            Recipe(rid, nm, pt, dif.roundToInt(), total, rate, tags.toList(), its, subs.toList(), prep, cook)
        )
        toast(ctx, "Receta guardada")
        Repo.screen = Screen.Detail(rid)
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            left = { IconBtn(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Volver") { Repo.back() } },
            title = if (id == null) "Nueva receta" else "Editar receta",
            credit = null,
            right = { IconBtn(Icons.Filled.Check, "Guardar", p.ac) { save() } }
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)
        ) {
            Field(name, { name = it }, "Nombre de la receta", Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt("Porciones", color = p.mu, size = 14, modifier = Modifier.weight(1f))
                Field(portions, { v -> portions = v.filter { c -> c.isDigit() } }, "4", Modifier.width(90.dp), numeric = true)
            }

            SectionTitle("Detalles")
            Txt("Dificultad: ${dif.roundToInt()}/10", color = p.mu, size = 14)
            Slider(
                value = dif,
                onValueChange = { dif = it },
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(
                    thumbColor = p.ac, activeTrackColor = p.ac, inactiveTrackColor = p.off,
                    activeTickColor = p.ac, inactiveTickColor = p.off
                )
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Txt("Tiempo total", color = p.mu, size = 14, modifier = Modifier.weight(1f))
                Field(hours, { v -> hours = v.filter { c -> c.isDigit() } }, "0", Modifier.width(64.dp), numeric = true)
                Txt("h", color = p.mu, size = 14)
                Field(mins, { v -> mins = v.filter { c -> c.isDigit() } }, "0", Modifier.width(64.dp), numeric = true)
                Txt("min", color = p.mu, size = 14)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt("Valoración", color = p.mu, size = 14, modifier = Modifier.weight(1f))
                Stars(rate, 32.dp) { rate = it }
            }

            SectionTitle("Etiquetas")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Repo.tags.forEach { g ->
                    Chip(g.name, g.id in tags) { if (g.id in tags) tags.remove(g.id) else tags.add(g.id) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(newTag, { newTag = it }, "Nueva etiqueta", Modifier.weight(1f))
                Btn("Agregar", filled = false) {
                    val v = newTag.trim()
                    if (v.isNotEmpty()) {
                        val g = Repo.ensureTag(v)
                        if (g.id !in tags) tags.add(g.id)
                        newTag = ""
                    }
                }
            }

            SectionTitle("Ingredientes")
            items.forEachIndexed { i, d ->
                key(d) {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Field(
                            d.txt,
                            { v -> d.txt = v; d.ing = Repo.findIng(v)?.id },
                            "Escribí el ingrediente…",
                            Modifier.fillMaxWidth().onFocusChanged { s ->
                                if (s.isFocused) focused = i else if (focused == i) focused = -1
                            }
                        )
                        val q = nrm(d.txt)
                        if (focused == i && q.isNotEmpty() && d.ing == null) {
                            val m = Repo.ings.filter { nrm(it.name).contains(q) }.take(6)
                            val shape = RoundedCornerShape(10.dp)
                            Column(Modifier.fillMaxWidth().padding(top = 4.dp).clip(shape).background(p.sf).border(1.dp, p.ln, shape)) {
                                m.forEach { g ->
                                    Row(
                                        Modifier.fillMaxWidth().clickable {
                                            d.txt = g.name
                                            d.ing = g.id
                                            d.unit = g.unit
                                            focus.clearFocus()
                                        }.padding(12.dp)
                                    ) {
                                        Txt(g.name, modifier = Modifier.weight(1f))
                                        Txt(g.unit, color = p.mu, size = 14)
                                    }
                                }
                                Txt(
                                    "＋ Crear «${d.txt.trim()}»",
                                    color = p.ac, bold = true,
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        val g = Repo.ensureIng(d.txt, d.unit)
                                        d.ing = g.id
                                        d.txt = g.name
                                        focus.clearFocus()
                                    }.padding(12.dp)
                                )
                            }
                        }
                        Row(
                            Modifier.padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Field(
                                d.qty,
                                { v -> d.qty = v.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                                "Cant.", Modifier.width(90.dp), numeric = true
                            )
                            UnitButton(d.unit, Modifier.weight(1f)) { unitFor = i }
                            IconBtn(Icons.Filled.Delete, "Quitar", p.dg) { items.removeAt(i) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Btn("＋ Agregar ingrediente", filled = false) { items.add(DItem(null, "", "1", "g")) }

            SectionTitle("Incluye otras recetas")
            subs.forEachIndexed { i, sid ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Txt(Repo.recipe(sid)?.name ?: "?", modifier = Modifier.weight(1f))
                    IconBtn(Icons.Filled.Delete, "Quitar", p.dg) { subs.removeAt(i) }
                }
            }
            Spacer(Modifier.height(6.dp))
            Btn("＋ Incluir receta…", filled = false) { pickSub = true }

            SectionTitle("Preparación")
            Txt("Cada línea es un paso del checklist.", color = p.mu, size = 14)
            Spacer(Modifier.height(6.dp))
            Field(prep, { prep = it }, "Un paso por línea", Modifier.fillMaxWidth(), singleLine = false, minLines = 4)

            SectionTitle("Cocción")
            Field(cook, { cook = it }, "Temperatura, tiempo…", Modifier.fillMaxWidth(), singleLine = false, minLines = 3)

            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("Guardar receta", Modifier.weight(1f)) { save() }
                if (id != null) {
                    Btn(if (confirmDel) "¿Seguro? Tocar otra vez" else "Borrar", filled = false, danger = true) {
                        if (!confirmDel) confirmDel = true
                        else {
                            Repo.deleteRecipe(id)
                            Repo.screen = Screen.Home
                        }
                    }
                }
            }
        }
    }

    if (unitFor >= 0) {
        PickDialog("Unidad", UNITS, { idx ->
            items.getOrNull(unitFor)?.unit = UNITS[idx]
            unitFor = -1
        }, { unitFor = -1 })
    }
    if (pickSub) {
        val cands = Repo.recipes.filter { it.id != id && it.id !in subs && (id == null || id !in it.subs) }
        PickDialog("Incluir receta", cands.map { it.name }, { idx ->
            subs.add(cands[idx].id)
            pickSub = false
        }, { pickSub = false })
    }
}

// ======================= INGREDIENTES / ETIQUETAS =======================

@Composable
fun ManageScreen(isIngs: Boolean) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    var newName by remember { mutableStateOf("") }
    var newUnit by remember { mutableStateOf("g") }
    var editing by remember { mutableStateOf<String?>(null) }
    var editName by remember { mutableStateOf("") }
    var editUnit by remember { mutableStateOf("g") }
    var pickUnit by remember { mutableStateOf(0) }
    val label = if (isIngs) "Ingredientes" else "Etiquetas"
    val rows = if (isIngs) Repo.ings.map { Triple(it.id, it.name, it.unit) } else Repo.tags.map { Triple(it.id, it.name, "") }
    val shape = RoundedCornerShape(14.dp)

    Column(Modifier.fillMaxSize()) {
        TopBar(
            left = {
                Row(
                    Modifier.clip(RoundedCornerShape(10.dp)).clickable { Repo.back() }.padding(end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Volver", tint = p.tx, modifier = Modifier.size(32.dp))
                    Txt(label, size = 20, bold = true)
                }
            },
            title = "",
            credit = null,
            right = {}
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Field(newName, { newName = it }, if (isIngs) "Nuevo ingrediente" else "Nueva etiqueta", Modifier.weight(1f))
                if (isIngs) UnitButton(newUnit, Modifier.width(110.dp)) { pickUnit = 1 }
                Btn("Agregar") {
                    val v = newName.trim()
                    if (v.isNotEmpty()) {
                        val dup = if (isIngs) Repo.findIng(v) != null else Repo.findTag(v) != null
                        if (dup) toast(ctx, "Ya existe")
                        else {
                            if (isIngs) Repo.ensureIng(v, newUnit) else Repo.ensureTag(v)
                            newName = ""
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Txt("Tocá un elemento para editarlo.", color = p.mu, size = 14)
            Spacer(Modifier.height(4.dp))
            rows.forEach { (rid, rname, runit) ->
                if (editing == rid) {
                    Column(
                        Modifier.padding(vertical = 6.dp).fillMaxWidth().clip(shape).background(p.sf).border(1.dp, p.ln, shape).padding(12.dp)
                    ) {
                        Field(editName, { editName = it }, "Nombre", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isIngs) UnitButton(editUnit, Modifier.weight(1f)) { pickUnit = 2 }
                            else Spacer(Modifier.weight(1f))
                            Btn("Guardar") {
                                if (editName.isNotBlank()) {
                                    if (isIngs) Repo.updateIng(rid, editName, editUnit) else Repo.updateTag(rid, editName)
                                    editing = null
                                }
                            }
                            IconBtn(Icons.Filled.Delete, "Borrar", p.dg) {
                                if (isIngs) {
                                    if (Repo.deleteIng(rid)) editing = null else toast(ctx, "Está en uso en una receta")
                                } else {
                                    Repo.deleteTag(rid)
                                    editing = null
                                }
                            }
                        }
                    }
                } else {
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                editing = rid
                                editName = rname
                                editUnit = runit.ifEmpty { "g" }
                            }.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Txt(rname)
                            Txt(runit, color = p.mu, size = 14)
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(p.ln))
                    }
                }
            }
        }
    }

    if (pickUnit != 0) {
        PickDialog("Unidad", UNITS, { i ->
            if (pickUnit == 1) newUnit = UNITS[i] else editUnit = UNITS[i]
            pickUnit = 0
        }, { pickUnit = 0 })
    }
}
