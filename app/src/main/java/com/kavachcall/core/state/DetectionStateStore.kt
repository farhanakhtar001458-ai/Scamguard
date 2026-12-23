package com.kavachcall.core.state

import com.kavachcall.detection.CoercionEngine
import com.kavachcall.detection.RiskResult
import com.kavachcall.detection.RiskTier
import com.kavachcall.domain.model.AsrStatus
import com.kavachcall.domain.model.MonitoringState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Single in-process source of truth for live detection + monitoring state.
 * The foreground service writes; ViewModels observe; the UI never computes risk.
 */
class DetectionStateStore(val engine: CoercionEngine) {

    private val _risk = MutableStateFlow(RiskResult.empty())
    val risk: StateFlow<RiskResult> = _risk.asStateFlow()

    private val _monitoringState = MutableStateFlow(MonitoringState.INACTIVE)
    val monitoringState: StateFlow<MonitoringState> = _monitoringState.asStateFlow()

    private val _asrStatus = MutableStateFlow(AsrStatus.IDLE)
    val asrStatus: StateFlow<AsrStatus> = _asrStatus.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    /** Set when a disruptive result first appears — drives the Reality Check overlay. */
    private val _realityCheck = MutableStateFlow<RiskResult?>(null)
    val realityCheck: StateFlow<RiskResult?> = _realityCheck.asStateFlow()

    fun publish(result: RiskResult) {
        _risk.value = result
        if (result.tier == RiskTier.ORANGE || result.tier == RiskTier.RED) {
            val current = _realityCheck.value
            // Only re-arm for a genuinely new disruptive result (new score or older than 15s).
            if (current == null || current.score != result.score ||
                result.evaluatedAtMs - current.evaluatedAtMs > 15_000L
            ) {
                _realityCheck.value = result
            }
        }
    }

    fun dismissRealityCheck() {
        _realityCheck.value = null
    }

    fun setMonitoring(state: MonitoringState, message: String? = null) {
        _monitoringState.value = state
        if (message != null) _statusMessage.value = message
    }

    fun setAsr(status: AsrStatus, message: String? = null) {
        _asrStatus.value = status
        if (message != null) _statusMessage.value = message
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    fun resetEngine() {
        engine.reset()
        _risk.value = RiskResult.empty()
        _realityCheck.value = null
    }

    companion object {
        fun newEventId(): String = "evt-" + UUID.randomUUID().toString()
    }
}
