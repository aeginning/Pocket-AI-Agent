package com.pocketai.agent.data

import org.json.JSONObject

object AgentPlanParser {
    private val allowedTypes = setOf("open_url", "save_note", "copy_text")

    fun parse(raw: String): AgentPlan {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        require(start >= 0 && end > start) { "模型没有返回有效 JSON，请重试或调整提示词。" }

        val json = JSONObject(raw.substring(start, end + 1))
        val summary = json.optString("summary", "自动化计划已生成")
        val source = json.optJSONArray("actions")
            ?: throw IllegalArgumentException("计划中缺少 actions 数组。")
        require(source.length() in 1..5) { "一次计划最多包含 5 个动作。" }

        val actions = buildList {
            for (index in 0 until source.length()) {
                val item = source.optJSONObject(index) ?: continue
                val type = item.optString("type").lowercase()
                if (type !in allowedTypes) continue
                val value = item.optString("value").take(4_000)
                if (value.isBlank()) continue
                val title = item.optString("title").ifBlank {
                    when (type) {
                        "open_url" -> "打开网页"
                        "save_note" -> "保存便笺"
                        else -> "复制文本"
                    }
                }.take(80)
                add(AgentAction(type = type, title = title, value = value))
            }
        }
        require(actions.isNotEmpty()) { "计划没有可执行的安全动作。当前仅支持：打开网页、保存便笺、复制文本。" }
        return AgentPlan(summary = summary.take(300), actions = actions)
    }
}