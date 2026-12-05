@file:OptIn(ExperimentalMaterial3Api::class)

package com.fichacosto.app

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Nueva ficha", fontWeight = FontWeight.SemiBold)
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Fichas de costo", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            if (vm.fichas.isEmpty()) "Calcula costos y precios de venta"
                            else "${vm.fichas.size} " + if (vm.fichas.size == 1) "ficha" else "fichas",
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
            if (vm.fichas.isEmpty()) item { EmptyState() }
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
private fun EmptyState() {
    Column(
        Modifier.fillMaxWidth().padding(top = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(84.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Create, null,
                Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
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
private fun FichaCard(f: Ficha, onOpen: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(top = 8.dp)) {
                    Text(
                        f.product.ifBlank { "(sin nombre)" },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        listOf(if (f.isResale) "Reventa" else Act.short(f.activity), f.date, f.unitMeasure)
                            .filter { it.isNotBlank() }.joinToString("  ·  "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp)) {
                    Stat("Costo", f.costShown.money(), Modifier.weight(1f))
                    Stat("Utilidad", f.profit?.money() ?: "—", Modifier.weight(1f))
                    Stat(if (f.isResale || f.unitPrice != null) "Precio unit." else "Precio total", f.shown?.money() ?: "—", Modifier.weight(1.2f), highlight = true)
                }
            }
        }
    }
}

// ───────────────────────── Editor ─────────────────────────

@Composable
fun EditorScreen(f: Ficha, onChange: (Ficha) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val priceLabel = if (f.salesTaxRate > 0) "Precio final" else if (f.isResale || f.unitPrice != null) "Precio unitario" else "Precio total"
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
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 10.dp
            ) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Stat(if (f.isResale) "Costo + gastos" else "Costos y gastos", f.costShown.money(), Modifier.weight(1f))
                    Stat(priceLabel, f.shown?.money() ?: "—", Modifier.weight(1f), highlight = true)
                    Button(onClick = { PdfExporter.share(ctx, PdfExporter.export(ctx, f)) }) {
                        Icon(Icons.Default.Share, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF")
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
                    Field(if (f.isResale) "Producto" else "Producto o servicio", f.product, { onChange(f.copy(product = it)) })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Field("Fecha", f.date, { onChange(f.copy(date = it)) }, Modifier.weight(1f))
                        Field("Unidad de medida", f.unitMeasure, { onChange(f.copy(unitMeasure = it)) }, Modifier.weight(1f))
                    }
                    if (!f.isResale) {
                        Field("Cantidad producida", f.qtyProduced, { onChange(f.copy(qtyProduced = it)) }, number = true)
                    }
                }
            }
            if (!f.isResale) {
                item { SectionEditor("1", "Gasto material (consumo)", f.materials, f.f1) { onChange(f.copy(materials = it)) } }
                item { SectionEditor("2", "Salario directo", f.labor, f.f2) { onChange(f.copy(labor = it)) } }
                item { SectionEditor("3", "Otros gastos directos", f.otherDirect, f.f3) { onChange(f.copy(otherDirect = it)) } }
                item { SectionEditor("4", "Gastos asociados a la producción o servicio", f.associated, f.f4) { onChange(f.copy(associated = it)) } }
                item {
                    SectionCard("G", "Gastos (filas 6 a 10)", f.totalGastos.money(), startExpanded = false) {
                        Field("6 · Generales y de administración", f.general, { onChange(f.copy(general = it)) }, number = true)
                        Field("7 · Distribución y venta", f.distribution, { onChange(f.copy(distribution = it)) }, number = true)
                        Field("8 · Financieros", f.financial, { onChange(f.copy(financial = it)) }, number = true)
                        Field("9 · Otros gastos", f.otherExp, { onChange(f.copy(otherExp = it)) }, number = true)
                        Field("10 · Tributarios", f.tax, { onChange(f.copy(tax = it)) }, number = true)
                    }
                }
                item {
                    SectionCard("$", "Utilidad y precio", f.price?.money()) {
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
                        Field("Tope municipal por unidad (opcional)", f.cap, { onChange(f.copy(cap = it)) }, number = true)
                        CoefAlert(f)
                        TaxAndStateBlock(f, onChange)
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
                    SectionCard("2", "Margen y precio", f.price?.money()) {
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
                        Field("Tope municipal por unidad (opcional)", f.cap, { onChange(f.copy(cap = it)) }, number = true)
                        TaxAndStateBlock(f, onChange)
                        CapAlert(f)
                        StateAlert(f)
                        PriceSummary(f)
                    }
                }
            }
            item {
                SectionCard("N", "Notas y firmas", null, startExpanded = false) {
                    Field("Notas y observaciones", f.notes, { onChange(f.copy(notes = it)) }, singleLine = false, minLines = 3, ime = ImeAction.Default)
                    Field("Confeccionado por", f.madeBy, { onChange(f.copy(madeBy = it)) })
                    Field("Aprobado por", f.approvedBy, { onChange(f.copy(approvedBy = it)) }, ime = ImeAction.Done)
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
        "Tu precio de venta (${f.finalUnit?.money()}) supera el tope municipal (${f.capValue?.money()})." +
            (if (atCap != null) " Si vendes al tope, la ganancia por unidad sería ${atCap.money()}." else "") +
            " Documenta la situación y consulta a la Dirección Municipal de Finanzas y Precios.",
        true
    )
}

@Composable
private fun TaxAndStateBlock(f: Ficha, onChange: (Ficha) -> Unit) {
    Text(
        "Impuestos sobre ventas (% del ingreso)",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("0" to "Sin impuestos", "10" to "TCP 10 %", "11" to "Mipyme 11 %").forEach { (v, l) ->
            FilterChip(
                selected = f.salesTax.trim() == v,
                onClick = { onChange(f.copy(salesTax = v)) },
                label = { Text(l) }
            )
        }
    }
    Field("Impuestos sobre ventas (%)", f.salesTax, { onChange(f.copy(salesTax = it)) }, number = true)
    Text(
        "El impuesto grava el ingreso, así que el precio final se calcula dividiendo entre (1 − tasa). Mipyme 11 % = 10 % de ventas + 1 % de contribución territorial. Confirma las tasas del año con la ONAT.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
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
    val on = MaterialTheme.colorScheme.onPrimary
    val taxed = f.salesTaxRate > 0
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (taxed) "Precio final de venta (con impuestos)"
                else if (f.isResale || f.unitPrice != null) "Precio unitario" else "Precio total",
                color = on.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge
            )
            Text(f.shown?.money() ?: "—", color = on, style = MaterialTheme.typography.headlineLarge)
            HorizontalDivider(color = on.copy(alpha = 0.25f))
            if (f.isResale) {
                Kv("Costo + gastos", f.resaleCost.money(), on)
                Kv("Utilidad por unidad", f.profit?.money() ?: "—", on)
                Kv("Precio antes de impuestos", f.price?.money() ?: "—", on)
            } else {
                Kv("Costo total (fila 5)", f.costoTotal.money(), on)
                Kv("Total de gastos (fila 11)", f.totalGastos.money(), on)
                Kv("Costos y gastos (fila 12)", f.costosYGastos.money(), on)
                Kv("Base de la utilidad", f.utilityBase.money(), on)
                Kv("Utilidad (fila 13)", f.utility?.money() ?: "—", on)
                Kv("Precio total (fila 14)", f.price?.money() ?: "—", on)
                Kv("Costo por unidad", f.unitCostValue?.money() ?: "—", on)
                Kv("Precio por unidad", f.unitPrice?.money() ?: "—", on)
            }
            if (taxed) {
                val base = f.unitPrice ?: f.price
                val fin = f.shown
                if (base != null && fin != null) {
                    Kv("Impuestos (${f.salesTax.trim()} % del ingreso)", (fin - base).money(), on)
                }
            }
        }
    }
}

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
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(32.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (number != null) {
                        Text(number, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            Icons.Default.Create, null, Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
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
fun SectionEditor(
    number: String,
    title: String,
    lines: List<Line>,
    subtotal: Double,
    onChange: (List<Line>) -> Unit
) {
    SectionCard(number, title, subtotal.money()) {
        lines.forEachIndexed { i, l ->
            key(l.id) {
                LineCard(
                    l,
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
private fun LineCard(l: Line, onChange: (Line) -> Unit, onDelete: () -> Unit) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Field("Cant.", l.qty, { onChange(l.copy(qty = it)) }, Modifier.weight(1f), number = true)
                Text("×", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Field("Costo", l.unitCost, { onChange(l.copy(unitCost = it)) }, Modifier.weight(1f), number = true)
                Text("=", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.weight(0.9f), horizontalAlignment = Alignment.End) {
                    Text("Importe", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(l.amount?.money() ?: "—", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            Field("Respaldo (factura o evidencia)", l.support, { onChange(l.copy(support = it)) })
        }
    }
}

// ───────────────────────── Componentes ─────────────────────────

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
