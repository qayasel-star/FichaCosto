package com.fichacosto.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

fun String.toNum(): Double? = trim().replace(',', '.').toDoubleOrNull()
fun Double.money(): String = String.format(Locale.getDefault(), "%,.2f", this)
fun Double.moneyParts(): Pair<String, String> {
    val s = money()
    val sep = java.text.DecimalFormatSymbols.getInstance().decimalSeparator
    val i = s.lastIndexOf(sep)
    return if (i < 0) s to "" else s.substring(0, i) to s.substring(i)
}
fun Double.num2(): String = String.format(Locale.getDefault(), "%.2f", this)
private fun n(s: String): Double = s.toNum() ?: 0.0
private fun pct(s: String): Double = (s.toNum() ?: 0.0) / 100.0
private fun uid() = UUID.randomUUID().toString()

/** Tipos de actividad y tasas máximas de utilidad de referencia (editables por el usuario). */
object Act {
    val keys = listOf("bienes", "agro", "servicios", "info")
    fun chip(k: String) = when (k) {
        "bienes" -> "Bienes 25 %"
        "agro" -> "Agropecuario 30 %"
        "servicios" -> "Servicios 15 %"
        else -> "Informática y ciencia 30 %"
    }
    fun short(k: String) = when (k) {
        "bienes" -> "Bienes"
        "agro" -> "Agropecuario"
        "servicios" -> "Servicios"
        else -> "Informática y ciencia"
    }
    fun rate(k: String) = when (k) {
        "bienes" -> "25"
        "agro" -> "30"
        "servicios" -> "15"
        else -> "30"
    }
    fun onTotal(k: String) = k == "info"
    fun maxCoef(k: String) = if (k == "bienes" || k == "agro") 1.5 else 1.0
}

/** Renglón de materiales, insumos, combustibles o energía: norma de consumo x precio unitario. */
data class Line(
    val id: String = uid(),
    val concept: String = "",
    val um: String = "",
    val qty: String = "",
    val unitCost: String = "",
    val support: String = ""
) {
    val amount: Double?
        get() {
            val q = qty.toNum() ?: return null
            val c = unitCost.toNum() ?: return null
            return q * c
        }
}

/** Renglón de salarios: trabajadores x (salario + pagos adicionales) x norma de tiempo. */
data class SalaryLine(
    val id: String = uid(),
    val op: String = "",
    val workers: String = "",
    val category: String = "",
    val scale: String = "",
    val salary: String = "",
    val extra: String = "",
    val hours: String = ""
) {
    val amount: Double?
        get() {
            val w = workers.toNum() ?: return null
            val s = salary.toNum() ?: return null
            val e = extra.toNum() ?: 0.0
            val h = hours.toNum() ?: 1.0
            return w * (s + e) * h
        }
}

private fun List<Line>.linesTotal(): Double = sumOf { it.amount ?: 0.0 }
private fun List<SalaryLine>.salaryTotal(): Double = sumOf { it.amount ?: 0.0 }

