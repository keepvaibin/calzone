package com.example.calzone.ui.event

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val spBg   = Color(0xFF1A1A1A)
private val spDiv  = Color(0xFF2A2A2A)
private val spText = Color(0xFFEEEEEE)
private val spHov  = Color(0xFF2A2A2A)

private val STICKERS = listOf(
    "☀️", "🌙", "⭐", "🎉", "🏆", "🎯",
    "📅", "📌", "🔔", "🎵", "🏋️", "🍕",
    "💊", "✈️", "🎮", "📚", "💼", "🏠",
    "🚗", "🌿", "💡", "🔑", "🎨", "🤝",
    "📞", "🍎", "🧘", "🏖️", "🎤", "🧪"
)

/**
 * A bottom sheet grid for selecting an emoji sticker to attach to an event.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerPickerSheet(
    currentSticker : String = "",
    onSelect       : (String) -> Unit,
    onDismiss      : () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = spBg,
        contentColor     = spText
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 24.dp)
        ) {
            Text(
                "Choose a sticker",
                color      = spText,
                fontSize   = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier   = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            HorizontalDivider(color = spDiv, thickness = 0.5.dp)
            Spacer(Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(STICKERS) { sticker ->
                    val isSelected = sticker == currentSticker
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) Color(0xFF1A3A5C) else spHov)
                            .clickable { onSelect(sticker); onDismiss() }
                    ) {
                        Text(sticker, fontSize = 24.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
