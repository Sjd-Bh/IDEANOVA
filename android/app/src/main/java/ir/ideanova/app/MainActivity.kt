package ir.ideanova.app

import android.os.Bundle
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF071426)
private val Panel = Color(0xFF102744)
private val Cyan = Color(0xFF42C5FF)
private val Muted = Color(0xFFAAC3DC)
private val White = Color(0xFFF4F8FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { IdeaNovaApp() }
    }
}

data class DemoIdea(
    val id: Int,
    val title: String,
    val category: String,
    val summary: String,
    val raised: Int,
    val goal: Int,
    val mode: String,
    val reward: String
)

@Composable
fun IdeaNovaApp() {
    var entered by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf("خانه") }
    var selectedIdea by remember { mutableStateOf<DemoIdea?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val ideas = remember { mutableStateListOf<DemoIdea>().apply { addAll(loadIdeas(context)) } }
    fun addIdea(title: String, category: String, description: String) {
        val nextId = (ideas.maxOfOrNull { it.id } ?: 0) + 1
        ideas.add(0, DemoIdea(nextId, title, category, description, 0, 100, "در انتظار بررسی", "پس از تأیید صاحب ایده مشخص می‌کند"))
        saveIdeas(context, ideas.toList())
        selected = "خانه"
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, background = Navy, surface = Panel)) {
            if (!entered) {
                LoginScreen(onContinue = { entered = true })
            } else Scaffold(containerColor = Navy, bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = White) {
                    listOf("خانه", "کشف", "ثبت ایده", "بازار", "حساب").forEach { label ->
                        val icon = when (label) {
                            "خانه" -> Icons.Default.Home
                            "کشف" -> Icons.Default.Explore
                            "ثبت ایده" -> Icons.Default.AddCircle
                            "بازار" -> Icons.Default.Storefront
                            else -> Icons.Default.Person
                        }
                        NavigationBarItem(
                            selected = selected == label && selectedIdea == null,
                            onClick = { selected = label; selectedIdea = null },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 10.sp) }
                        )
                    }
                }
            }) { padding ->
                if (selectedIdea != null) {
                    IdeaDetailScreen(selectedIdea!!, Modifier.padding(padding), onBack = { selectedIdea = null })
                } else {
                    when (selected) {
                        "ثبت ایده" -> CreateIdeaScreen(Modifier.padding(padding), onSave = ::addIdea)
                        "حساب" -> AccountScreen(Modifier.padding(padding))
                        "بازار" -> MarketplaceScreen(ideas, Modifier.padding(padding), onSelect = { selectedIdea = it })
                        "کشف" -> HomeScreen(ideas, Modifier.padding(padding), showSearch = true, onSelect = { selectedIdea = it })
                        else -> HomeScreen(ideas, Modifier.padding(padding), onSelect = { selectedIdea = it })
                    }
                }
            }
        }
    }
}

private fun loadIdeas(context: Context): List<DemoIdea> {
    val defaults = listOf(
        DemoIdea(1, "ایستگاه شارژ هوشمند خودرو", "انرژی و فناوری", "راهکاری برای مدیریت هوشمند شارژ خودروهای برقی و کاهش اتلاف انرژی.", 65, 100, "حمایت در برابر پاداش", "دریافت نسخه اولیه محصول و عضویت در باشگاه حامیان"),
        DemoIdea(2, "ربات هوشمند کشاورزی", "کشاورزی و صنعت", "نمونه اولیه ربات برای پایش مزرعه و آبیاری دقیق با مصرف کمتر آب.", 35, 100, "حمایت در برابر پاداش", "بازدید از نمونه اولیه و دریافت گزارش پیشرفت"),
        DemoIdea(3, "سامانه بازیافت هوشمند", "محیط زیست", "سامانه‌ای برای تفکیک و پایش پسماند در مجتمع‌های مسکونی.", 20, 80, "عرضه حق بهره‌برداری", "پیشنهادهای واگذاری حق بهره‌برداری پذیرفته می‌شود")
    )
    return try {
        val raw = context.getSharedPreferences("ideanova_local", Context.MODE_PRIVATE).getString("ideas", null) ?: return defaults
        val array = JSONArray(raw)
        (0 until array.length()).map { i -> array.getJSONObject(i).let { o -> DemoIdea(o.getInt("id"), o.getString("title"), o.getString("category"), o.getString("summary"), o.getInt("raised"), o.getInt("goal"), o.getString("mode"), o.getString("reward")) } }
    } catch (_: Exception) { defaults }
}