data class Ficha(
    val id: String = uid(),
    val mode: String = "ficha", // "ficha" (producción/servicio) o "reventa"
    // Datos generales
    val entity: String = "",
    val organism: String = "",
    val product: String = "",
    val code: String = "",
    val date: String = "",
    val unitMeasure: String = "",
    val qtyProduced: String = "",
    val capacity: String = "",
    // Fila 1: gasto material
    val materials: List<Line> = listOf(Line(), Line()),
    val inputs: List<Line> = emptyList(),
    val fuels: List<Line> = emptyList(),
    val energy: List<Line> = emptyList(),
    val water: String = "",
    // Fila 2
    val labor: List<SalaryLine> = listOf(SalaryLine()),
    // Fila 3
    val depDirect: String = "",
    val maintDirect: String = "",
    val amortIntang: String = "",
    // Fila 4
    val assocSalaries: List<SalaryLine> = emptyList(),
    val depAssoc: String = "",
    val maintAssoc: String = "",
    // Filas 6 y 7
    val adminSalaries: List<SalaryLine> = emptyList(),
    val adminOther: String = "",
    val distSalaries: List<SalaryLine> = emptyList(),
    val distOther: String = "",
    // Filas 8 y 9
    val bankFees: String = "",
    val insurance: String = "",
    val osde: String = "",
    // Fila 10: tasas
    val ssRate: String = "12.5",
    val ssShortRate: String = "1.5",
    val laborTaxRate: String = "5",
    val salesTax: String = "10",
    // Filas 13 a 16
    val priceMode: String = "rate", // "rate": calcular precio desde la tasa; "price": tengo el precio
    val activity: String = "bienes",
    val rate: String = "25",
    val manualPrice: String = "",
    val adjPrice: String = "",
    val refPrices: String = "",
    // Reventa
    val buyCost: String = "",
    val buyExp: String = "",
    val margin: String = "",
    val invoice: String = "",
    // Controles
    val cap: String = "",
    val stateSale: Boolean = false,
    val stateLimit: String = "15",
    // Firmas
    val notes: String = "",
    val madeBy: String = "",
    val madeRole: String = "",
    val approvedBy: String = "",
    val approvedRole: String = ""
) {
    val isResale: Boolean get() = mode == "reventa"

    // ── Fila 1 ──
    val r11: Double get() = materials.linesTotal() + inputs.linesTotal()
    val r12: Double get() = fuels.linesTotal()
    val r13: Double get() = energy.linesTotal()
    val r14: Double get() = n(water)
    val f1: Double get() = r11 + r12 + r13 + r14
    // ── Fila 2 y 3 ──
    val f2: Double get() = labor.salaryTotal()
    val f3: Double get() = n(depDirect) + n(maintDirect) + n(amortIntang)
    // ── Fila 4 ──
    val s41: Double get() = assocSalaries.salaryTotal()
    val f4: Double get() = s41 + n(depAssoc) + n(maintAssoc)
    val costoTotal: Double get() = f1 + f2 + f3 + f4
    // ── Filas 6 a 9 ──
    val s61: Double get() = adminSalaries.salaryTotal()
    val f6: Double get() = s61 + n(adminOther)
    val s71: Double get() = distSalaries.salaryTotal()
    val f7: Double get() = s71 + n(distOther)
    val f8: Double get() = n(bankFees) + n(insurance)
    val f9: Double get() = n(osde)

    // ── Fila 10: tributarios ──
    val salaryBase: Double get() = f2 + s41 + s61 + s71
    val t101: Double get() = salaryBase * pct(ssRate)
    val t102: Double get() = salaryBase * pct(ssShortRate)
    val t103: Double get() = salaryBase * pct(laborTaxRate)
    val salesTaxRate: Double get() = (salesTax.toNum() ?: 0.0).coerceIn(0.0, 99.0)
    private val t: Double get() = salesTaxRate / 100.0

    /** Costos y gastos sin el impuesto sobre ventas (que depende del precio). */
    val cg0: Double get() = costoTotal + f6 + f7 + f8 + f9 + t101 + t102 + t103

    private val priceFromRate: Double?
        get() {
            val r = rate.toNum()?.div(100.0) ?: return null
            return if (Act.onTotal(activity)) {
                val den = 1 - t * (1 + r)
                if (den <= 0.0) null else (1 + r) * cg0 / den
            } else {
                val den = 1 - t
                if (den <= 0.0) null else (cg0 + r * (costoTotal - f1 + f9)) / den
            }
        }

    /** Fila 14: precio o tarifa. */
    val priceRow14: Double? get() = if (priceMode == "price") manualPrice.toNum() else priceFromRate
    /** Fila 15: precio o tarifa unitario ajustado. */
    val adjUnit: Double? get() = if (priceMode == "price") (adjPrice.toNum() ?: priceRow14) else priceFromRate

    val t104: Double get() = t * (adjUnit ?: 0.0)
    val f10: Double get() = t101 + t102 + t103 + t104
    val totalGastos: Double get() = f6 + f7 + f8 + f9 + f10
    val costosYGastos: Double get() = costoTotal + totalGastos

    /** Fila 13: utilidad = precio - total de costos y gastos. */
    val utilityF: Double? get() = priceRow14?.let { it - costosYGastos }
    val marginOnPrice: Double? get() = utilityF?.let { u -> adjUnit?.takeIf { it != 0.0 }?.let { u / it * 100.0 } }

    val utilityBase: Double
        get() = if (Act.onTotal(activity)) costosYGastos else costoTotal - f1 + f9

    /** Coeficiente de gastos indirectos = (fila 4 + fila 6 + fila 7) / salario directo. */
    val coef: Double? get() = if (f2 > 0.0) (f4 + f6 + f7) / f2 else null
    val coefMax: Double get() = Act.maxCoef(activity)

    // ── Reventa ──
    val resaleCost: Double get() = n(buyCost) + n(buyExp)
    val resaleNet: Double? get() = margin.toNum()?.let { resaleCost * (1 + it / 100.0) }
    val resaleFinal: Double? get() = resaleNet?.let { if (1 - t <= 0.0) null else it / (1 - t) }

    // ── Resultado según el modo (todo por unidad) ──
    val costShown: Double get() = if (isResale) resaleCost else costosYGastos
    val price: Double? get() = if (isResale) resaleNet else priceRow14
    val unitPrice: Double? get() = if (isResale) resaleFinal else adjUnit
    val shown: Double? get() = unitPrice ?: price
    val profit: Double? get() = if (isResale) resaleNet?.let { it - resaleCost } else utilityF
    private val costNoSales: Double get() = if (isResale) resaleCost else cg0

    val qty: Double? get() = qtyProduced.toNum()?.takeIf { it > 0.0 }
    val lotValue: Double? get() = qty?.let { q -> unitPrice?.let { it * q } }

    // ── Composición del precio (para las barras) ──
    val barCost: Double get() = if (isResale) resaleCost else cg0
    val barTax: Double get() = if (isResale) ((resaleFinal ?: 0.0) - (resaleNet ?: 0.0)) else t104
    val barProfit: Double get() = profit ?: 0.0

    /** Avance de la ficha (0 a 1) según los datos clave ya completados. */
    val completeness: Float
        get() {
            val checks = if (isResale) {
                listOf(product.isNotBlank(), resaleCost > 0.0, margin.isNotBlank(), (shown ?: 0.0) > 0.0, invoice.isNotBlank())
            } else {
                listOf(product.isNotBlank(), entity.isNotBlank(), f1 > 0.0, f2 > 0.0, (shown ?: 0.0) > 0.0, madeBy.isNotBlank())
            }
            return checks.count { it }.toFloat() / checks.size
        }

    /** Ficha recién creada y sin datos: se descarta al salir. */
    val isBlank: Boolean
        get() = product.isBlank() && entity.isBlank() && notes.isBlank() && qtyProduced.isBlank() &&
            buyCost.isBlank() && buyExp.isBlank() && manualPrice.isBlank() &&
            costosYGastos == 0.0 && resaleCost == 0.0

    // ── Tope municipal ──
    val capValue: Double? get() = cap.toNum()
    val overCap: Boolean
        get() {
            val c = capValue ?: return false
            val p = unitPrice ?: return false
            return p > c
        }
    val profitAtCap: Double? get() = capValue?.let { it * (1 - t) - costNoSales }

    // ── Venta a entidades estatales ──
    val stateLimitPct: Double? get() = stateLimit.toNum()
    val stateMaxProfit: Double? get() = stateLimitPct?.let { costShown * it / 100.0 }
    val overState: Boolean
        get() {
            if (!stateSale) return false
            val max = stateMaxProfit ?: return false
            val p = profit ?: return false
            return p > max + 0.005
        }
}

