package com.example.calzone.data.autotag

import com.example.calzone.data.db.AutoTagRuleEntity
import com.example.calzone.data.db.CalzoneDao
import com.example.calzone.data.db.EventEntity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Applies user-defined Regex auto-tag rules to events before they are persisted.
 * Rules are applied in ascending priority order; the first match wins.
 *
 * Example rule: pattern=".*(Deploy|Maintenance).*", color="#8A2BE2", icon="ic_wrench"
 */
@Singleton
class AutoTagEngine @Inject constructor(private val dao: CalzoneDao) {

    /**
     * Check [event] against all enabled rules. Returns the event (possibly modified)
     * with updated color/icon/alertStyle if a rule matched.
     */
    suspend fun applyRules(event: EventEntity): EventEntity {
        val rules: List<AutoTagRuleEntity> = dao.getAllRules()
        val combined = "${event.title} ${event.description}"
        for (rule in rules) {
            val regex = runCatching {
                Regex(rule.regexPattern, RegexOption.IGNORE_CASE)
            }.getOrNull() ?: continue

            if (regex.containsMatchIn(combined)) {
                return event.copy(
                    uiColorHex = rule.colorHex.ifBlank { event.uiColorHex },
                    iconTag    = rule.iconTag.ifBlank { event.iconTag }
                )
            }
        }
        return event
    }

    /** Test a regex pattern against sample text — used in the rules settings screen */
    fun testPattern(pattern: String, sampleText: String): Boolean {
        val regex = runCatching {
            Regex(pattern, RegexOption.IGNORE_CASE)
        }.getOrNull() ?: return false
        return regex.containsMatchIn(sampleText)
    }
}
