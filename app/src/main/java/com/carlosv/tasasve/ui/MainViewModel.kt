package com.carlosv.tasasve.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.carlosv.tasasve.data.FetchResult
import com.carlosv.tasasve.data.RateRepository
import com.carlosv.tasasve.domain.CurrencyCalculator
import com.carlosv.tasasve.model.ExchangeRatesSnapshot
import com.carlosv.tasasve.model.RateType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class InputSide {
    FOREIGN,
    VES
}

data class MainUiState(
    val snapshot: ExchangeRatesSnapshot? = null,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val selectedRateType: RateType = RateType.USD_BCV,
    val foreignInput: String = "1",
    val vesInput: String = "",
    val lastEditedSide: InputSide = InputSide.FOREIGN
) {
    val activeRate: Double?
        get() = snapshot?.rateFor(selectedRateType)
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RateRepository(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        val cached = repository.loadCachedSnapshot()
        if (cached != null) {
            _uiState.update { state ->
                val adjustedType = resolveAvailableRateType(cached, state.selectedRateType)
                recalculateFromState(
                    state.copy(
                        snapshot = cached,
                        isInitialLoading = false,
                        selectedRateType = adjustedType
                    )
                )
            }
        }
        refreshRates(isManual = false)
    }

    fun refreshRates(isManual: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isRefreshing = true,
                    isInitialLoading = state.snapshot == null,
                    errorMessage = if (isManual) null else state.errorMessage
                )
            }

            when (val result = repository.fetchLatestRates()) {
                is FetchResult.Success -> {
                    _uiState.update { state ->
                        val adjustedType = resolveAvailableRateType(result.snapshot, state.selectedRateType)
                        recalculateFromState(
                            state.copy(
                                snapshot = result.snapshot,
                                isInitialLoading = false,
                                isRefreshing = false,
                                errorMessage = null,
                                selectedRateType = adjustedType
                            )
                        )
                    }
                }
                is FetchResult.Error -> {
                    _uiState.update { state ->
                        val fallbackSnapshot = state.snapshot ?: result.cachedSnapshot
                        recalculateFromState(
                            state.copy(
                                snapshot = fallbackSnapshot,
                                isInitialLoading = false,
                                isRefreshing = false,
                                errorMessage = result.message
                            )
                        )
                    }
                }
            }
        }
    }

    fun selectRateType(rateType: RateType) {
        _uiState.update { state ->
            val snapshot = state.snapshot
            if (snapshot != null && snapshot.rateFor(rateType) == null) {
                return@update state
            }
            recalculateFromState(
                state.copy(selectedRateType = rateType)
            )
        }
    }

    fun onForeignInputChange(raw: String) {
        val sanitized = CurrencyCalculator.sanitizeDecimalInput(raw, maxDecimals = 4)
        _uiState.update { state ->
            val rate = state.snapshot?.rateFor(state.selectedRateType)
            val vesValue = CurrencyCalculator.foreignToVes(sanitized, rate)
            state.copy(
                foreignInput = sanitized,
                vesInput = CurrencyCalculator.toInputString(vesValue),
                lastEditedSide = InputSide.FOREIGN
            )
        }
    }

    fun onVesInputChange(raw: String) {
        val sanitized = CurrencyCalculator.sanitizeDecimalInput(raw, maxDecimals = 2)
        _uiState.update { state ->
            val rate = state.snapshot?.rateFor(state.selectedRateType)
            val foreignValue = CurrencyCalculator.vesToForeign(sanitized, rate)
            state.copy(
                vesInput = sanitized,
                foreignInput = CurrencyCalculator.toInputString(foreignValue),
                lastEditedSide = InputSide.VES
            )
        }
    }

    fun setQuickForeignAmount(amount: Int) {
        onForeignInputChange(amount.toString())
    }

    fun clearInputs() {
        _uiState.update { state ->
            state.copy(
                foreignInput = "",
                vesInput = "",
                lastEditedSide = InputSide.FOREIGN
            )
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun resolveAvailableRateType(
        snapshot: ExchangeRatesSnapshot,
        preferred: RateType
    ): RateType {
        if (snapshot.rateFor(preferred) != null) return preferred
        return RateType.entries.firstOrNull { snapshot.rateFor(it) != null } ?: RateType.USD_BCV
    }

    private fun recalculateFromState(state: MainUiState): MainUiState {
        val rate = state.snapshot?.rateFor(state.selectedRateType) ?: return state
        return when (state.lastEditedSide) {
            InputSide.FOREIGN -> {
                val vesValue = CurrencyCalculator.foreignToVes(state.foreignInput, rate)
                state.copy(vesInput = CurrencyCalculator.toInputString(vesValue))
            }
            InputSide.VES -> {
                val foreignValue = CurrencyCalculator.vesToForeign(state.vesInput, rate)
                state.copy(foreignInput = CurrencyCalculator.toInputString(foreignValue))
            }
        }
    }
}
