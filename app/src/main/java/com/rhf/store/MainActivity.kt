package com.rhf.store

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ADMIN_PIN = "0580"
private val NavyBg = Color(0xFF0F172A)
private val AmberAccent = Color(0xFFD97706)
private val PageBg = Color(0xFFF1F5F9)

data class CategoryItem(
    val id: String,
    val name: String,
    val subcategories: List<String>
)

data class ProductItem(
    val id: String,
    val category: String,
    val subcategory: String,
    val name: String,
    val code: String,
    val price: Double,
    val imageBase64: String
)

data class CatalogState(
    val version: String = "1.0.0",
    val syncUrl: String = "",
    val lastSync: String = "مُدمج محلياً",
    val categories: List<CategoryItem> = defaultCategories(),
    val products: List<ProductItem> = defaultProducts()
)

private fun defaultCategories() = listOf(
    CategoryItem("perfumes", "العطورات والبخور", listOf("عطور شعبية", "بخور ومعمول")),
    CategoryItem("rosaries", "السبح", listOf("سبح عادية", "سبح فاخرة")),
    CategoryItem("toys", "الألعاب", listOf("ألعاب بنات", "سيارات بالريموت")),
    CategoryItem("gifts", "الساعات والهدايا", listOf("ساعات", "خواتم وهدايا"))
)

