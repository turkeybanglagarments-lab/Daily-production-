package com.example.reports

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ReportPdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 28f
    private const val MARGIN_TOP = 32f
    private const val MARGIN_BOTTOM = 34f

    fun generate(context: Context, doc: ReportDocument): File {
        val outDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val outFile = File(outDir, "${doc.fileBaseName}.pdf")

        val pdf = PdfDocument()
        val contentWidth = PAGE_WIDTH - MARGIN_X * 2f

        val headerBgPaint = Paint().apply { color = Color.rgb(12, 23, 52) }
        val accentPaint = Paint().apply { color = Color.rgb(34, 211, 238) }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(186, 230, 253)
            textSize = 9.5f
            isAntiAlias = true
        }
        val kpiBgPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
        val kpiBorderPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val kpiLabelPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 7.5f
            isAntiAlias = true
        }
        val kpiValPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val tableHeaderBgPaint = Paint().apply { color = Color.rgb(30, 41, 59) }
        val tableHeaderTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val rowAltPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
        val rowWarnPaint = Paint().apply { color = Color.rgb(255, 251, 235) }
        val rowTextPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 8f
            isAntiAlias = true
        }
        val rowBoldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val totalsBgPaint = Paint().apply { color = Color.rgb(224, 242, 254) }
        val gridPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 0.6f
        }
        val footerPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8f
            isAntiAlias = true
        }

        val weights = if (doc.columnWeights.size == doc.columnHeaders.size) {
            doc.columnWeights
        } else {
            List(doc.columnHeaders.size) { 1f }
        }
        val weightSum = weights.sum().coerceAtLeast(1f)
        val colWidths = weights.map { (it / weightSum) * contentWidth }

        val rowHeight = 20f
        val tableHeaderHeight = 22f

        var pageNum = 1
        var rowIndex = 0
        var lineOffset = 0
        val totalRows = doc.rows.size
        var totalsDrawn = false
        val wrappedCache = HashMap<Int, List<List<String>>>()

        while (true) {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            var y = MARGIN_TOP

            // Page Header Banner
            val bannerHeight = if (pageNum == 1) 56f else 36f
            canvas.drawRoundRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + bannerHeight, 8f, 8f, headerBgPaint)
            canvas.drawRect(MARGIN_X, y + bannerHeight - 3f, PAGE_WIDTH - MARGIN_X, y + bannerHeight, accentPaint)
            canvas.drawText("DailyOps • ${doc.title}", MARGIN_X + 12f, y + 20f, titlePaint)
            if (pageNum == 1) {
                canvas.drawText(doc.scopeLabel, MARGIN_X + 12f, y + 36f, subtitlePaint)
                val genWidth = subtitlePaint.measureText(doc.generatedAtLabel)
                canvas.drawText(doc.generatedAtLabel, PAGE_WIDTH - MARGIN_X - genWidth - 12f, y + 36f, subtitlePaint)
            }
            y += bannerHeight + 10f

            // KPI Strip on first page
            if (pageNum == 1 && doc.kpis.isNotEmpty()) {
                val kpiCount = doc.kpis.size
                val kpiGap = 6f
                val kpiW = (contentWidth - kpiGap * (kpiCount - 1)) / kpiCount
                doc.kpis.forEachIndexed { idx, kpi ->
                    val kx = MARGIN_X + idx * (kpiW + kpiGap)
                    canvas.drawRoundRect(kx, y, kx + kpiW, y + 34f, 6f, 6f, kpiBgPaint)
                    canvas.drawRoundRect(kx, y, kx + kpiW, y + 34f, 6f, 6f, kpiBorderPaint)
                    canvas.drawText(ellipsize(kpi.label, kpiLabelPaint, kpiW - 8f), kx + 6f, y + 12f, kpiLabelPaint)
                    canvas.drawText(ellipsize(kpi.value, kpiValPaint, kpiW - 8f), kx + 6f, y + 26f, kpiValPaint)
                }
                y += 44f
            }

            // Table Header
            canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + tableHeaderHeight, tableHeaderBgPaint)
            var cx = MARGIN_X
            doc.columnHeaders.forEachIndexed { colIdx, header ->
                val cw = colWidths[colIdx]
                canvas.drawText(
                    ellipsize(header, tableHeaderTextPaint, cw - 6f),
                    cx + 4f,
                    y + 14.5f,
                    tableHeaderTextPaint
                )
                cx += cw
            }
            y += tableHeaderHeight

            if (totalRows == 0 && pageNum == 1) {
                canvas.drawText("No records found for this report filter.", MARGIN_X + 8f, y + 20f, rowTextPaint)
                y += 28f
            }

            val maxContentY = PAGE_HEIGHT - MARGIN_BOTTOM - 8f
            val freshPageBodyHeight = (PAGE_HEIGHT - MARGIN_BOTTOM - 8f) - (MARGIN_TOP + 36f + 10f + tableHeaderHeight)
            var hasDrawnRowOnPage = false

            // Rows loop with dynamic multi-line wrapping and safe multi-page slicing for large customer records
            while (rowIndex < totalRows) {
                val row = doc.rows[rowIndex]
                val wrappedCells = wrappedCache.getOrPut(rowIndex) {
                    row.cells.mapIndexed { colIdx, cellVal ->
                        val cw = colWidths.getOrElse(colIdx) { 60f }
                        val paintForCol = if (colIdx == 0) rowBoldPaint else rowTextPaint
                        wrapLines(cellVal, paintForCol, (cw - 8f).coerceAtLeast(16f))
                    }
                }
                val maxLines = (wrappedCells.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
                val remainingLines = (maxLines - lineOffset).coerceAtLeast(1)
                val remainingRowHeight = (remainingLines * 11f + 8f).coerceAtLeast(rowHeight)
                val availableHeight = maxContentY - y

                if (remainingRowHeight > availableHeight) {
                    // If we already drew rows on this page and haven't started this row yet,
                    // start a fresh page first so a normal customer card stays together.
                    if (hasDrawnRowOnPage && lineOffset == 0 && remainingRowHeight <= freshPageBodyHeight) {
                        break
                    }
                    val maxFitLines = ((availableHeight - 8f) / 11f).toInt()
                    if (maxFitLines < 2) {
                        if (hasDrawnRowOnPage) break
                    }
                    val linesToDraw = maxFitLines.coerceIn(1, remainingLines)
                    val sliceHeight = (linesToDraw * 11f + 8f).coerceAtLeast(rowHeight)

                    if (row.highlightWarning) {
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + sliceHeight, rowWarnPaint)
                    } else if (rowIndex % 2 == 1) {
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + sliceHeight, rowAltPaint)
                    }

                    var cellX = MARGIN_X
                    wrappedCells.forEachIndexed { colIdx, lines ->
                        if (colIdx < colWidths.size) {
                            val cw = colWidths[colIdx]
                            val sliceEnd = (lineOffset + linesToDraw).coerceAtMost(lines.size)
                            for (i in lineOffset until sliceEnd) {
                                val drawIdx = i - lineOffset
                                val paint = if (colIdx == 0 && i == 0) rowBoldPaint else rowTextPaint
                                canvas.drawText(
                                    lines[i],
                                    cellX + 4f,
                                    y + 12.5f + drawIdx * 11f,
                                    paint
                                )
                            }
                            cellX += cw
                        }
                    }

                    lineOffset += linesToDraw
                    y += sliceHeight
                    hasDrawnRowOnPage = true

                    if (lineOffset >= maxLines) {
                        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, gridPaint)
                        rowIndex++
                        lineOffset = 0
                    } else {
                        break
                    }
                } else {
                    if (row.highlightWarning) {
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + remainingRowHeight, rowWarnPaint)
                    } else if (rowIndex % 2 == 1) {
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + remainingRowHeight, rowAltPaint)
                    }
                    canvas.drawLine(MARGIN_X, y + remainingRowHeight, PAGE_WIDTH - MARGIN_X, y + remainingRowHeight, gridPaint)

                    var cellX = MARGIN_X
                    wrappedCells.forEachIndexed { colIdx, lines ->
                        if (colIdx < colWidths.size) {
                            val cw = colWidths[colIdx]
                            for (i in lineOffset until lines.size) {
                                val drawIdx = i - lineOffset
                                val paint = if (colIdx == 0 && i == 0) rowBoldPaint else rowTextPaint
                                canvas.drawText(
                                    lines[i],
                                    cellX + 4f,
                                    y + 12.5f + drawIdx * 11f,
                                    paint
                                )
                            }
                            cellX += cw
                        }
                    }
                    y += remainingRowHeight
                    rowIndex++
                    lineOffset = 0
                    hasDrawnRowOnPage = true
                }
            }

            // Totals Row if all rows are drawn and there's room
            if (rowIndex >= totalRows && !totalsDrawn && y + rowHeight + 10f <= PAGE_HEIGHT - MARGIN_BOTTOM) {
                canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight + 2f, totalsBgPaint)
                var cellX = MARGIN_X
                doc.totalsRow.forEachIndexed { colIdx, cellVal ->
                    if (colIdx < colWidths.size) {
                        val cw = colWidths[colIdx]
                        canvas.drawText(
                            ellipsize(cellVal, rowBoldPaint, cw - 6f),
                            cellX + 4f,
                            y + 14f,
                            rowBoldPaint
                        )
                        cellX += cw
                    }
                }
                totalsDrawn = true
            }

            // Footer
            canvas.drawText("DailyOps Ledger • Page $pageNum", MARGIN_X, PAGE_HEIGHT - 16f, footerPaint)
            pdf.finishPage(page)

            if (rowIndex >= totalRows && totalsDrawn) break
            if (pageNum >= 100) break
            pageNum++
        }

        FileOutputStream(outFile).use { fos ->
            pdf.writeTo(fos)
        }
        pdf.close()
        return outFile
    }

    private fun wrapLines(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("")
        val result = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            if (paragraph.isBlank()) {
                result.add("")
            } else {
                val words = paragraph.trim().split(Regex("\\s+"))
                var current = ""
                for (word in words) {
                    val candidate = if (current.isEmpty()) word else "$current $word"
                    if (paint.measureText(candidate) <= maxWidth) {
                        current = candidate
                    } else {
                        if (current.isNotEmpty()) {
                            result.add(current)
                            current = ""
                        }
                        if (paint.measureText(word) <= maxWidth) {
                            current = word
                        } else {
                            var rem = word
                            while (rem.isNotEmpty()) {
                                var cut = rem.length
                                while (cut > 1 && paint.measureText(rem.substring(0, cut)) > maxWidth) {
                                    cut--
                                }
                                result.add(rem.substring(0, cut))
                                rem = rem.substring(cut)
                            }
                        }
                    }
                }
                if (current.isNotEmpty()) result.add(current)
            }
        }
        return result.ifEmpty { listOf("") }
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (maxWidth <= 4f) return ""
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return if (end <= 1) text.take(1) else text.substring(0, end) + "…"
    }
}

