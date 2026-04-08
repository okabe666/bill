package com.example.billtracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.billtracker.data.BillWithTag
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(bills: List<BillWithTag>) {
    var timeRange by remember { mutableStateOf("本月") }
    val timeRanges = listOf("近7天", "近30天", "本月", "自定义")

    var customStartDate by remember { mutableStateOf<Long?>(null) }
    var customEndDate by remember { mutableStateOf<Long?>(null) }
    
    var showDateRangePicker by remember { mutableStateOf(false) }
    val dateRangePickerState = rememberDateRangePickerState()

    if (showDateRangePicker) {
        val confirmEnabled = dateRangePickerState.selectedStartDateMillis != null && dateRangePickerState.selectedEndDateMillis != null
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDateRangePicker = false
                        val start = dateRangePickerState.selectedStartDateMillis
                        val end = dateRangePickerState.selectedEndDateMillis
                        if (start != null && end != null) {
                            val calS = Calendar.getInstance().apply { timeInMillis = start }
                            calS.set(Calendar.HOUR_OF_DAY, 0)
                            calS.set(Calendar.MINUTE, 0)
                            calS.set(Calendar.SECOND, 0)
                            customStartDate = calS.timeInMillis
                            
                            val calE = Calendar.getInstance().apply { timeInMillis = end }
                            calE.set(Calendar.HOUR_OF_DAY, 23)
                            calE.set(Calendar.MINUTE, 59)
                            calE.set(Calendar.SECOND, 59)
                            customEndDate = calE.timeInMillis
                        }
                    },
                    enabled = confirmEnabled
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DateRangePicker(
                state = dateRangePickerState,
                title = { Text(text = "选择日期范围", modifier = Modifier.padding(16.dp)) },
                showModeToggle = false,
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
        }
    }
    
    val showStartDatePicker = { showDateRangePicker = true }

    val filteredBills = bills.filter {
        val cal = Calendar.getInstance()
        when (timeRange) {
            "近7天" -> {
                cal.add(Calendar.DAY_OF_YEAR, -7)
                it.bill.date >= cal.timeInMillis
            }
            "近30天" -> {
                cal.add(Calendar.DAY_OF_YEAR, -30)
                it.bill.date >= cal.timeInMillis
            }
            "本月" -> isCurrentMonth(it.bill.date)
            "自定义" -> {
                val s = customStartDate ?: 0L
                val e = customEndDate ?: Long.MAX_VALUE
                it.bill.date in s..e
            }
            else -> true
        }
    }
    
    // 聚焦当前选择范围内的花销
    val expenseByTag = filteredBills
        .filter { !it.bill.isIncome }
        .groupBy { it.tag.name }
        .mapValues { entry -> entry.value.sumOf { it.bill.amount } }
        .toList()
        .sortedByDescending { it.second }

    // 趋势图，判断是否按日
    val isDailyTrend = timeRange == "近7天" || timeRange == "近30天" || 
        (timeRange == "自定义" && (customEndDate ?: 0L) - (customStartDate ?: 0L) <= 60L * 24 * 60 * 60 * 1000)

    val formatTrend = if (isDailyTrend) SimpleDateFormat("MM-dd", Locale.getDefault()) else SimpleDateFormat("yy-MM", Locale.getDefault())
    val trendData = filteredBills
        .filter { !it.bill.isIncome }
        .groupBy { formatTrend.format(it.bill.date) }
        .mapValues { entry -> entry.value.sumOf { it.bill.amount } }
        .toList()
        .sortedBy { it.first } 
        .takeLast(if (isDailyTrend) (if (timeRange == "近7天") 7 else if (timeRange == "自定义") 60 else 30) else 12) 

    val colors = listOf(
        Color(0xFFE57373), Color(0xFF81C784), Color(0xFF64B5F6),
        Color(0xFFFFD54F), Color(0xFFBA68C8), Color(0xFFFF8A65), Color(0xFF4DB6AC)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        // Section 1: 分布卡片
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header & Dropdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("消费分布", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded },
                        modifier = Modifier.width(120.dp)
                    ) {
                        OutlinedTextField(
                            value = timeRange,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.menuAnchor(),
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            singleLine = true
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            timeRanges.forEach { selectionOption ->
                                DropdownMenuItem(
                                    text = { Text(selectionOption) },
                                    onClick = {
                                        timeRange = selectionOption
                                        expanded = false
                                        if (selectionOption == "自定义") {
                                            showStartDatePicker()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                
                if (timeRange == "自定义") {
                    Spacer(modifier = Modifier.height(12.dp))
                    val fmt = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
                    val startStr = if (customStartDate != null) fmt.format(customStartDate) else "开始日期"
                    val endStr = if (customEndDate != null) fmt.format(customEndDate) else "结束日期"
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showStartDatePicker() },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("当前统计范围:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("$startStr  至  $endStr", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = "修改日期范围",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                if (expenseByTag.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        Text("当前时段太干净啦～\n暂无消费记录哦", color = MaterialTheme.colorScheme.outline, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth().height(150.dp), verticalAlignment = Alignment.CenterVertically) {
                        // 饼图
                        Canvas(modifier = Modifier.size(120.dp)) {
                            val total = expenseByTag.sumOf { it.second }
                            var startAngle = -90f
                            expenseByTag.forEachIndexed { index, pair ->
                                val sweepAngle = (pair.second / total * 360f).toFloat()
                                drawArc(
                                    color = colors[index % colors.size],
                                    startAngle = startAngle,
                                    sweepAngle = sweepAngle,
                                    useCenter = true,
                                    size = Size(size.width, size.height)
                                )
                                startAngle += sweepAngle
                            }
                        }
                        Spacer(modifier = Modifier.width(24.dp))
                        // 图例
                        Column(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                            expenseByTag.take(5).forEachIndexed { index, pair ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = colors[index % colors.size], shape = androidx.compose.foundation.shape.CircleShape, modifier = Modifier.size(8.dp)) {}
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(pair.first, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text("￥", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }

        // Section 2: 趋势卡片
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("花销趋势", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                
                if (trendData.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        Text("暂无支出记录", color = MaterialTheme.colorScheme.outline)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .padding(top = 16.dp, bottom = 8.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val maxAmount = trendData.maxOfOrNull { it.second }?.toFloat() ?: 1f
                            val w = size.width
                            val h = size.height
                            
                            var prevPoint: Offset? = null
                            val primaryColor = Color(0xFF1976D2)
                            
                            if (trendData.size == 1) {
                                val point = Offset(w / 2, h - (trendData[0].second.toFloat() / maxAmount * h))
                                drawCircle(color = primaryColor, radius = 5.dp.toPx(), center = point)
                                drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = point)
                            } else {
                                val stepX = w / (trendData.size - 1)
                                trendData.forEachIndexed { index, pair ->
                                    val x = index * stepX
                                    val y = h - (pair.second.toFloat() / maxAmount * h)
                                    val point = Offset(x, y)
                                    
                                    if (prevPoint != null) {
                                        drawLine(color = primaryColor, start = prevPoint!!, end = point, strokeWidth = 3.dp.toPx())
                                    }
                                    prevPoint = point
                                }
                                trendData.forEachIndexed { index, pair ->
                                    val x = index * stepX
                                    val y = h - (pair.second.toFloat() / maxAmount * h)
                                    val point = Offset(x, y)
                                    drawCircle(color = primaryColor, radius = 4.dp.toPx(), center = point)
                                    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = point)
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        if (trendData.size == 1) {
                            Text(trendData[0].first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        } else {
                            Text(trendData.first().first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            if (trendData.size > 2) {
                                Text(trendData[trendData.size / 2].first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            }
                            Text(trendData.last().first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

fun isCurrentMonth(dateMillis: Long): Boolean {
    val calEvent = Calendar.getInstance().apply { timeInMillis = dateMillis }
    val calNow = Calendar.getInstance()
    return calEvent.get(Calendar.YEAR) == calNow.get(Calendar.YEAR) &&
           calEvent.get(Calendar.MONTH) == calNow.get(Calendar.MONTH)
}
