@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddBillSheet(tags: List<Tag>, initialBill: BillWithTag?, onSave: (Double, Int, String, Boolean, String?) -> Unit, onAddTag: (String) -> Unit, onDelete: () -> Unit) {
    var amountStr by remember { mutableStateOf(initialBill?.bill?.amount?.toString()?.removeSuffix(".0") ?: "") }
    var remark by remember { mutableStateOf(initialBill?.bill?.remark ?: "") }
    var selectedTagId by remember { mutableStateOf<Int?>(initialBill?.bill?.tagId ?: tags.firstOrNull()?.id) }
    var isIncome by remember { mutableStateOf(initialBill?.bill?.isIncome ?: false) }
    var imagePath by remember { mutableStateOf<String?>(initialBill?.bill?.imagePath) }
    var showNewTagDialog by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }
    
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
                    onSave(amount, selectedTagId!!, remark, isIncome, imagePath)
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
}