object ReportExcelGenerator {

    fun generate(context: Context, doc: ReportDocument): File {
        val outDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val outFile = File(outDir, "${doc.fileBaseName}.xlsx")

        val sheet1Xml = buildMainSheetXml(doc)
        val sheet2Xml = buildKpiSheetXml(doc)

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            writeZipEntry(zos, "[Content_Types].xml", CONTENT_TYPES_XML)
            writeZipEntry(zos, "_rels/.rels", ROOT_RELS_XML)
            writeZipEntry(zos, "xl/workbook.xml", WORKBOOK_XML)
            writeZipEntry(zos, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            writeZipEntry(zos, "xl/styles.xml", STYLES_XML)
            writeZipEntry(zos, "xl/worksheets/sheet1.xml", sheet1Xml)
            writeZipEntry(zos, "xl/worksheets/sheet2.xml", sheet2Xml)
        }
        return outFile
    }

    private fun writeZipEntry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun buildMainSheetXml(doc: ReportDocument): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("<cols>")
        doc.columnHeaders.forEachIndexed { idx, _ ->
            val width = if (idx <= 1) 24 else 16
            sb.append("""<col min="${idx + 1}" max="${idx + 1}" width="$width" customWidth="1"/>""")
        }
        sb.append("</cols>")
        sb.append("<sheetData>")

