package com.curso.android.module3.amiibo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.curso.android.module3.amiibo.data.local.entity.AmiiboEntity
import com.curso.android.module3.amiibo.data.repository.AmiiboRepository
import com.curso.android.module3.amiibo.domain.error.ErrorType
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AmiiboViewModel(
    private val repository: AmiiboRepository
) : ViewModel() {

    // =============================
    // Pagination Config
    // =============================

    val pageSizeOptions = listOf(10, 20, 50)
    private val _pageSize = MutableStateFlow(20)
    val pageSize: StateFlow<Int> = _pageSize

    private val _hasMorePages = MutableStateFlow(true)
    val hasMorePages: StateFlow<Boolean> = _hasMorePages

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore

    private val _paginationError = MutableStateFlow<String?>(null)
    val paginationError: StateFlow<String?> = _paginationError

    private var currentPage = 0
    private val loadedItems = mutableListOf<AmiiboEntity>()

    // =============================
    // UI STATE (sealed)
    // =============================

    private val _uiState = MutableStateFlow<AmiiboUiState>(AmiiboUiState.Loading)
    val uiState: StateFlow<AmiiboUiState> = _uiState

    init {
        loadFirstPage()
    }

    fun setPageSize(size: Int) {
        _pageSize.value = size
        resetPagination()
    }

    private fun resetPagination() {
        currentPage = 0
        loadedItems.clear()
        _hasMorePages.value = true
        loadFirstPage()
    }

    private fun loadFirstPage() {
        viewModelScope.launch {
            _uiState.value = AmiiboUiState.Loading

            try {
                val result = repository.getAmiibosPage(0, _pageSize.value)

                result.fold(
                    onSuccess = { list ->
                        loadedItems.clear()
                        loadedItems.addAll(list)

                        _hasMorePages.value =
                            repository.hasMorePages(0, _pageSize.value)

                        _uiState.value =
                            AmiiboUiState.Success(
                                amiibos = loadedItems.toList(),
                                isRefreshing = false
                            )
                    },
                    onFailure = {
                        _uiState.value =
                            AmiiboUiState.Error(
                                message = it.message ?: "Error desconocido",
                                errorType = ErrorType.UNKNOWN,
                                isRetryable = true,
                                cachedAmiibos = emptyList()
                            )
                    }
                )

            } catch (e: Exception) {
                _uiState.value =
                    AmiiboUiState.Error(
                        message = e.message ?: "Error inesperado",
                        errorType = ErrorType.UNKNOWN,
                        isRetryable = true,
                        cachedAmiibos = emptyList()
                    )
            }
        }
    }

    fun loadNextPage() {
        if (_isLoadingMore.value || !_hasMorePages.value) return

        viewModelScope.launch {
            _isLoadingMore.value = true
            _paginationError.value = null

            try {
                currentPage++

                val result =
                    repository.getAmiibosPage(currentPage, _pageSize.value)

                result.fold(
                    onSuccess = { list ->
                        loadedItems.addAll(list)

                        _hasMorePages.value =
                            repository.hasMorePages(currentPage, _pageSize.value)

                        _uiState.value =
                            AmiiboUiState.Success(
                                amiibos = loadedItems.toList(),
                                isRefreshing = false
                            )
                    },
                    onFailure = {
                        currentPage--
                        _paginationError.value =
                            it.message ?: "Error cargando más datos"
                    }
                )

            } catch (e: Exception) {
                currentPage--
                _paginationError.value =
                    e.message ?: "Error inesperado"
            }

            _isLoadingMore.value = false
        }
    }

    fun retryLoadMore() {
        loadNextPage()
    }

    fun refreshAmiibos() {
        viewModelScope.launch {
            _uiState.value =
                AmiiboUiState.Success(
                    amiibos = loadedItems.toList(),
                    isRefreshing = true
                )

            try {
                repository.refreshAmiibos()
                resetPagination()
            } catch (_: Exception) {
                _uiState.value =
                    AmiiboUiState.Error(
                        message = "Error al actualizar",
                        errorType = ErrorType.NETWORK,
                        isRetryable = true,
                        cachedAmiibos = loadedItems
                    )
            }
        }
    }
}

