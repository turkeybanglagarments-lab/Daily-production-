package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DateKeyUtils
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.ui.viewmodel.DailyOpsDashboardUi
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "DailyOpsAiVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val toolTitle: String, val text: String) : AiUiState
    data class Success(val toolTitle: String, val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

enum class AiToolPreset(val title: String, val subtitle: String) {
    OPS_BRIEF("Daily Ops Brief", "Revenue, production % & cash dues"),
    PRODUCTION_PLAN("Batch Priority AI", "Queue & output focus"),
    PAYMENT_FOLLOWUP("Payment Reminders", "Draft polite partial/due alerts"),
    DELIVERY_ROUTE("Dispatch Planner", "Pending deliveries & COD notes")
}

class DailyOpsAiViewModel : ViewModel() {

    private val sharedSystemInstruction = content {
        text(
            "You are the DailyOps AI Operations Copilot inside a manufacturing & order fulfillment app. " +
                "Analyze the live operations snapshot provided and respond concisely with clear bullet points, " +
                "practical next actions, and BDT (৳) amounts where relevant. Never invent orders or numbers not present in the data."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW or higher (MINIMAL throws HTTP 400).
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val _searchAiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val searchAiState: StateFlow<AiUiState> = _searchAiState.asStateFlow()

    fun clearSearchAiState() {
        _searchAiState.value = AiUiState.Idle
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun runPresetTool(preset: AiToolPreset, dashboard: DailyOpsDashboardUi) {
        val contextBlock = buildOpsContext(dashboard)
        val instruction = when (preset) {
            AiToolPreset.OPS_BRIEF ->
                "Provide a crisp executive Daily Ops Brief: key KPIs, production bottleneck check, pending due collection total, and top 3 priorities."
            AiToolPreset.PRODUCTION_PLAN ->
                "Prioritize the active production batches below. Highlight which batches are behind target and recommend an execution order."
            AiToolPreset.PAYMENT_FOLLOWUP ->
                "For any orders marked Unpaid or Partial below, write short polite Bengali-friendly / English customer payment reminder messages showing exact paid and due amounts."
            AiToolPreset.DELIVERY_ROUTE ->
                "Review the delivery queue below and suggest a practical dispatch & COD collection checklist for drivers."
        }
        generateStream(
            toolTitle = preset.title,
            prompt = "$instruction\n\n$contextBlock"
        )
    }

    fun askCustomPrompt(userPrompt: String, dashboard: DailyOpsDashboardUi) {
        val clean = userPrompt.trim()
        if (clean.isEmpty()) return
        val contextBlock = buildOpsContext(dashboard)
        generateStream(
            toolTitle = "AI Assistant",
            prompt = "User question: $clean\n\nLive DailyOps Data:\n$contextBlock"
        )
    }

    fun searchAndFormat(
        userQuery: String,
        dashboard: DailyOpsDashboardUi,
        matchedContext: String
    ) {
        val clean = userQuery.trim()
        if (clean.isEmpty()) return
        val contextBlock = buildOpsContext(dashboard)
        val prompt = """
            The user searched or gave a voice command from the DailyOps ERP Dashboard:
            "$clean"

            Follow the user's requested language (Bangla / Banglish / English) and requested output style EXACTLY (e.g., if they ask for a table, return a clean Markdown table; if they ask for totals/summary, list clear totals and breakdown; if they ask for specific customer/item/date/raw-material/QC/delivery/expense/bank data, focus strictly on the matching live numbers). Never invent numbers not present in the data.

            --- Matched Cross-Section Records Across Full App ---
            $matchedContext

            --- Live Operations Snapshot ---
            $contextBlock
        """.trimIndent()

        viewModelScope.launch {
            _searchAiState.value = AiUiState.Loading
            try {
                val fullText = runWithFallback { model ->
                    _searchAiState.value = AiUiState.Loading
                    val accumulatedText = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulatedText.append(delta)
                            _searchAiState.value = AiUiState.Streaming("Custom AI View", accumulatedText.toString())
                        }
                    }
                    accumulatedText.toString()
                }
                if (fullText.isNotBlank()) {
                    _searchAiState.value = AiUiState.Success("Custom AI View", fullText)
                } else {
                    _searchAiState.value = AiUiState.Error("No AI summary returned for this query.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Search AI timed out", e)
                _searchAiState.value = AiUiState.Error("AI request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Search AI failed", e)
                _searchAiState.value = AiUiState.Error(e.localizedMessage ?: "AI formatting failed.")
            }
        }
    }

    private fun generateStream(toolTitle: String, prompt: String) {
        viewModelScope.launch {
            _uiState.value = AiUiState.Loading
            try {
                val fullText = runWithFallback { model ->
                    _uiState.value = AiUiState.Loading
                    val accumulatedText = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulatedText.append(delta)
                            _uiState.value = AiUiState.Streaming(toolTitle, accumulatedText.toString())
                        }
                    }
                    accumulatedText.toString()
                }
                if (fullText.isNotBlank()) {
                    _uiState.value = AiUiState.Success(toolTitle, fullText)
                } else {
                    _uiState.value = AiUiState.Error("Model returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Streaming timed out after fallback attempt", e)
                _uiState.value = AiUiState.Error("AI request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                _uiState.value = AiUiState.Error(e.localizedMessage ?: "AI generation failed.")
            }
        }
    }

    private fun buildOpsContext(dashboard: DailyOpsDashboardUi): String {
        val s = dashboard.summary
        val dateLabel = if (dashboard.showAllDates) "All Dates" else dashboard.selectedDateKey
        val sb = StringBuilder()
        sb.appendLine("Scope: $dateLabel")
        sb.appendLine(
            "Summary: ${s.totalOrders} orders (Value: ${DateKeyUtils.formatCurrency(s.totalOrderValue)}, " +
                "Collected: ${DateKeyUtils.formatCurrency(s.totalPaidValue)}), " +
                "Production: ${DateKeyUtils.formatQty(s.totalProducedQty)}/${DateKeyUtils.formatQty(s.totalTargetQty)} (${s.productionPercent}%), " +
                "Deliveries: ${s.deliveredCount}/${s.totalDeliveries} delivered, Pending COD: ${DateKeyUtils.formatCurrency(s.pendingCodAmount)}, " +
                "Saved Customers: ${s.totalCustomers}"
        )

        if (dashboard.orders.isNotEmpty()) {
            sb.appendLine("\nOrders (up to 12):")
            dashboard.orders.take(12).forEach { o ->
                if (o.orderStatus != OrderStatus.CANCELLED) {
                    sb.appendLine(
                        "- ${o.customerName}: ${o.itemName} | Total ${DateKeyUtils.formatCurrency(o.totalAmount)}, " +
                            "Paid ${DateKeyUtils.formatCurrency(o.effectivePaidAmount)}, Due ${DateKeyUtils.formatCurrency(o.dueAmount)} | " +
                            "Order=${o.orderStatus.label}, Pay=${o.paymentState.label}"
                    )
                }
            }
        } else {
            sb.appendLine("\nOrders: None logged in current view.")
        }

        if (dashboard.productions.isNotEmpty()) {
            sb.appendLine("\nProduction Batches (up to 12):")
            dashboard.productions.take(12).forEach { b ->
                sb.appendLine(
                    "- ${b.productName} (Customer: ${b.customerName.ifBlank { "Internal" }}): " +
                        "${DateKeyUtils.formatQty(b.producedQty)}/${DateKeyUtils.formatQty(b.targetQty)} ${b.unit}, " +
                        "Status=${b.productionStatus.label}, SentToDelivery=${b.isSubmittedToDelivery}"
                )
            }
        } else {
            sb.appendLine("\nProduction Batches: None logged in current view.")
        }

        if (dashboard.deliveries.isNotEmpty()) {
            sb.appendLine("\nDeliveries (up to 12):")
            dashboard.deliveries.take(12).forEach { d ->
                sb.appendLine(
                    "- ${d.customerName}: ${d.itemsSummary} | Status=${d.deliveryStatus.label}, " +
                        "COD=${DateKeyUtils.formatCurrency(d.codAmount)}, Driver=${d.driverName.ifBlank { "Unassigned" }}"
                )
            }
        } else {
            sb.appendLine("\nDeliveries: None logged in current view.")
        }

        val unpaidOrPartial = dashboard.orders.filter {
            it.orderStatus != OrderStatus.CANCELLED && it.paymentState != PaymentStatus.PAID && it.dueAmount > 0.0
        }
        if (unpaidOrPartial.isNotEmpty()) {
            sb.appendLine("\nPending Dues Total: ${DateKeyUtils.formatCurrency(unpaidOrPartial.sumOf { it.dueAmount })}")
        }
        return sb.toString()
    }
}
