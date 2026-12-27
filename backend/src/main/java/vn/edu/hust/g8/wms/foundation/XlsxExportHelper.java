package vn.edu.hust.g8.wms.foundation;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Tiện ích sinh tệp Excel OOXML (.xlsx) hợp lệ không cần thư viện ngoài (zero-dependency).
 * Hỗ trợ UTF-8 tiếng Việt, kiểu số và định dạng in đậm cho hàng tiêu đề.
 */
public final class XlsxExportHelper {

    private XlsxExportHelper() {
    }

    public static byte[] buildWorkbook(String sheetName, List<String> headers, List<List<Object>> rows) {
        String safeSheetName = sanitizeSheetName(sheetName);
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos, StandardCharsets.UTF_8)) {

            writeEntry(zos, "[Content_Types].xml", contentTypesXml());
            writeEntry(zos, "_rels/.rels", rootRelsXml());
            writeEntry(zos, "xl/workbook.xml", workbookXml(safeSheetName));
            writeEntry(zos, "xl/_rels/workbook.xml.rels", workbookRelsXml());
            writeEntry(zos, "xl/styles.xml", stylesXml());
            writeEntry(zos, "xl/worksheets/sheet1.xml", worksheetXml(headers, rows));

            zos.finish();
            return baos.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể tạo tệp Excel (.xlsx): " + ex.getMessage(), ex);
        }
    }

    private static void writeEntry(ZipOutputStream zos, String name, String xml) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        zos.putNextEntry(entry);
        zos.write(xml.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static String contentTypesXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                </Types>
                """;
    }

    private static String rootRelsXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>
                """;
    }

    private static String workbookXml(String sheetName) {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets>
                    <sheet name="%s" sheetId="1" r:id="rId1"/>
                  </sheets>
                </workbook>
                """.formatted(escapeXml(sheetName));
    }

    private static String workbookRelsXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                </Relationships>
                """;
    }

    private static String stylesXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <fonts count="2">
                    <font><sz val="11"/><name val="Calibri"/></font>
                    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
                  </fonts>
                  <fills count="3">
                    <fill><patternFill patternType="none"/></fill>
                    <fill><patternFill patternType="gray125"/></fill>
                    <fill><patternFill patternType="solid"><fgColor rgb="FF1E2761"/><bgColor indexed="64"/></patternFill></fill>
                  </fills>
                  <borders count="2">
                    <border><left/><right/><top/><bottom/><diagonal/></border>
                    <border>
                      <left style="thin"><color rgb="FFDADCE0"/></left>
                      <right style="thin"><color rgb="FFDADCE0"/></right>
                      <top style="thin"><color rgb="FFDADCE0"/></top>
                      <bottom style="thin"><color rgb="FFDADCE0"/></bottom>
                      <diagonal/>
                    </border>
                  </borders>
                  <cellStyleXfs count="1">
                    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
                  </cellStyleXfs>
                  <cellXfs count="3">
                    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
                    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
                    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>
                  </cellXfs>
                </styleSheet>
                """;
    }

    private static String worksheetXml(List<String> headers, List<List<Object>> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");

        // Column widths
        int colCount = headers != null ? headers.size() : 0;
        if (colCount > 0) {
            sb.append("<cols>");
            for (int c = 1; c <= colCount; c++) {
                sb.append("<col min=\"").append(c).append("\" max=\"").append(c).append("\" width=\"20\" customWidth=\"1\"/>");
            }
            sb.append("</cols>");
        }

        sb.append("<sheetData>");
        int rowNum = 1;

        if (headers != null && !headers.isEmpty()) {
            sb.append("<row r=\"").append(rowNum).append("\">");
            for (int c = 0; c < headers.size(); c++) {
                String ref = colLetter(c) + rowNum;
                sb.append("<c r=\"").append(ref).append("\" s=\"1\" t=\"inlineStr\"><is><t>")
                        .append(escapeXml(headers.get(c)))
                        .append("</t></is></c>");
            }
            sb.append("</row>");
            rowNum++;
        }

        if (rows != null) {
            for (List<Object> row : rows) {
                if (row == null) {
                    continue;
                }
                sb.append("<row r=\"").append(rowNum).append("\">");
                for (int c = 0; c < row.size(); c++) {
                    String ref = colLetter(c) + rowNum;
                    Object val = row.get(c);
                    if (val instanceof Number num && Double.isFinite(num.doubleValue())) {
                        sb.append("<c r=\"").append(ref).append("\" s=\"2\" t=\"n\"><v>")
                                .append(num)
                                .append("</v></c>");
                    } else {
                        String text = val != null ? String.valueOf(val) : "";
                        sb.append("<c r=\"").append(ref).append("\" s=\"2\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                                .append(escapeXml(text))
                                .append("</t></is></c>");
                    }
                }
                sb.append("</row>");
                rowNum++;
            }
        }

        sb.append("</sheetData></worksheet>");
        return sb.toString();
    }

    private static String colLetter(int zeroBasedIndex) {
        StringBuilder sb = new StringBuilder();
        int idx = zeroBasedIndex;
        while (idx >= 0) {
            sb.insert(0, (char) ('A' + (idx % 26)));
            idx = (idx / 26) - 1;
        }
        return sb.toString();
    }

    private static String sanitizeSheetName(String name) {
        if (name == null || name.isBlank()) {
            return "BaoCao";
        }
        String cleaned = stripInvalidXmlChars(name)
                .replaceAll("[\\\\/?*\\[\\]:]", " ")
                .trim();
        while (cleaned.startsWith("'")) {
            cleaned = cleaned.substring(1).trim();
        }
        while (cleaned.endsWith("'")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1).trim();
        }
        if (cleaned.isEmpty()) {
            return "BaoCao";
        }
        return cleaned.length() <= 31 ? cleaned : cleaned.substring(0, 31);
    }

    private static String escapeXml(String input) {
        if (input == null) {
            return "";
        }
        return stripInvalidXmlChars(input)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    /**
     * Loại bỏ các ký tự điều khiển không hợp lệ theo đặc tả XML 1.0
     * (chỉ giữ #x9, #xA, #xD, #x20-#xD7FF, #xE000-#xFFFD và surrogate pairs hợp lệ).
     */
    private static String stripInvalidXmlChars(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        int i = 0;
        while (i < input.length()) {
            int cp = input.codePointAt(i);
            int charCount = Character.charCount(cp);
            boolean valid = (cp == 0x9 || cp == 0xA || cp == 0xD
                    || (cp >= 0x20 && cp <= 0xD7FF)
                    || (cp >= 0xE000 && cp <= 0xFFFD)
                    || (cp >= 0x10000 && cp <= 0x10FFFF));
            if (valid) {
                sb.appendCodePoint(cp);
            }
            i += charCount;
        }
        return sb.toString();
    }

    /**
     * Chuẩn hóa ô văn bản CSV theo RFC 4180 và chống tiêm công thức Excel/Calc
     * (=, +, -, @, TAB, CR ở đầu giá trị hoặc ngay sau khoảng trắng đầu dòng).
     */
    public static String escapeCsvCell(String value) {
        if (value == null) {
            return "";
        }
        String safe = value;
        String trimmedLead = safe.stripLeading();
        if (!safe.isEmpty()) {
            char firstRaw = safe.charAt(0);
            char firstNonWs = trimmedLead.isEmpty() ? firstRaw : trimmedLead.charAt(0);
            if (firstRaw == '=' || firstRaw == '+' || firstRaw == '-' || firstRaw == '@'
                    || firstRaw == '\t' || firstRaw == '\r'
                    || firstNonWs == '=' || firstNonWs == '+' || firstNonWs == '-' || firstNonWs == '@') {
                safe = "'" + safe;
            }
        }
        boolean needsQuotes = safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r");
        String escaped = safe.replace("\"", "\"\"");
        return needsQuotes ? "\"" + escaped + "\"" : escaped;
    }
}
