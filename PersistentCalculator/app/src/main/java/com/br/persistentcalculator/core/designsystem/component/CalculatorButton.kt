package com.br.persistentcalculator.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme

@Composable
fun CalculatorButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle(
        background = CalculatorTheme.colors.keySurface,
        color = CalculatorTheme.colors.content,
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
    ),
    contentDescription: String? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                if (style.background != Color.Unspecified) {
                    style.background
                } else {
                    CalculatorTheme.colors.keySurface
                },
            )
            // Com toque longo, o TalkBack anuncia [onLongClickLabel] como ação ("tocar duas vezes e segurar").
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = onLongClickLabel)
            .semantics {
                this.role = Role.Button
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .padding(vertical = KeyLabel.VERTICAL_PADDING),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = style.copy(background = Color.Unspecified),
            maxLines = 1,
            autoSize = if (style.fontSize.isSpecified) {
                TextAutoSize.StepBased(minFontSize = KeyLabel.MIN_FONT_SIZE, maxFontSize = style.fontSize)
            } else {
                null
            },
        )
    }
}

/**
 * O rótulo usa a fonte pedida e só encolhe se ela não couber na tecla (teclado de linhas baixas, fonte do sistema grande).
 * Antes, um padding vertical fixo de 12 dp com fonte de 28 a 32 sp pedia linhas de ~62 dp, e o texto era cortado nas menores.
 */
private object KeyLabel {
    val VERTICAL_PADDING = 4.dp
    val MIN_FONT_SIZE = 10.sp
}

@Composable
fun <T> CalculatorButton(
    text: String,
    onClick: (T) -> Unit,
    param: T,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle(
        background = CalculatorTheme.colors.keySurface,
        color = CalculatorTheme.colors.content,
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
    ),
    contentDescription: String? = null,
) {
    CalculatorButton(
        text = text,
        onClick = { onClick(param) },
        modifier = modifier,
        style = style,
        contentDescription = contentDescription,
    )
}

@Composable
fun CalculatorIconButton(
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = CalculatorTheme.colors.keySurface,
    contentDescription: String? = null,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics {
                this.role = Role.Button
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}

@PreviewLightDark
@Composable
private fun CalculatorButtonNumberPreview() {
    PersistentCalculatorTheme {
        CalculatorButton(
            text = "7",
            onClick = {},
            style = TextStyle(
                background = CalculatorTheme.colors.keySurface,
                color = CalculatorTheme.colors.content,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
            ),
            modifier = Modifier.size(64.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun CalculatorButtonOperatorPreview() {
    PersistentCalculatorTheme {
        CalculatorButton(
            text = "+",
            onClick = {},
            style = TextStyle(
                background = CalculatorTheme.colors.keySurface,
                color = CalculatorTheme.colors.accent,
                fontSize = 32.sp,
                fontWeight = FontWeight.Medium,
            ),
            modifier = Modifier.size(64.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun CalculatorIconButtonPreview() {
    PersistentCalculatorTheme {
        CalculatorIconButton(
            icon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_backspace),
                    contentDescription = null,
                    tint = CalculatorTheme.colors.content,
                    modifier = Modifier.size(24.dp),
                )
            },
            onClick = {},
            backgroundColor = CalculatorTheme.colors.keySurface,
            contentDescription = stringResource(R.string.backspace),
            modifier = Modifier.size(64.dp),
        )
    }
}
