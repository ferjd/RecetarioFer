package com.fernandodiaz.recetario

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.StarHalf
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun Txt(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalPal.current.tx,
    size: Int = 16,
    bold: Boolean = false,
    strike: Boolean = false,
    align: TextAlign? = null
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size.sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        textDecoration = if (strike) TextDecoration.LineThrough else null,
        textAlign = align
    )
}

@Composable
fun IconBtn(icon: ImageVector, desc: String, tint: Color = LocalPal.current.tx, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = desc, tint = tint)
    }
}

@Composable
fun AppIcon() {
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF3F6B4E))) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun TopBar(left: @Composable () -> Unit, title: String, credit: String?, right: @Composable () -> Unit) {
    val p = LocalPal.current
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.defaultMinSize(minWidth = 48.dp), contentAlignment = Alignment.CenterStart) { left() }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            if (title.isNotEmpty()) Txt(title, size = 20, bold = true)
            if (credit != null) Txt(credit, color = p.mu, size = 11)
        }
        Row(
            Modifier.defaultMinSize(minWidth = 48.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) { right() }
    }
}

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(10.dp)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = singleLine,
        minLines = minLines,
        textStyle = TextStyle(color = p.tx, fontSize = 16.sp),
        cursorBrush = SolidColor(p.ac),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
        modifier = modifier,
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().clip(shape).background(p.sf).border(1.dp, p.ln, shape)
                    .padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                if (value.isEmpty()) Txt(hint, color = p.mu)
                inner()
            }
        }
    )
}

@Composable
fun Chip(text: String, sel: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.clip(shape).background(if (sel) p.ac2 else p.sf)
            .border(1.dp, if (sel) p.ac else p.ln, shape)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Txt(text, color = if (sel) p.ac else p.tx, size = 14)
    }
}

@Composable
fun SmallTag(text: String) {
    val p = LocalPal.current
    Box(Modifier.clip(RoundedCornerShape(50)).background(p.ac2).padding(horizontal = 9.dp, vertical = 1.dp)) {
        Txt(text, color = p.ac, size = 12)
    }
}

@Composable
fun Btn(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(10.dp)
    val deco = if (filled) Modifier.background(p.ac, shape) else Modifier.border(1.dp, p.ln, shape)
    Box(
        modifier.clip(shape).then(deco).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Txt(text, color = if (filled) p.on else if (danger) p.dg else p.tx, bold = filled)
    }
}

@Composable
fun UnitButton(unit: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier.clip(shape).background(p.sf).border(1.dp, p.ln, shape).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Txt(unit, modifier = Modifier.weight(1f))
        Txt("▾", color = p.mu)
    }
}

@Composable
fun Fab(modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(
        modifier.size(62.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(p.ac)
            .border(4.dp, p.ac2, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = Icons.Filled.Add, contentDescription = "Nueva receta", tint = p.on, modifier = Modifier.size(30.dp))
    }
}

@Composable
fun ViewToggle(grouped: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(
        Modifier.size(46.dp).clip(CircleShape).background(p.ac).border(3.dp, p.ac2, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(if (grouped) R.drawable.ic_sep else R.drawable.ic_grp),
            contentDescription = if (grouped) "Ver separado por receta" else "Ver agrupado por sección",
            tint = p.on,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun RoundBtn(text: String, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(p.sf).border(1.dp, p.ln, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Txt(text, color = p.ac, size = 22)
    }
}

@Composable
fun Stars(rate: Double, size: Dp = 18.dp, onRate: ((Double) -> Unit)? = null) {
    val p = LocalPal.current
    Row {
        for (i in 1..5) {
            Box(Modifier.size(size)) {
                val icon = when {
                    rate >= i -> Icons.Filled.Star
                    rate >= i - 0.5 -> Icons.Filled.StarHalf
                    else -> Icons.Filled.StarBorder
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (rate >= i - 0.5) p.st else p.off,
                    modifier = Modifier.fillMaxSize()
                )
                if (onRate != null) {
                    Row(Modifier.fillMaxSize()) {
                        Box(
                            Modifier.weight(1f).fillMaxHeight()
                                .clickable { onRate(if (rate == i - 0.5) 0.0 else i - 0.5) }
                        )
                        Box(
                            Modifier.weight(1f).fillMaxHeight()
                                .clickable { onRate(if (rate == i.toDouble()) 0.0 else i.toDouble()) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Bars(v: Int) {
    val p = LocalPal.current
    Row(
        Modifier.height(20.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (i in 0 until 10) {
            Box(
                Modifier.width(4.dp).height((5 + i * 1.6f).dp).clip(RoundedCornerShape(2.dp))
                    .background(if (i < v) p.ac else p.off)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Meta(r: Recipe) {
    val p = LocalPal.current
    FlowRow(
        modifier = Modifier.padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Filled.Schedule, contentDescription = null, tint = p.mu, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Txt(fmtTime(r.time), color = p.mu, size = 14)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Bars(r.dif)
            Spacer(Modifier.width(6.dp))
            Txt("${r.dif}/10", color = p.mu, size = 14)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Stars(r.rate)
            if (r.rate > 0) {
                Spacer(Modifier.width(6.dp))
                Txt(rateStr(r.rate), color = p.mu, size = 14)
            }
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    val p = LocalPal.current
    Txt(text.uppercase(), color = p.ac, size = 12, bold = true, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
}

@Composable
fun CheckRow(done: Boolean, text: AnnotatedString, onToggle: () -> Unit) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(7.dp)
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                Modifier.size(22.dp).clip(shape).background(if (done) p.ac else Color.Transparent).border(2.dp, p.ac, shape),
                contentAlignment = Alignment.Center
            ) {
                if (done) Icon(imageVector = Icons.Filled.Check, contentDescription = null, tint = p.on, modifier = Modifier.size(15.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = text,
                color = if (done) p.mu else p.tx,
                fontSize = 16.sp,
                textDecoration = if (done) TextDecoration.LineThrough else null,
                modifier = Modifier.weight(1f)
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.ln))
    }
}

@Composable
fun Sheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(16.dp)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(shape).background(p.sf).border(1.dp, p.ln, shape).padding(16.dp),
            content = content
        )
    }
}

@Composable
fun MenuItem(text: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(12.dp)) {
        Txt(text)
    }
}

@Composable
fun PickDialog(title: String, options: List<String>, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    Sheet(onDismiss) {
        Txt(title, size = 18, bold = true)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
            options.forEachIndexed { i, o -> MenuItem(o) { onPick(i) } }
        }
    }
}
