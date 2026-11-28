package in.pharmastock.gst

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.round

data class Medicine(
    val id: Long, val name: String, val company: String, val batch: String,
    val expiry: String, val qty: Int, val mrp: Double, val rate: Double,
    val gst: Double, val hsn: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PharmaApp() }
    }
}

private fun money(v: Double) = "₹" + String.format(Locale("en", "IN"), "%.2f", v)
private fun Double.r2() = round(this * 100) / 100

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PharmaApp() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("pharma_local", Context.MODE_PRIVATE) }
    var medicines by remember { mutableStateOf(loadMedicines(prefs)) }
    var tab by remember { mutableStateOf(0) }
    var bengali by remember { mutableStateOf(true) }
    var shop by remember { mutableStateOf(prefs.getString("shop", "") ?: "") }
    var gstin by remember { mutableStateOf(prefs.getString("gstin", "") ?: "") }
    var showAdd by remember { mutableStateOf(false) }
    var billItems by remember { mutableStateOf(mapOf<Long, Int>()) }
    var gstBill by remember { mutableStateOf(true) }
    var customer by remember { mutableStateOf("") }
    var lastInvoice by remember { mutableStateOf("") }
    fun save(list: List<Medicine>) {
        medicines = list
        val arr = JSONArray()
        list.forEach { m -> arr.put(JSONObject().apply {
            put("id",m.id); put("name",m.name); put("company",m.company); put("batch",m.batch)
            put("expiry",m.expiry); put("qty",m.qty); put("mrp",m.mrp); put("rate",m.rate)
            put("gst",m.gst); put("hsn",m.hsn)
        }) }
        prefs.edit().putString("medicines",arr.toString()).apply()
    }
    val title = if (bengali) listOf("ড্যাশবোর্ড","স্টক","বিলিং","সেটিংস") else listOf("Dashboard","Stock","Billing","Settings")
    MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF087F5B))) {
        Scaffold(
            topBar = { TopAppBar(title = { Text("Pharma Stock & GST") }, actions = {
                TextButton(onClick = { bengali = !bengali }) { Text(if (bengali) "EN" else "বাংলা") }
            }) },
            bottomBar = { NavigationBar { title.forEachIndexed { i, s ->
                NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = {
                    Icon(when(i){0->Icons.Default.Dashboard;1->Icons.Default.Medication;2->Icons.Default.Receipt;else->Icons.Default.Settings}, null)
                }, label = { Text(s) })
            } } }
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize().padding(14.dp)) {
                when(tab) {
                    0 -> {
                        Text(if(bengali) "আজকের সারাংশ" else "Overview", style=MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            SummaryCard(if(bengali)"মোট ওষুধ" else "Medicines", medicines.size.toString(), Modifier.weight(1f))
                            SummaryCard(if(bengali)"মোট ইউনিট" else "Units", medicines.sumOf{it.qty}.toString(), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        val low = medicines.count { it.qty <= 5 }
                        val expired = medicines.count { it.expiry.isNotBlank() && it.expiry < SimpleDateFormat("yyyy-MM",Locale.US).format(Date()) }
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            SummaryCard(if(bengali)"কম স্টক" else "Low stock", low.toString(), Modifier.weight(1f))
                            SummaryCard(if(bengali)"মেয়াদোত্তীর্ণ" else "Expired", expired.toString(), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(if(bengali)"সতর্কতা" else "Alerts", style=MaterialTheme.typography.titleLarge)
                        medicines.filter { it.qty <= 5 || (it.expiry.isNotBlank() && it.expiry < SimpleDateFormat("yyyy-MM",Locale.US).format(Date())) }.forEach {
                            Text("• ${it.name} — ${if(it.qty<=5) "Low stock (${it.qty})" else "Check expiry ${it.expiry}"}")
                        }
                        if(medicines.isEmpty()) Text(if(bengali)"স্টক ট্যাবে গিয়ে প্রথম ওষুধ যোগ করুন।" else "Add your first medicine from the Stock tab.")
                    }
                    1 -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                            Text(if(bengali)"ওষুধের স্টক" else "Medicine stock", style=MaterialTheme.typography.titleLarge)
                            Button(onClick={showAdd=true}) { Icon(Icons.Default.Add,null); Text(if(bengali)"যোগ" else "Add") }
                        }
                        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            items(medicines, key={it.id}) { m ->
                                Card(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(m.name, style=MaterialTheme.typography.titleMedium)
                                        Text("${m.company} • Batch ${m.batch} • Exp ${m.expiry}")
                                        Text("Qty: ${m.qty} | MRP: ${money(m.mrp)} | GST: ${m.gst}%")
                                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick={save(medicines.map{if(it.id==m.id) it.copy(qty=(it.qty-1).coerceAtLeast(0)) else it})}) { Text("-1") }
                                            OutlinedButton(onClick={save(medicines.map{if(it.id==m.id) it.copy(qty=it.qty+1) else it})}) { Text("+1") }
                                            TextButton(onClick={save(medicines.filterNot{it.id==m.id})}) { Text(if(bengali)"মুছুন" else "Delete") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        Text(if(bengali)"নতুন বিল" else "New bill", style=MaterialTheme.typography.titleLarge)
                        OutlinedTextField(customer,{customer=it},Modifier.fillMaxWidth(),label={Text(if(bengali)"ক্রেতার নাম (ঐচ্ছিক)" else "Customer name (optional)")})
                        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                            Text(if(bengali)"GST বিল" else "GST invoice")
                            Spacer(Modifier.width(8.dp))
                            Switch(gstBill,{gstBill=it})
                            Text(if(gstBill)"GST" else "Non-GST")
                        }
                        LazyColumn(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(6.dp)) {
                            items(medicines.filter{it.qty>0}, key={it.id}) { m ->
                                Card { Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement=Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) { Text(m.name); Text("${money(m.mrp)} • Stock ${m.qty}") }
                                    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                                        TextButton(onClick={billItems=billItems+(m.id to ((billItems[m.id]?:0)-1).coerceAtLeast(0))}) { Text("-") }
                                        Text((billItems[m.id]?:0).toString())
                                        TextButton(onClick={billItems=billItems+(m.id to ((billItems[m.id]?:0)+1).coerceAtMost(m.qty))}) { Text("+") }
                                    }
                                } }
                            }
                        }
                        val selected = medicines.filter{(billItems[it.id]?:0)>0}
                        val subtotal = selected.sumOf{it.mrp*(billItems[it.id]?:0)}.r2()
                        val tax = if(gstBill) selected.sumOf{it.mrp*(billItems[it.id]?:0)*it.gst/(100+it.gst)}.r2() else 0.0
                        Text("Total: ${money(subtotal)}   ${if(gstBill) "GST included: ${money(tax)}" else "Non-GST"}", style=MaterialTheme.typography.titleMedium)
                        Button(Modifier.fillMaxWidth(), enabled=selected.isNotEmpty(), onClick={
                            val inv = "INV-${System.currentTimeMillis()}"
                            save(medicines.map{m -> m.copy(qty=(m.qty-(billItems[m.id]?:0)).coerceAtLeast(0))})
                            lastInvoice = "$inv\n${shop}\nCustomer: $customer\n${selected.joinToString("\n"){ "${it.name} x ${billItems[it.id]} = ${money(it.mrp*(billItems[it.id]?:0))}" }}\nTotal: ${money(subtotal)}\n${if(gstBill) "GST included: ${money(tax)}" else "Non-GST"}"
                            prefs.edit().putString("last_invoice",lastInvoice).apply()
                            billItems=emptyMap(); customer=""
                        }) { Text(if(bengali)"বিল সম্পন্ন করুন" else "Complete sale") }
                        if(lastInvoice.isNotBlank()) Text(lastInvoice, style=MaterialTheme.typography.bodySmall)
                    }
                    3 -> {
                        Text(if(bengali)"দোকানের তথ্য" else "Shop details", style=MaterialTheme.typography.titleLarge)
                        OutlinedTextField(shop,{shop=it;prefs.edit().putString("shop",it).apply()},Modifier.fillMaxWidth(),label={Text(if(bengali)"দোকানের নাম" else "Shop name")})
                        OutlinedTextField(gstin,{gstin=it;prefs.edit().putString("gstin",it).apply()},Modifier.fillMaxWidth(),label={Text("GSTIN (optional)")})
                        Spacer(Modifier.height(12.dp))
                        Text(if(bengali)"ডেটা এই ফোনেই সংরক্ষিত থাকে। নিয়মিত ব্যাকআপ রাখুন।" else "Data is stored locally on this phone. Keep regular backups.")
                    }
                }
            }
        }
        if(showAdd) AddMedicineDialog(bengali, onDismiss={showAdd=false}, onSave={m->save(medicines+m);showAdd=false})
    }
}

