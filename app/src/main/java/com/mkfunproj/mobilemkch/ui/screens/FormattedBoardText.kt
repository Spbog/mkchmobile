package com.mkfunproj.mobilemkch.ui.screens

import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle

@Composable
fun FormattedBoardText(
    text: String,
    modifier: Modifier = Modifier,
    onReplyClick: (String) -> Unit = {},
    onThreadClick: (board: String, thread: String) -> Unit = { _, _ -> }
) {
    val revealedSpoilers = remember { mutableStateListOf<Int>() }
    val pattern = Regex("(#\\d+)|(mkchtlnk:[a-zA-Z0-9_]+:\\d+)|((?:^|\\n)>[^!\\n].*)|(~~.*?~~)|(>!.*?!<)")

    val linkColor = MaterialTheme.colorScheme.primary
    val quoteColor = Color(0xFF4CAF50)
    val textColor = MaterialTheme.colorScheme.onSurface

    val annotatedString = buildAnnotatedString {
        var lastIndex = 0
        var spoilerIndex = 0

        pattern.findAll(text).forEach { matchResult ->
            val start = matchResult.range.first
            val end = matchResult.range.last + 1

            if (start > lastIndex) {
                append(text.substring(lastIndex, start))
            }

            val matchText = matchResult.value

            when {
                matchResult.groups[1] != null -> {
                    val replyId = matchText.drop(1)
                    pushStringAnnotation(tag = "REPLY", annotation = replyId)
                    withStyle(SpanStyle(color = linkColor)) {
                        append(matchText)
                    }
                    pop()
                }
                matchResult.groups[2] != null -> {
                    val parts = matchText.split(":")
                    val board = parts[1]
                    val threadId = parts[2]
                    pushStringAnnotation(tag = "THREAD", annotation = "$board:$threadId")
                    withStyle(SpanStyle(color = linkColor)) {
                        append("$board->$threadId")
                    }
                    pop()
                }
                matchResult.groups[3] != null -> {
                    val isNewline = matchText.startsWith("\n")
                    if (isNewline) append("\n")
                    val actualQuote = if (isNewline) matchText.drop(1) else matchText

                    withStyle(SpanStyle(color = quoteColor)) {
                        append(actualQuote)
                    }
                }
                matchResult.groups[4] != null -> {
                    val cleanText = matchText.removeSurrounding("~~")
                    withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                        append(cleanText)
                    }
                }
                matchResult.groups[5] != null -> {
                    val cleanText = matchText.removeSurrounding(">!", "!<")
                    val currentIndex = spoilerIndex++
                    val isRevealed = revealedSpoilers.contains(currentIndex)

                    val bgColor = if (isRevealed) Color.Transparent else Color.Gray
                    val spColor = if (isRevealed) textColor else Color.Gray

                    pushStringAnnotation(tag = "SPOILER", annotation = currentIndex.toString())
                    withStyle(SpanStyle(background = bgColor, color = spColor)) {
                        append(cleanText)
                    }
                    pop()
                }
            }
            lastIndex = end
        }

        if (lastIndex < text.length) {
            append(text.substring(lastIndex))
        }
    }

    ClickableText(
        text = annotatedString,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium.copy(color = textColor),
        onClick = { offset ->
            annotatedString.getStringAnnotations(tag = "REPLY", start = offset, end = offset)
                .firstOrNull()?.let { onReplyClick(it.item) }

            annotatedString.getStringAnnotations(tag = "THREAD", start = offset, end = offset)
                .firstOrNull()?.let {
                    val parts = it.item.split(":")
                    onThreadClick(parts[0], parts[1])
                }

            annotatedString.getStringAnnotations(tag = "SPOILER", start = offset, end = offset)
                .firstOrNull()?.let {
                    val index = it.item.toInt()
                    if (revealedSpoilers.contains(index)) {
                        revealedSpoilers.remove(index)
                    } else {
                        revealedSpoilers.add(index)
                    }
                }
        }
    )
}