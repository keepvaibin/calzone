package com.example.calzone.ui.branch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.calzone.data.branch.BranchDiff
import com.example.calzone.data.branch.BranchManager
import com.example.calzone.data.db.CalzoneDao
import com.example.calzone.data.db.ScheduleBranchEntity
import com.example.calzone.data.preferences.CalzonePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

private var bmBg     by mutableStateOf(Color(0xFF1A1A1A))
private var bmSurf   by mutableStateOf(Color(0xFF252525))
private var bmDiv    by mutableStateOf(Color(0xFF2A2A2A))
private var bmText   by mutableStateOf(Color(0xFFEEEEEE))
private var bmDim    by mutableStateOf(Color(0xFF888888))
private var bmAccent by mutableStateOf(Color(0xFF4285F4))
private var bmBranch by mutableStateOf(Color(0xFF9C27B0))

@HiltViewModel
class BranchViewModel @Inject constructor(
    private val dao           : CalzoneDao,
    private val branchManager : BranchManager,
    private val prefs         : CalzonePreferences
) : ViewModel() {
    val branches = dao.observeBranches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val activeBranchId = prefs.activeBranchId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    fun createBranch(name: String, start: LocalDate, end: LocalDate) =
        viewModelScope.launch { branchManager.createBranch(name, start, end) }

    fun switchBranch(id: String) = viewModelScope.launch { branchManager.switchBranch(id) }
    fun switchToMain()           = viewModelScope.launch { branchManager.switchToMain() }
    fun mergeBranch(id: String)  = viewModelScope.launch { branchManager.mergeBranch(id) }
    fun deleteBranch(id: String) = viewModelScope.launch { dao.deleteBranch(id) }
}

/**
 * Bottom sheet showing all schedule branches with Create / Switch / Merge / Delete actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BranchManagerSheet(
    onDismiss : () -> Unit,
    themeMode : String = "OLED",
    viewModel : BranchViewModel = hiltViewModel()
) {
    val sheetState     = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val branches       by viewModel.branches.collectAsStateWithLifecycle()
    val activeBranchId by viewModel.activeBranchId.collectAsStateWithLifecycle()
    var showCreate     by remember { mutableStateOf(false) }

    when (themeMode) {
        "LIGHT" -> {
            bmBg = Color(0xFFFAFAFA); bmSurf = Color(0xFFF2F2F7); bmDiv = Color(0xFFD1D1D6)
            bmText = Color(0xFF1C1C1E); bmDim = Color(0xFF6C6C70); bmAccent = Color(0xFF4B9DFF)
            bmBranch = Color(0xFF7B86FF)
        }
        "DARK" -> {
            bmBg = Color(0xFF1C1C1E); bmSurf = Color(0xFF2C2C2E); bmDiv = Color(0xFF48484A)
            bmText = Color(0xFFFFFFFF); bmDim = Color(0xFF8E8E93); bmAccent = Color(0xFF6CB4F5)
            bmBranch = Color(0xFFA66CFF)
        }
        else -> {
            bmBg = Color(0xFF1A1A1A); bmSurf = Color(0xFF252525); bmDiv = Color(0xFF2A2A2A)
            bmText = Color(0xFFEEEEEE); bmDim = Color(0xFF888888); bmAccent = Color(0xFF6CB4F5)
            bmBranch = Color(0xFF9C27B0)
        }
    }

    ModalBottomSheet(
        onDismissRequest  = onDismiss,
        sheetState        = sheetState,
        containerColor    = bmBg,
        contentColor      = bmText
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Schedule Branches", color = bmText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { showCreate = true }) {
                    Icon(Icons.Default.Add, "New", tint = bmAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New", color = bmAccent)
                }
            }
            HorizontalDivider(color = bmDiv, thickness = 0.5.dp)

            // Main calendar row
            BranchRow(
                name     = "Main Calendar",
                detail   = "Primary schedule",
                isActive = activeBranchId.isBlank(),
                color    = bmAccent,
                onSwitch = { viewModel.switchToMain() },
                onMerge  = null,
                onDelete = null
            )

            LazyColumn {
                items(branches, key = { it.branchId }) { branch ->
                    val isActive = branch.branchId == activeBranchId
                    BranchRow(
                        name     = branch.name,
                        detail   = "Created ${formatMillis(branch.createdAtMillis)}",
                        isActive = isActive,
                        color    = bmBranch,
                        onSwitch = { viewModel.switchBranch(branch.branchId) },
                        onMerge  = { viewModel.mergeBranch(branch.branchId) },
                        onDelete = { viewModel.deleteBranch(branch.branchId) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showCreate) {
        CreateBranchDialog(
            onConfirm = { name, start, end ->
                viewModel.createBranch(name, start, end)
                showCreate = false
            },
            onDismiss = { showCreate = false }
        )
    }
}

@Composable
private fun BranchRow(
    name    : String,
    detail  : String,
    isActive: Boolean,
    color   : Color,
    onSwitch: () -> Unit,
    onMerge : (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Color indicator
        Box(
            modifier = Modifier.size(10.dp).clip(CircleShape).background(color)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = bmText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                if (isActive) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(10.dp))
                            .background(bmAccent.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("ACTIVE", color = bmAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(detail, color = bmDim, fontSize = 12.sp)
        }
        // Action icons
        if (!isActive) {
            Icon(
                imageVector   = Icons.Default.Check,
                contentDescription = "Switch",
                tint          = bmAccent,
                modifier      = Modifier.size(20.dp).clickable { onSwitch() }
            )
        }
        if (onMerge != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector   = Icons.AutoMirrored.Filled.MergeType,
                contentDescription = "Merge",
                tint          = Color(0xFF34A853),
                modifier      = Modifier.size(20.dp).clickable { onMerge() }
            )
        }
        if (onDelete != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector   = Icons.Default.Delete,
                contentDescription = "Delete",
                tint          = Color(0xFFEA4335),
                modifier      = Modifier.size(20.dp).clickable { onDelete() }
            )
        }
    }
    HorizontalDivider(color = bmDiv, thickness = 0.5.dp)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateBranchDialog(
    onConfirm: (String, LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { LocalDate.now() }
    var name  by remember { mutableStateOf("") }
    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = bmText, unfocusedTextColor = bmText,
        focusedBorderColor = bmAccent, unfocusedBorderColor = bmDim
    )

    androidx.compose.material3.BasicAlertDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(bmBg).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("New Branch", color = bmText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("Branch name", color = bmDim) },
                colors = tfColors, modifier = Modifier.fillMaxWidth()
            )
            Text("Date range: ${today} → ${today.plusMonths(1)}", color = bmDim, fontSize = 12.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = bmDim) }
                Button(
                    onClick = { if (name.isNotBlank()) onConfirm(name, today, today.plusMonths(1)) },
                    enabled = name.isNotBlank(),
                    colors  = ButtonDefaults.buttonColors(containerColor = bmAccent)
                ) { Text("Create") }
            }
        }
    }
}

private fun formatMillis(millis: Long): String = runCatching {
    java.time.Instant.ofEpochMilli(millis)
        .atZone(java.time.ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
}.getOrDefault("—")