@Composable
fun SummaryCard(label:String, value:String, modifier:Modifier=Modifier) {
    Card(modifier) { Column(Modifier.padding(14.dp)) { Text(label, style=MaterialTheme.typography.bodyMedium); Text(value, style=MaterialTheme.typography.headlineMedium) } }
}

@Composable
fun AddMedicineDialog(bengali:Boolean, onDismiss:()->Unit, onSave:(Medicine)->Unit) {
    var name by remember{mutableStateOf("")}; var company by remember{mutableStateOf("")}
    var batch by remember{mutableStateOf("")}; var expiry by remember{mutableStateOf("")}
    var qty by remember{mutableStateOf("0")}; var mrp by remember{mutableStateOf("")}
    var rate by remember{mutableStateOf("")}; var gst by remember{mutableStateOf("5")}
    var hsn by remember{mutableStateOf("3004")}
    AlertDialog(onDismissRequest=onDismiss, title={Text(if(bengali)"ওষুধ যোগ করুন" else "Add medicine")},
        text={ LazyColumn(verticalArrangement=Arrangement.spacedBy(5.dp), modifier=Modifier.heightIn(max=500.dp)) {
            @Composable fun field(v:String, set:(String)->Unit, label:String, numeric:Boolean=false) {
                OutlinedTextField(v,set,Modifier.fillMaxWidth(),label={Text(label)}, keyboardOptions=KeyboardOptions(keyboardType=if(numeric) KeyboardType.Decimal else KeyboardType.Text), singleLine=true)
            }
            item { field(name,{name=it},if(bengali)"ওষুধের নাম *" else "Medicine name *") }
            item { field(company,{company=it},if(bengali)"কোম্পানি" else "Company") }
            item { field(batch,{batch=it},"Batch") }
            item { field(expiry,{expiry=it},"Expiry (YYYY-MM)") }
            item { field(qty,{qty=it},"Quantity",true) }
            item { field(mrp,{mrp=it},"MRP",true) }
            item { field(rate,{rate=it},"Purchase rate",true) }
            item { field(gst,{gst=it},"GST %",true) }
            item { field(hsn,{hsn=it},"HSN code") }
        } },
        confirmButton={TextButton(onClick={
            if(name.isNotBlank() && qty.toIntOrNull()!=null && mrp.toDoubleOrNull()!=null) onSave(
                Medicine(System.currentTimeMillis(),name,company,batch,expiry,qty.toInt(),mrp.toDouble(),rate.toDoubleOrNull()?:0.0,gst.toDoubleOrNull()?:0.0,hsn))
        }){Text(if(bengali)"সংরক্ষণ" else "Save")}},
        dismissButton={TextButton(onClick=onDismiss){Text(if(bengali)"বাতিল" else "Cancel")}})
}

private fun loadMedicines(prefs: android.content.SharedPreferences): List<Medicine> {
    return try {
        val arr=JSONArray(prefs.getString("medicines","[]"))
        (0 until arr.length()).map { i -> arr.getJSONObject(i).let { o ->
            Medicine(o.optLong("id"),o.optString("name"),o.optString("company"),o.optString("batch"),
                o.optString("expiry"),o.optInt("qty"),o.optDouble("mrp"),o.optDouble("rate"),o.optDouble("gst"),o.optString("hsn"))
        } }
    } catch(_:Exception) { emptyList() }
}
