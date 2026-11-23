package com.fernandodiaz.recetario

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.Normalizer
import java.util.UUID

val UNITS = listOf("g", "kg", "ml", "l", "cc", "cda", "cdita", "taza", "unidad", "pizca", "a gusto")

data class Ing(val id: String, val name: String, val unit: String)
data class Tag(val id: String, val name: String)
data class Item(val ing: String, val qty: Double, val unit: String)
data class Recipe(
    val id: String,
    val name: String,
    val portions: Int,
    val dif: Int,
    val time: Int,
    val rate: Double,
    val tags: List<String>,
    val items: List<Item>,
    val subs: List<String>,
    val prep: String,
    val cook: String
)

sealed class Screen {
    object Home : Screen()
    data class Detail(val id: String) : Screen()
    data class Edit(val id: String?) : Screen()
    data class Manage(val ings: Boolean) : Screen()
}

data class Block(
    val title: String,
    val main: Boolean,
    val items: List<Pair<String, String>>,
    val prep: List<String>,
    val cook: List<String>
)

// ---------- utilidades ----------

fun nrm(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase().trim()

fun newId(): String = UUID.randomUUID().toString().take(8)

fun lines(s: String): List<String> = s.split("\n").map { it.trim() }.filter { it.isNotEmpty() }

fun fmtNum(v: Double): String {
    if (v >= 10) return Math.round(v).toString()
    val w = Math.floor(v).toInt()
    val f = v - w
    val fr = listOf(0.0 to "", 0.25 to "¼", 1.0 / 3 to "⅓", 0.5 to "½", 2.0 / 3 to "⅔", 0.75 to "¾", 1.0 to "")
    val best = fr.minByOrNull { Math.abs(f - it.first) }!!
    if (Math.abs(f - best.first) < 0.04) {
        val whole = w + (if (best.first == 1.0) 1 else 0)
        val s = (if (whole > 0) whole.toString() else "") + best.second
        return if (s.isEmpty()) "0" else s
    }
    return (Math.round(v * 10) / 10.0).toString().replace('.', ',')
}

fun fmtQty(q: Double): String = if (q % 1.0 == 0.0) q.toLong().toString() else q.toString()

fun fmtTime(m: Int): String =
    if (m < 60) "$m min" else "${m / 60} h" + (if (m % 60 > 0) " ${m % 60} min" else "")

fun rateStr(r: Double): String = if (r % 1.0 == 0.0) r.toInt().toString() else r.toString()

fun itemParts(i: Item, k: Double): Pair<String, String> {
    val n = Repo.ing(i.ing)?.name ?: "?"
    return if (i.unit == "a gusto") "" to "$n (a gusto)" else "${fmtNum(i.qty * k)} ${i.unit}" to n
}

fun blocks(r: Recipe, k: Double, depth: Int = 0, main: Boolean = true): List<Block> {
    val out = mutableListOf<Block>()
    if (depth < 4) {
        r.subs.forEach { sid ->
            val x = Repo.recipe(sid)
            if (x != null) out.addAll(blocks(x, k, depth + 1, false))
        }
    }
    out.add(Block(r.name, main, r.items.map { itemParts(it, k) }, lines(r.prep), lines(r.cook)))
    return out
}

fun plainText(r: Recipe, portions: Int): String {
    val k = portions.toDouble() / r.portions
    val bl = blocks(r, k)
    val multi = bl.size > 1
    val sb = StringBuilder()
    sb.append("*${r.name}*\n")
    sb.append("Porciones: $portions · Tiempo: ${fmtTime(r.time)} · Dificultad: ${r.dif}/10")
    if (r.rate > 0) sb.append(" · Valoración: ${rateStr(r.rate)}/5")
    sb.append("\n")
    if (r.tags.isNotEmpty()) sb.append("Etiquetas: ${r.tags.joinToString(", ") { Repo.tagName(it) }}\n")
 
    fun sect(h: String, c: List<String>) {
        if (c.isEmpty()) return
        sb.append("\n").append(if (multi) "_${h}_" else "*$h*").append("\n")
        sb.append(c.joinToString("\n")).append("\n")
    }
 
    // Mismo orden que la vista principal: cada receta con sus ingredientes,
    // preparación y cocción; la receta principal al final.
    bl.forEach { b ->
        if (multi) sb.append("\n*${b.title.uppercase()}*\n")
        sect("Ingredientes", b.items.map { "• " + (it.first + " " + it.second).trim() })
        sect("Preparación", b.prep.mapIndexed { i, x -> "${i + 1}. $x" })
        sect("Cocción", b.cook)
    }
    return sb.toString().trim()
}

private fun JSONArray.objs(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
private fun JSONArray.strs(): List<String> = (0 until length()).map { getString(it) }

// ---------- repositorio ----------

object Repo {
    var ings by mutableStateOf(listOf<Ing>())
    var tags by mutableStateOf(listOf<Tag>())
    var recipes by mutableStateOf(listOf<Recipe>())
    var theme by mutableStateOf("dark")
    var screen by mutableStateOf<Screen>(Screen.Home)

    private var inited = false
    private lateinit var ctx: Context
    private lateinit var file: File

    fun init(context: Context) {
        if (inited) return
        inited = true
        ctx = context.applicationContext
        file = File(ctx.filesDir, "recetario.json")
        theme = ctx.getSharedPreferences("recetario", Context.MODE_PRIVATE).getString("theme", "dark") ?: "dark"
        val ok = try {
            if (file.exists()) {
                load(file.readText())
                true
            } else false
        } catch (e: Exception) {
            false
        }
        if (!ok) {
            seed()
            save()
        }
    }

    fun changeTheme(t: String) {
        theme = t
        ctx.getSharedPreferences("recetario", Context.MODE_PRIVATE).edit().putString("theme", t).apply()
    }

    fun back() {
        val s = screen
        screen = if (s is Screen.Edit && s.id != null) Screen.Detail(s.id) else Screen.Home
    }

    // --- consultas ---
    fun recipe(id: String): Recipe? = recipes.firstOrNull { it.id == id }
    fun ing(id: String): Ing? = ings.firstOrNull { it.id == id }
    fun tagName(id: String): String = tags.firstOrNull { it.id == id }?.name ?: ""
    fun findIng(name: String): Ing? = ings.firstOrNull { nrm(it.name) == nrm(name) }
    fun findTag(name: String): Tag? = tags.firstOrNull { nrm(it.name) == nrm(name) }

    // --- recetas ---
    fun saveRecipe(r: Recipe) {
        recipes = if (recipes.any { it.id == r.id }) recipes.map { if (it.id == r.id) r else it } else recipes + r
        save()
    }

    fun deleteRecipe(id: String) {
        recipes = recipes.filter { it.id != id }.map { r -> r.copy(subs = r.subs.filter { it != id }) }
        save()
    }

    // --- ingredientes ---
    fun ensureIng(name: String, unit: String): Ing {
        val ex = findIng(name)
        if (ex != null) return ex
        val g = Ing(newId(), name.trim(), unit)
        ings = ings + g
        save()
        return g
    }

    fun updateIng(id: String, name: String, unit: String) {
        ings = ings.map { if (it.id == id) it.copy(name = name.trim(), unit = unit) else it }
        save()
    }

    fun deleteIng(id: String): Boolean {
        if (recipes.any { r -> r.items.any { it.ing == id } }) return false
        ings = ings.filter { it.id != id }
        save()
        return true
    }

    // --- etiquetas ---
    fun ensureTag(name: String): Tag {
        val ex = findTag(name)
        if (ex != null) return ex
        val t = Tag(newId(), name.trim())
        tags = tags + t
        save()
        return t
    }

    fun updateTag(id: String, name: String) {
        tags = tags.map { if (it.id == id) it.copy(name = name.trim()) else it }
        save()
    }

    fun deleteTag(id: String) {
        tags = tags.filter { it.id != id }
        recipes = recipes.map { r -> r.copy(tags = r.tags.filter { it != id }) }
        save()
    }

    // --- exportar / importar ---
    fun exportJson(root: Recipe): String {
        val order = mutableListOf<Recipe>()
        fun walk(r: Recipe, depth: Int) {
            if (order.any { it.id == r.id } || depth > 5) return
            order.add(r)
            r.subs.forEach { s ->
                val y = recipe(s)
                if (y != null) walk(y, depth + 1)
            }
        }
        walk(root, 0)
        val arr = JSONArray()
        order.forEach { r ->
            val o = JSONObject()
            o.put("name", r.name)
            o.put("portions", r.portions)
            o.put("dif", r.dif)
            o.put("time", r.time)
            o.put("rate", r.rate)
            o.put("tags", JSONArray(r.tags.map { tagName(it) }))
            val ia = JSONArray()
            r.items.forEach { i ->
                ia.put(JSONObject().put("name", ing(i.ing)?.name ?: "?").put("qty", i.qty).put("unit", i.unit))
            }
            o.put("items", ia)
            o.put("subs", JSONArray(r.subs.mapNotNull { s -> order.indexOfFirst { it.id == s }.takeIf { it >= 0 } }))
            o.put("prep", r.prep)
            o.put("cook", r.cook)
            arr.put(o)
        }
        return JSONObject().put("app", "recetario").put("v", 1).put("root", 0).put("recipes", arr).toString()
    }

    /** Devuelve el id de la receta principal importada, o null si el texto no es válido. */
    fun importJson(text: String): String? {
        val o = try {
            JSONObject(text.trim())
        } catch (e: Exception) {
            return null
        }
        if (o.optString("app") != "recetario") return null
        val arr = o.optJSONArray("recipes") ?: return null
        if (arr.length() == 0) return null
        val ids = List(arr.length()) { newId() }
        val added = mutableListOf<Recipe>()
        for (idx in 0 until arr.length()) {
            val x = arr.getJSONObject(idx)
            val items = mutableListOf<Item>()
            val ia = x.optJSONArray("items")
            if (ia != null) {
                for (k in 0 until ia.length()) {
                    val a = ia.getJSONObject(k)
                    val nameI = a.optString("name")
                    if (nameI.isBlank()) continue
                    val u = a.optString("unit", "g").let { if (it in UNITS) it else "g" }
                    val g = ensureIng(nameI, u)
                    items.add(Item(g.id, a.optDouble("qty", 0.0), u))
                }
            }
            val tagIds = mutableListOf<String>()
            val ta = x.optJSONArray("tags")
            if (ta != null) {
                for (k in 0 until ta.length()) {
                    val tn = ta.getString(k)
                    if (tn.isNotBlank()) tagIds.add(ensureTag(tn).id)
                }
            }
            val subIds = mutableListOf<String>()
            val sa = x.optJSONArray("subs")
            if (sa != null) {
                for (k in 0 until sa.length()) {
                    val sid = ids.getOrNull(sa.getInt(k))
                    if (sid != null) subIds.add(sid)
                }
            }
            val base = x.optString("name", "Receta").ifBlank { "Receta" }
            var nm = base
            var c = 1
            while ((recipes + added).any { nrm(it.name) == nrm(nm) }) {
                c++
                nm = "$base ($c)"
            }
            added.add(
                Recipe(
                    ids[idx], nm,
                    x.optInt("portions", 1).coerceAtLeast(1),
                    x.optInt("dif", 1).coerceIn(1, 10),
                    x.optInt("time", 0).coerceAtLeast(0),
                    x.optDouble("rate", 0.0).coerceIn(0.0, 5.0),
                    tagIds, items, subIds,
                    x.optString("prep"), x.optString("cook")
                )
            )
        }
        recipes = recipes + added
        save()
        return ids[0]
    }

    // --- persistencia ---
    private fun load(text: String) {
        val o = JSONObject(text)
        ings = o.getJSONArray("ings").objs().map { Ing(it.getString("id"), it.getString("name"), it.getString("unit")) }
        tags = o.getJSONArray("tags").objs().map { Tag(it.getString("id"), it.getString("name")) }
        recipes = o.getJSONArray("recipes").objs().map { r ->
            Recipe(
                r.getString("id"), r.getString("name"), r.getInt("portions"), r.getInt("dif"), r.getInt("time"),
                r.getDouble("rate"),
                r.getJSONArray("tags").strs(),
                r.getJSONArray("items").objs().map { Item(it.getString("ing"), it.getDouble("qty"), it.getString("unit")) },
                r.getJSONArray("subs").strs(),
                r.getString("prep"), r.getString("cook")
            )
        }
    }

    fun save() {
        val o = JSONObject()
        val ia = JSONArray()
        ings.forEach { ia.put(JSONObject().put("id", it.id).put("name", it.name).put("unit", it.unit)) }
        o.put("ings", ia)
        val ta = JSONArray()
        tags.forEach { ta.put(JSONObject().put("id", it.id).put("name", it.name)) }
        o.put("tags", ta)
        val ra = JSONArray()
        recipes.forEach { r ->
            val items = JSONArray()
            r.items.forEach { i -> items.put(JSONObject().put("ing", i.ing).put("qty", i.qty).put("unit", i.unit)) }
            ra.put(
                JSONObject().put("id", r.id).put("name", r.name).put("portions", r.portions).put("dif", r.dif)
                    .put("time", r.time).put("rate", r.rate).put("tags", JSONArray(r.tags))
                    .put("subs", JSONArray(r.subs)).put("prep", r.prep).put("cook", r.cook).put("items", items)
            )
        }
        o.put("recipes", ra)
        try {
            file.writeText(o.toString())
        } catch (e: Exception) {
        }
    }

    private fun seed() {
        ings = listOf(
            "Harina 0000" to "g", "Azúcar" to "g", "Azúcar impalpable" to "g", "Manteca" to "g",
            "Huevos" to "unidad", "Yemas" to "unidad", "Claras" to "unidad", "Leche" to "ml",
            "Crema de leche" to "ml", "Agua" to "ml", "Aceite" to "ml", "Sal" to "pizca",
            "Jugo de limón" to "ml", "Ralladura de limón" to "cdita", "Maicena" to "g",
            "Polvo de hornear" to "cdita", "Esencia de vainilla" to "cc", "Cacao amargo" to "cda",
            "Miel" to "cda", "Levadura" to "g", "Cebolla" to "unidad", "Ajo" to "unidad",
            "Tomate" to "unidad", "Papa" to "unidad", "Queso rallado" to "g"
        ).mapIndexed { i, p -> Ing("i$i", p.first, p.second) }
        tags = listOf(
            "Desayuno / Merienda", "Almuerzo / Cena", "Repostería", "Panadería", "Postres",
            "Sopas", "Ensaladas", "Salsas", "Base"
        ).mapIndexed { i, n -> Tag("t$i", n) }

        fun i(n: String, q: Double): Item {
            val g = ings.first { it.name == n }
            return Item(g.id, q, g.unit)
        }
        fun t(n: String): String = tags.first { it.name == n }.id

        recipes = listOf(
            Recipe(
                "r1", "Masa sablée", 8, 4, 60, 4.0, listOf(t("Base"), t("Repostería")),
                listOf(i("Harina 0000", 200.0), i("Manteca", 100.0), i("Azúcar impalpable", 50.0), i("Yemas", 1.0)),
                emptyList(),
                "Mezclar la harina con la manteca fría hasta obtener un arenado.\nAgregar azúcar y yema, unir sin amasar.\nDescansar 30 min en heladera.\nEstirar y forrar un molde de 24 cm.",
                "Horno a 180 °C durante 20 min, en blanco."
            ),
            Recipe(
                "r2", "Crema de limón", 8, 3, 25, 4.0, listOf(t("Base"), t("Repostería")),
                listOf(
                    i("Jugo de limón", 150.0), i("Maicena", 40.0), i("Azúcar", 150.0),
                    i("Yemas", 4.0), i("Agua", 250.0), i("Manteca", 30.0)
                ),
                emptyList(),
                "Disolver la maicena en el agua y el jugo.\nAgregar azúcar y yemas.",
                "Cocinar a fuego bajo revolviendo hasta espesar (unos 8 min).\nSumar la manteca fuera del fuego."
            ),
            Recipe(
                "r3", "Merengue italiano", 8, 6, 20, 4.5, listOf(t("Base"), t("Repostería")),
                listOf(i("Claras", 4.0), i("Azúcar", 200.0), i("Agua", 60.0)),
                emptyList(),
                "Hacer un almíbar con azúcar y agua hasta punto bolita.\nVolcarlo en hilo sobre las claras batidas a nieve.",
                "Gratinar con soplete o en horno fuerte (220 °C) unos 4 min."
            ),
            Recipe(
                "r4", "Lemon pie", 8, 7, 150, 5.0, listOf(t("Postres"), t("Repostería"), t("Desayuno / Merienda")),
                emptyList(), listOf("r1", "r2", "r3"),
                "Rellenar la masa ya horneada con la crema de limón.\nCubrir con el merengue.",
                "Dorar el merengue y servir frío."
            ),
            Recipe(
                "r5", "Panqueques", 4, 2, 25, 3.5, listOf(t("Desayuno / Merienda")),
                listOf(i("Harina 0000", 150.0), i("Huevos", 2.0), i("Leche", 300.0), i("Sal", 1.0), i("Manteca", 20.0)),
                emptyList(),
                "Licuar o batir todos los ingredientes.\nDejar reposar 15 min.",
                "Sartén antiadherente caliente con una cucharada de manteca; 1 min por lado."
            )
        )
    }
}
