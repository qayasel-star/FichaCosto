@file:OptIn(ExperimentalMaterial3Api::class)

package com.fichacosto.app

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// ───────────────────────── Lista ─────────────────────────

@Composable
fun ListScreen(vm: MainViewModel) {
    var toDelete by remember { mutableStateOf<Ficha?>(null) }
    val ctx = LocalContext.current
    var topMenu by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val msg = try {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val n = vm.importJson(text)
                if (n < 0) "El archivo no es una copia de seguridad válida" else "Fichas importadas: $n"
            } catch (e: Exception) {
                "No se pudo leer el archivo"
            }
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.newFicha() },
                containerColor = Brand.Ink,
                contentColor = Color.White,
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Brand.Gold)
                Spacer(Modifier.width(8.dp))
                Text("Nueva ficha", fontWeight = FontWeight.SemiBold)
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Ficha de Costo", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Costos y precios con precisión",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        IconButton(onClick = { topMenu = true }) { Icon(Icons.Default.MoreVert, "Copia de seguridad") }
                        DropdownMenu(expanded = topMenu, onDismissRequest = { topMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Exportar copia de seguridad") },
                                onClick = {
                                    topMenu = false
                                    PdfExporter.shareFile(
                                        ctx, Storage.exportFile(ctx, vm.fichas.toList()),
                                        "application/json", "Copia de seguridad de fichas"
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Importar copia de seguridad") },
                                onClick = { topMenu = false; picker.launch(arrayOf("*/*")) }
                            )
                        }
                    }
                }
            }
            item { HeroCard(vm.fichas) }
            if (vm.fichas.isEmpty()) {
                item { EmptyState() }
            } else {
                item {
                    Text(
                        "RECIENTES",
                        style = MaterialTheme.typography.labelMedium,
                        letterSpacing = 2.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }
            }
            items(vm.fichas, key = { it.id }) { f ->
                FichaCard(
                    f,
                    onOpen = { vm.currentId = f.id },
                    onDuplicate = { vm.duplicate(f.id) },
                    onDelete = { toDelete = f }
                )
            }
        }
    }
    toDelete?.let { f ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Eliminar ficha") },
            text = { Text("¿Eliminar \"${f.product.ifBlank { "sin nombre" }}\"? No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(f.id); toDelete = null }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun HeroCard(fichas: List<Ficha>) {
    val prices = fichas.mapNotNull { it.shown }
    val profits = fichas.mapNotNull { it.profit }
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brand.hero)
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha = 0.06f), size.width * 0.55f, Offset(size.width * 1.0f, -size.height * 0.1f))
            drawCircle(Brand.Gold.copy(alpha = 0.11f), size.width * 0.34f, Offset(size.width * 0.04f, size.height * 1.05f))
        }
        Column(Modifier.fillMaxWidth().padding(22.dp)) {
            Text("RESUMEN", color = Brand.Gold, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "${fichas.size} " + if (fichas.size == 1) "ficha" else "fichas",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth()) {
                HeroStat("Precio medio", if (prices.isEmpty()) "—" else prices.average().money(), Modifier.weight(1.2f))
                HeroStat("Utilidad media", if (profits.isEmpty()) "—" else profits.average().money(), Modifier.weight(1.2f))
                HeroStat("Reventa", fichas.count { it.isResale }.toString(), Modifier.weight(0.8f))
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
        Text(value, color = Brand.GoldLight, style = MaterialTheme.typography.titleMedium, maxLines = 1)
    }
}