fun Ficha.cloned(): Ficha = copy(
    id = uid(),
    product = product + " (copia)",
    materials = materials.map { it.copy(id = uid()) },
    inputs = inputs.map { it.copy(id = uid()) },
    fuels = fuels.map { it.copy(id = uid()) },
    energy = energy.map { it.copy(id = uid()) },
    labor = labor.map { it.copy(id = uid()) },
    assocSalaries = assocSalaries.map { it.copy(id = uid()) },
    adminSalaries = adminSalaries.map { it.copy(id = uid()) },
    distSalaries = distSalaries.map { it.copy(id = uid()) }
)

// ───────────── JSON ─────────────

private fun List<Line>.linesJson() = JSONArray().also { a ->
    forEach {
        a.put(JSONObject().put("id", it.id).put("c", it.concept).put("um", it.um)
            .put("q", it.qty).put("u", it.unitCost).put("s", it.support))
    }
}

private fun JSONArray?.lines(): List<Line> =
    if (this == null) emptyList() else List(length()) { i ->
        val o = getJSONObject(i)
        Line(
            id = o.optString("id", uid()), concept = o.optString("c"), um = o.optString("um"),
            qty = o.optString("q"), unitCost = o.optString("u"), support = o.optString("s")
        )
    }

private fun List<SalaryLine>.salaryJson() = JSONArray().also { a ->
    forEach {
        a.put(JSONObject().put("id", it.id).put("op", it.op).put("w", it.workers)
            .put("cat", it.category).put("sc", it.scale).put("sal", it.salary)
            .put("ext", it.extra).put("h", it.hours))
    }
}

private fun JSONArray?.salaries(): List<SalaryLine> =
    if (this == null) emptyList() else List(length()) { i ->
        val o = getJSONObject(i)
        SalaryLine(
            id = o.optString("id", uid()), op = o.optString("op"), workers = o.optString("w"),
            category = o.optString("cat"), scale = o.optString("sc"), salary = o.optString("sal"),
            extra = o.optString("ext"), hours = o.optString("h")
        )
    }

