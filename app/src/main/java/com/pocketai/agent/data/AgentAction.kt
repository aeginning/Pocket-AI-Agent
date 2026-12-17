package com.pocketai.agent.data

data class AgentAction(
    val type: String,
    val title: String,
    val value: String,
    val selected: Boolean = true
)

data class AgentPlan(
    val summary: String,
    val actions: List<AgentAction>
)