private fun defaultProducts() = listOf(
    ProductItem("p1", "perfumes", "عطور شعبية", "دهن عود ملكي", "PF-101", 120.0, ""),
    ProductItem("p2", "perfumes", "بخور ومعمول", "معمول دوسري فاخر", "PF-201", 65.0, ""),
    ProductItem("p3", "rosaries", "سبح عادية", "سبحة خشب صندل", "RS-101", 25.0, ""),
    ProductItem("p4", "toys", "سيارات بالريموت", "سيارة سباق ريموت", "TY-201", 95.0, ""),
    ProductItem("p5", "gifts", "ساعات", "ساعة رجالي كلاسيك", "GF-101", 110.0, "")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(
                    colorScheme = lightColorScheme(
                        primary = NavyBg,
                        secondary = AmberAccent,
                        background = PageBg,
                        surface = Color.White
                    )
                ) {
                    RHFAppScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RHFAppScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val catalogFile = remember { File(context.filesDir, "rhf_catalog.json") }
    val exportFile = remember { File(context.getExternalFilesDir(null), "products.json") }

    var catalog by remember { mutableStateOf(loadCatalog(catalogFile)) }
    var currentTab by remember { mutableStateOf("home") }
    var selectedCategory by remember { mutableStateOf<CategoryItem?>(null) }
    var selectedSub by remember { mutableStateOf("الكل") }
    var searchQuery by remember { mutableStateOf("") }

    var adminUnlocked by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var previewProduct by remember { mutableStateOf<ProductItem?>(null) }

    fun persist(updated: CatalogState) {
        catalog = updated
        saveCatalog(catalogFile, updated)
    }

    suspend fun syncRemote(manual: Boolean) {
        val url = catalog.syncUrl.trim()
        if (url.isEmpty()) {
            if (manual) statusMessage = "أضف رابط products.json من الإدارة أولاً"
            return
        }
        if (manual) statusMessage = "جاري جلب آخر تحديث..."
        val fetched = withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL("$url?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                parseCatalogJson(text, url)
            }.getOrNull()
        }
        if (fetched != null) {
            persist(fetched)
            selectedCategory = catalog.categories.firstOrNull { it.id == selectedCategory?.id }
            if (manual) statusMessage = "تم تحديث الأقسام والمنتجات والصور ✅"
        } else if (manual) {
            statusMessage = "تعذر الاتصال، يتم العرض من الذاكرة المحلية"
        }
    }

    LaunchedEffect(Unit) {
        syncRemote(manual = false)
    }

    Scaffold(
        containerColor = PageBg,
        topBar = {
            Surface(color = NavyBg, contentColor = Color.White) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("مؤسسة آر إتش إف", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("RHF للهدايا والخردوات • v${catalog.version}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                    }
                    FilledTonalButton(
                        onClick = { scope.launch { syncRemote(manual = true) } },
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = AmberAccent, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحديث")
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = currentTab == "home",
                    onClick = {
                        currentTab = "home"
                        selectedCategory = null
                    },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("الرئيسية") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { scope.launch { syncRemote(manual = true) } },
                    icon = { Icon(Icons.Default.Sync, contentDescription = null) },
                    label = { Text("مزامنة") }
                )
                NavigationBarItem(
                    selected = currentTab == "admin",
                    onClick = {
                        if (adminUnlocked) currentTab = "admin" else showPinDialog = true
                    },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("الإدارة") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp)
        ) {
            statusMessage?.let { msg ->
                Surface(
                    color = NavyBg,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clickable { statusMessage = null }
                ) {
                    Text(msg, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                }
            }

            if (currentTab != "admin") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    placeholder = { Text("ابحث بالاسم، الكود، أو القسم...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White)
                )
            }

            if (searchQuery.isNotBlank() && currentTab != "admin") {
                val results = catalog.products.filter {
                    it.name.contains(searchQuery, true) ||
                        it.code.contains(searchQuery, true) ||
                        it.subcategory.contains(searchQuery, true)
                }
                ProductsList(results, onPreview = { previewProduct = it })
            } else {
                when (currentTab) {
                    "home" -> HomeCategoriesView(
                        catalog = catalog,
                        onSelectCategory = { cat ->
                            selectedCategory = cat
                            selectedSub = "الكل"
                            currentTab = "category"
                        },
                        onOpenAdmin = {
                            if (adminUnlocked) currentTab = "admin" else showPinDialog = true
                        }
                    )
                    "category" -> {
                        val cat = selectedCategory
                        if (cat != null) {
                            CategoryProductsView(
                                category = cat,
                                selectedSub = selectedSub,
                                onSelectSub = { selectedSub = it },
                                onBack = { currentTab = "home" },
                                products = catalog.products.filter {
                                    it.category == cat.id && (selectedSub == "الكل" || it.subcategory == selectedSub)
                                },
                                onPreview = { previewProduct = it }
                            )
                        }
                    }
                    "admin" -> AdminPanelView(
                        catalog = catalog,
                        exportPath = exportFile.absolutePath,
                        onSaveCatalog = { updated, msg ->
                            persist(updated)
                            if (msg != null) statusMessage = msg
                        },
                        onExport = {
                            saveCatalog(exportFile, catalog)
                            statusMessage = "تم تصدير products.json — ارفعه على GitHub ليصل للموظفين"
                        }
                    )
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("دخول الإدارة") },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it },
                    label = { Text("الرقم السري") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (pinInput.trim() == ADMIN_PIN) {
                        adminUnlocked = true
                        showPinDialog = false
                        pinInput = ""
                        currentTab = "admin"
                    } else {
                        statusMessage = "الرقم السري غير صحيح"
                    }
                }) { Text("دخول") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("إلغاء") }
            }
        )
    }

    previewProduct?.let { p ->
        val bmp = remember(p.imageBase64) { decodeBase64Bitmap(p.imageBase64) }
        AlertDialog(
            onDismissRequest = { previewProduct = null },
            title = { Text(p.name) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = p.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    Text("${p.price} ر.س", fontWeight = FontWeight.Bold, color = AmberAccent)
                }
            },
            confirmButton = {
                TextButton(onClick = { previewProduct = null }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
fun HomeCategoriesView(
    catalog: CatalogState,
    onSelectCategory: (CategoryItem) -> Unit,
    onOpenAdmin: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الأقسام الرئيسية", fontWeight = FontWeight.Bold)
                Text("${catalog.products.size} منتج", color = Color.Gray)
            }
        }
        items(catalog.categories.chunked(2)) { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { cat ->
                    val count = catalog.products.count { it.category == cat.id }
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectCategory(cat) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(cat.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text("${cat.subcategories.size} أقسام • $count منتج", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyBg, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("قاعدة البيانات المحلية (أوفلاين)", fontWeight = FontWeight.Bold)
                        Text("آخر تحديث: ${catalog.lastSync}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                    }
                    Button(onClick = onOpenAdmin, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155))) {
                        Text("الإدارة")
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryProductsView(
    category: CategoryItem,
    selectedSub: String,
    onSelectSub: (String) -> Unit,
    onBack: () -> Unit,
    products: List<ProductItem>,
    onPreview: (ProductItem) -> Unit
) {
    Column {
        TextButton(onClick = onBack) {
            Icon(Icons.Default.ArrowForward, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("العودة للرئيسية")
        }
        val chips = listOf("الكل") + category.subcategories
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
            items(chips) { sub ->
                FilterChip(
                    selected = selectedSub == sub,
                    onClick = { onSelectSub(sub) },
                    label = { Text(sub) }
                )
            }
        }
        ProductsList(products, onPreview = onPreview)
    }
}

@Composable
fun ProductsList(products: List<ProductItem>, onPreview: (ProductItem) -> Unit) {
    if (products.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("لا توجد منتجات في هذا القسم", color = Color.Gray)
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        items(products, key = { it.id }) { p ->
            val bmp = remember(p.imageBase64) { decodeBase64Bitmap(p.imageBase64) }
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onPreview(p) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF8FAFC)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(bitmap = bmp.asImageBitmap(), contentDescription = p.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Default.Inventory2, contentDescription = null, tint = Color.Gray)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, fontWeight = FontWeight.Bold)
                        Text("${p.subcategory} ${if (p.code.isNotBlank()) "• ${p.code}" else ""}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                    Text("${p.price} ر.س", fontWeight = FontWeight.ExtraBold, color = AmberAccent)
                }
            }
        }
    }
}

@Composable
fun AdminPanelView(
    catalog: CatalogState,
    exportPath: String,
    onSaveCatalog: (CatalogState, String?) -> Unit,
    onExport: () -> Unit
) {
    val context = LocalContext.current

    var newCatName by remember { mutableStateOf("") }
    var targetCatForSub by remember { mutableStateOf(catalog.categories.firstOrNull()) }
    var newSubName by remember { mutableStateOf("") }

    var editingProductId by remember { mutableStateOf<String?>(null) }
    var selectedCat by remember { mutableStateOf(catalog.categories.first()) }
    var selectedSub by remember { mutableStateOf(selectedCat.subcategories.firstOrNull() ?: "عام") }
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var imageBase64 by remember { mutableStateOf("") }

    var syncUrl by remember { mutableStateOf(catalog.syncUrl) }
    var version by remember { mutableStateOf(catalog.version) }

    LaunchedEffect(catalog.categories) {
        if (catalog.categories.isNotEmpty()) {
            if (catalog.categories.none { it.id == selectedCat.id }) {
                selectedCat = catalog.categories.first()
                selectedSub = selectedCat.subcategories.firstOrNull() ?: "عام"
            }
            if (targetCatForSub == null || catalog.categories.none { it.id == targetCatForSub?.id }) {
                targetCatForSub = catalog.categories.first()
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            imageBase64 = encodeUriToCompressedBase64(context, uri)
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إدارة الأقسام الرئيسية والفرعية", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCatName,
                            onValueChange = { newCatName = it },
                            label = { Text("قسم رئيسي جديد") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(onClick = {
                            val clean = newCatName.trim()
                            if (clean.isNotEmpty()) {
                                val id = "cat_${System.currentTimeMillis()}"
                                val created = CategoryItem(id, clean, listOf("عام"))
                                val updatedCats = catalog.categories + created
                                selectedCat = created
                                selectedSub = "عام"
                                targetCatForSub = created
                                newCatName = ""
                                onSaveCatalog(catalog.copy(categories = updatedCats), "تمت إضافة القسم الرئيسي ✅")
                            }
                        }) { Text("إضافة") }
                    }

                    Text("إضافة قسم فرعي داخل قسم موجود:", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(catalog.categories) { cat ->
                            FilterChip(
                                selected = targetCatForSub?.id == cat.id,
                                onClick = { targetCatForSub = cat },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newSubName,
                            onValueChange = { newSubName = it },
                            label = { Text("اسم القسم الفرعي") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(onClick = {
                            val sub = newSubName.trim()
                            val target = targetCatForSub
                            if (target != null && sub.isNotEmpty()) {
                                val updatedCats = catalog.categories.map { c ->
                                    if (c.id == target.id && sub !in c.subcategories) {
                                        c.copy(subcategories = c.subcategories + sub)
                                    } else c
                                }
                                newSubName = ""
                                onSaveCatalog(catalog.copy(categories = updatedCats), "تمت إضافة القسم الفرعي ✅")
                            }
                        }) { Text("إضافة") }
                    }

                    catalog.categories.forEach { cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${cat.name} (${cat.subcategories.joinToString("، ")})", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            if (catalog.categories.size > 1) {
                                IconButton(onClick = {
                                    val updatedCats = catalog.categories.filterNot { it.id == cat.id }
                                    val updatedProds = catalog.products.filterNot { it.category == cat.id }
                                    onSaveCatalog(catalog.copy(categories = updatedCats, products = updatedProds), "تم حذف القسم")
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFDC2626))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (editingProductId == null) "إضافة منتج جديد" else "تعديل منتج", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المنتج") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("السعر (ريال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("الكود (اختياري)") }, modifier = Modifier.fillMaxWidth())

                    Text("القسم الرئيسي:", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(catalog.categories) { cat ->
                            FilterChip(
                                selected = selectedCat.id == cat.id,
                                onClick = {
                                    selectedCat = cat
                                    selectedSub = cat.subcategories.firstOrNull() ?: "عام"
                                },
                                label = { Text(cat.name) }
                            )
                        }
                    }

                    Text("القسم الفرعي:", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(selectedCat.subcategories) { sub ->
                            FilterChip(
                                selected = selectedSub == sub,
                                onClick = { selectedSub = sub },
                                label = { Text(sub) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Image, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (imageBase64.isEmpty()) "اختيار صورة" else "تغيير الصورة")
                        }
                        Button(
                            onClick = {
                                val p = price.toDoubleOrNull()
                                if (name.isNotBlank() && p != null) {
                                    val newItem = ProductItem(
                                        id = editingProductId ?: "p_${System.currentTimeMillis()}",
                                        category = selectedCat.id,
                                        subcategory = selectedSub,
                                        name = name.trim(),
                                        code = code.trim(),
                                        price = p,
                                        imageBase64 = imageBase64
                                    )
                                    val updatedList = if (editingProductId == null) {
                                        listOf(newItem) + catalog.products
                                    } else {
                                        catalog.products.map { if (it.id == editingProductId) newItem else it }
                                    }
                                    onSaveCatalog(catalog.copy(products = updatedList), if (editingProductId == null) "تمت إضافة المنتج ✅" else "تم حفظ التعديل ✅")
                                    editingProductId = null; name = ""; price = ""; code = ""; imageBase64 = ""
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (editingProductId == null) "حفظ" else "تحديث") }
                    }
                    if (editingProductId != null) {
                        TextButton(onClick = {
                            editingProductId = null; name = ""; price = ""; code = ""; imageBase64 = ""
                        }) { Text("إلغاء التعديل") }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("المزامنة وتصدير التحديث للموظفين", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = version, onValueChange = { version = it }, label = { Text("رقم الإصدار (مثال 1.0.1)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = syncUrl, onValueChange = { syncUrl = it }, label = { Text("رابط products.json الخام على GitHub") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSaveCatalog(
                                catalog.copy(version = version.trim().ifEmpty { "1.0.0" }, syncUrl = syncUrl.trim()),
                                "تم حفظ رابط المزامنة والإصدار ✅"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حفظ إعدادات المزامنة") }
                    OutlinedButton(onClick = onExport, modifier = Modifier.fillMaxWidth()) {
                        Text("تصدير products.json")
                    }
                    Text("مسار التصدير: $exportPath", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
            }
        }

        items(catalog.products, key = { it.id }) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(modifier = Modifier.padding(10.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, fontWeight = FontWeight.Bold)
                        Text("${item.price} ر.س • ${item.subcategory}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                    IconButton(onClick = {
                        editingProductId = item.id
                        name = item.name
                        price = item.price.toString()
                        code = item.code
                        imageBase64 = item.imageBase64
                        catalog.categories.firstOrNull { it.id == item.category }?.let {
                            selectedCat = it
                            selectedSub = item.subcategory
                        }
                    }) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = NavyBg)
                    }
                    IconButton(onClick = {
                        onSaveCatalog(catalog.copy(products = catalog.products.filterNot { it.id == item.id }), "تم حذف المنتج")
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFDC2626))
                    }
                }
            }
        }
    }
}

private fun encodeUriToCompressedBase64(context: android.content.Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val original = BitmapFactory.decodeStream(input) ?: return ""
            val maxSide = 480
            val scale = minOf(maxSide.toFloat() / original.width, maxSide.toFloat() / original.height, 1f)
            val resized = Bitmap.createScaledBitmap(
                original,
                (original.width * scale).toInt().coerceAtLeast(1),
                (original.height * scale).toInt().coerceAtLeast(1),
                true
            )
            val out = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, 72, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } ?: ""
    }.getOrDefault("")
}

private fun decodeBase64Bitmap(b64: String): Bitmap? {
    if (b64.isBlank()) return null
    val clean = b64.substringAfter("base64,", b64)
    return runCatching {
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

private fun loadCatalog(file: File): CatalogState {
    if (!file.exists()) return CatalogState()
    return runCatching { parseCatalogJson(file.readText(), "") }.getOrDefault(CatalogState())
}

private fun saveCatalog(file: File, state: CatalogState) {
    val root = JSONObject().apply {
        put("version", state.version)
        put("syncUrl", state.syncUrl)
        put("lastSync", state.lastSync)
        val cats = JSONArray()
        state.categories.forEach { c ->
            cats.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("subcategories", JSONArray(c.subcategories))
            })
        }
        put("categories", cats)
        val prods = JSONArray()
        state.products.forEach { p ->
            prods.put(JSONObject().apply {
                put("id", p.id)
                put("category", p.category)
                put("subcategory", p.subcategory)
                put("name", p.name)
                put("code", p.code)
                put("price", p.price)
                put("image", p.imageBase64)
            })
        }
        put("products", prods)
    }
    file.writeText(root.toString(2))
}

private fun parseCatalogJson(jsonText: String, fallbackUrl: String): CatalogState {
    val root = JSONObject(jsonText)
    val version = root.optString("version", "1.0.0")
    val syncUrl = root.optString("syncUrl", fallbackUrl).ifBlank { fallbackUrl }

    val catsJson = root.optJSONArray("categories")
    val categories = if (catsJson != null && catsJson.length() > 0) {
        (0 until catsJson.length()).map { i ->
            val o = catsJson.getJSONObject(i)
            val subsArr = o.optJSONArray("subcategories") ?: JSONArray()
            val subs = (0 until subsArr.length()).map { j -> subsArr.getString(j) }
            CategoryItem(o.optString("id"), o.optString("name"), subs)
        }
    } else defaultCategories()

    val prodsJson = root.optJSONArray("products") ?: JSONArray()
    val products = (0 until prodsJson.length()).map { i ->
        val o = prodsJson.getJSONObject(i)
        ProductItem(
            id = o.optString("id", "p_$i"),
            category = o.optString("category", "gifts"),
            subcategory = o.optString("subcategory", "عام"),
            name = o.optString("name", ""),
            code = o.optString("code", ""),
            price = o.optDouble("price", 0.0),
            imageBase64 = o.optString("image", "")
        )
    }
    return CatalogState(
        version = version,
        syncUrl = syncUrl,
        lastSync = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()),
        categories = categories,
        products = products
    )
}