fun Ficha.toJson(): JSONObject = JSONObject()
    .put("id", id).put("mode", mode)
    .put("entity", entity).put("organism", organism).put("product", product).put("code", code)
    .put("date", date).put("unit", unitMeasure).put("qty", qtyProduced).put("capacity", capacity)
    .put("mat", materials.linesJson()).put("inp", inputs.linesJson())
    .put("fue", fuels.linesJson()).put("ene", energy.linesJson()).put("water", water)
    .put("lab", labor.salaryJson())
    .put("depD", depDirect).put("mntD", maintDirect).put("amo", amortIntang)
    .put("aso", assocSalaries.salaryJson()).put("depA", depAssoc).put("mntA", maintAssoc)
    .put("adm", adminSalaries.salaryJson()).put("admO", adminOther)
    .put("dis", distSalaries.salaryJson()).put("disO", distOther)
    .put("bank", bankFees).put("ins", insurance).put("osde", osde)
    .put("ss", ssRate).put("ssS", ssShortRate).put("lt", laborTaxRate).put("salesTax", salesTax)
    .put("priceMode", priceMode).put("activity", activity).put("rate", rate)
    .put("mPrice", manualPrice).put("aPrice", adjPrice).put("ref", refPrices)
    .put("buyCost", buyCost).put("buyExp", buyExp).put("margin", margin).put("invoice", invoice)
    .put("cap", cap).put("stateSale", stateSale).put("stateLimit", stateLimit)
    .put("notes", notes).put("madeBy", madeBy).put("madeRole", madeRole)
    .put("approvedBy", approvedBy).put("approvedRole", approvedRole)

fun JSONObject.toFicha() = Ficha(
    id = optString("id", uid()), mode = optString("mode", "ficha"),
    entity = optString("entity"), organism = optString("organism"), product = optString("product"),
    code = optString("code"), date = optString("date"), unitMeasure = optString("unit"),
    qtyProduced = optString("qty"), capacity = optString("capacity"),
    materials = optJSONArray("mat").lines(), inputs = optJSONArray("inp").lines(),
    fuels = optJSONArray("fue").lines(), energy = optJSONArray("ene").lines(), water = optString("water"),
    labor = optJSONArray("lab").salaries(),
    depDirect = optString("depD"), maintDirect = optString("mntD"), amortIntang = optString("amo"),
    assocSalaries = optJSONArray("aso").salaries(), depAssoc = optString("depA"), maintAssoc = optString("mntA"),
    adminSalaries = optJSONArray("adm").salaries(), adminOther = optString("admO"),
    distSalaries = optJSONArray("dis").salaries(), distOther = optString("disO"),
    bankFees = optString("bank"), insurance = optString("ins"), osde = optString("osde"),
    ssRate = optString("ss", "12.5"), ssShortRate = optString("ssS", "1.5"),
    laborTaxRate = optString("lt", "5"), salesTax = optString("salesTax", "10"),
    priceMode = optString("priceMode", "rate"), activity = optString("activity", "bienes"),
    rate = optString("rate", "25"), manualPrice = optString("mPrice"), adjPrice = optString("aPrice"),
    refPrices = optString("ref"),
    buyCost = optString("buyCost"), buyExp = optString("buyExp"), margin = optString("margin"),
    invoice = optString("invoice"),
    cap = optString("cap"), stateSale = optBoolean("stateSale", false), stateLimit = optString("stateLimit", "15"),
    notes = optString("notes"), madeBy = optString("madeBy"), madeRole = optString("madeRole"),
    approvedBy = optString("approvedBy"), approvedRole = optString("approvedRole")
)

object Storage {
    private fun file(ctx: Context) = File(ctx.filesDir, "fichas.json")

    fun load(ctx: Context): List<Ficha> = try {
        val f = file(ctx)
        if (!f.exists()) emptyList()
        else {
            val a = JSONArray(f.readText())
            List(a.length()) { a.getJSONObject(it).toFicha() }
        }
    } catch (e: Exception) {
        emptyList()
    }

    /** Copia de seguridad en un archivo JSON listo para compartir. */
    fun exportFile(ctx: Context, list: List<Ficha>): File {
        val a = JSONArray()
        list.forEach { a.put(it.toJson()) }
        val root = JSONObject()
            .put("app", "fichacosto").put("version", 2)
            .put("exported", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
            .put("fichas", a)
        val dir = File(ctx.cacheDir, "pdf").apply { mkdirs() }
        val out = File(dir, "fichas_respaldo.json")
        out.writeText(root.toString(2))
        return out
    }

    fun save(ctx: Context, list: List<Ficha>) {
        val a = JSONArray()
        list.forEach { a.put(it.toJson()) }
        val tmp = File(ctx.filesDir, "fichas.json.tmp")
        tmp.writeText(a.toString())
        tmp.renameTo(file(ctx))
    }
}
