package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exports genuine multi-sheet Excel (.xlsx) workbooks and UTF-8 BOM CSV files offline,
 * then opens Android's share sheet via FileProvider so users can save to Drive/Files or open in Excel.
 */
object ExportHelper {

    fun exportWorkbookXlsx(context: Context, state: MoMoneyState): Boolean {
        return try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val cur = state.currency
            val today = MoMoneyCalculations.todayIso()
            val file = File(dir, "MoMoney_${cur}_$today.xlsx")
            val f = MoMoneyCalculations.currencyFactor(state)
            val budget = MoMoneyCalculations.getBudgetStats(state, state.resolvedBudgetMonth())
            val rows = MoMoneyCalculations.getFilteredExportTransactions(state)

            val sheets = listOf(
                "Resumen" to buildList {
                    add(listOf("Concepto", "Divisa", "Monto"))
                    add(listOf("Patrimonio Total", cur, fmtNum(MoMoneyCalculations.totalWorth(state) * f)))
                    add(listOf("Saldo Diario", cur, fmtNum(state.accounts.everyday * f)))
                    add(listOf("Ahorros", cur, fmtNum(state.accounts.savings * f)))
                    add(listOf("Invertido", cur, fmtNum(state.accounts.invested * f)))
                    add(listOf("Libre para gastar / dia", cur, fmtNum(budget.perDay * f)))
                    add(listOf("Tipo de Cambio (PEN/USD)", "PEN", fmtNum(state.exchangeRate)))
                },
                "Movimientos" to buildList {
                    add(listOf("Fecha", "Hora", "Concepto", "Categoria", "Tipo", "Cuenta", "Monto ($cur)"))
                    rows.forEach { t ->
                        add(
                            listOf(
                                t.dateISO,
                                t.time,
                                t.name,
                                MoMoneyCategories.get(t.cat).label,
                                if (t.amount > 0) "Ingreso" else "Gasto",
                                t.account,
                                fmtNum(t.amount * f)
                            )
                        )
                    }
                },
                "Presupuestos" to buildList {
                    add(listOf("Categoria", "Limite ($cur)", "Gastado ($cur)", "Disponible ($cur)", "Uso (%)"))
                    budget.items.forEach { item ->
                        add(
                            listOf(
                                item.info.label,
                                fmtNum(item.limit * f),
                                fmtNum(item.spent * f),
                                fmtNum(item.left * f),
                                item.pct.toInt().toString()
                            )
                        )
                    }
                },
                "Metas" to buildList {
                    add(listOf("Meta", "Actual ($cur)", "Objetivo ($cur)", "Progreso (%)", "Nota"))
                    state.goals.forEach { g ->
                        val pct = if (g.target > 0) ((g.current / g.target) * 100).toInt() else 0
                        add(listOf(g.name, fmtNum(g.current * f), fmtNum(g.target * f), pct.toString(), g.note))
                    }
                },
                "Prestamos" to buildList {
                    add(listOf("Tipo", "Persona", "Monto ($cur)", "Pagado ($cur)", "Pendiente ($cur)", "Vencimiento", "Estado"))
                    state.loans.forEach { l ->
                        add(
                            listOf(
                                if (l.type == "lent") "Me deben" else "Yo debo",
                                l.person,
                                fmtNum(l.amount * f),
                                fmtNum(l.paid * f),
                                fmtNum(maxOf(0.0, l.amount - l.paid) * f),
                                l.dueDate,
                                if (l.settled) "Pagado" else "Pendiente"
                            )
                        )
                    }
                },
                "Tarjetas" to buildList {
                    add(listOf("Tarjeta", "Banco", "Red", "Ultimos4", "Limite ($cur)", "Saldo Usado ($cur)", "Disponible ($cur)", "Corte", "Pago"))
                    state.creditCards.forEach { c ->
                        add(
                            listOf(
                                c.alias,
                                c.bank,
                                c.network,
                                c.last4,
                                fmtNum(c.limit * f),
                                fmtNum(c.balance * f),
                                fmtNum((c.limit - c.balance) * f),
                                "Dia ${c.cutoffDay}",
                                "Dia ${c.dueDay}"
                            )
                        )
                    }
                }
            )

            writeXlsxZip(file, sheets)
            shareFile(
                context,
                file,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "Mo Money - Libro Excel ($cur)"
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun exportCsv(context: Context, state: MoMoneyState, kind: String): Boolean {
        return try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val cur = state.currency
            val f = MoMoneyCalculations.currencyFactor(state)
            val file = File(dir, "MoMoney_${kind}_${cur}.csv")

            val table: List<List<String>> = when (kind) {
                "movimientos" -> buildList {
                    add(listOf("Fecha", "Hora", "Concepto", "Categoria", "Tipo", "Cuenta", "Monto ($cur)"))
                    MoMoneyCalculations.getFilteredExportTransactions(state).forEach { t ->
                        add(
                            listOf(
                                t.dateISO, t.time, t.name, MoMoneyCategories.get(t.cat).label,
                                if (t.amount > 0) "Ingreso" else "Gasto", t.account, fmtNum(t.amount * f)
                            )
                        )
                    }
                }
                "presupuestos" -> buildList {
                    add(listOf("Categoria", "Limite ($cur)", "Gastado ($cur)", "Disponible ($cur)", "Uso (%)"))
                    MoMoneyCalculations.getBudgetStats(state, state.resolvedBudgetMonth()).items.forEach { i ->
                        add(listOf(i.info.label, fmtNum(i.limit * f), fmtNum(i.spent * f), fmtNum(i.left * f), i.pct.toInt().toString()))
                    }
                }
                "metas" -> buildList {
                    add(listOf("Meta", "Actual ($cur)", "Objetivo ($cur)", "Progreso (%)", "Nota"))
                    state.goals.forEach { g ->
                        val pct = if (g.target > 0) ((g.current / g.target) * 100).toInt() else 0
                        add(listOf(g.name, fmtNum(g.current * f), fmtNum(g.target * f), pct.toString(), g.note))
                    }
                }
                else -> buildList {
                    add(listOf("Tipo", "Persona", "Monto ($cur)", "Pagado ($cur)", "Pendiente ($cur)", "Vencimiento", "Estado"))
                    state.loans.forEach { l ->
                        add(
                            listOf(
                                if (l.type == "lent") "Me deben" else "Yo debo", l.person,
                                fmtNum(l.amount * f), fmtNum(l.paid * f),
                                fmtNum(maxOf(0.0, l.amount - l.paid) * f), l.dueDate,
                                if (l.settled) "Pagado" else "Pendiente"
                            )
                        )
                    }
                }
            }

            val csvContent = buildString {
                append('\uFEFF') // UTF-8 BOM for proper accents in Excel
                table.forEachIndexed { idx, row ->
                    if (idx > 0) append('\n')
                    append(row.joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" })
                }
            }
            file.writeText(csvContent, Charsets.UTF_8)
            shareFile(context, file, "text/csv", "Mo Money - $kind ($cur)")
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Exports a clean JSON snapshot (without full card PANs or CVVs) ready to upload/save to Google Drive.
     */
    fun exportJsonBackup(context: Context, state: MoMoneyState): Boolean {
        return try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "MoMoney_Respaldo_${MoMoneyCalculations.todayIso()}.json")
            val sanitizedCards = state.creditCards.map { c ->
                c.copy(fullNumber = "•••• •••• •••• ${c.last4}", cvv = "•••")
            }
            val safeState = state.copy(creditCards = sanitizedCards)
            val moshi = com.squareup.moshi.Moshi.Builder()
                .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
                .build()
            val adapter = moshi.adapter(MoMoneyState::class.java).indent("  ")
            file.writeText(adapter.toJson(safeState), Charsets.UTF_8)
            shareFile(context, file, "application/json", "Mo Money - Respaldo JSON (Drive)")
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Generates and shares the standalone PC web companion HTML wired to the same Firebase project
     * and named Firestore database for real-time Android <-> PC tracking.
     */
    fun exportPcCompanionHtml(context: Context): Boolean {
        return try {
            val res = context.resources
            val pkg = context.packageName
            fun strRes(name: String): String {
                val id = res.getIdentifier(name, "string", pkg)
                return if (id != 0) context.getString(id) else ""
            }
            val html = PcCompanionTemplate.buildHtml(
                apiKey = strRes("google_api_key"),
                projectId = strRes("project_id"),
                storageBucket = strRes("google_storage_bucket"),
                messagingSenderId = strRes("gcm_defaultSenderId"),
                databaseId = context.getString(com.example.R.string.firestore_database_id)
            )
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "MoMoney_PC_Sync.html")
            file.writeText(html, Charsets.UTF_8)
            shareFile(context, file, "text/html", "Mo Money - App PC en tiempo real")
            true
        } catch (_: Exception) {
            false
        }
    }

    internal fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun fmtNum(v: Double): String = String.format(Locale.US, "%.2f", v)

    private fun xmlEscape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun colRef(colIndex: Int): String {
        var idx = colIndex
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.append(('A'.code + (idx % 26)).toChar())
            idx = (idx / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun writeXlsxZip(file: File, sheets: List<Pair<String, List<List<String>>>>) {
        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun put(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            val sheetOverrides = sheets.indices.joinToString("") { i ->
                """<Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            put(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
$sheetOverrides
</Types>"""
            )

            put(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            val sheetTags = sheets.mapIndexed { i, (name, _) ->
                """<sheet name="${xmlEscape(name)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
            }.joinToString("")
            put(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets>$sheetTags</sheets>
</workbook>"""
            )

            val sheetRels = sheets.indices.joinToString("") { i ->
                """<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>"""
            }
            put(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$sheetRels
<Relationship Id="rId${sheets.size + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )

            put(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font></fonts>
<fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF17171A"/></patternFill></fill></fills>
<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
<cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/></cellXfs>
</styleSheet>"""
            )

            sheets.forEachIndexed { idx, (_, rows) ->
                val rowsXml = rows.mapIndexed { rIdx, row ->
                    val style = if (rIdx == 0) """ s="1"""" else ""
                    val cellsXml = row.mapIndexed { cIdx, value ->
                        val ref = "${colRef(cIdx)}${rIdx + 1}"
                        val num = if (rIdx > 0) value.toDoubleOrNull() else null
                        val isLeadingZeroCode = value.length > 1 && value.startsWith("0") && !value.startsWith("0.")
                        if (num != null && !isLeadingZeroCode) {
                            """<c r="$ref"$style><v>$num</v></c>"""
                        } else {
                            """<c r="$ref" t="inlineStr"$style><is><t>${xmlEscape(value)}</t></is></c>"""
                        }
                    }.joinToString("")
                    """<row r="${rIdx + 1}">$cellsXml</row>"""
                }.joinToString("")

                put(
                    "xl/worksheets/sheet${idx + 1}.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<sheetData>$rowsXml</sheetData>
</worksheet>"""
                )
            }
        }
    }
}
