package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Lightweight, dependency-free formatted text renderer for Gemini replies.
 * Handles headings (#), bullets (- / * / •), numbered steps, bold (**text**),
 * inline code (`code`), and horizontal ledger/journal code blocks cleanly.
 */
@Composable
fun AiFormattedText(
    text: String,
    textColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val lines = remember(text) { text.replace("\r\n", "\n").split("\n") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        var i = 0
        while (i < lines.size) {
            val rawLine = lines[i]
            val trimmed = rawLine.trim()

            // Fenced code / table block
            if (trimmed.startsWith("```")) {
                val blockLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    blockLines.add(lines[i])
                    i++
                }
                i++ // skip closing fence
                if (blockLines.isNotEmpty()) {
                    Text(
                        text = blockLines.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 18.sp
                        ),
                        color = textColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.08f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                continue
            }

            if (trimmed.isEmpty()) {
                i++
                continue
            }

            when {
                trimmed.startsWith("### ") || trimmed.startsWith("## ") || trimmed.startsWith("# ") -> {
                    val headingText = trimmed.removePrefix("### ").removePrefix("## ").removePrefix("# ")
                    Text(
                        text = parseInlineFormatting(headingText, accentColor),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = textColor,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                    val itemText = trimmed.drop(2).trimStart()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                        Text(
                            text = parseInlineFormatting(itemText, accentColor),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                else -> {
                    Text(
                        text = parseInlineFormatting(trimmed, accentColor),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                        color = textColor
                    )
                }
            }
            i++
        }
    }
}

private fun parseInlineFormatting(input: String, accentColor: Color): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < input.length) {
            when {
                input.startsWith("**", idx) -> {
                    val end = input.indexOf("**", idx + 2)
                    if (end != -1) {
                        val boldContent = input.substring(idx + 2, end)
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(boldContent)
                        pop()
                        idx = end + 2
                    } else {
                        append("**")
                        idx += 2
                    }
                }

                input[idx] == '`' -> {
                    val end = input.indexOf('`', idx + 1)
                    if (end != -1) {
                        val codeContent = input.substring(idx + 1, end)
                        pushStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor
                            )
                        )
                        append(codeContent)
                        pop()
                        idx = end + 1
                    } else {
                        append('`')
                        idx++
                    }
                }

                else -> {
                    append(input[idx])
                    idx++
                }
            }
        }
    }
}