@Composable
private fun EmptyState() {
    Column(
        Modifier.fillMaxWidth().padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(84.dp).background(Brand.badge, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Create, null, Modifier.size(36.dp), tint = Color.White)
        }
        Spacer(Modifier.height(16.dp))
        Text("Aún no tienes fichas", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Crea la primera y conoce el costo y el precio de venta de tu producto.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

@Composable
private fun ModePill(label: String, resale: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (resale) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            label,
            Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = if (resale) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun FichaCard(f: Ficha, onOpen: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val initial = f.product.trim().firstOrNull()?.uppercase() ?: "F"
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(start = 16.dp, top = 14.dp, end = 6.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).background(Brand.badge, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(initial, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        f.product.ifBlank { "(sin nombre)" },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ModePill(if (f.isResale) "REVENTA" else "FICHA", f.isResale)
                        Text(
                            listOf(if (f.isResale) "" else Act.short(f.activity), f.date).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Más opciones") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Duplicar") }, onClick = { menu = false; onDuplicate() })
                        DropdownMenuItem(
                            text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                            onClick = { menu = false; onDelete() }
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().padding(end = 10.dp), verticalAlignment = Alignment.Bottom) {
                Stat("Costo", f.costShown.money(), Modifier.weight(1f))
                Stat("Utilidad", f.profit?.money() ?: "—", Modifier.weight(1f))
                Column(Modifier.weight(1.3f), horizontalAlignment = Alignment.End) {
                    Text("Precio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        f.shown?.money() ?: "—",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ───────────────────────── Editor ─────────────────────────

@Composable
fun EditorScreen(f: Ficha, onChange: (Ficha) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val priceLabel = if (f.isResale) "Precio de venta" else "Precio o tarifa"
    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        f.product.ifBlank { "Nueva ficha" },
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            Surface(
                color = Brand.Ink,
                shadowElevation = 16.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (f.isResale) "Costo + gastos" else "Costos y gastos",
                            fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f)
                        )
                        Text(f.costShown.money(), style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                    }
                    Column(Modifier.weight(1.2f)) {
                        Text(priceLabel, fontSize = 11.sp, color = Brand.Gold.copy(alpha = 0.9f))
                        Text(
                            f.shown?.money() ?: "—",
                            fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                            color = Brand.GoldLight, maxLines = 1
                        )
                    }
                    Button(
                        onClick = { PdfExporter.share(ctx, PdfExporter.export(ctx, f)) },
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.Gold, contentColor = Brand.Ink),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Share, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionCard(null, "Datos generales", null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !f.isResale,
                            onClick = { onChange(f.copy(mode = "ficha")) },
                            label = { Text("Producción / servicio") }
                        )
                        FilterChip(
                            selected = f.isResale,
                            onClick = { onChange(f.copy(mode = "reventa")) },
                            label = { Text("Reventa") }
                        )
                    }
                    if (!f.isResale) {
                        Field("Entidad o empresa", f.entity, { onChange(f.copy(entity = it)) })
                        Field("Órgano u organismo", f.organism, { onChange(f.copy(organism = it)) })
                    }
                    Field(if (f.isResale) "Producto" else "Producto o servicio", f.product, { onChange(f.copy(product = it)) })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!f.isResale) {
                            Field("Código", f.code, { onChange(f.copy(code = it)) }, Modifier.weight(1f))
                        } else {
                            Field("Fecha", f.date, { onChange(f.copy(date = it)) }, Modifier.weight(1f))
                        }
                        Field("Unidad de medida", f.unitMeasure, { onChange(f.copy(unitMeasure = it)) }, Modifier.weight(1f))
                    }
                    if (!f.isResale) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Field("Fecha", f.date, { onChange(f.copy(date = it)) }, Modifier.weight(1f))
                            Field("Cant. de U.F. a producir", f.qtyProduced, { onChange(f.copy(qtyProduced = it)) }, Modifier.weight(1f), number = true)
                        }
                        Field("Nivel de producción: % de utilización de la capacidad", f.capacity, { onChange(f.copy(capacity = it)) }, number = true)
                        Text(
                            "La ficha se calcula por unidad física (U.F.): cada valor es el costo de producir una unidad.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (!f.isResale) {
                item {
                    SectionCard("1", "Gasto material", f.f1.money()) {
                        LinesBlock("1.1 Materiales y materias primas", f.materials, "Norma", "Precio", true) { onChange(f.copy(materials = it)) }
                        LinesBlock("1.1 Insumos (agujas, hilos y otros)", f.inputs, "Norma", "Precio", true) { onChange(f.copy(inputs = it)) }
                        LinesBlock("1.2 Combustibles y lubricantes", f.fuels, "Litros", "Precio", true) { onChange(f.copy(fuels = it)) }
                        LinesBlock("1.3 Energía eléctrica", f.energy, "kW", "Precio", false) { onChange(f.copy(energy = it)) }
                        Field("1.4 Agua (importe)", f.water, { onChange(f.copy(water = it)) }, number = true)
                    }
                }
                item {
                    SectionCard("2", "Salario directo o retribución directa", f.f2.money()) {
                        SalaryBlock(null, f.labor) { onChange(f.copy(labor = it)) }
                    }
                }
                item {
                    SectionCard("3", "Otros gastos directos", f.f3.money(), startExpanded = false) {
                        Field("3.1 Depreciación de activos fijos directos a la producción", f.depDirect, { onChange(f.copy(depDirect = it)) }, number = true)
                        Field("3.2 Mantenimientos y reparaciones", f.maintDirect, { onChange(f.copy(maintDirect = it)) }, number = true)
                        Field("3.3 Amortización de activos fijos intangibles", f.amortIntang, { onChange(f.copy(amortIntang = it)) }, number = true)
                    }
                }
                item {
                    SectionCard("4", "Gastos asociados a la producción", f.f4.money(), startExpanded = false) {
                        SalaryBlock("4.1 Salarios", f.assocSalaries) { onChange(f.copy(assocSalaries = it)) }
                        Field("4.2 Depreciación de activos fijos asociados", f.depAssoc, { onChange(f.copy(depAssoc = it)) }, number = true)
                        Field("4.3 Mantenimientos y reparaciones", f.maintAssoc, { onChange(f.copy(maintAssoc = it)) }, number = true)
                    }
                }
                item {
                    SectionCard("6", "Gastos generales y de administración", f.f6.money(), startExpanded = false) {
                        SalaryBlock("6.1 Salarios", f.adminSalaries) { onChange(f.copy(adminSalaries = it)) }
                        Field("Otros gastos generales y de administración", f.adminOther, { onChange(f.copy(adminOther = it)) }, number = true)
                    }
                }
                item {
                    SectionCard("7", "Gastos de distribución y venta", f.f7.money(), startExpanded = false) {
                        SalaryBlock("7.1 Salarios", f.distSalaries) { onChange(f.copy(distSalaries = it)) }
                        Field("Otros gastos de distribución y venta", f.distOther, { onChange(f.copy(distOther = it)) }, number = true)
                    }
                }
                item {
                    SectionCard("8", "Gastos financieros", (f.f8 + f.f9).money(), startExpanded = false) {
                        Field("8.1 Comisiones bancarias", f.bankFees, { onChange(f.copy(bankFees = it)) }, number = true)
                        Field("8.2 Primas del seguro", f.insurance, { onChange(f.copy(insurance = it)) }, number = true)
                        Field("9 Gastos por financiamiento entregado a la OSDE", f.osde, { onChange(f.copy(osde = it)) }, number = true)
                    }
                }
                item {
                    SectionCard("10", "Gastos tributarios", f.f10.money(), startExpanded = false) {
                        Text(
                            "Se calculan sobre los salarios de las filas 2, 4.1, 6.1 y 7.1 (base: ${f.salaryBase.money()}). Las tasas del modelo son editables.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        RateRow("10.1 Seguridad Social (%)", f.ssRate, f.t101) { onChange(f.copy(ssRate = it)) }
                        RateRow("10.2 SS a corto plazo (%)", f.ssShortRate, f.t102) { onChange(f.copy(ssShortRate = it)) }
                        RateRow("10.3 Fuerza de trabajo (%)", f.laborTaxRate, f.t103) { onChange(f.copy(laborTaxRate = it)) }
                        SalesTaxBlock(f, onChange)
                        Kv("10.4 Importe del impuesto sobre ventas", f.t104.money())
                    }
                }
                item {
                    SectionCard("$", "Precio y utilidad", f.shown?.money()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = f.priceMode == "rate",
                                onClick = { onChange(f.copy(priceMode = "rate")) },
                                label = { Text("Calcular precio") }
                            )
                            FilterChip(
                                selected = f.priceMode == "price",
                                onClick = { onChange(f.copy(priceMode = "price")) },
                                label = { Text("Ya tengo el precio") }
                            )
                        }
                        if (f.priceMode == "rate") {
                            Text(
                                "Tipo de actividad (tasa máxima de referencia)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Act.keys.take(2).forEach { k ->
                                    FilterChip(
                                        selected = f.activity == k,
                                        onClick = { onChange(f.copy(activity = k, rate = Act.rate(k))) },
                                        label = { Text(Act.chip(k)) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Act.keys.drop(2).forEach { k ->
                                    FilterChip(
                                        selected = f.activity == k,
                                        onClick = { onChange(f.copy(activity = k, rate = Act.rate(k))) },
                                        label = { Text(Act.chip(k)) }
                                    )
                                }
                            }
                            Field("Tasa de utilidad (%)", f.rate, { onChange(f.copy(rate = it)) }, number = true)
                        } else {
                            Field("14 · Precio o tarifa", f.manualPrice, { onChange(f.copy(manualPrice = it)) }, number = true)
                            Field("15 · Precio o tarifa unitario ajustado (si es distinto)", f.adjPrice, { onChange(f.copy(adjPrice = it)) }, number = true)
                            Text(
                                "La utilidad (fila 13) se calcula como precio menos total de costos y gastos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Field("16 · Datos sobre precios de referencia", f.refPrices, { onChange(f.copy(refPrices = it)) }, singleLine = false, minLines = 2)
                        Field("Tope municipal por unidad (opcional)", f.cap, { onChange(f.copy(cap = it)) }, number = true)
                        StateBlock(f, onChange)
                        CoefAlert(f)
                        CapAlert(f)
                        StateAlert(f)
                        PriceSummary(f)
                    }
                }
            } else {
                item {
                    SectionCard("1", "Costo de la mercancía (por unidad)", f.resaleCost.money()) {
                        Text(
                            "Los productos listos para la venta no llevan ficha de costos y gastos. Guarda la factura de compra como respaldo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Field("Costo de adquisición", f.buyCost, { onChange(f.copy(buyCost = it)) }, number = true)
                        Field("Gastos de comercialización (transporte, merma, frío...)", f.buyExp, { onChange(f.copy(buyExp = it)) }, number = true)
                        Field("Factura de compra No. (respaldo)", f.invoice, { onChange(f.copy(invoice = it)) })
                    }
                }
                item {
                    SectionCard("2", "Margen y precio", f.shown?.money()) {
                        Text(
                            "Margen comercial autorizado en tu territorio, aplicado sobre costo + gastos",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("10", "20", "30", "50").forEach { v ->
                                FilterChip(
                                    selected = f.margin.trim() == v,
                                    onClick = { onChange(f.copy(margin = v)) },
                                    label = { Text("$v%") }
                                )
                            }
                        }
                        Field("Margen comercial (%)", f.margin, { onChange(f.copy(margin = it)) }, number = true)
                        SalesTaxBlock(f, onChange)
                        Field("Tope municipal por unidad (opcional)", f.cap, { onChange(f.copy(cap = it)) }, number = true)
                        StateBlock(f, onChange)
                        CapAlert(f)
                        StateAlert(f)
                        PriceSummary(f)
                    }
                }
            }
            item {
                SectionCard("N", "Notas y firmas", null, startExpanded = false) {
                    Field("Notas y observaciones", f.notes, { onChange(f.copy(notes = it)) }, singleLine = false, minLines = 3, ime = ImeAction.Default)
                    Field("Elaborado por", f.madeBy, { onChange(f.copy(madeBy = it)) })
                    Field("Cargo", f.madeRole, { onChange(f.copy(madeRole = it)) })
                    Field("Aprobado por", f.approvedBy, { onChange(f.copy(approvedBy = it)) })
                    Field("Cargo", f.approvedRole, { onChange(f.copy(approvedRole = it)) }, ime = ImeAction.Done)
                    Text(
                        "Herramienta de cálculo basada en el modelo de ficha de costos y gastos. No sustituye al contador, a la ONAT ni a la Dirección de Finanzas y Precios; verifica siempre la norma vigente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ───────────────────────── Bloques de entrada ─────────────────────────

@Composable
private fun RateRow(label: String, value: String, amount: Double, onValue: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Field(label, value, onValue, Modifier.weight(1f), number = true)
        Text(amount.money(), fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun SalesTaxBlock(f: Ficha, onChange: (Ficha) -> Unit) {
    Text(
        "Impuesto sobre las ventas minoristas (% del precio)",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("0" to "Sin impuesto", "10" to "TCP 10 %", "11" to "Mipyme 11 %").forEach { (v, l) ->
            FilterChip(
                selected = f.salesTax.trim() == v,
                onClick = { onChange(f.copy(salesTax = v)) },
                label = { Text(l) }
            )
        }
    }
    Field("10.4 Ventas minoristas (%)", f.salesTax, { onChange(f.copy(salesTax = it)) }, number = true)
    Text(
        "Grava el ingreso: el precio ya lo incluye y se obtiene dividiendo entre (1 − tasa). El modelo oficial usa 10 %. Mipyme 11 % = 10 % de ventas + 1 % de contribución territorial. Confirma las tasas del año con la ONAT.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun StateBlock(f: Ficha, onChange: (Ficha) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Venta a una entidad estatal", style = MaterialTheme.typography.titleSmall)
        Switch(checked = f.stateSale, onCheckedChange = { onChange(f.copy(stateSale = it)) })
    }
    if (f.stateSale) {
        Field("Utilidad máxima sobre costos y gastos (%)", f.stateLimit, { onChange(f.copy(stateLimit = it)) }, number = true)
        Text(
            "Referencia: el MFP indicó un máximo de 15 % en consultas de 2026; otras fuentes citan 30 % (Res. 209/2024). Confirma cuál aplica a tu contrato.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LinesBlock(
    subtitle: String,
    lines: List<Line>,
    qtyLabel: String,
    costLabel: String,
    showUm: Boolean,
    onChange: (List<Line>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(subtitle, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text(lines.sumOf { it.amount ?: 0.0 }.money(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        lines.forEachIndexed { i, l ->
            key(l.id) {
                LineCard(
                    l, qtyLabel, costLabel, showUm,
                    onChange = { n -> onChange(lines.toMutableList().also { list -> list[i] = n }) },
                    onDelete = { onChange(lines.filterIndexed { idx, _ -> idx != i }) }
                )
            }
        }
        FilledTonalButton(onClick = { onChange(lines + Line()) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Añadir fila")
        }
    }
}

@Composable
private fun LineCard(
    l: Line,
    qtyLabel: String,
    costLabel: String,
    showUm: Boolean,
    onChange: (Line) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Field("Concepto", l.concept, { onChange(l.copy(concept = it)) }, Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, "Quitar fila", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showUm) Field("UM", l.um, { onChange(l.copy(um = it)) }, Modifier.weight(0.8f))
                Field(qtyLabel, l.qty, { onChange(l.copy(qty = it)) }, Modifier.weight(1f), number = true)
                Field(costLabel, l.unitCost, { onChange(l.copy(unitCost = it)) }, Modifier.weight(1f), number = true)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Respaldo (factura)", l.support, { onChange(l.copy(support = it)) }, Modifier.weight(1.4f))
                Column(Modifier.weight(0.9f), horizontalAlignment = Alignment.End) {
                    Text("Importe", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(l.amount?.money() ?: "—", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SalaryBlock(subtitle: String?, lines: List<SalaryLine>, onChange: (List<SalaryLine>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(subtitle ?: "Operaciones y trabajadores", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text(lines.sumOf { it.amount ?: 0.0 }.money(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        lines.forEachIndexed { i, l ->
            key(l.id) {
                SalaryCard(
                    l,
                    onChange = { n -> onChange(lines.toMutableList().also { list -> list[i] = n }) },
                    onDelete = { onChange(lines.filterIndexed { idx, _ -> idx != i }) }
                )
            }
        }
        FilledTonalButton(onClick = { onChange(lines + SalaryLine()) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Añadir operación o cargo")
        }
        Text(
            "Gasto = trabajadores × (salario + pagos adicionales) × norma de tiempo. Si dejas la norma vacía, se toma 1.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SalaryCard(l: SalaryLine, onChange: (SalaryLine) -> Unit, onDelete: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Field("Operación o cargo", l.op, { onChange(l.copy(op = it)) }, Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, "Quitar fila", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Trabajadores", l.workers, { onChange(l.copy(workers = it)) }, Modifier.weight(1f), number = true)
                Field("Categoría", l.category, { onChange(l.copy(category = it)) }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Grupo escala", l.scale, { onChange(l.copy(scale = it)) }, Modifier.weight(1f))
                Field("Salario", l.salary, { onChange(l.copy(salary = it)) }, Modifier.weight(1f), number = true)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Pagos adic.", l.extra, { onChange(l.copy(extra = it)) }, Modifier.weight(1f), number = true)
                Field("Norma (h)", l.hours, { onChange(l.copy(hours = it)) }, Modifier.weight(1f), number = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Gasto de salario", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(l.amount?.money() ?: "—", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ───────────────────────── Avisos y resumen ─────────────────────────

@Composable
private fun NoticeCard(text: String, warning: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (warning) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text,
            Modifier.fillMaxWidth().padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = if (warning) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun CoefAlert(f: Ficha) {
    val c = f.coef
    if (c == null) {
        NoticeCard("Indica el salario directo (fila 2) para comprobar el coeficiente de gastos indirectos.", false)
    } else if (c > f.coefMax) {
        NoticeCard(
            "Coeficiente de gastos indirectos: ${c.num2()}. Supera el máximo de ${f.coefMax.num2()} veces el salario directo. Revisa los gastos asociados, generales y de venta (filas 4, 6 y 7).",
            true
        )
    } else {
        NoticeCard("Coeficiente de gastos indirectos: ${c.num2()} (máximo ${f.coefMax.num2()}). Cumple.", false)
    }
}

@Composable
private fun CapAlert(f: Ficha) {
    if (!f.overCap) return
    val atCap = f.profitAtCap
    NoticeCard(
        "Tu precio de venta (${f.unitPrice?.money()}) supera el tope municipal (${f.capValue?.money()})." +
            (if (atCap != null) " Si vendes al tope, la utilidad por unidad sería ${atCap.money()}." else "") +
            " Documenta la situación y consulta a la Dirección Municipal de Finanzas y Precios.",
        true
    )
}

@Composable
private fun StateAlert(f: Ficha) {
    if (!f.stateSale) return
    val max = f.stateMaxProfit ?: return
    val p = f.profit ?: return
    if (f.overState) {
        NoticeCard(
            "Venta al Estado: tu utilidad (${p.money()}) supera el máximo de ${max.money()} (${f.stateLimit} % de costos y gastos). Reduce la tasa o el margen.",
            true
        )
    } else {
        NoticeCard("Venta al Estado: la utilidad está dentro del máximo (${max.money()}).", false)
    }
}

@Composable
private fun PriceSummary(f: Ficha) {
    val on = Color.White
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brand.hero)) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha = 0.05f), size.width * 0.55f, Offset(size.width, -size.height * 0.05f))
            drawCircle(Brand.Gold.copy(alpha = 0.10f), size.width * 0.35f, Offset(size.width * 0.05f, size.height * 1.02f))
        }
        Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (f.isResale) "PRECIO DE VENTA" else "PRECIO O TARIFA UNITARIO AJUSTADO (FILA 15)",
                color = Brand.Gold, fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold
            )
            Text(f.shown?.money() ?: "—", color = Brand.GoldLight, style = MaterialTheme.typography.headlineLarge)
            HorizontalDivider(color = on.copy(alpha = 0.2f))
            if (f.isResale) {
                Kv("Costo + gastos", f.resaleCost.money(), on)
                Kv("Utilidad por unidad", f.profit?.money() ?: "—", on)
                Kv("Precio antes de impuestos", f.price?.money() ?: "—", on)
            } else {
                Kv("1 Gasto material", f.f1.money(), on)
                Kv("2 Salario directo", f.f2.money(), on)
                Kv("3 Otros gastos directos", f.f3.money(), on)
                Kv("4 Gastos asociados", f.f4.money(), on)
                Kv("5 Costo total", f.costoTotal.money(), on)
                Kv("6 Generales y de administración", f.f6.money(), on)
                Kv("7 Distribución y venta", f.f7.money(), on)
                Kv("8 Gastos financieros", f.f8.money(), on)
                Kv("9 Financiamiento a la OSDE", f.f9.money(), on)
                Kv("10 Gastos tributarios", f.f10.money(), on)
                Kv("11 Total de gastos", f.totalGastos.money(), on)
                Kv("12 Total de costos y gastos", f.costosYGastos.money(), on)
                Kv("13 Utilidad", f.utilityF?.money() ?: "—", on)
                f.marginOnPrice?.let { Kv("Utilidad sobre el precio (%)", it.num2(), on) }
                Kv("14 Precio o tarifa", f.price?.money() ?: "—", on)
                f.lotValue?.let { Kv("Valor de la producción (precio × U.F.)", it.money(), on) }
            }
        }
    }
}

// ───────────────────────── Componentes ─────────────────────────

@Composable
fun SectionCard(
    number: String?,
    title: String,
    trailing: String?,
    startExpanded: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(startExpanded) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(32.dp).background(Brand.badge, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (number != null) {
                        Text(number, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    } else {
                        Icon(Icons.Default.Create, null, Modifier.size(16.dp), tint = Color.White)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (trailing != null) {
                    Text(
                        trailing,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Contraer" else "Expandir",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(expanded) {
                Column(
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier, highlight: Boolean = false) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (highlight) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
fun Kv(label: String, value: String, color: Color = Color.Unspecified) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = color.copy(alpha = if (color == Color.Unspecified) 1f else 0.85f))
        Text(value, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Field(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    number: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    ime: ImeAction = ImeAction.Next
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        singleLine = singleLine,
        minLines = minLines,
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text,
            imeAction = ime
        )
    )
}
