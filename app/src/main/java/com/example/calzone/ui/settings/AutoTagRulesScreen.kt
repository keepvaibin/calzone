package com.example.calzone.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.calzone.data.autotag.AutoTagEngine
import com.example.calzone.data.db.AutoTagRuleEntity
import com.example.calzone.data.db.CalzoneDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

private val atBg     = Color(0xFF121212)
private val atSurf   = Color(0xFF1E1E1E)
private val atDiv    = Color(0xFF2A2A2A)
private val atText   = Color(0xFFEEEEEE)
private val atDim    = Color(0xFF888888)
private val atAccent = Color(0xFF4285F4)

@HiltViewModel
class AutoTagViewModel @Inject constructor(
    private val dao: CalzoneDao,
    val autoTagEngine: AutoTagEngine
) : ViewModel() {
    val rules = dao.observeAllRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveRule(rule: AutoTagRuleEntity) = viewModelScope.launch {
        if (rule.ruleId.isBlank()) dao.insertRule(rule.copy(ruleId = UUID.randomUUID().toString()))
        else dao.updateRule(rule)
    }

    fun deleteRule(ruleId: String) = viewModelScope.launch { dao.deleteRule(ruleId) }
}

/** Full-screen composable for managing regex auto-tag rules. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoTagRulesScreen(
    onBack    : () -> Unit = {},
    viewModel : AutoTagViewModel = hiltViewModel()
) {
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    var showEditor by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<AutoTagRuleEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(atBg).statusBarsPadding().navigationBarsPadding()) {
        Column {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = atText)
                }
                Text("Auto-Tag Rules", color = atText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            HorizontalDivider(color = atDiv, thickness = 0.5.dp)

            LazyColumn(modifier = Modifier.weight(1f)) {
                if (rules.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            Text("No rules yet. Tap + to add one.", color = atDim)
                        }
                    }
                }
                items(rules, key = { it.ruleId }) { rule ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { v ->
                            if (v == SwipeToDismissBoxValue.EndToStart) {
                                viewModel.deleteRule(rule.ruleId)
                                true
                            } else false
                        }
                    )
                    SwipeToDismissBox(
                        state            = dismissState,
                        enableDismissFromStartToEnd = false,
                        backgroundContent = {
                            Box(Modifier.fillMaxSize().background(Color(0xFFEA4335)).padding(end = 20.dp),
                                contentAlignment = Alignment.CenterEnd) {
                                Icon(Icons.Default.Delete, "Delete", tint = Color.White)
                            }
                        }
                    ) {
                        RuleRow(rule = rule, onClick = { editingRule = rule; showEditor = true })
                    }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }

        FloatingActionButton(
            onClick           = { editingRule = null; showEditor = true },
            containerColor    = atAccent,
            modifier          = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) {
            Icon(Icons.Default.Add, "Add rule", tint = Color.White)
        }
    }

    if (showEditor) {
        RuleEditorDialog(
            initial    = editingRule,
            onSave     = { viewModel.saveRule(it); showEditor = false },
            onDismiss  = { showEditor = false },
            autoTagEngine = viewModel.autoTagEngine
        )
    }
}

@Composable
private fun RuleRow(rule: AutoTagRuleEntity, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().background(atBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(14.dp).clip(CircleShape)
                .background(runCatching { Color(android.graphics.Color.parseColor(rule.colorHex)) }
                    .getOrDefault(atAccent))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(rule.regexPattern, color = atText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (rule.iconTag.isNotBlank()) Text("Icon: ${rule.iconTag}", color = atDim, fontSize = 11.sp)
        }
        if (!rule.isEnabled) Text("OFF", color = atDim, fontSize = 11.sp)
    }
    HorizontalDivider(color = atDiv, thickness = 0.5.dp)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RuleEditorDialog(
    initial      : AutoTagRuleEntity?,
    onSave       : (AutoTagRuleEntity) -> Unit,
    onDismiss    : () -> Unit,
    autoTagEngine: AutoTagEngine
) {
    var pattern   by remember { mutableStateOf(initial?.regexPattern ?: "") }
    var colorHex  by remember { mutableStateOf(initial?.colorHex ?: "#4285F4") }
    var iconTag   by remember { mutableStateOf(initial?.iconTag ?: "") }
    var testInput by remember { mutableStateOf("") }
    val testMatch = remember(pattern, testInput) { autoTagEngine.testPattern(pattern, testInput) }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor   = atText, unfocusedTextColor = atText,
        focusedBorderColor = atAccent, unfocusedBorderColor = atDim
    )

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(atSurf).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (initial == null) "New Rule" else "Edit Rule",
                color = atText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)

            OutlinedTextField(value = pattern, onValueChange = { pattern = it },
                label = { Text("Regex pattern", color = atDim) }, colors = tfColors, modifier = Modifier.fillMaxWidth())

            OutlinedTextField(value = colorHex, onValueChange = { colorHex = it },
                label = { Text("Color hex (#RRGGBB)", color = atDim) }, colors = tfColors, modifier = Modifier.fillMaxWidth())

            OutlinedTextField(value = iconTag, onValueChange = { iconTag = it },
                label = { Text("Icon tag (optional)", color = atDim) }, colors = tfColors, modifier = Modifier.fillMaxWidth())

            OutlinedTextField(value = testInput, onValueChange = { testInput = it },
                label = { Text("Test text", color = atDim) }, colors = tfColors, modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    if (testInput.isNotBlank()) {
                        Icon(
                            if (testMatch) Icons.Default.Check else Icons.Default.Close,
                            "Match",
                            tint = if (testMatch) Color(0xFF34A853) else Color(0xFFEA4335)
                        )
                    }
                })
            if (testInput.isNotBlank()) {
                Text(
                    if (testMatch) "✓ Pattern matches" else "✗ No match",
                    color = if (testMatch) Color(0xFF34A853) else Color(0xFFEA4335),
                    fontSize = 12.sp
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = atDim) }
                TextButton(
                    onClick = {
                        if (pattern.isNotBlank()) {
                            onSave(AutoTagRuleEntity(
                                ruleId       = initial?.ruleId ?: "",
                                regexPattern = pattern.trim(),
                                colorHex     = colorHex.trim(),
                                iconTag      = iconTag.trim(),
                                alertStyle   = initial?.alertStyle ?: "",
                                priority     = initial?.priority ?: 0,
                                isEnabled    = true
                            ))
                        }
                    },
                    enabled = pattern.isNotBlank()
                ) { Text("Save", color = if (pattern.isNotBlank()) atAccent else atDim) }
            }
        }
    }
}
