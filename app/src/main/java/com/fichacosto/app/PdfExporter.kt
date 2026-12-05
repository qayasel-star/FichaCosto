package com.fichacosto.app

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object PdfExporter {
    private const val PW = 595
    private const val PH = 842
    private const val M = 40f

    fun export(ctx: Context, f: Ficha): File {
        val doc = PdfDocument()
        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PW, PH, pageNo).create())
        var canvas = page.canvas
        var y = M

        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 10f; color = Color.BLACK }
        val bold = Paint(txt).apply { typeface = Typeface.DEFAULT_BOLD }
        val right = Paint(txt).apply { textAlign = Paint.Align.RIGHT }
        val rightBold = Paint(bold).apply { textAlign = Paint.Align.RIGHT }
        val title = Paint(bold).apply { textSize = 18f }
        val small = Paint(txt).apply { textSize = 8f; color = Color.DKGRAY }
        val rule = Paint().apply { color = Color.LTGRAY; strokeWidth = 0.8f }
        val rx = PW - M

        fun ensure(h: Float) {
            if (y + h > PH - M) {
                doc.finishPage(page)
                pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PW, PH, pageNo).create())
                canvas = page.canvas
                y = M
            }
        }

        fun fit(s: String, p: Paint, w: Float): String {
            val n = p.breakText(s, true, w, null)
            return if (n < s.length) s.take(n) else s
        }

        fun wrap(s: String, p: Paint, w: Float): List<String> {
            val out = mutableListOf<String>()
            for (par in s.split("\n")) {
                var rest = par
                if (rest.isEmpty()) { out.add(""); continue }
                while (rest.isNotEmpty()) {
                    val n = p.breakText(rest, true, w, null).coerceAtLeast(1)
                    out.add(rest.take(n))
                    rest = rest.drop(n)
                }
            }
            return out
        }

        fun hr() { canvas.drawLine(M, y, rx, y, rule); y += 8 }

        fun kv(k: String, v: String, b: Boolean = false) {
            ensure(16f)
            canvas.drawText(fit(k, if (b) bold else txt, 380f), M, y, if (b) bold else txt)
            canvas.drawText(v, rx, y, if (b) rightBold else right)
            y += 15
        }

        fun head(name: String) {
            ensure(40f)
            canvas.drawText(name, M, y, bold); y += 6
            hr()
        }

        fun section(name: String, lines: List<Line>, sub: Double) {
            ensure(50f)
            canvas.drawText(name, M, y, bold); y += 6
            hr()
            canvas.drawText("Concepto", M, y, bold)
            canvas.drawText("Cantidad", 340f, y, rightBold)
            canvas.drawText("Costo unit.", 440f, y, rightBold)
            canvas.drawText("Importe", rx, y, rightBold)
            y += 14
            for (l in lines) {
                if (l.concept.isBlank() && l.qty.isBlank() && l.unitCost.isBlank()) continue
                ensure(16f)
                canvas.drawText(fit(l.concept, txt, 240f), M, y, txt)
                canvas.drawText(l.qty, 340f, y, right)
                canvas.drawText(l.unitCost, 440f, y, right)
                canvas.drawText(l.amount?.money() ?: "", rx, y, right)
                y += 14
                if (l.support.isNotBlank()) {
                    ensure(12f)
                    canvas.drawText(fit("Respaldo: ${l.support}", small, 440f), M + 8f, y - 2f, small)
                    y += 8
                }
            }
            hr()
            canvas.drawText("Subtotal:", 440f, y, rightBold)
            canvas.drawText(sub.money(), rx, y, rightBold)
            y += 22
        }

        val heading = if (f.isResale) "PRECIO DE REVENTA" else "FICHA DE COSTOS Y GASTOS"
        canvas.drawText(heading, M, y + 12, title); y += 32
        canvas.drawText(fit("Producto o servicio: ${f.product}", txt, 330f), M, y, txt)
        canvas.drawText("Fecha: ${f.date}", 380f, y, txt); y += 14
        canvas.drawText("Unidad de medida: ${f.unitMeasure}", M, y, txt)
        if (!f.isResale) canvas.drawText("Cantidad producida: ${f.qtyProduced}", 380f, y, txt)
        y += 14
        if (!f.isResale) {
            canvas.drawText("Actividad: ${Act.short(f.activity)}", M, y, txt); y += 14
        }
        y += 8

        if (!f.isResale) {
            section("1. Gasto material (consumo)", f.materials, f.f1)
            section("2. Salario directo", f.labor, f.f2)
            section("3. Otros gastos directos", f.otherDirect, f.f3)
            section("4. Gastos asociados a la producción o servicio", f.associated, f.f4)

            head("Resumen")
            kv("5. Costo total (filas 1 a 4)", f.costoTotal.money(), true)
            kv("6. Gastos generales y de administración", f.f6.money())
            kv("7. Gastos de distribución y venta", f.f7.money())
            kv("8. Gastos financieros", f.f8.money())
            kv("9. Otros gastos", f.f9.money())
            kv("10. Gastos tributarios", f.f10.money())
            kv("11. Total de gastos (filas 6 a 10)", f.totalGastos.money(), true)
            kv("12. Total de costos y gastos (filas 5 + 11)", f.costosYGastos.money(), true)
            kv("Base de la utilidad", f.utilityBase.money())
            kv("Tasa de utilidad aplicada (%)", f.rate)
            kv("13. Utilidad", f.utility?.money() ?: "")
            kv("14. Precio total", f.price?.money() ?: "", true)
            f.unitCostValue?.let { kv("Costo por unidad", it.money()) }
            f.unitPrice?.let { kv("Precio por unidad", it.money(), true) }
            f.coef?.let {
                kv("Coeficiente de gastos indirectos (máx. ${f.coefMax.num2()})",
                    it.num2() + if (it > f.coefMax) "  EXCEDE" else "  cumple")
            }
        } else {
            head("Cálculo del precio (por unidad)")
            if (f.invoice.isNotBlank()) kv("Factura de compra No.", f.invoice)
            kv("Costo de adquisición", (f.buyCost.toNum() ?: 0.0).money())
            kv("Gastos de comercialización", (f.buyExp.toNum() ?: 0.0).money())
            kv("Costo + gastos", f.resaleCost.money(), true)
            kv("Margen comercial (%)", f.margin)
            kv("Utilidad por unidad", f.profit?.money() ?: "")
            kv("Precio de venta", f.price?.money() ?: "", true)
        }
        if (f.salesTaxRate > 0) {
            val base = f.unitPrice ?: f.price
            val fin = f.shown
            if (base != null && fin != null) {
                kv("Impuestos sobre ventas (${f.salesTax} % del ingreso)", (fin - base).money())
                kv("Precio final de venta", fin.money(), true)
            }
        }
        if (f.stateSale) {
            f.stateMaxProfit?.let {
                kv("Venta al Estado: utilidad máxima (${f.stateLimit} % de costos y gastos)", it.money())
                if (f.overState) kv("La utilidad supera el máximo para ventas al Estado", "")
            }
        }
        f.capValue?.let {
            kv("Tope municipal por unidad", it.money())
            if (f.overCap) kv("El precio supera el tope municipal", "")
        }
        y += 10

        if (f.notes.isNotBlank()) {
            ensure(30f)
            canvas.drawText("Notas y observaciones", M, y, bold); y += 6
            hr()
            for (ln in wrap(f.notes, txt, rx - M)) { ensure(14f); canvas.drawText(ln, M, y, txt); y += 13 }
            y += 10
        }

        ensure(60f)
        y += 24
        canvas.drawLine(M, y, 230f, y, rule); canvas.drawLine(320f, y, rx, y, rule); y += 12
        canvas.drawText("Confeccionado por: ${f.madeBy}", M, y, txt)
        canvas.drawText("Aprobado por: ${f.approvedBy}", 320f, y, txt); y += 24

        ensure(40f)
        val legal = "Herramienta de cálculo basada en el modelo de ficha de costos y gastos. No es un formulario oficial ni sustituye al contador, a la ONAT o a la Dirección de Finanzas y Precios. Verifique la norma vigente y los topes de su territorio."
        for (ln in wrap(legal, small, rx - M)) { canvas.drawText(ln, M, y, small); y += 10 }

        doc.finishPage(page)
        val dir = File(ctx.cacheDir, "pdf").apply { mkdirs() }
        val safe = f.product.ifBlank { "ficha" }.replace(Regex("[^A-Za-z0-9_-]"), "_").take(40)
        val out = File(dir, "ficha_$safe.pdf")
        FileOutputStream(out).use { doc.writeTo(it) }
        doc.close()
        return out
    }

    fun share(ctx: Context, file: File) = shareFile(ctx, file, "application/pdf", "Compartir ficha de costo")

    fun shareFile(ctx: Context, file: File, mime: String, title: String) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(i, title))
    }
}
