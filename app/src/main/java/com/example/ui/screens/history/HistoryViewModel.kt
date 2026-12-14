package com.example.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.HistoryDao
import com.example.data.database.HistoryEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val historyDao: HistoryDao
) : ViewModel() {

    val historyItems: StateFlow<List<HistoryEntity>> = historyDao.observeAllHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteItem(id: Long) {
        viewModelScope.launch { historyDao.deleteById(id) }
    }

    fun clearAllHistory() {
        viewModelScope.launch { historyDao.clearAll() }
    }

    class Factory(private val historyDao: HistoryDao) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(historyDao) as T
        }
    }
}
