package com.example.billtracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.billtracker.data.BillWithTag
import com.example.billtracker.data.MonthlyBudget
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(bills: List<BillWithTag>, currentBudget: MonthlyBudget?, onAddRecordRequested: (Long) -> Unit, onEditRecordRequested: (BillWithTag) -> Unit) {
    // Current actual time
    val todayCal = Calendar.getInstance()
    
    // Target display month/year
    var currentYearRaw by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var currentMonthRaw by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    
    // Day Details Dialog State
    var selectedDay by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        
        // Navigation Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { 
                if (currentMonthRaw == 0) {
                    currentMonthRaw = 11
                    currentYearRaw -= 1
                } else {
                    currentMonthRaw -= 1
                }
            }) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Prev Month")
            }
            
            Text(
                "年 月", 
                style = MaterialTheme.typography.titleLarge, 
                fontWeight = FontWeight.Bold
            )
            
            IconButton(onClick = { 
                if (currentMonthRaw == 11) {
                    currentMonthRaw = 0
                    currentYearRaw += 1
                } else {
                    currentMonthRaw += 1
                }
            }) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Next Month")
            }
        }

        // Animated Content for switching months/years
        AnimatedContent(
            targetState = Pair(currentYearRaw, currentMonthRaw),
            transitionSpec = {
                val forward = if (targetState.first > initialState.first) {
                    true
                } else if (targetState.first == initialState.first && targetState.second > initialState.second) {
                    true
                } else {
                    false
                }
                
                if (forward) {
                    (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                        slideOutHorizontally { width -> -width } + fadeOut())
                } else {
                    (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                        slideOutHorizontally { width -> width } + fadeOut())
                }
            },
            label = "calendar_animation"
        ) { (targetYear, targetMonth) -> 
            
            // All calculating logic for the target month
            val displayCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, targetYear)
                set(Calendar.MONTH, targetMonth)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val daysInDisplayMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            
            val isViewingCurrentMonth = targetYear == todayCal.get(Calendar.YEAR) && targetMonth == todayCal.get(Calendar.MONTH)
            val currentDay = if (isViewingCurrentMonth) todayCal.get(Calendar.DAY_OF_MONTH) else -1
            
            val remainingDays = if (isViewingCurrentMonth) daysInDisplayMonth - currentDay + 1 else 0

            val currentMonthBills = bills.filter {
                val cal = Calendar.getInstance().apply { timeInMillis = it.bill.date }
                cal.get(Calendar.YEAR) == targetYear && cal.get(Calendar.MONTH) == targetMonth
            }
            
            val totalIncome = currentMonthBills.filter { it.bill.isIncome }.sumOf { it.bill.amount }
            val totalExpense = currentMonthBills.filter { !it.bill.isIncome }.sumOf { it.bill.amount }
            val currentBalance = if (isViewingCurrentMonth) {
                (currentBudget?.budget ?: 0.0) + totalIncome - totalExpense
            } else {
                totalIncome - totalExpense
            }
            
            val dailyAvg = if (isViewingCurrentMonth && remainingDays > 0) currentBalance / remainingDays else 0.0

            val billsByDay = currentMonthBills.groupBy { 
                val c = Calendar.getInstance().apply { timeInMillis = it.bill.date }
                c.get(Calendar.DAY_OF_MONTH)
            }

            // Set day to 1 to find out start position
            val helperCal = displayCal.clone() as Calendar
            helperCal.set(Calendar.DAY_OF_MONTH, 1)
            val firstDayOfWeek = helperCal.get(Calendar.DAY_OF_WEEK) - 1 

            Column(modifier = Modifier.fillMaxWidth()) {
                if (isViewingCurrentMonth) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("剩余可用: ￥" + String.format("%.2f", currentBalance), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("本月剩余:  天", style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Divider(color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.2f))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("建议每日平均可用", style = MaterialTheme.typography.labelLarge)
                            Text("￥" + String.format("%.2f", dailyAvg), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("总收入", style = MaterialTheme.typography.labelMedium)
                                Text("￥" + String.format("%.2f", totalIncome), style = MaterialTheme.typography.titleMedium, color = Color(0xFF4CAF50))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("总支出", style = MaterialTheme.typography.labelMedium)
                                Text("￥" + String.format("%.2f", totalExpense), style = MaterialTheme.typography.titleMedium, color = Color(0xFFE53935))
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                // Grid Calendar
                val weekdays = listOf("日", "一", "二", "三", "四", "五", "六")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    weekdays.forEach { 
                        Text(text = it, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                
                Column(modifier = Modifier.fillMaxWidth()) {
                    var currentPrintedDay = 1
                    for (week in 0 until 6) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            for (dayOfWeek in 0 until 7) {
                                if ((week == 0 && dayOfWeek < firstDayOfWeek) || currentPrintedDay > daysInDisplayMonth) {
                                    Box(modifier = Modifier.weight(1f).aspectRatio(1f)) // Empty box
                                } else {
                                    val dayNum = currentPrintedDay
                                    val dayBills = billsByDay[dayNum] ?: emptyList()
                                    val dayIncome = dayBills.filter { it.bill.isIncome }.sumOf { it.bill.amount }
                                    val dayExpense = dayBills.filter { !it.bill.isIncome }.sumOf { it.bill.amount }
                                    val net = dayIncome - dayExpense
                                    val firstImage = dayBills.firstOrNull { it.bill.imagePath != null }?.bill?.imagePath
                                    
                                    val isToday = dayNum == currentDay
                                    
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isToday) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { selectedDay = dayNum }
                                    ) {
                                        if (firstImage != null) {
                                            AsyncImage(
                                                model = firstImage,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
                                        }

                                        Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                            Text(
                                                text = dayNum.toString(), 
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = if (firstImage != null) Color.White else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.align(Alignment.TopStart)
                                            )
                                            
                                            if (dayBills.isNotEmpty()) {
                                                Column(
                                                    modifier = Modifier.align(Alignment.BottomEnd), 
                                                    horizontalAlignment = Alignment.End
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(if (net >= 0) Color(0xFF4CAF50) else Color(0xFFE53935))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    currentPrintedDay++
                                }
                            }
                        }
                        if (currentPrintedDay > daysInDisplayMonth) break
                    }
                }
            }
        }
    }

    // Day Details Dialog
    if (selectedDay != null) {
        val selectedDayBills = bills.filter {
            val cal = Calendar.getInstance().apply { timeInMillis = it.bill.date }
            cal.get(Calendar.YEAR) == currentYearRaw && 
            cal.get(Calendar.MONTH) == currentMonthRaw &&
            cal.get(Calendar.DAY_OF_MONTH) == selectedDay
        }
        
        val inc = selectedDayBills.filter { it.bill.isIncome }.sumOf { it.bill.amount }
        val exp = selectedDayBills.filter { !it.bill.isIncome }.sumOf { it.bill.amount }

        AlertDialog(
            onDismissRequest = { selectedDay = null },
            title = {
                Text("-- 盈亏: ￥" + String.format("%.2f", inc - exp))
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                    Text("收入: ￥" + String.format("%.2f", inc), color = Color(0xFF4CAF50))
                    Text("支出: ￥" + String.format("%.2f", exp), color = Color(0xFFE53935))
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    if (selectedDayBills.isEmpty()) {
                        Text("该日无账单记录", color = MaterialTheme.colorScheme.outline)
                    } else {
                        LazyColumn {
                            items(selectedDayBills) { b ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selectedDay = null
                                        onEditRecordRequested(b)
                                    }.padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(b.tag.name, style = MaterialTheme.typography.bodyMedium)
                                        if (b.bill.remark.isNotBlank()) Text(b.bill.remark, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(
                                        (if (b.bill.isIncome) "+" else "-") + "￥" + String.format("%.2f", b.bill.amount),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (b.bill.isIncome) Color(0xFF4CAF50) else Color(0xFFE53935)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { 
                    val targetCal = Calendar.getInstance()
                    targetCal.set(Calendar.YEAR, currentYearRaw)
                    targetCal.set(Calendar.MONTH, currentMonthRaw)
                    targetCal.set(Calendar.DAY_OF_MONTH, selectedDay!!)
                    
                    selectedDay = null
                    onAddRecordRequested(targetCal.timeInMillis)
                }) {
                    Text("该日补录")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedDay = null }) {
                    Text("关闭")
                }
            }
        )
    }
}
