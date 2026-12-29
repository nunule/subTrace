package com.example.util

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.model.BillingCycle
import com.example.data.model.CurrencyManager
import com.example.data.model.Subscription
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Lightweight OOXML (.xlsx) workbook writer built with pure Kotlin + ZipOutputStream.
 * Exports subscription details and annual category summaries without external Excel libraries.
 */
object ExcelExporter {

    const val MIME_TYPE_XLSX =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun suggestFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(nowMillis))
        return "SubTrack_$stamp.xlsx"
    }

    fun exportToUri(
        context: Context,
        uri: Uri,
        subscriptions: List<Subscription>,
        baseCurrency: String,
        resources: LocalizedResources,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Int> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            writeWorkbook(out, subscriptions, baseCurrency, resources, nowMillis)
        } ?: error("Unable to open output stream for selected file")
        subscriptions.size
    }

    fun writeWorkbook(
        outputStream: OutputStream,
        subscriptions: List<Subscription>,
        baseCurrency: String,
        resources: LocalizedResources,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val detailsSheetName = sanitizeSheetName(resources.getString(R.string.excel_sheet_details), "Subscriptions")
        val summarySheetName = sanitizeSheetName(resources.getString(R.string.excel_sheet_summary), "Summary")

        ZipOutputStream(outputStream).use { zip ->
            zip.writeTextEntry("[Content_Types].xml", contentTypesXml())
            zip.writeTextEntry("_rels/.rels", rootRelsXml())
            zip.writeTextEntry("xl/workbook.xml", workbookXml(detailsSheetName, summarySheetName))
            zip.writeTextEntry("xl/_rels/workbook.xml.rels", workbookRelsXml())
            zip.writeTextEntry("xl/styles.xml", stylesXml())
            zip.writeTextEntry(
                "xl/worksheets/sheet1.xml",
                buildDetailsSheetXml(subscriptions, baseCurrency, resources)
            )
            zip.writeTextEntry(
                "xl/worksheets/sheet2.xml",
                buildSummarySheetXml(subscriptions, baseCurrency, resources, nowMillis)
            )
        }
    }

    private fun ZipOutputStream.writeTextEntry(name: String, content: String) {
        putNextEntry(ZipEntry(name))
        write(content.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun buildDetailsSheetXml(
        subscriptions: List<Subscription>,
        baseCurrency: String,
        res: LocalizedResources
    ): String {
        val headers = listOf(
            res.getString(R.string.excel_col_name),
            res.getString(R.string.excel_col_category),
            res.getString(R.string.excel_col_amount),
            res.getString(R.string.excel_col_currency),
            res.getString(R.string.excel_col_cycle),
            res.getString(R.string.excel_col_annual_base, baseCurrency),
            res.getString(R.string.excel_col_next_date),
            res.getString(R.string.excel_col_reminder),
            res.getString(R.string.excel_col_reminder_days),
            res.getString(R.string.excel_col_status),
            res.getString(R.string.excel_col_notes)
        )
        val widths = listOf(24, 16, 13, 10, 12, 18, 16, 12, 14, 12, 28)

        val rows = StringBuilder()
        rows.append(rowXml(1, headers.mapIndexed { idx, h -> strCell(colRef(idx, 1), h, style = 1) }))

        subscriptions.forEachIndexed { i, sub ->
            val r = i + 2
            val cycle = runCatching { BillingCycle.valueOf(sub.billingCycle) }.getOrDefault(BillingCycle.MONTHLY)
            val annualInBase = if (sub.isActive) {
                CurrencyManager.convert(sub.calculateAnnualCost(), sub.currency, baseCurrency)
            } else {
                0.0
            }
            val statusText = if (sub.isActive) {
                res.getString(R.string.excel_status_active)
            } else {
                res.getString(R.string.excel_status_paused)
            }
            val reminderText = if (sub.enableReminder) {
                res.getString(R.string.excel_bool_yes)
            } else {
                res.getString(R.string.excel_bool_no)
            }

            val cells = listOf(
                strCell(colRef(0, r), res.presetDisplayName(sub.name)),
                strCell(colRef(1, r), res.categoryLabel(sub.category)),
                numCell(colRef(2, r), round2(sub.amount), style = 2),
                strCell(colRef(3, r), sub.currency),
                strCell(colRef(4, r), res.cycleLabel(cycle)),
                numCell(colRef(5, r), round2(annualInBase), style = 2),
                strCell(colRef(6, r), res.formatDate(sub.nextBillingDate)),
                strCell(colRef(7, r), reminderText),
                numCell(colRef(8, r), sub.reminderDaysBefore.toDouble(), style = 0),
                strCell(colRef(9, r), statusText),
                strCell(colRef(10, r), sub.notes)
            )
            rows.append(rowXml(r, cells))
        }

        val lastRow = maxOf(1, subscriptions.size + 1)
        val filterRef = "A1:K$lastRow"
        return buildSheetEnvelope(
            colsXml = buildColsXml(widths),
            sheetData = rows.toString(),
            autoFilterRef = filterRef,
            freezeHeader = true
        )
    }

    private fun buildSummarySheetXml(
        subscriptions: List<Subscription>,
        baseCurrency: String,
        res: LocalizedResources,
        nowMillis: Long
    ): String {
        val activeSubs = subscriptions.filter { it.isActive }
        val pausedCount = subscriptions.size - activeSubs.size
        val categoryTotals = linkedMapOf<String, Double>()
        var annualTotal = 0.0

        activeSubs.forEach { sub ->
            val annualInBase = CurrencyManager.convert(sub.calculateAnnualCost(), sub.currency, baseCurrency)
            annualTotal += annualInBase
            categoryTotals[sub.category] = (categoryTotals[sub.category] ?: 0.0) + annualInBase
        }
        val monthlyAvg = if (annualTotal > 0.0) annualTotal / 12.0 else 0.0
        val exportTime = SimpleDateFormat("yyyy-MM-dd HH:mm", res.locale).format(Date(nowMillis))

        val rows = StringBuilder()
        rows.append(
            rowXml(
                1,
                listOf(
                    strCell("A1", res.getString(R.string.excel_metric_col), style = 1),
                    strCell("B1", res.getString(R.string.excel_value_col), style = 1),
                    strCell("C1", "", style = 1)
                )
            )
        )
        rows.append(rowXml(2, listOf(strCell("A2", res.getString(R.string.excel_summary_base_currency)), strCell("B2", baseCurrency))))
        rows.append(rowXml(3, listOf(strCell("A3", res.getString(R.string.excel_summary_exported_at)), strCell("B3", exportTime))))
        rows.append(rowXml(4, listOf(strCell("A4", res.getString(R.string.excel_summary_active_count)), numCell("B4", activeSubs.size.toDouble(), 0))))
        rows.append(rowXml(5, listOf(strCell("A5", res.getString(R.string.excel_summary_paused_count)), numCell("B5", pausedCount.toDouble(), 0))))
        rows.append(rowXml(6, listOf(strCell("A6", res.getString(R.string.excel_summary_annual_total)), numCell("B6", round2(annualTotal), 2))))
        rows.append(rowXml(7, listOf(strCell("A7", res.getString(R.string.excel_summary_monthly_avg)), numCell("B7", round2(monthlyAvg), 2))))

        rows.append(
            rowXml(
                9,
                listOf(
                    strCell("A9", res.getString(R.string.excel_col_category), style = 1),
                    strCell("B9", res.getString(R.string.excel_col_annual_base, baseCurrency), style = 1),
                    strCell("C9", res.getString(R.string.excel_col_share), style = 1)
                )
            )
        )

        var currentRow = 10
        categoryTotals.entries.sortedByDescending { it.value }.forEach { (cat, total) ->
            val share = if (annualTotal > 0.0) total / annualTotal else 0.0
            rows.append(
                rowXml(
                    currentRow,
                    listOf(
                        strCell("A$currentRow", res.categoryLabel(cat)),
                        numCell("B$currentRow", round2(total), 2),
                        numCell("C$currentRow", share, 3)
                    )
                )
            )
            currentRow++
        }

        return buildSheetEnvelope(
            colsXml = buildColsXml(listOf(28, 22, 16)),
            sheetData = rows.toString(),
            autoFilterRef = null,
            freezeHeader = false
        )
    }

    private fun buildSheetEnvelope(
        colsXml: String,
        sheetData: String,
        autoFilterRef: String?,
        freezeHeader: Boolean
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        if (freezeHeader) {
            append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        }
        append(colsXml)
        append("<sheetData>")
        append(sheetData)
        append("</sheetData>")
        if (autoFilterRef != null) {
            append("""<autoFilter ref="$autoFilterRef"/>""")
        }
        append("</worksheet>")
    }

    private fun buildColsXml(widths: List<Int>): String = buildString {
        append("<cols>")
        widths.forEachIndexed { idx, w ->
            val col = idx + 1
            append("""<col min="$col" max="$col" width="$w" customWidth="1"/>""")
        }
        append("</cols>")
    }

    private fun rowXml(rowNum: Int, cells: List<String>): String =
        "<row r=\"$rowNum\">${cells.joinToString("")}</row>"

    private fun strCell(ref: String, raw: String, style: Int = 0): String =
        """<c r="$ref" s="$style" t="inlineStr"><is><t xml:space="preserve">${escapeXml(raw)}</t></is></c>"""

    private fun numCell(ref: String, value: Double, style: Int): String {
        val safeVal = if (value.isFinite()) value else 0.0
        return """<c r="$ref" s="$style"><v>$safeVal</v></c>"""
    }

    private fun colRef(index: Int, row: Int): String {
        var n = index
        val letters = StringBuilder()
        do {
            letters.append(('A' + (n % 26)))
            n = (n / 26) - 1
        } while (n >= 0)
        return "${letters.reverse()}$row"
    }

    private fun round2(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return kotlin.math.round(value * 100.0) / 100.0
    }

    private fun sanitizeSheetName(raw: String, fallback: String): String {
        val cleaned = raw.replace(Regex("""[\\/*?:\[\]]"""), " ").trim().take(31)
        return cleaned.ifEmpty { fallback }
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        input.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                '\t', '\n', '\r' -> append(ch)
                else -> if (ch.code >= 0x20) append(ch)
            }
        }
    }

    private fun contentTypesXml(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        append("""<Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        append("""</Types>""")
    }

    private fun rootRelsXml(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""")
        append("""</Relationships>""")
    }

    private fun workbookXml(sheet1Name: String, sheet2Name: String): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        append("""<sheet name="${escapeXml(sheet1Name)}" sheetId="1" r:id="rId1"/>""")
        append("""<sheet name="${escapeXml(sheet2Name)}" sheetId="2" r:id="rId2"/>""")
        append("</sheets></workbook>")
    }

    private fun workbookRelsXml(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>""")
        append("""<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>""")
        append("""<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("""</Relationships>""")
    }

    private fun stylesXml(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<numFmts count="1"><numFmt numFmtId="164" formatCode="#,##0.00"/></numFmts>""")
        append("""<fonts count="2">""")
        append("""<font><sz val="11"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>""")
        append("""</fonts>""")
        append("""<fills count="3">""")
        append("""<fill><patternFill patternType="none"/></fill>""")
        append("""<fill><patternFill patternType="gray125"/></fill>""")
        append("""<fill><patternFill patternType="solid"><fgColor rgb="FF4F46E5"/></patternFill></fill>""")
        append("""</fills>""")
        append("""<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""")
        append("""<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""")
        append("""<cellXfs count="4">""")
        append("""<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""")
        append("""<xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>""")
        append("""<xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>""")
        append("""<xf numFmtId="9" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>""")
        append("""</cellXfs></styleSheet>""")
    }
}
