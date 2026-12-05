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
        val title = Paint(bold).apply { textSize = 14f }
        val small = Paint(txt).apply { textSize = 8f; color = Color.DKGRAY }
        val rule = Paint().apply { color = Color.LTGRAY; strokeWidth = 0.8f }
        val rx = PW - M

        fun newPage() {
            doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PW, PH, pageNo).create())
            canvas = page.canvas
            y = M
        }

        fun ensure(h: Float) { if (y + h > PH - M) newPage() }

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
            canvas.drawText(fit(k, if (b) bold else txt, 400f), M, y, if (b) bold else txt)
            canvas.drawText(v, rx, y, if (b) rightBold else right)
            y += 15
        }

        fun head(name: String) {
            ensure(40f)
            canvas.drawText(name, M, y, bold); y += 6
            hr()
        }

        fun signatures() {
            ensure(70f)
            y += 22
            canvas.drawLine(M, y, 250f, y, rule); canvas.drawLine(320f, y, rx, y, rule); y += 12
            canvas.drawText(fit("Elaborado por: ${f.madeBy}", txt, 210f), M, y, txt)
            canvas.drawText(fit("Aprobado por: ${f.approvedBy}", txt, 215f), 320f, y, txt); y += 13
            canvas.drawText(fit("Cargo: ${f.madeRole}", txt, 210f), M, y, txt)
            canvas.drawText(fit("Cargo: ${f.approvedRole}", txt, 215f), 320f, y, txt); y += 13
            canvas.drawText("Firma:                              Fecha: ${f.date}", M, y, txt)
            canvas.drawText("Firma:                              Fecha:", 320f, y, txt); y += 20
        }

        fun legal() {
            ensure(40f)
            val legal = "Herramienta de cálculo basada en el modelo de ficha de costos y gastos. No es un formulario oficial ni sustituye al contador, a la ONAT o a la Dirección de Finanzas y Precios. Verifique la norma vigente y los topes de su territorio."
            for (ln in wrap(legal, small, rx - M)) { canvas.drawText(ln, M, y, small); y += 10 }
        }

        fun notes() {
            if (f.notes.isBlank()) return
            head("Notas y observaciones")
            for (ln in wrap(f.notes, txt, rx - M)) { ensure(14f); canvas.drawText(ln, M, y, txt); y += 13 }
            y += 8
        }

        if (!f.isResale) {
            // ───────── Hoja principal: ficha de costos y gastos ─────────
            canvas.drawText("MINISTERIO DE FINANZAS Y PRECIOS", M, y + 10, bold); y += 18
            canvas.drawText("FICHA DE COSTOS Y GASTOS DE PRODUCTOS Y SERVICIOS", M, y + 10, title); y += 20
            canvas.drawText("PARA LA EVALUACIÓN DE PRECIOS Y TARIFAS", M, y + 6, bold); y += 20
            canvas.drawText(fit("Entidad: ${f.entity}", txt, 260f), M, y, txt)
            canvas.drawText(fit("Órgano/Organismo: ${f.organism}", txt, 230f), 320f, y, txt); y += 14
            canvas.drawText(fit("Producto o servicio: ${f.product}", txt, 260f), M, y, txt)
            canvas.drawText(fit("Código: ${f.code}", txt, 230f), 320f, y, txt); y += 14
            canvas.drawText("Unidad de medida: ${f.unitMeasure}", M, y, txt)
            canvas.drawText("Cantidad de U.F.: ${f.qtyProduced}", 320f, y, txt); y += 14
            canvas.drawText("Nivel de producción: % utilización capacidad: ${f.capacity}", M, y, txt); y += 14
            canvas.drawText("Fecha: ${f.date}", M, y, txt); y += 12
            hr()
            canvas.drawText("CONCEPTOS", M, y, bold)
            canvas.drawText("Fila", 440f, y, rightBold)
            canvas.drawText("Costo nuevo", rx, y, rightBold)
            y += 6
            hr()

            fun row(label: String, fila: String, value: Double?, b: Boolean = false, indent: Boolean = false) {
                ensure(15f)
                val p = if (b) bold else txt
                canvas.drawText(fit(label, p, 360f), if (indent) M + 14f else M, y, p)
                canvas.drawText(fila, 440f, y, if (b) rightBold else right)
                canvas.drawText(value?.money() ?: "", rx, y, if (b) rightBold else right)
                y += 14
            }

            row("Gasto Material", "1", f.f1, true)
            row("De ello: Insumos (Materias primas y materiales)", "1.1", f.r11, indent = true)
            row("Combustibles y lubricantes", "1.2", f.r12, indent = true)
            row("Energía", "1.3", f.r13, indent = true)
            row("Agua", "1.4", f.r14, indent = true)
            row("Salario Directo o retribución directa", "2", f.f2, true)
            row("Otros Gastos Directos", "3", f.f3, true)
            row("Depreciación AFT directos a la producción", "3.1", f.depDirect.toNum() ?: 0.0, indent = true)
            row("Mantenimientos y reparaciones", "3.2", f.maintDirect.toNum() ?: 0.0, indent = true)
            row("Amortización de activos fijos intangibles", "3.3", f.amortIntang.toNum() ?: 0.0, indent = true)
            row("Gastos asociados a la producción", "4", f.f4, true)
            row("De ello, salarios", "4.1", f.s41, indent = true)
            row("Depreciación AFT asociados a la producción", "4.2", f.depAssoc.toNum() ?: 0.0, indent = true)
            row("Mantenimientos y reparaciones", "4.3", f.maintAssoc.toNum() ?: 0.0, indent = true)
            row("COSTO TOTAL (1+2+3+4)", "5", f.costoTotal, true)
            row("Gastos Generales y de Administración", "6", f.f6, true)
            row("De ello, salarios", "6.1", f.s61, indent = true)
            row("Gastos de Distribución y Venta", "7", f.f7, true)
            row("De ello, salarios", "7.1", f.s71, indent = true)
            row("Gastos Financieros", "8", f.f8, true)
            row("Comisiones bancarias", "8.1", f.bankFees.toNum() ?: 0.0, indent = true)
            row("Primas del seguro", "8.2", f.insurance.toNum() ?: 0.0, indent = true)
            row("Gastos por financiamiento entregado a la OSDE", "9", f.f9, true)
            row("Gastos Tributarios", "10", f.f10, true)
            row("Contribución a la Seguridad Social (${f.ssRate} %)", "10.1", f.t101, indent = true)
            row("Gastos de Seguridad Social a corto plazo (${f.ssShortRate} %)", "10.2", f.t102, indent = true)
            row("Impuesto por la utilización de la fuerza de trabajo (${f.laborTaxRate} %)", "10.3", f.t103, indent = true)
            row("Impuesto sobre las ventas minoristas (${f.salesTax} %)", "10.4", f.t104, indent = true)
            row("TOTAL DE GASTOS (6+7+8+9+10)", "11", f.totalGastos, true)
            row("TOTAL DE COSTOS Y GASTOS (5+11)", "12", f.costosYGastos, true)
            row("Utilidad" + (f.marginOnPrice?.let { " (${it.num2()} % del precio)" } ?: ""), "13", f.utilityF, true)
            row("PRECIO O TARIFA", "14", f.price, true)
            row("PRECIO O TARIFA UNITARIO AJUSTADO", "15", f.unitPrice, true)
            ensure(15f)
            canvas.drawText("Datos sobre precios de referencia", M, y, bold)
            canvas.drawText("16", 440f, y, rightBold); y += 14
            for (ln in wrap(f.refPrices, txt, rx - M - 14f)) { ensure(14f); canvas.drawText(ln, M + 14f, y, txt); y += 13 }
            f.lotValue?.let { kv("Valor de la producción (precio × U.F.)", it.money()) }
            f.coef?.let {
                kv("Coeficiente de gastos indirectos (máx. ${f.coefMax.num2()})",
                    it.num2() + if (it > f.coefMax) "  EXCEDE" else "  cumple")
            }
            if (f.stateSale) {
                f.stateMaxProfit?.let {
                    kv("Venta al Estado: utilidad máxima (${f.stateLimit} %)", it.money())
                    if (f.overState) kv("La utilidad supera el máximo para ventas al Estado", "")
                }
            }
            f.capValue?.let {
                kv("Tope municipal por unidad", it.money())
                if (f.overCap) kv("El precio supera el tope municipal", "")
            }
            y += 6
            notes()
            signatures()
            legal()

            // ───────── Anexo 1: desagregación de materiales e insumos ─────────
            fun materialsTable(name: String, lines: List<Line>, um: Boolean) {
                val used = lines.filter { it.concept.isNotBlank() || it.qty.isNotBlank() || it.unitCost.isNotBlank() }
                if (used.isEmpty()) return
                ensure(50f)
                canvas.drawText(name, M, y, bold); y += 6
                hr()
                canvas.drawText("Producto", M, y, bold)
                canvas.drawText("UM", 280f, y, bold)
                canvas.drawText("Norma", 380f, y, rightBold)
                canvas.drawText("Precio unit.", 455f, y, rightBold)
                canvas.drawText("Costo", rx, y, rightBold)
                y += 14
                for (l in used) {
                    ensure(22f)
                    canvas.drawText(fit(l.concept, txt, 230f), M, y, txt)
                    if (um) canvas.drawText(fit(l.um, txt, 60f), 280f, y, txt)
                    canvas.drawText(l.qty, 380f, y, right)
                    canvas.drawText(l.unitCost, 455f, y, right)
                    canvas.drawText(l.amount?.money() ?: "", rx, y, right)
                    y += 13
                    if (l.support.isNotBlank()) {
                        canvas.drawText(fit("Respaldo: ${l.support}", small, 430f), M + 8f, y - 2f, small)
                        y += 8
                    }
                }
                hr()
                canvas.drawText("Total:", 455f, y, rightBold)
                canvas.drawText(used.sumOf { it.amount ?: 0.0 }.money(), rx, y, rightBold)
                y += 20
            }

            val hasMaterials = (f.materials + f.inputs + f.fuels + f.energy).any {
                it.concept.isNotBlank() || it.qty.isNotBlank() || it.unitCost.isNotBlank()
            }
            if (hasMaterials) {
                newPage()
                canvas.drawText("DESAGREGACIÓN DE LOS MATERIALES E INSUMOS FUNDAMENTALES", M, y + 10, bold); y += 22
                canvas.drawText(fit("Entidad: ${f.entity}", txt, 260f), M, y, txt)
                canvas.drawText(fit("Producto: ${f.product}", txt, 230f), 320f, y, txt); y += 14
                canvas.drawText("Unidad de medida: ${f.unitMeasure}", M, y, txt); y += 16
                materialsTable("Total de materiales", f.materials, true)
                materialsTable("Total de insumos", f.inputs, true)
                materialsTable("Combustibles y lubricantes", f.fuels, true)
                materialsTable("Energía eléctrica", f.energy, false)
                kv("1.4 Agua", f.r14.money())
                kv("Total (1.1 + 1.2 + 1.3 + 1.4)", f.f1.money(), true)
                signatures()
            }

            // ───────── Anexos de salarios ─────────
            fun salaryAnnex(name: String, lines: List<SalaryLine>) {
                val used = lines.filter { it.op.isNotBlank() || it.workers.isNotBlank() || it.salary.isNotBlank() }
                if (used.isEmpty()) return
                newPage()
                canvas.drawText("GASTO DE SALARIO: $name", M, y + 10, bold); y += 22
                canvas.drawText(fit("Entidad: ${f.entity}", txt, 260f), M, y, txt)
                canvas.drawText(fit("Órgano/Organismo: ${f.organism}", txt, 230f), 320f, y, txt); y += 14
                canvas.drawText(fit("Producto o servicio: ${f.product}", txt, 260f), M, y, txt)
                canvas.drawText(fit("Código: ${f.code}", txt, 230f), 320f, y, txt); y += 14
                canvas.drawText("Cantidad de U.F. a producir: ${f.qtyProduced}      UM: ${f.unitMeasure}", M, y, txt); y += 10
                hr()
                canvas.drawText("Operación o cargo", M, y, bold)
                canvas.drawText("Trab.", 215f, y, rightBold)
                canvas.drawText("Categoría", 225f, y, bold)
                canvas.drawText("Grupo", 292f, y, bold)
                canvas.drawText("Salario", 385f, y, rightBold)
                canvas.drawText("Pagos ad.", 437f, y, rightBold)
                canvas.drawText("Norma h", 482f, y, rightBold)
                canvas.drawText("Gasto", rx, y, rightBold)
                y += 6
                hr()
                for (l in used) {
                    ensure(15f)
                    canvas.drawText(fit(l.op, txt, 140f), M, y, txt)
                    canvas.drawText(l.workers, 215f, y, right)
                    canvas.drawText(fit(l.category, txt, 60f), 225f, y, txt)
                    canvas.drawText(fit(l.scale, txt, 50f), 292f, y, txt)
                    canvas.drawText(l.salary, 385f, y, right)
                    canvas.drawText(l.extra, 437f, y, right)
                    canvas.drawText(l.hours, 482f, y, right)
                    canvas.drawText(l.amount?.money() ?: "", rx, y, right)
                    y += 14
                }
                hr()
                canvas.drawText("TOTAL", M, y, bold)
                canvas.drawText(used.sumOf { it.amount ?: 0.0 }.money(), rx, y, rightBold)
                y += 14
                canvas.drawText("Gasto = trabajadores × (salario + pagos adicionales) × norma de tiempo", M, y + 4f, small)
                y += 12
                signatures()
            }
            salaryAnnex("Fila 2 · Obreros de la producción o los servicios", f.labor)
            salaryAnnex("Fila 4.1 · Asociados a la producción", f.assocSalaries)
            salaryAnnex("Fila 6.1 · Administración", f.adminSalaries)
            salaryAnnex("Fila 7.1 · Distribución y ventas", f.distSalaries)
        } else {
            canvas.drawText("PRECIO DE REVENTA", M, y + 12, Paint(bold).apply { textSize = 18f }); y += 32
            canvas.drawText(fit("Producto: ${f.product}", txt, 330f), M, y, txt)
            canvas.drawText("Fecha: ${f.date}", 380f, y, txt); y += 14
            canvas.drawText("Unidad de medida: ${f.unitMeasure}", M, y, txt); y += 22
            head("Cálculo del precio (por unidad)")
            if (f.invoice.isNotBlank()) kv("Factura de compra No.", f.invoice)
            kv("Costo de adquisición", (f.buyCost.toNum() ?: 0.0).money())
            kv("Gastos de comercialización", (f.buyExp.toNum() ?: 0.0).money())
            kv("Costo + gastos", f.resaleCost.money(), true)
            kv("Margen comercial (%)", f.margin)
            kv("Utilidad por unidad", f.profit?.money() ?: "")
            kv("Precio antes de impuestos", f.price?.money() ?: "")
            if (f.salesTaxRate > 0) kv("Impuesto sobre ventas (${f.salesTax} % del ingreso)", ((f.unitPrice ?: 0.0) - (f.price ?: 0.0)).money())
            kv("Precio de venta", f.unitPrice?.money() ?: "", true)
            if (f.stateSale) {
                f.stateMaxProfit?.let {
                    kv("Venta al Estado: utilidad máxima (${f.stateLimit} %)", it.money())
                    if (f.overState) kv("La utilidad supera el máximo para ventas al Estado", "")
                }
            }
            f.capValue?.let {
                kv("Tope municipal por unidad", it.money())
                if (f.overCap) kv("El precio supera el tope municipal", "")
            }
            y += 10
            notes()
            signatures()
            legal()
        }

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
