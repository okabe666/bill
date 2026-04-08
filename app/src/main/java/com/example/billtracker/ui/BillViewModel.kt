package com.example.billtracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.billtracker.data.AppDatabase
import com.example.billtracker.data.Bill
import com.example.billtracker.data.BillWithTag
import com.example.billtracker.data.Tag
import com.example.billtracker.data.MonthlyBudget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BillViewModel(private val database: AppDatabase) : ViewModel() {

    private val _bills = MutableStateFlow<List<BillWithTag>>(emptyList())
    val bills: StateFlow<List<BillWithTag>> = _bills.asStateFlow()

    private val _tags = MutableStateFlow<List<Tag>>(emptyList())
    val tags: StateFlow<List<Tag>> = _tags.asStateFlow()

    private val _currentBudget = MutableStateFlow<MonthlyBudget?>(null)
    val currentBudget: StateFlow<MonthlyBudget?> = _currentBudget.asStateFlow()

    init {
        // 观察数据库变化
        viewModelScope.launch {
            database.billDao().getAllBillsWithTags().collect {
                _bills.value = it
            }
        }
        viewModelScope.launch {
            database.billDao().getAllTags().collect {
                _tags.value = it
            }
        }
        loadCurrentBudget()
    }

    fun loadCurrentBudget() {
        viewModelScope.launch {
            val yearMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
            _currentBudget.value = database.billDao().getBudget(yearMonth)
        }
    }

    fun setBudget(amount: Double) {
        viewModelScope.launch {
            val yearMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
            val budget = MonthlyBudget(yearMonth, amount)
            database.billDao().setBudget(budget)
            _currentBudget.value = budget
        }
    }

    fun addBill(amount: Double, tagId: Int, remark: String, isIncome: Boolean = false, imagePath: String? = null, dateMillis: Long? = null) {
        viewModelScope.launch {
            database.billDao().insertBill(
                Bill(amount = amount, tagId = tagId, remark = remark, isIncome = isIncome, imagePath = imagePath, date = dateMillis ?: System.currentTimeMillis())
            )
        }
    }

    fun addTag(name: String, iconName: String = "Label") {
        viewModelScope.launch {
            database.billDao().insertTag(Tag(name = name, iconName = iconName))
        }
    }

    fun updateBill(bill: Bill) {
        viewModelScope.launch {
            database.billDao().updateBill(bill)
        }
    }

    fun deleteBill(bill: Bill) {
        viewModelScope.launch {
            database.billDao().deleteBill(bill)
        }
    }
}

class BillViewModelFactory(private val database: AppDatabase) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BillViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return BillViewModel(database) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
