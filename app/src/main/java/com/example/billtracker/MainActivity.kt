package com.example.billtracker

import androidx.compose.foundation.verticalScroll
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.billtracker.data.AppDatabase
import com.example.billtracker.ui.BillViewModel
import com.example.billtracker.ui.BillViewModelFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.example.billtracker.ui.StatsScreen
import com.example.billtracker.ui.CalendarScreen
import com.example.billtracker.data.Bill
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.example.billtracker.utils.ImageUtils
import com.example.billtracker.data.BillWithTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.lazy.LazyRow
import com.example.billtracker.data.Tag
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.KeyboardType

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val database = AppDatabase.getDatabase(this)
        
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: BillViewModel = viewModel(
                        factory = BillViewModelFactory(database)
                    )
                    BillScreen(viewModel)
                }
            }
        }
    }
}

fun getIconByName(name: String): ImageVector {
    return when (name) {
        "Restaurant" -> Icons.Filled.Restaurant
        "DirectionsCar" -> Icons.Filled.DirectionsCar
        "ShoppingCart" -> Icons.Filled.ShoppingCart
        else -> Icons.Filled.Label
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BillScreen(viewModel: BillViewModel) {
    val bills by viewModel.bills.collectAsState()
    val tags by viewModel.tags.collectAsState()
    val currentBudget by viewModel.currentBudget.collectAsState()
    
    var showSheet by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<BillWithTag?>(null) }
    var initialDateMillisForAdd by remember { mutableStateOf<Long?>(null) }
    var currentTab by remember { mutableStateOf(0) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var initialAddDate by remember { mutableStateOf<Long?>(null) }
    
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp), tonalElevation = 8.dp) {
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.List, contentDescription = "明细") },
                    label = { Text("明细") },
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.DateRange, contentDescription = "日历") },
                    label = { Text("日历") },
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.PieChart, contentDescription = "统计") },
                    label = { Text("统计") },
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 }
                )
            }
        },
        floatingActionButton = {
            if (currentTab == 0) {
                FloatingActionButton(
                    onClick = { 
                        editingBill = null
                        initialAddDate = null
                        showSheet = true 
                    },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "记一笔")
                }
            }
        }
    ) { paddingValues ->
        if (currentTab == 0) {
            Column(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(16.dp)) {
                // 顶部状态大盘
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { showBudgetDialog = true },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val currentMonthBills = bills.filter {
                            val format = SimpleDateFormat("yyyy-MM", Locale.getDefault())
                            format.format(it.bill.date) == format.format(Date())
                        }
                        val totalIncome = currentMonthBills.filter { it.bill.isIncome }.sumOf { it.bill.amount }
                        val totalExpense = currentMonthBills.filter { !it.bill.isIncome }.sumOf { it.bill.amount }
                        val currentBalance = (currentBudget?.budget ?: 0.0) + totalIncome - totalExpense

                        Text(text = "本月剩余可用余额", style = MaterialTheme.typography.labelLarge)
                        Text(text = "￥${String.format("%.2f", currentBalance)}", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("预设总额: ￥${currentBudget?.budget ?: "0.00"}", style = MaterialTheme.typography.bodySmall)
                            Text("支出: ￥${String.format("%.2f", totalExpense)} | 收入: ￥${String.format("%.2f", totalIncome)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                
                val groupedBills = bills.groupBy { 
                    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it.bill.date))
                }.toSortedMap(compareByDescending { it })
                
                LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 88.dp)) {
                    if (groupedBills.isEmpty()) {
                        item { 
                            Text(text = "暂无账单，点击右下角添加！", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.outline)
                        }
                    } else {
                        groupedBills.forEach { (dateString, dailyBills) ->
                            item {
                                val dailyIncome = dailyBills.filter { it.bill.isIncome }.sumOf { it.bill.amount }
                                val dailyExpense = dailyBills.filter { !it.bill.isIncome }.sumOf { it.bill.amount }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = dateString, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "收:￥${String.format("%.2f", dailyIncome)}  支:￥${String.format("%.2f", dailyExpense)}", 
                                        style = MaterialTheme.typography.labelSmall, 
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                            items(dailyBills) { billWithTag ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable {
                                            editingBill = billWithTag
                                            showSheet = true
                                        },
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                shape = androidx.compose.foundation.shape.CircleShape,
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                modifier = Modifier.padding(end = 16.dp).size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = getIconByName(billWithTag.tag.iconName),
                                                    contentDescription = billWithTag.tag.name,
                                                    modifier = Modifier.padding(12.dp),
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                            Column {
                                                Text(text = billWithTag.tag.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                                if (billWithTag.bill.remark.isNotBlank()) {
                                                    Text(text = billWithTag.bill.remark, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(billWithTag.bill.date))
                                                Text(text = timeStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                            }
                                        }
                                        Text(
                                            text = (if (billWithTag.bill.isIncome) "+" else "-") + "￥${billWithTag.bill.amount}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (billWithTag.bill.isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (currentTab == 1) {
            Box(modifier = Modifier.padding(paddingValues)) {
                CalendarScreen(bills, currentBudget, onAddRecordRequested = { targetDateMillis ->
                    initialAddDate = targetDateMillis
                    editingBill = null
                    showSheet = true
                }, onEditRecordRequested = { bill ->
                    editingBill = bill
                    showSheet = true
                })
            }
        } else {
            Box(modifier = Modifier.padding(paddingValues)) {
                StatsScreen(bills)
            }
        }
    }

    if (showBudgetDialog) {
        var budgetInput by remember { mutableStateOf(currentBudget?.budget?.toString()?.removeSuffix(".0") ?: "") }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("设置本月可用余额\n", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = budgetInput,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) budgetInput = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    label = { Text("金额") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = budgetInput.toDoubleOrNull()
                    if (v != null && v >= 0) {
                        viewModel.setBudget(v)
                        showBudgetDialog = false
                    }
                }) { Text("保存") }
            },
            dismissButton = {
                if (currentBudget != null) {
                    TextButton(onClick = { showBudgetDialog = false }) { Text("取消") }
                }
            }
        )
    }

    if (showSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState
        ) {
            AddBillSheet(
                tags = tags,
                initialBill = editingBill,
                initialAddDate = initialAddDate,
                onSave = { amount, tagId, remark, isIncome, imagePath, dateMillis ->
                    if (editingBill != null) {
                        viewModel.updateBill(editingBill!!.bill.copy(amount = amount, tagId = tagId, remark = remark, isIncome = isIncome, imagePath = imagePath, date = dateMillis))
                    } else {
                        viewModel.addBill(amount, tagId, remark, isIncome, imagePath, dateMillis = dateMillis)
                    }
                    showSheet = false
                },
                onAddTag = { tagName ->
                    viewModel.addTag(tagName) // 默认使用通用标签 Icon
                },
                onDelete = {
                    if (editingBill != null) {
                        viewModel.deleteBill(editingBill!!.bill)
                    }
                    showSheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddBillSheet(tags: List<Tag>, initialBill: BillWithTag?, initialAddDate: Long?, onSave: (Double, Int, String, Boolean, String?, Long) -> Unit, onAddTag: (String) -> Unit, onDelete: () -> Unit) {
    var amountStr by remember { mutableStateOf(initialBill?.bill?.amount?.toString()?.removeSuffix(".0") ?: "") }
    var remark by remember { mutableStateOf(initialBill?.bill?.remark ?: "") }
    var selectedTagId by remember { mutableStateOf<Int?>(initialBill?.bill?.tagId ?: tags.firstOrNull()?.id) }
    var isIncome by remember { mutableStateOf(initialBill?.bill?.isIncome ?: false) }
    var imagePath by remember { mutableStateOf<String?>(initialBill?.bill?.imagePath) }
    var showNewTagDialog by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }
    
    // State for Date editing
    var billDateMillis by remember { mutableStateOf(initialBill?.bill?.date ?: initialAddDate ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    var tempImageUri by remember { mutableStateOf<Uri?>(null) }
    
    // 相机意图发射器
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && tempImageUri != null) {
            imagePath = tempImageUri.toString()
        }
    }
    
    // 相册意图发射器
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            imagePath = uri.toString()
        }
    }
    
    // 确保默认选中第一个标签
    LaunchedEffect(tags) {
        if (selectedTagId == null && tags.isNotEmpty()) {
            selectedTagId = tags.first().id
        }
    }

    var showImagePreview by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (initialBill != null) "修改账单" else "记一笔", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (initialBill != null) {
                TextButton(onClick = onDelete) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // 收入/支出 切换区
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !isIncome,
                onClick = { isIncome = false },
                label = { Text("支出") }
            )
            FilterChip(
                selected = isIncome,
                onClick = { isIncome = true },
                label = { Text("收入") }
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        
        // 金额输入区
        OutlinedTextField(
            value = amountStr,
            onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountStr = it },
            label = { Text("金额 (￥)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineSmall
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Date Editor UI
        Surface(
            modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("账单日期", style = MaterialTheme.typography.bodyLarge)
                val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(billDateMillis))
                Text(dateStr, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        
        // 来源/标签选择区
        Text(if (isIncome) "收入来源？" else "花在哪里？", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))
        val defaultIncomeTags = listOf("工资", "理财", "兼职", "收债", "奖金", "其他收入")
        val defaultExpenseTags = listOf("餐饮", "交通", "购物", "娱乐", "日用", "通讯", "其他")
        
        AnimatedContent(
            targetState = isIncome,
            label = "tagsAnimation",
            transitionSpec = { fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300)) }
        ) { targetIsIncome ->
            val displayTagsForTarget = tags.filter { t -> 
                if (targetIsIncome) {
                    defaultIncomeTags.contains(t.name) || (!defaultExpenseTags.contains(t.name) && !defaultIncomeTags.contains(t.name))
                } else {
                    !defaultIncomeTags.contains(t.name) || defaultExpenseTags.contains(t.name)
                }
            }
            
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                displayTagsForTarget.forEach { tag ->
                    FilterChip(
                        selected = (tag.id == selectedTagId),
                        onClick = { selectedTagId = tag.id },
                        label = { Text(tag.name) },
                        leadingIcon = {
                            Icon(
                                imageVector = getIconByName(tag.iconName),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    )
                }
                // 新建标签按钮
                FilterChip(
                    selected = false,
                    onClick = { showNewTagDialog = true },
                    label = { Text("新建分类") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 备注及图片附件
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = remark,
                onValueChange = { remark = it },
                label = { Text("备注 (选填)") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            
            // 相册选择按钮
            IconButton(onClick = { galleryLauncher.launch("image/*") }) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = "相册")
            }
            
            // 拍照按钮
            IconButton(onClick = { 
                val uri = ImageUtils.createTempImageUri(context)
                tempImageUri = uri
                cameraLauncher.launch(uri)
            }) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = "拍照")
            }
        }
        
        // 图片预览区域
        if (imagePath != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.CenterStart) {
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    AsyncImage(
                        model = imagePath,
                        contentDescription = "附件截图",
                        modifier = Modifier.size(120.dp).clickable { showImagePreview = true },
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                }
                IconButton(
                    onClick = { imagePath = null },
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-8).dp)
                ) {
                    Icon(androidx.compose.material.icons.Icons.Filled.Close, contentDescription = "删除附件", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // 确定按钮
        Button(
            onClick = {
                val amount = amountStr.toDoubleOrNull()
                if (amount != null && amount > 0 && selectedTagId != null) {
                    onSave(amount, selectedTagId!!, remark, isIncome, imagePath, billDateMillis)
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            enabled = amountStr.toDoubleOrNull()?.let { it > 0 } == true && selectedTagId != null
        ) {
            Text("保存账单", style = MaterialTheme.typography.titleMedium)
        }
        
        if (showNewTagDialog) {
            AlertDialog(
                onDismissRequest = { showNewTagDialog = false },
                title = { Text("新建记账分类", fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = newTagName,
                        onValueChange = { newTagName = it },
                        label = { Text("分类名称 (如：宠物、话费)") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (newTagName.isNotBlank()) {
                                onAddTag(newTagName.trim())
                                newTagName = ""
                                showNewTagDialog = false
                            }
                        }
                    ) {
                        Text("确定")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNewTagDialog = false }) {
                        Text("取消")
                    }
                }
            )
        }
    }

    // Zoomed Image view Dialog
    if (showImagePreview && imagePath != null) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showImagePreview = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false) // Full screen
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.9f))
                    .clickable { showImagePreview = false },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = imagePath,
                    contentDescription = "大图预览",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                )
                IconButton(
                    onClick = { showImagePreview = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).statusBarsPadding()
                ) {
                    Icon(androidx.compose.material.icons.Icons.Filled.Close, contentDescription = "关闭", tint = androidx.compose.ui.graphics.Color.White)
                }
            }
        }
    }
    
    // Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = billDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { 
                        val oldCal = java.util.Calendar.getInstance().apply { timeInMillis = billDateMillis }
                        val newCal = java.util.Calendar.getInstance().apply { timeInMillis = it }
                        newCal.set(java.util.Calendar.HOUR_OF_DAY, oldCal.get(java.util.Calendar.HOUR_OF_DAY))
                        newCal.set(java.util.Calendar.MINUTE, oldCal.get(java.util.Calendar.MINUTE))
                        billDateMillis = newCal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