        // Row 1: Title
        sb.append(buildRowXml(1, listOf("DailyOps - ${doc.title}", doc.scopeLabel, doc.generatedAtLabel), styleIndex = 1))
        // Row 2: Blank spacer
        sb.append("""<row r="2"/>""")
        // Row 3: Column Headers
        sb.append(buildRowXml(3, doc.columnHeaders, styleIndex = 2))

        // Data rows
        var rIdx = 4
        doc.rows.forEach { row ->
            sb.append(buildRowXml(rIdx, row.cells, styleIndex = 0))
            rIdx++
        }

        // Totals Row
        sb.append(buildRowXml(rIdx, doc.totalsRow, styleIndex = 3))

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun buildKpiSheetXml(doc: ReportDocument): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<cols><col min="1" max="1" width="26" customWidth="1"/><col min="2" max="2" width="28" customWidth="1"/></cols>""")
        sb.append("<sheetData>")
        sb.append(buildRowXml(1, listOf("DailyOps KPI Summary", doc.title), styleIndex = 1))
        sb.append(buildRowXml(2, listOf("Scope", doc.scopeLabel), styleIndex = 0))
        sb.append(buildRowXml(3, listOf("Generated", doc.generatedAtLabel), styleIndex = 0))
        sb.append(buildRowXml(5, listOf("Metric", "Value"), styleIndex = 2))
        var rIdx = 6
        doc.kpis.forEach { kpi ->
            sb.append(buildRowXml(rIdx, listOf(kpi.label, kpi.value), styleIndex = 0))
            rIdx++
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun buildRowXml(rowNum: Int, values: List<String>, styleIndex: Int): String {
        val sb = StringBuilder()
        sb.append("""<row r="$rowNum">""")
        values.forEachIndexed { colIdx, raw ->
            val ref = "${colLetter(colIdx)}$rowNum"
            val cleaned = cleanXmlText(raw)
            sb.append("""<c r="$ref" s="$styleIndex" t="inlineStr"><is><t xml:space="preserve">$cleaned</t></is></c>""")
        }
        sb.append("</row>")
        return sb.toString()
    }

    private fun colLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A'.code + (n % 26)).toChar())
            n = n / 26 - 1
        }
        return sb.reverse().toString()
    }

    private fun cleanXmlText(raw: String): String {
        val safe = raw.filter { ch ->
            ch == '\t' || ch == '\n' || ch == '\r' || (ch.code in 0x20..0xD7FF) || (ch.code in 0xE000..0xFFFD)
        }
        return safe
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Report Data" sheetId="1" r:id="rId1"/>
    <sheet name="KPI Summary" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="13"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1E293B"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE0F2FE"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment wrapText="1" vertical="center"/></xf>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment wrapText="1" vertical="center"/></xf>
    <xf numFmtId="0" fontId="1" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment wrapText="1" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""
}

data class ReportDownloadOutcome(
    val sourceFile: File,
    val savedUri: Uri?,
    val mimeType: String,
    val format: ReportExportFormat,
    val message: String
)

object ReportShareAndSaveHelper {

    fun getFileUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun generateFile(context: Context, doc: ReportDocument, format: ReportExportFormat): File {
        return when (format) {
            ReportExportFormat.PDF -> ReportPdfGenerator.generate(context, doc)
            ReportExportFormat.EXCEL -> ReportExcelGenerator.generate(context, doc)
        }
    }

    /**
     * Zero-permission download that saves locally without jumping straight into File Manager,
     * returning the saved URI and source file so the UI can immediately offer an "Open" button.
     */
    fun downloadReport(
        context: Context,
        sourceFile: File,
        format: ReportExportFormat
    ): Result<ReportDownloadOutcome> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                    put(MediaStore.Downloads.MIME_TYPE, format.mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/DailyOps")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create download entry")
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                } ?: error("Could not open download output stream")

                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                ReportDownloadOutcome(
                    sourceFile = sourceFile,
                    savedUri = uri,
                    mimeType = format.mimeType,
                    format = format,
                    message = "Downloaded to Downloads/DailyOps/${sourceFile.name}"
                )
            }
        } else {
            runCatching {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: context.filesDir
                val targetDir = File(baseDir, "DailyOps").apply { mkdirs() }
                val destFile = File(targetDir, sourceFile.name)
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(destFile).use { out ->
                        input.copyTo(out)
                    }
                }
                ReportDownloadOutcome(
                    sourceFile = sourceFile,
                    savedUri = getFileUri(context, sourceFile),
                    mimeType = format.mimeType,
                    format = format,
                    message = "Downloaded ${sourceFile.name}"
                )
            }
        }
    }

    fun openExternalFile(
        context: Context,
        file: File,
        savedUri: Uri?,
        mimeType: String
    ): Result<Unit> {
        return runCatching {
            val providerUri = runCatching { getFileUri(context, file) }.getOrNull() ?: savedUri
                ?: error("File URI unavailable")
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(providerUri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(viewIntent, "Open ${file.name}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun copyFileToSafUri(context: Context, sourceFile: File, destinationUri: Uri): Result<String> {
        return runCatching {
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            } ?: error("Could not write to selected location")
            "Saved ${sourceFile.name}"
        }
    }

    fun printPdf(context: Context, pdfFile: File, jobTitle: String): Result<Unit> {
        return runCatching {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: error("Print service unavailable on this device")

            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder(pdfFile.name)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    try {
                        FileInputStream(pdfFile).use { input ->
                            FileOutputStream(destination.fileDescriptor).use { output ->
                                val buffer = ByteArray(8192)
                                while (true) {
                                    if (cancellationSignal?.isCanceled == true) {
                                        callback.onWriteCancelled()
                                        return
                                    }
                                    val read = input.read(buffer)
                                    if (read <= 0) break
                                    output.write(buffer, 0, read)
                                }
                            }
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.localizedMessage ?: "Print failed")
                    }
                }
            }

            printManager.print(jobTitle, adapter, PrintAttributes.Builder().build())
        }
    }

    fun sendViaEmail(
        context: Context,
        file: File,
        mimeType: String,
        subject: String,
        body: String
    ): Result<Unit> {
        return runCatching {
            val uri = getFileUri(context, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Send Report via Email")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    fun sendViaWhatsApp(
        context: Context,
        file: File,
        mimeType: String,
        summaryText: String
    ): Result<String> {
        return runCatching {
            val uri = getFileUri(context, file)
            val baseIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_TEXT, summaryText)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val pm = context.packageManager
            val waPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
                isPackageInstalled(pm, pkg)
            }

            if (waPackage != null) {
                val targeted = Intent(baseIntent).apply {
                    setPackage(waPackage)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(targeted)
                "Opening WhatsApp with ${file.name}"
            } else {
                val chooser = Intent.createChooser(baseIntent, "Share Report on WhatsApp / Apps").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                "WhatsApp not found; opened share sheet for ${file.name}"
            }
        }
    }

    fun shareBytesTextOnlyWhatsApp(context: Context, summaryText: String): Result<Unit> {
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, summaryText)
            }
            val pm = context.packageManager
            val waPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
                isPackageInstalled(pm, pkg)
            }
            if (waPackage != null) {
                intent.setPackage(waPackage)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } else {
                val chooser = Intent.createChooser(intent, "Share Summary Text").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                pm.getPackageInfo(pkg, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun generateAndCopyPreviewTemp(context: Context, doc: ReportDocument, format: ReportExportFormat): File {
        val file = generateFile(context, doc, format)
        ByteArrayOutputStream() // no-op keep imports clean
        return file
    }
}