private fun saveIdeas(context: Context, ideas: List<DemoIdea>) {
    val array = JSONArray()
    ideas.forEach { idea -> array.put(JSONObject().apply {
        put("id", idea.id); put("title", idea.title); put("category", idea.category); put("summary", idea.summary)
        put("raised", idea.raised); put("goal", idea.goal); put("mode", idea.mode); put("reward", idea.reward)
    }) }
    context.getSharedPreferences("ideanova_local", Context.MODE_PRIVATE).edit().putString("ideas", array.toString()).apply()
}

@Composable
fun LoginScreen(onContinue: () -> Unit) {
    var phone by remember { mutableStateOf("") }
    var showNotice by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF061329), Color(0xFF0B2342), Color(0xFF071426))))) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ideanova_brand),
                contentDescription = "لوگوی ایده‌نووا؛ نماد مغز و فناوری",
                modifier = Modifier.size(210.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(12.dp))
            Text("ایده‌ها، آینده را می‌سازند", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("ایده‌ات را معرفی کن؛ برای ساخت آینده همراه پیدا کن.", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(28.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter(Char::isDigit).take(11) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("شماره موبایل") },
                placeholder = { Text("مثلاً ۰۹۱۲۱۲۳۴۵۶۷") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0xFF315476), focusedBorderColor = Cyan)
            )
            Spacer(Modifier.height(14.dp))
            Button(onClick = { showNotice = true }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(15.dp)) {
                Text("ورود / ثبت‌نام", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            if (showNotice) {
                Text("ورود پیامکی هنوز فعال نیست؛ برای مشاهده نسخه نمایشی ادامه بده.", color = Cyan, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
            }
            OutlinedButton(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(15.dp)) {
                Text("ورود به‌صورت مهمان")
            }
            Spacer(Modifier.height(18.dp))
            Text("بازار امن ایده‌ها، حمایت و نوآوری", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun HomeScreen(ideas: List<DemoIdea>, modifier: Modifier = Modifier, showSearch: Boolean = false, onSelect: (DemoIdea) -> Unit) {
    var query by remember { mutableStateOf("") }
    val visible = ideas.filter { it.title.contains(query, true) || it.category.contains(query, true) }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(top = 22.dp, bottom = 24.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(painter = painterResource(id = R.drawable.ideanova_brand), contentDescription = "نشان ایده‌نووا", modifier = Modifier.size(58.dp), contentScale = ContentScale.Crop)
                    Column {
                        Text("IDEANOVA", color = White, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Text("بازار ایده‌ها و نوآوری‌ها", color = Muted, fontSize = 11.sp)
                    }
                }
                Surface(color = Panel, shape = RoundedCornerShape(14.dp)) {
                    Text("●", color = Cyan, modifier = Modifier.padding(horizontal = 17.dp, vertical = 12.dp))
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF12365A), Color(0xFF101E38))), RoundedCornerShape(24.dp)).padding(20.dp)) {
                Text("ایده‌ها، آینده را می‌سازند", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("ایده‌ات را معرفی کن؛ برای تحقق آن حامی یا خریدار پیدا کن.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("جستجوی ایده‌ها") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(14.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0xFF315476), focusedBorderColor = Cyan))
            }
        }
        item { Text(if (showSearch) "کشف ایده‌ها" else "ایده‌های منتخب", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        items(visible) { idea -> IdeaCard(idea, onSelect) }
        if (visible.isEmpty()) item { Text("ایده‌ای با این عبارت پیدا نشد.", color = Muted) }
        item { Text("نسخه نمایشی ۰.۲ — اطلاعات پروژه‌ها نمونه هستند و پرداخت واقعی فعال نیست.", color = Muted, fontSize = 11.sp) }
    }
}

@Composable
fun IdeaCard(idea: DemoIdea, onSelect: (DemoIdea) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(idea.category, color = Cyan, fontSize = 11.sp)
            Text("● نمونه نمایشی", color = Muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(9.dp))
        Text(idea.title, color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(idea.summary, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${idea.raised} میلیون تومان", color = White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text("هدف ${idea.goal} میلیون", color = Muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(progress = { idea.raised.toFloat() / idea.goal }, modifier = Modifier.fillMaxWidth().height(7.dp), color = Cyan, trackColor = Color(0xFF29415C))
        Spacer(Modifier.height(10.dp))
        Text(idea.mode, color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Button(onClick = { onSelect(idea) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("مشاهده جزئیات") }
    }
}

@Composable
fun IdeaDetailScreen(idea: DemoIdea, modifier: Modifier = Modifier, onBack: () -> Unit) {
    var action by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("۵۰۰۰۰۰") }
    var note by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null); Spacer(Modifier.width(6.dp)); Text("بازگشت") }
        Text(idea.category, color = Cyan, fontSize = 12.sp)
        Text(idea.title, color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(idea.summary, color = Muted, fontSize = 14.sp)
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("وضعیت تأمین مالی", color = White, fontWeight = FontWeight.Bold)
                Text("${idea.raised} از ${idea.goal} میلیون تومان", color = Cyan)
                LinearProgressIndicator(progress = { idea.raised.toFloat() / idea.goal }, modifier = Modifier.fillMaxWidth().height(8.dp), color = Cyan, trackColor = Color(0xFF29415C))
                Text("روش عرضه: ${idea.mode}", color = Muted, fontSize = 12.sp)
                Text("پاداش پیشنهادی: ${idea.reward}", color = Muted, fontSize = 12.sp)
            }
        }
        Button(onClick = { action = "حمایت" }, modifier = Modifier.fillMaxWidth()) { Text("ثبت درخواست حمایت") }
        OutlinedButton(onClick = { action = "پیشنهاد خرید" }, modifier = Modifier.fillMaxWidth()) { Text("ارسال پیشنهاد خرید یا بهره‌برداری") }
        Text("ثبت درخواست‌ها در این نسخه آزمایشی محلی است؛ پرداخت واقعی انجام نمی‌شود.", color = Muted, fontSize = 11.sp)
        if (action.isNotBlank()) AlertDialog(onDismissRequest = { action = "" }, title = { Text(action) }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (action == "حمایت") "مبلغ پیشنهادی حمایت (تومان)" else "مبلغ پیشنهادی معامله (تومان)")
                OutlinedTextField(amount, { amount = it.filter(Char::isDigit).take(12) }, singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("توضیحات یا پاداش مورد انتظار") })
                Text("این فرم فقط پیش‌نویس درخواست را نمایش می‌دهد و وجهی دریافت نمی‌کند.", color = Muted, fontSize = 11.sp)
            }
        }, confirmButton = { TextButton(onClick = { action = ""; note = "" }) { Text("ثبت پیش‌نویس") } }, dismissButton = { TextButton(onClick = { action = "" }) { Text("انصراف") } })
    }
}

