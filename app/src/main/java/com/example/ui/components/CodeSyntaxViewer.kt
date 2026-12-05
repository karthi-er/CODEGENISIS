package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

private val CODE_KEYWORDS = setOf(
    "def", "class", "import", "from", "return", "async", "await", "if", "else", "elif",
    "try", "except", "raise", "for", "in", "with", "as", "const", "let", "var",
    "function", "export", "default", "interface", "type", "SELECT", "CREATE", "TABLE",
    "FROM", "WHERE", "INSERT", "INTO", "VALUES", "RUN", "WORKDIR", "COPY", "CMD", "EXPOSE",
    "True", "False", "None", "true", "false", "null"
)

private val TOKEN_REGEX = Regex(
    """(#.*|//.*|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|\b\d+(?:\.\d+)?\b|\b[A-Za-z_][A-Za-z0-9_]*\b)"""
)

private fun highlightLine(line: String): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in TOKEN_REGEX.findAll(line)) {
        if (match.range.first > cursor) {
            append(line.substring(cursor, match.range.first))
        }
        val token = match.value
        val color = when {
            token.startsWith("#") || token.startsWith("//") -> TextMuted
            token.startsWith("\"") || token.startsWith("'") -> EmeraldSuccess
            token.first().isDigit() -> AmberWarning
            token in CODE_KEYWORDS -> ElectricCyan
            token.first().isUpperCase() -> CyanGlow
            else -> TextPrimary
        }
        withStyle(SpanStyle(color = color)) {
            append(token)
        }
        cursor = match.range.last + 1
    }
    if (cursor < line.length) {
        append(line.substring(cursor))
    }
}

@Composable
fun CodeSyntaxEditor(
    content: String,
    isEditable: Boolean,
    onContentChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lines = remember(content) { content.split('\n') }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MidnightNavy,
        border = BorderStroke(1.dp, BorderNavy)
    ) {
        if (isEditable) {
            Box(
                modifier = Modifier
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                BasicTextField(
                    value = content,
                    onValueChange = onContentChange,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = TextPrimary
                    ),
                    cursorBrush = SolidColor(ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .padding(10.dp)
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier
                        .background(Color.Transparent)
                        .padding(end = 10.dp)
                ) {
                    lines.forEachIndexed { idx, _ ->
                        Text(
                            text = "${idx + 1}".padStart(3, ' '),
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 18.sp,
                                color = TextMuted
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    lines.forEach { line ->
                        Text(
                            text = highlightLine(line),
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = TextPrimary
                            ),
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
