package com.fotogasto.app.datos

import java.io.OutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ImagenJpg(val bytes: ByteArray, val ancho: Int, val alto: Int)

/**
 * Escribe un .xlsx con dos hojas: "Gastos" (con la foto de cada uno) y "Resumen" (tag por mes).
 * Un .xlsx es un ZIP de archivos XML, así que no hace falta ninguna librería externa.
 * Las fotos se piden de a una con [leerFoto] para no tenerlas todas en memoria.
 */
class PlanillaXlsx(
    private val gastos: List<Gasto>,
    private val tags: List<Tag>,
    private val leerFoto: (String) -> ImagenJpg?,
) {
    private class FotoUbicada(val numero: Int, val fila: Int, val anchoEmu: Long, val altoEmu: Long)

    private val nombres = tags.associate { it.id to it.nombre }

    fun escribir(salida: OutputStream) {
        val zip = ZipOutputStream(salida)
        val fotos = escribirFotos(zip)
        zip.texto("[Content_Types].xml", tiposDeContenido(fotos.isNotEmpty()))
        zip.texto("_rels/.rels", relaciones("rId1" to ("officeDocument" to "xl/workbook.xml")))
        zip.texto("xl/workbook.xml", LIBRO)
        zip.texto(
            "xl/_rels/workbook.xml.rels",
            relaciones(
                "rId1" to ("worksheet" to "worksheets/sheet1.xml"),
                "rId2" to ("worksheet" to "worksheets/sheet2.xml"),
                "rId3" to ("styles" to "styles.xml"),
            ),
        )
        // Formatos incorporados de Excel: 3 = "1.234", 4 = "1.234,00". Decimales solo si algún gasto los tiene.
        zip.texto("xl/styles.xml", estilos(formatoMonto = if (gastos.any { it.centavos % 100 != 0L }) 4 else 3))
        zip.texto("xl/worksheets/sheet1.xml", hojaGastos(fotos))
        zip.texto("xl/worksheets/sheet2.xml", hojaResumen())
        if (fotos.isNotEmpty()) {
            zip.texto(
                "xl/worksheets/_rels/sheet1.xml.rels",
                relaciones("rId1" to ("drawing" to "../drawings/drawing1.xml")),
            )
            zip.texto("xl/drawings/drawing1.xml", dibujo(fotos))
            zip.texto(
                "xl/drawings/_rels/drawing1.xml.rels",
                relaciones(*fotos.map { "rId${it.numero}" to ("image" to "../media/foto${it.numero}.jpg") }.toTypedArray()),
            )
        }
        zip.finish()
    }

    private fun escribirFotos(zip: ZipOutputStream): List<FotoUbicada> {
        val ubicadas = mutableListOf<FotoUbicada>()
        gastos.forEachIndexed { i, gasto ->
            val imagen = gasto.foto?.let(leerFoto) ?: return@forEachIndexed
            val numero = ubicadas.size + 1
            zip.putNextEntry(ZipEntry("xl/media/foto$numero.jpg"))
            zip.write(imagen.bytes)
            zip.closeEntry()
            val escala = minOf(FOTO_ANCHO_PX.toDouble() / imagen.ancho, FOTO_ALTO_PX.toDouble() / imagen.alto)
            ubicadas += FotoUbicada(
                numero = numero,
                fila = i + 1,
                anchoEmu = (imagen.ancho * escala * EMU_POR_PX).toLong(),
                altoEmu = (imagen.alto * escala * EMU_POR_PX).toLong(),
            )
        }
        return ubicadas
    }

    private fun hojaGastos(fotos: List<FotoUbicada>): String = buildString {
        val filasConFoto = fotos.mapTo(HashSet()) { it.fila }
        append(XML).append("<worksheet xmlns=\"$NS\" xmlns:r=\"$NS_R\">").append(PRIMERA_FILA_FIJA)
        append("<cols>")
        listOf(17, 13, 16, 20, 40).forEachIndexed { i, ancho -> append(columna(i + 1, ancho)) }
        append("</cols><sheetData><row r=\"1\" ht=\"22\" customHeight=\"1\">")
        listOf("Foto", "Fecha", "Monto", "Tag", "Nota").forEachIndexed { i, t -> append(celdaTexto(i, 1, t, E_TITULO)) }
        append("</row>")
        gastos.forEachIndexed { i, g ->
            val fila = i + 2
            val alto = if (i + 1 in filasConFoto) FILA_CON_FOTO_PT else 22
            append("<row r=\"$fila\" ht=\"$alto\" customHeight=\"1\">")
            append(celdaTexto(0, fila, "", E_TEXTO))
            append("<c r=\"B$fila\" s=\"$E_FECHA\"><v>${serieExcel(g.fecha)}</v></c>")
            append(celdaMonto(2, fila, g.centavos, E_MONTO))
            append(celdaTexto(3, fila, nombreTag(g.tagId), E_TEXTO))
            append(celdaTexto(4, fila, g.nota, E_TEXTO))
            append("</row>")
        }
        val filaTotal = gastos.size + 2
        append("<row r=\"$filaTotal\" ht=\"22\" customHeight=\"1\">")
        append(celdaTexto(0, filaTotal, "Total", E_TITULO)).append(celdaTexto(1, filaTotal, "", E_TITULO))
        val formula = if (gastos.isEmpty()) null else "SUM(C2:C${filaTotal - 1})"
        append(celdaMonto(2, filaTotal, gastos.sumOf { it.centavos }, E_TOTAL, formula))
        append("</row></sheetData>")
        if (gastos.isNotEmpty()) append("<autoFilter ref=\"A1:E${filaTotal - 1}\"/>")
        if (fotos.isNotEmpty()) append("<drawing r:id=\"rId1\"/>")
        append("</worksheet>")
    }

    /** Una fila por tag (mayor gasto primero) y una columna por mes. */
    private fun hojaResumen(): String = buildString {
        val meses = gastos.map { YearMonth.from(it.fecha) }.distinct().sorted()
        val filas = gastos.groupBy { nombreTag(it.tagId) }.entries.sortedByDescending { (_, l) -> l.sumOf { it.centavos } }
        val colTotal = meses.size + 1
        val filaTotal = filas.size + 2
        append(XML).append("<worksheet xmlns=\"$NS\">").append(PRIMERA_FILA_FIJA).append("<cols>")
        append(columna(1, 24))
        for (c in 2..colTotal + 1) append(columna(c, 16))
        append("</cols><sheetData><row r=\"1\" ht=\"22\" customHeight=\"1\">")
        append(celdaTexto(0, 1, "Tag", E_TITULO))
        meses.forEachIndexed { i, m -> append(celdaTexto(i + 1, 1, m.format(MES), E_TITULO)) }
        append(celdaTexto(colTotal, 1, "Total", E_TITULO)).append("</row>")
        filas.forEachIndexed { i, (nombre, lista) ->
            val fila = i + 2
            append("<row r=\"$fila\">").append(celdaTexto(0, fila, nombre, E_TEXTO))
            meses.forEachIndexed { j, m -> append(celdaMonto(j + 1, fila, lista.delMes(m).sumOf { it.centavos }, E_MONTO)) }
            append(
                celdaMonto(colTotal, fila, lista.sumOf { it.centavos }, E_TOTAL, "SUM(B$fila:${letra(colTotal - 1)}$fila)"),
            )
            append("</row>")
        }
        if (filas.isNotEmpty()) {
            append("<row r=\"$filaTotal\">").append(celdaTexto(0, filaTotal, "Total", E_TITULO))
            for (c in 1..colTotal) {
                val suma = gastos.delMes(meses.getOrNull(c - 1)).sumOf { it.centavos }
                append(celdaMonto(c, filaTotal, suma, E_TOTAL, "SUM(${letra(c)}2:${letra(c)}${filaTotal - 1})"))
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun nombreTag(id: Long?) = nombres[id] ?: SIN_TAG

    private fun dibujo(fotos: List<FotoUbicada>) = buildString {
        append(XML).append("<xdr:wsDr xmlns:xdr=\"$NS_XDR\" xmlns:a=\"$NS_A\" xmlns:r=\"$NS_R\">")
        for (f in fotos) {
            append("<xdr:oneCellAnchor><xdr:from><xdr:col>0</xdr:col><xdr:colOff>$MARGEN_EMU</xdr:colOff>")
            append("<xdr:row>${f.fila}</xdr:row><xdr:rowOff>$MARGEN_EMU</xdr:rowOff></xdr:from>")
            append("<xdr:ext cx=\"${f.anchoEmu}\" cy=\"${f.altoEmu}\"/>")
            append("<xdr:pic><xdr:nvPicPr><xdr:cNvPr id=\"${f.numero + 1}\" name=\"Foto ${f.numero}\"/><xdr:cNvPicPr/></xdr:nvPicPr>")
            append("<xdr:blipFill><a:blip r:embed=\"rId${f.numero}\"/><a:stretch><a:fillRect/></a:stretch></xdr:blipFill>")
            append("<xdr:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"${f.anchoEmu}\" cy=\"${f.altoEmu}\"/></a:xfrm>")
            append("<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></xdr:spPr></xdr:pic><xdr:clientData/></xdr:oneCellAnchor>")
        }
        append("</xdr:wsDr>")
    }

    companion object {
        const val MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        const val SIN_TAG = "Sin tag"

        private const val EMU_POR_PX = 9525L
        private const val MARGEN_EMU = 4 * EMU_POR_PX
        private const val FOTO_ANCHO_PX = 114
        private const val FOTO_ALTO_PX = 120
        private const val FILA_CON_FOTO_PT = 96 // 128 px: la foto más su margen

        // Posiciones en <cellXfs> de estilos()
        private const val E_TITULO = 1
        private const val E_TEXTO = 2
        private const val E_FECHA = 3
        private const val E_MONTO = 4
        private const val E_TOTAL = 5

        private const val XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
        private const val NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
        private const val NS_R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
        private const val NS_A = "http://schemas.openxmlformats.org/drawingml/2006/main"
        private const val NS_XDR = "http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing"
        private const val NS_PKG = "http://schemas.openxmlformats.org/package/2006"
        private const val PRIMERA_FILA_FIJA =
            "<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>"

        private const val LIBRO = XML + "<workbook xmlns=\"$NS\" xmlns:r=\"$NS_R\"><sheets>" +
            "<sheet name=\"Gastos\" sheetId=\"1\" r:id=\"rId1\"/><sheet name=\"Resumen\" sheetId=\"2\" r:id=\"rId2\"/></sheets></workbook>"

        private const val ALINEADO = "applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>"
        private fun estilos(formatoMonto: Int) = XML + "<styleSheet xmlns=\"$NS\">" +
            "<numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"dd/mm/yyyy\"/></numFmts>" +
            "<fonts count=\"3\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font>" +
            "<font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font>" +
            "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>" +
            "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>" +
            "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF0B6B4F\"/></patternFill></fill></fills>" +
            "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>" +
            "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
            "<cellXfs count=\"6\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
            "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" $ALINEADO" +
            "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyAlignment=\"1\"><alignment vertical=\"center\" wrapText=\"1\"/></xf>" +
            "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\" $ALINEADO" +
            "<xf numFmtId=\"$formatoMonto\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\" $ALINEADO" +
            "<xf numFmtId=\"$formatoMonto\" fontId=\"2\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" $ALINEADO" +
            "</cellXfs><cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles></styleSheet>"

        private val MES = DateTimeFormatter.ofPattern("MMM yyyy", Locale.forLanguageTag("es"))
        private val EPOCA_EXCEL = LocalDate.of(1899, 12, 30)

        private fun serieExcel(fecha: LocalDate) = ChronoUnit.DAYS.between(EPOCA_EXCEL, fecha)

        /** 0 -> A, 25 -> Z, 26 -> AA */
        internal fun letra(indice: Int): String {
            var n = indice
            var texto = ""
            while (n >= 0) {
                texto = ('A' + n % 26) + texto
                n = n / 26 - 1
            }
            return texto
        }

        private fun columna(n: Int, ancho: Int) = "<col min=\"$n\" max=\"$n\" width=\"$ancho\" customWidth=\"1\"/>"

        private fun celdaTexto(col: Int, fila: Int, texto: String, estilo: Int): String {
            val ref = letra(col) + fila
            if (texto.isEmpty()) return "<c r=\"$ref\" s=\"$estilo\"/>"
            return "<c r=\"$ref\" s=\"$estilo\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${escapar(texto)}</t></is></c>"
        }

        private fun celdaMonto(col: Int, fila: Int, centavos: Long, estilo: Int, formula: String? = null): String {
            val valor = centavos.toBigDecimal().movePointLeft(2).toPlainString()
            val f = formula?.let { "<f>$it</f>" }.orEmpty()
            return "<c r=\"${letra(col)}$fila\" s=\"$estilo\">$f<v>$valor</v></c>"
        }

        /** Además de escapar, quita los caracteres de control que harían inválido el XML. */
        private fun escapar(texto: String) = buildString {
            for (c in texto) when {
                c == '&' -> append("&amp;")
                c == '<' -> append("&lt;")
                c == '>' -> append("&gt;")
                c < ' ' && c != '\n' && c != '\t' -> Unit
                c == '\uFFFE' || c == '\uFFFF' -> Unit
                else -> append(c)
            }
        }

        private fun relaciones(vararg r: Pair<String, Pair<String, String>>) = buildString {
            append(XML).append("<Relationships xmlns=\"$NS_PKG/relationships\">")
            for ((id, destino) in r) {
                append("<Relationship Id=\"$id\" Type=\"$NS_R/${destino.first}\" Target=\"${destino.second}\"/>")
            }
            append("</Relationships>")
        }

        private fun tiposDeContenido(conFotos: Boolean) = buildString {
            val base = "application/vnd.openxmlformats-officedocument"
            append(XML).append("<Types xmlns=\"$NS_PKG/content-types\">")
            append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
            append("<Default Extension=\"xml\" ContentType=\"application/xml\"/><Default Extension=\"jpg\" ContentType=\"image/jpeg\"/>")
            append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"$base.spreadsheetml.sheet.main+xml\"/>")
            append("<Override PartName=\"/xl/styles.xml\" ContentType=\"$base.spreadsheetml.styles+xml\"/>")
            for (n in 1..2) append("<Override PartName=\"/xl/worksheets/sheet$n.xml\" ContentType=\"$base.spreadsheetml.worksheet+xml\"/>")
            if (conFotos) append("<Override PartName=\"/xl/drawings/drawing1.xml\" ContentType=\"$base.drawing+xml\"/>")
            append("</Types>")
        }

        private fun ZipOutputStream.texto(ruta: String, contenido: String) {
            putNextEntry(ZipEntry(ruta))
            write(contenido.toByteArray())
            closeEntry()
        }
    }
}