@Composable
fun MarketplaceScreen(ideas: List<DemoIdea>, modifier: Modifier = Modifier, onSelect: (DemoIdea) -> Unit) {
    LazyColumn(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Text("بازار خرید و واگذاری", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("ایده‌هایی برای خرید کامل یا دریافت حق بهره‌برداری.", color = Muted, fontSize = 13.sp)
        }
        items(ideas.filter { it.id != 1 }) { idea -> IdeaCard(idea, onSelect) }
    }
}

@Composable
fun CreateIdeaScreen(modifier: Modifier = Modifier, onSave: (String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("فناوری") }
    var message by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("ثبت ایده جدید", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("اطلاعات ایده را وارد کن. پیش‌نویس روی همین گوشی ذخیره می‌شود.", color = Muted, fontSize = 12.sp)
        OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("عنوان ایده") }, singleLine = true)
        OutlinedTextField(description, { description = it }, modifier = Modifier.fillMaxWidth().height(145.dp), label = { Text("شرح کوتاه ایده") })
        Text("دسته‌بندی: $category", color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("فناوری", "صنعت", "کشاورزی", "سلامت").forEach { item -> FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) }) }
        }
        Button(onClick = { if (title.isBlank() || description.isBlank()) message = "عنوان و شرح ایده را وارد کنید." else { onSave(title.trim(), category, description.trim()); message = "ایده روی گوشی ذخیره شد." } }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره ایده روی گوشی") }
        if (message.isNotBlank()) Text(message, color = Cyan, fontSize = 12.sp)
    }
}

@Composable
fun AccountScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("حساب کاربری", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("مدیریت اطلاعات شخصی، ایده‌ها و حمایت‌های شما.", color = Muted, fontSize = 13.sp)
        listOf("ورود یا ثبت‌نام", "ایده‌های من", "حمایت‌های من", "پیشنهادهای خرید", "تنظیمات و حریم خصوصی").forEach {
            Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text(it, color = White, modifier = Modifier.padding(16.dp), fontSize = 14.sp)
            }
        }
        Text("ورود امن و مدیریت حساب در مرحله بعدی توسعه فعال می‌شود.", color = Muted, fontSize = 11.sp)
    }
}
