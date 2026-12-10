package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.ui.theme.YpColor

/**
 * One sizing standard for forms. Every screen takes these values from here, so a button is always
 * the same height and width as the field above it, and the next screen inherits the same look.
 */
object YpDs {
    val ControlHeight = 56.dp      // every button and every single-line field
    val TextAreaMin = 120.dp       // every multiline field
    val Radius = 14.dp             // buttons, fields, cards' inner controls
    val CardRadius = 18.dp
    val Border = 1.dp              // fields and outlined buttons
    val Inset = 16.dp              // screen edge and card inner padding
    val LabelGap = 6.dp            // label to its field
    val FieldGap = 12.dp           // field to next label, field to button
    val ButtonGap = 14.dp          // last field to the button under it
    val InlineGap = 8.dp           // field and button side by side
    val LabelSize = 12.sp
    val NoteSize = 11.sp
    val Shape = RoundedCornerShape(Radius)
}

@Composable
fun YpLabel(text: String) {
    Text(text, color = YpColor.TextMuted, fontSize = YpDs.LabelSize, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(YpDs.LabelGap))
}

@Composable
fun YpNote(text: String, color: Color = YpColor.TextMuted) {
    Text(text, color = color, fontSize = YpDs.NoteSize)
}

@Composable
private fun ypFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = YpColor.Text,
    unfocusedTextColor = YpColor.Text,
    cursorColor = YpColor.Mint,
    unfocusedBorderColor = YpColor.BorderOutline,
    focusedBorderColor = YpColor.Mint
)

@Composable
fun YpField(label: String, value: String, onChange: (String) -> Unit, kb: KeyboardType = KeyboardType.Text, secret: Boolean = false) {
    YpLabel(label)
    YpFieldBox(value, onChange, Modifier.fillMaxWidth(), kb, secret)
}

/** The bare single-line field, used on its own or beside a button. */
@Composable
fun YpFieldBox(
    value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    kb: KeyboardType = KeyboardType.Text, secret: Boolean = false, placeholder: String? = null
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true,
        modifier = modifier.height(YpDs.ControlHeight), shape = YpDs.Shape, colors = ypFieldColors(),
        placeholder = placeholder?.let { { Text(it, fontSize = 13.sp) } },
        keyboardOptions = KeyboardOptions(keyboardType = kb),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None
    )
}

@Composable
fun YpTextArea(label: String?, value: String, onChange: (String) -> Unit, placeholder: String? = null, counter: String? = null) {
    if (label != null) YpLabel(label)
    OutlinedTextField(
        value = value, onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().heightIn(min = YpDs.TextAreaMin), minLines = 4, maxLines = 8,
        shape = YpDs.Shape, colors = ypFieldColors(),
        placeholder = placeholder?.let { { Text(it, fontSize = 13.sp) } },
        supportingText = counter?.let { { Text(it, fontSize = YpDs.NoteSize, color = YpColor.TextMuted) } }
    )
}

@Composable
fun YpPrimaryButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.height(YpDs.ControlHeight),
        shape = YpDs.Shape,
        colors = ButtonDefaults.buttonColors(containerColor = YpColor.MintDark, contentColor = Color.White)
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

@Composable
fun YpSecondaryButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, enabled = enabled, modifier = modifier.height(YpDs.ControlHeight),
        shape = YpDs.Shape, border = BorderStroke(YpDs.Border, YpColor.BorderOutline)
    ) { Text(text, color = YpColor.MintDark, fontWeight = FontWeight.SemiBold) }
}

/** Field with a button beside it: same height, same radius. */
@Composable
fun YpFieldWithButton(
    value: String, onChange: (String) -> Unit, placeholder: String?, buttonText: String,
    buttonEnabled: Boolean, onButton: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(YpDs.InlineGap)) {
        YpFieldBox(value, onChange, Modifier.weight(1f), placeholder = placeholder)
        YpPrimaryButton(buttonText, buttonEnabled, Modifier, onButton)
    }
}
