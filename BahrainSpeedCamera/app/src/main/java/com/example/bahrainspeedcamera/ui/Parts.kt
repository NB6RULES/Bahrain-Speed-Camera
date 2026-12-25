package com.example.bahrainspeedcamera.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.bahrainspeedcamera.engine.AnnouncementPlanner
import com.example.bahrainspeedcamera.theme.NumberStyle
import com.example.bahrainspeedcamera.theme.Sign
import java.util.Locale

/** Round speed-limit sign. The number scales with the sign, not with the phone's font size. */
@Composable
fun LimitSign(limit: Int, size: Dp, modifier: Modifier = Modifier, outlined: Boolean = false) {
    Box(
        modifier.size(size).clip(CircleShape).background(Color.White).padding(if (outlined) 3.dp else 0.dp).border(size * 0.11f, Sign.Red, CircleShape)
            .clearAndSetSemantics { contentDescription = "Limit $limit" },
        contentAlignment = Alignment.Center,
    ) {
        val textSize = with(LocalDensity.current) { (size * if (limit >= 100) 0.4f else 0.48f).toSp() }
        Text("$limit", style = NumberStyle, fontSize = textSize, lineHeight = textSize, color = Color.Black, softWrap = false)
    }
}

@Composable
fun Section(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().padding(top = 28.dp)) {
        Text(
            title, style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 10.dp).semantics { heading() },
        )
        content()
    }
}

@Composable
fun <T> Choices(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().selectableGroup().border(1.dp, Sign.Line, RoundedCornerShape(10.dp)).padding(3.dp),
    ) {
        for ((value, label) in options) {
            val on = value == selected
            Box(
                Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(8.dp))
                    .background(if (on) Color.White else Color.Transparent)
                    .selectable(on, role = Role.RadioButton) { onSelect(value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
                    color = if (on) Sign.Night else Sign.Ink,
                )
            }
        }
    }
}

@Composable
fun SettingLabel(title: String, detail: String? = null, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Sign.Soft)
    }
}

@Composable
fun ToggleRow(title: String, detail: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingLabel(title, detail, Modifier.weight(1f))
        Spacer(Modifier.width(16.dp))
        Switch(
            checked, onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Sign.Night, checkedTrackColor = Sign.Clear, checkedBorderColor = Sign.Clear,
                uncheckedThumbColor = Sign.Soft, uncheckedTrackColor = Sign.Night, uncheckedBorderColor = Sign.Line,
            ),
        )
    }
}

@Composable
fun MainButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) = Button(
    onClick, modifier.heightIn(min = 50.dp), enabled, RoundedCornerShape(10.dp),
    ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Sign.Night),
) { Text(text, style = MaterialTheme.typography.labelLarge) }

@Composable
fun SideButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) = OutlinedButton(
    onClick, modifier.heightIn(min = 50.dp), enabled, RoundedCornerShape(10.dp),
    ButtonDefaults.outlinedButtonColors(contentColor = Sign.Ink), border = BorderStroke(1.dp, Sign.Line),
) { Text(text, style = MaterialTheme.typography.labelLarge) }

@Composable
fun ButtonRow(content: @Composable () -> Unit) =
    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { content() }

fun distanceText(meters: Float): String =
    if (meters < 995f) "${AnnouncementPlanner.spoken(meters).coerceAtMost(950)} m"
    else String.format(Locale.US, if (meters < 10000f) "%.1f km" else "%,.0f km", meters / 1000f)
