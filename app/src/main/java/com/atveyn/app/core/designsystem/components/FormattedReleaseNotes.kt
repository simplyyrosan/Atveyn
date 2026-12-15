package com.atveyn.app.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.core.designsystem.theme.AtveynTheme

/**
 * Renders GitHub Markdown release notes cleanly without raw `#`, `**`, or broken `?` emoji artifacts.
 */
@Composable
fun FormattedReleaseNotes(
    markdown: String,
    modifier: Modifier = Modifier,
    maxLinesPerBlock: Int = Int.MAX_VALUE
) {
    val palette = AtveynTheme.palette
    val lines = remember(markdown) {
        markdown
            .replace("\r\n", "\n")
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() && it != "---" && it != "***" }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        for (rawLine in lines) {
            val cleanedLine = rawLine
                .removePrefix(">")
                .trim()

            when {
                cleanedLine.startsWith("#") -> {
                    val heading = cleanedLine
                        .trimStart('#')
                        .trim()
                        .replace(Regex("^\\?+\\s*"), "")
                    if (heading.isNotBlank()) {
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                cleanedLine.startsWith("- ") || cleanedLine.startsWith("* ") || cleanedLine.startsWith("• ") -> {
                    val body = cleanedLine
                        .drop(2)
                        .trim()
                        .replace(Regex("^\\?+\\s*"), "")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = parseInlineMarkdown(
                                text = body,
                                boldColor = palette.textPrimary,
                                normalColor = palette.textSecondary
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 17.sp,
                            maxLines = maxLinesPerBlock
                        )
                    }
                }

                else -> {
                    val textBody = cleanedLine.replace(Regex("^\\?+\\s*"), "")
                    Text(
                        text = parseInlineMarkdown(
                            text = textBody,
                            boldColor = palette.textPrimary,
                            normalColor = palette.textSecondary
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 17.sp,
                        maxLines = maxLinesPerBlock
                    )
                }
            }
        }
    }
}

private fun parseInlineMarkdown(
    text: String,
    boldColor: androidx.compose.ui.graphics.Color,
    normalColor: androidx.compose.ui.graphics.Color
): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < text.length) {
            val boldStart = text.indexOf("**", idx)
            if (boldStart == -1) {
                withStyle(SpanStyle(color = normalColor)) {
                    append(text.substring(idx))
                }
                break
            }
            if (boldStart > idx) {
                withStyle(SpanStyle(color = normalColor)) {
                    append(text.substring(idx, boldStart))
                }
            }
            val boldEnd = text.indexOf("**", boldStart + 2)
            if (boldEnd == -1) {
                withStyle(SpanStyle(color = normalColor)) {
                    append(text.substring(boldStart))
                }
                break
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                append(text.substring(boldStart + 2, boldEnd))
            }
            idx = boldEnd + 2
        }
    }
}
