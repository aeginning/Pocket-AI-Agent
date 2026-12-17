package com.pocketai.agent

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.pocketai.agent.data.AiClient
import com.pocketai.agent.data.AiConfig
import com.pocketai.agent.data.AiMessage
import com.pocketai.agent.data.AgentAction
import com.pocketai.agent.data.AgentExecutor
import com.pocketai.agent.data.AgentPlanParser
import com.pocketai.agent.data.AppPrefs
import kotlinx.coroutines.launch

private val Ink = Color(0xFF101522)
private val Panel = Color(0xFF1A2233)
private val Accent = Color(0xFF9EB7FF)
private val Muted = Color(0xFFACB6C9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PocketAiApp(this) }
    }
}

@Composable
private fun PocketAiApp(context: Context) {
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf("助手") }
    var config by remember { mutableStateOf(AppPrefs.readConfig(context)) }
    var prompt by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("你好！请先到“设置”填写 AI API 地址、密钥和模型名称。") }
    var code by remember { mutableStateOf("") }
    var review by remember { mutableStateOf("") }
    var agentPrompt by remember { mutableStateOf("") }
    var planSummary by remember { mutableStateOf("") }
    val actions = remember { mutableStateListOf<AgentAction>() }
    var busy by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Ink, surface = Panel)) {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("随身 AI 智能体", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                Text("AI 助手 · 自动化 · 代码审阅", color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("助手", "自动化", "代码审阅", "设置").forEach { name ->
                        Button(onClick = { page = name }) { Text(name) }
                    }
                }
                when (page) {
                    "助手" -> {
                        SectionTitle("AI 对话")
                        OutlinedTextField(prompt, { prompt = it }, Modifier.fillMaxWidth(), label = { Text("输入消息") }, minLines = 3)
                        Button(
                            onClick = {
                                val question = prompt.trim()
                                if (question.isNotEmpty() && !busy) {
                                    busy = true
                                    prompt = ""
                                    answer = "正在请求 AI…"
                                    scope.launch {
                                        answer = runCatching {
                                            AiClient.complete(
                                                config,
                                                listOf(
                                                    AiMessage("system", "你是一名可靠、清晰、注重隐私的中文手机 AI 助手。"),
                                                    AiMessage("user", question)
                                                )
                                            )
                                        }.getOrElse { "请求失败：${it.message}" }
                                        busy = false
                                    }
                                }
                            },
                            enabled = !busy
                        ) { Text("发送") }
                        ResultCard("AI 回复", answer)
                    }
                    "自动化" -> {
                        SectionTitle("自动化智能体")
                        Text("描述任务，AI 会生成可审核的动作计划。", color = Muted)
                        OutlinedTextField(agentPrompt, { agentPrompt = it }, Modifier.fillMaxWidth(), label = { Text("任务描述") }, minLines = 3)
                        Button(
                            onClick = {
                                val task = agentPrompt.trim()
                                if (task.isNotEmpty() && !busy) {
                                    busy = true
                                    actions.clear()
                                    scope.launch {
                                        try {
                                            val system = """你是安全自动化规划助手。只允许生成 open_url（打开 HTTP/HTTPS 网页）、save_note（保存本地便笺）、copy_text（复制文本）三类动作。禁止付款、发送消息、修改系统设置、安装应用、读取其他 App 私有数据或绕过权限。只返回 JSON：{"summary":"说明","actions":[{"type":"save_note","title":"保存便笺","value":"内容"}]}。最多五个动作。"""
                                            val raw = AiClient.complete(config, listOf(AiMessage("system", system), AiMessage("user", task)))
                                            val plan = AgentPlanParser.parse(raw)
                                            planSummary = plan.summary
                                            actions.addAll(plan.actions)
                                        } catch (e: Exception) {
                                            planSummary = "计划生成失败：${e.message}"
                                        } finally {
                                            busy = false
                                        }
                                    }
                                }
                            },
                            enabled = !busy
                        ) { Text("生成计划") }
                        if (planSummary.isNotBlank()) ResultCard("计划说明", planSummary)
                        actions.forEachIndexed { index, action ->
                            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                                Row(Modifier.fillMaxWidth().padding(8.dp)) {
                                    Checkbox(action.selected, { checked -> actions[index] = action.copy(selected = checked) })
                                    Column(Modifier.weight(1f)) {
                                        Text(action.title, color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(action.type, color = Accent)
                                        Text(action.value, color = Muted)
                                    }
                                }
                            }
                        }
                        if (actions.isNotEmpty()) {
                            Button(onClick = {
                                val selected = actions.filter { it.selected }
                                if (selected.isEmpty()) {
                                    Toast.makeText(context, "请先勾选动作", Toast.LENGTH_SHORT).show()
                                } else {
                                    val messages = selected.map { action ->
                                        runCatching { AgentExecutor.execute(context, action) }
                                            .fold({ "${action.title}：$it" }, { "${action.title}：失败：${it.message}" })
                                    }
                                    Toast.makeText(context, messages.joinToString("；"), Toast.LENGTH_LONG).show()
                                }
                            }) { Text("确认并执行所选动作") }
                        }
                        ResultCard("权限边界", "仅支持打开网页、保存本地便笺和复制文本。不会后台控制其他 App；每次执行前需要你确认。")
                    }
                    "代码审阅" -> {
                        SectionTitle("AI 代码审阅")
                        OutlinedTextField(code, { code = it }, Modifier.fillMaxWidth(), label = { Text("粘贴代码") }, minLines = 8)
                        Button(
                            onClick = {
                                if (code.isNotBlank() && !busy) {
                                    busy = true
                                    review = "正在审阅…"
                                    scope.launch {
                                        review = runCatching {
                                            AiClient.complete(
                                                config,
                                                listOf(
                                                    AiMessage("system", "你是一名资深代码审查工程师。用简体中文按严重程度审阅代码，检查正确性、崩溃风险、安全、隐私、性能和可维护性。引用具体代码并给出修复建议。不要臆测未提供的文件。"),
                                                    AiMessage("user", "请审阅以下代码：\n\n$code")
                                                )
                                            )
                                        }.getOrElse { "审阅失败：${it.message}" }
                                        busy = false
                                    }
                                }
                            },
                            enabled = !busy
                        ) { Text("开始审阅") }
                        if (review.isNotBlank()) ResultCard("审阅报告", review)
                    }
                    else -> {
                        SectionTitle("AI 服务配置")
                        var baseUrl by remember(config.baseUrl) { mutableStateOf(config.baseUrl) }
                        var apiKey by remember(config.apiKey) { mutableStateOf(config.apiKey) }
                        var model by remember(config.model) { mutableStateOf(config.model) }
                        OutlinedTextField(baseUrl, { baseUrl = it }, Modifier.fillMaxWidth(), label = { Text("API Base URL") })
                        OutlinedTextField(apiKey, { apiKey = it }, Modifier.fillMaxWidth(), label = { Text("API Key") }, visualTransformation = PasswordVisualTransformation())
                        OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(), label = { Text("模型名称") })
                        Button(onClick = {
                            config = AiConfig(baseUrl.trim(), apiKey.trim(), model.trim())
                            AppPrefs.saveConfig(context, config)
                            Toast.makeText(context, "配置已保存在本机", Toast.LENGTH_SHORT).show()
                        }) { Text("保存配置") }
                        ResultCard("隐私提示", "API Key 保存在应用私有 SharedPreferences 中。正式发布建议使用服务端代理。对话和代码会发送到你配置的 AI 服务商，请勿输入密码或隐私资料。")
                        ResultCard("本地便笺", AppPrefs.readNotes(context).takeLast(8).reversed().joinToString("\n\n").ifBlank { "暂无便笺" })
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Composable
private fun ResultCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Accent, fontWeight = FontWeight.Bold)
            Text(body, color = Color.White)
        }
    }
}
