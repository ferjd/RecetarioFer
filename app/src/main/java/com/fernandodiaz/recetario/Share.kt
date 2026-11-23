package com.fernandodiaz.recetario

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

fun toast(ctx: Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

fun copyText(ctx: Context, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("receta", text))
    toast(ctx, "Receta copiada")
}

/** Genera un archivo .receta y abre el selector de apps de Android (WhatsApp, mail, etc.). */
fun shareFile(ctx: Context, r: Recipe) {
    val dir = File(ctx.cacheDir, "shared")
    dir.mkdirs()
    val safe = nrm(r.name).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "receta" }
    val f = File(dir, "$safe.receta")
    f.writeText(Repo.exportJson(r))
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
    val i = Intent(Intent.ACTION_SEND)
    i.type = "application/octet-stream"
    i.putExtra(Intent.EXTRA_STREAM, uri)
    i.putExtra(Intent.EXTRA_SUBJECT, r.name)
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(i, "Compartir receta"))
}

fun importText(ctx: Context, text: String): Boolean {
    val id = Repo.importJson(text)
    if (id != null) {
        toast(ctx, "Receta importada")
        Repo.screen = Screen.Detail(id)
    } else {
        toast(ctx, "Archivo o código no válido")
    }
    return id != null
}

fun importUri(ctx: Context, uri: Uri) {
    val text = try {
        ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
    } catch (e: Exception) {
        null
    }
    if (text == null) toast(ctx, "No se pudo leer el archivo") else importText(ctx, text)
}
