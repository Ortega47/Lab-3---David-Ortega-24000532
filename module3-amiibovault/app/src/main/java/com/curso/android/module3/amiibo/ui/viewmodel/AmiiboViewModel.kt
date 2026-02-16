package com.curso.android.module3.amiibo.presentation.amiibo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.curso.android.module3.amiibo.data.repository.AmiiboRepository
import com.curso.android.module3.amiibo.domain.model.Amiibo
import com.curso.android.module3.amiibo.domain.model.AmiiboError
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AmiiboViewModel(
    private val repository: AmiiboRepository
) : ViewModel() {

    // ==============================
    // UI STATE
    // ==============================

    data class UiState(
        val amiibos: List<Amiibo> = emptyList(),
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val isLoadingMore: Boolean = false,
        val hasMorePages: Boolean = true,
        val error: AmiiboError? = null,
        val paginationError: AmiiboError? = null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // ==============================
    // PAGINATION STATE
    // ==============================

    private var currentPage = 0
    private var pageSize = 20
    private val _loadedAmiibos = mutableListOf<Amiibo>()

    init {
        loadFirstPage()
    }

    // ==============================
    // LOAD FIRST PAGE
    // ==============================

    fun loadFirstPage() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            try {
                currentPage = 0
                _loadedAmiibos.clear()

                val result = repository.getAmiibosPage(currentPage, pageSize)

                result.fold(
                    onSuccess = { list ->
                        _loadedAmiibos.addAll(list)

                        _uiState.update {
                            it.copy(
                                amiibos = _loadedAmiibos.toList(),
                                isLoading = false,
                                hasMorePages = repository.hasMorePages(currentPage, pageSize)
                            )
                        }
                    },
                    onFailure = { throwable ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = throwable as? AmiiboError
                            )
                        }
                    }
                )

            } catch (e: AmiiboError) {
                _uiState.update {
                    it.copy(isLoading = false, error = e)
                }
            }
        }
    }

    // ==============================
    // LOAD MORE (Pagination)
    // ==============================

    fun loadMore() {
        if (_uiState.value.isLoadingMore || !_uiState.value.hasMorePages) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, paginationError = null) }

            try {
                currentPage++

                val result = repository.getAmiibosPage(currentPage, pageSize)

                result.fold(
                    onSuccess = { list ->
                        _loadedAmiibos.addAll(list)

                        _uiState.update {
                            it.copy(
                                amiibos = _loadedAmiibos.toList(),
                                isLoadingMore = false,
                                hasMorePages = repository.hasMorePages(currentPage, pageSize)
                            )
                        }
                    },
                    onFailure = { throwable ->
                        currentPage-- // rollback

                        _uiState.update {
                            it.copy(
                                isLoadingMore = false,
                                paginationError = throwable as? AmiiboError
                            )
                        }
                    }
                )

            } catch (e: AmiiboError) {
                currentPage--

                _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        paginationError = e
                    )
                }
            }
        }
    }

    // ==============================
    // REFRESH
    // ==============================

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, error = null) }

            try {
                repository.refreshAmiibos()
                loadFirstPage()

            } catch (e: AmiiboError) {
                _uiState.update {
                    it.copy(isRefreshing = false, error = e)
                }
            }
        }
    }

    // ==============================
    // RETRY
    // ==============================

    fun retry() {
        loadFirstPage()
    }

    fun retryLoadMore() {
        loadMore()
    }

    // ==============================
    // OPTIONAL CONFIG
    // ==============================

    fun setPageSize(newSize: Int) {
        if (newSize > 0) {
            pageSize = newSize
            loadFirstPage()
        }
    }

    fun resetPagination() {
        currentPage = 0
        _loadedAmiibos.clear()
        loadFirstPage()
    }
}
