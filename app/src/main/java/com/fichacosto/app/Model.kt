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
fun Double.num2(): String = String.format(Locale.getDefault(), "%.2f", this)
private fun n(s: String): Double = s.toNum() ?: 0.0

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
    /** Informática, alta tecnología y ciencia aplican la tasa sobre el total de costos y gastos. */
    fun onTotal(k: String) = k == "info"
    /** Coeficiente máximo de gastos indirectos sobre el salario directo. */
    fun maxCoef(k: String) = if (k == "bienes" || k == "agro") 1.5 else 1.0
}

data class Line(
    val id: String = UUID.randomUUID().toString(),
    val concept: String = "",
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

private fun List<Line>.total(): Double = sumOf { it.amount ?: 0.0 }

data class Ficha(
    val id: String = UUID.randomUUID().toString(),
    val mode: String = "ficha", // "ficha" (producción/servicio) o "reventa"
    val product: String = "",
    val date: String = "",
    val unitMeasure: String = "",
    val qtyProduced: String = "",
    val activity: String = "bienes",
    val rate: String = "25",
    val materials: List<Line> = listOf(Line(), Line()),
    val labor: List<Line> = listOf(Line()),
    val otherDirect: List<Line> = emptyList(),
    val associated: List<Line> = emptyList(),
    val general: String = "",
    val distribution: String = "",
    val financial: String = "",
    val otherExp: String = "",
    val tax: String = "",
    val buyCost: String = "",
    val buyExp: String = "",
    val margin: String = "",
    val cap: String = "",
    val salesTax: String = "",
    val stateSale: Boolean = false,
    val stateLimit: String = "15",
    val invoice: String = "",
    val notes: String = "",
    val madeBy: String = "",
    val approvedBy: String = ""
) {
    val isResale: Boolean get() = mode == "reventa"

    // ── Ficha de costos y gastos ──
    val f1: Double get() = materials.total()
    val f2: Double get() = labor.total()
    val f3: Double get() = otherDirect.total()
    val f4: Double get() = associated.total()
    val f6: Double get() = n(general)
    val f7: Double get() = n(distribution)
    val f8: Double get() = n(financial)
    val f9: Double get() = n(otherExp)
    val f10: Double get() = n(tax)

    val costoTotal: Double get() = f1 + f2 + f3 + f4
    val totalGastos: Double get() = f6 + f7 + f8 + f9 + f10
    val costosYGastos: Double get() = costoTotal + totalGastos

    /** Base de la utilidad: total, o total descontando material, generales, venta, financieros y tributarios. */
    val utilityBase: Double
        get() = if (Act.onTotal(activity)) costosYGastos
        else costosYGastos - f1 - f6 - f7 - f8 - f10

    val utility: Double? get() = rate.toNum()?.let { utilityBase * it / 100.0 }

    /** Coeficiente de gastos indirectos = (fila 4 + fila 6 + fila 7) / salario directo. */
    val coef: Double? get() = if (f2 > 0.0) (f4 + f6 + f7) / f2 else null
    val coefMax: Double get() = Act.maxCoef(activity)

    // ── Reventa ──
    val resaleCost: Double get() = n(buyCost) + n(buyExp)

    // ── Resultado según el modo ──
    val costShown: Double get() = if (isResale) resaleCost else costosYGastos

    /** Precio: unitario en reventa; total de lo producido en la ficha. */
    val price: Double?
        get() = if (isResale) margin.toNum()?.let { resaleCost * (1 + it / 100.0) }
        else utility?.let { costosYGastos + it }

    val qty: Double? get() = qtyProduced.toNum()?.takeIf { it > 0.0 }
    val unitPrice: Double? get() = if (isResale) price else price?.let { p -> qty?.let { p / it } }
    // Impuestos sobre ventas: gravan el ingreso, por eso el precio final = precio / (1 - tasa)
    val salesTaxRate: Double get() = (salesTax.toNum() ?: 0.0).coerceIn(0.0, 99.0)
    private fun gross(x: Double) = x / (1 - salesTaxRate / 100.0)
    val finalPrice: Double? get() = price?.let { gross(it) }
    val finalUnit: Double? get() = unitPrice?.let { gross(it) }
    val shown: Double? get() = finalUnit ?: finalPrice
    val unitCostValue: Double? get() = if (isResale) resaleCost else qty?.let { costosYGastos / it }
    val profit: Double? get() = if (isResale) price?.let { it - resaleCost } else utility

    // ── Tope municipal ──
    val capValue: Double? get() = cap.toNum()
    val overCap: Boolean
        get() {
            val c = capValue ?: return false
            val p = finalUnit ?: return false
            return p > c
        }
    val profitAtCap: Double? get() {
        val c = capValue ?: return null
        val u = unitCostValue ?: return null
        return c * (1 - salesTaxRate / 100.0) - u
    }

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

private fun Line.toJson() = JSONObject()
    .put("id", id).put("c", concept).put("q", qty).put("u", unitCost).put("s", support)

private fun JSONObject.toLine() = Line(
    id = optString("id", UUID.randomUUID().toString()),
    concept = optString("c"), qty = optString("q"), unitCost = optString("u"),
    support = optString("s")
)

private fun List<Line>.toJson() = JSONArray().also { a -> forEach { a.put(it.toJson()) } }
private fun JSONArray?.toLines(): List<Line> =
    if (this == null) emptyList() else List(length()) { getJSONObject(it).toLine() }

fun Ficha.toJson(): JSONObject = JSONObject()
    .put("id", id).put("mode", mode).put("product", product).put("date", date)
    .put("unit", unitMeasure).put("qty", qtyProduced)
    .put("activity", activity).put("rate", rate)
    .put("mat", materials.toJson()).put("lab", labor.toJson())
    .put("odi", otherDirect.toJson()).put("aso", associated.toJson())
    .put("gen", general).put("dis", distribution).put("fin", financial)
    .put("oth", otherExp).put("tax", tax)
    .put("buyCost", buyCost).put("buyExp", buyExp).put("margin", margin).put("cap", cap)
    .put("salesTax", salesTax).put("stateSale", stateSale).put("stateLimit", stateLimit)
    .put("invoice", invoice)
    .put("notes", notes).put("madeBy", madeBy).put("approvedBy", approvedBy)

fun JSONObject.toFicha() = Ficha(
    id = optString("id", UUID.randomUUID().toString()),
    mode = optString("mode", "ficha"),
    product = optString("product"), date = optString("date"),
    unitMeasure = optString("unit"), qtyProduced = optString("qty"),
    activity = optString("activity", "bienes"), rate = optString("rate", "25"),
    materials = optJSONArray("mat").toLines(), labor = optJSONArray("lab").toLines(),
    otherDirect = optJSONArray("odi").toLines(), associated = optJSONArray("aso").toLines(),
    general = optString("gen"), distribution = optString("dis"), financial = optString("fin"),
    otherExp = optString("oth"), tax = optString("tax"),
    buyCost = optString("buyCost"), buyExp = optString("buyExp"),
    margin = optString("margin"), cap = optString("cap"),
    salesTax = optString("salesTax"), stateSale = optBoolean("stateSale", false),
    stateLimit = optString("stateLimit", "15"), invoice = optString("invoice"),
    notes = optString("notes"), madeBy = optString("madeBy"), approvedBy = optString("approvedBy")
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
            .put("app", "fichacosto").put("version", 1)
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
