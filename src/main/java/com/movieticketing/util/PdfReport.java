package com.movieticketing.util;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// writes a simple text PDF using only the JDK, no extra library needed
public class PdfReport {

    private static final int PAGE_WIDTH = 612;
    private static final int PAGE_HEIGHT = 792;
    private static final int MARGIN = 50;

    private final List<String[]> lines = new ArrayList<>();

    public void title(String text) {
        lines.add(new String[]{"F2", "18", text});
    }

    public void heading(String text) {
        lines.add(new String[]{"F2", "13", text});
    }

    public void line(String text) {
        lines.add(new String[]{"F1", "11", text});
    }

    public void mono(String text) {
        lines.add(new String[]{"F3", "10", text});
    }

    public void gap() {
        lines.add(new String[]{"F1", "8", ""});
    }

    public void table(String[] headers, List<String[]> rows) {
        int cols = headers.length;
        int[] widths = new int[cols];
        for (int c = 0; c < cols; c++) {
            widths[c] = headers[c].length();
        }
        for (int i = 0; i < rows.size(); i++) {
            for (int c = 0; c < cols; c++) {
                String cell = cellAt(rows.get(i), c);
                if (cell.length() > widths[c]) {
                    widths[c] = cell.length();
                }
            }
        }

        mono(padRow(headers, widths));
        int total = 0;
        for (int c = 0; c < cols; c++) {
            total += widths[c] + 2;
        }
        StringBuilder rule = new StringBuilder();
        for (int i = 0; i < total; i++) {
            rule.append('-');
        }
        mono(rule.toString());

        for (int i = 0; i < rows.size(); i++) {
            mono(padRow(rows.get(i), widths));
        }
        if (rows.isEmpty()) {
            mono("(no sales in this range)");
        }
    }

    public void save(File file) throws IOException {
        try (OutputStream out = new FileOutputStream(file)) {
            write(out);
        }
    }

    public void write(OutputStream out) throws IOException {
        List<List<String[]>> pages = new ArrayList<>();
        List<String[]> page = new ArrayList<>();
        int y = PAGE_HEIGHT - MARGIN;
        for (int i = 0; i < lines.size(); i++) {
            String[] l = lines.get(i);
            int size = Integer.parseInt(l[1]);
            y -= size + 6;
            if (y < MARGIN) {
                pages.add(page);
                page = new ArrayList<>();
                y = PAGE_HEIGHT - MARGIN - size - 6;
            }
            page.add(new String[]{l[0], l[1], l[2], String.valueOf(y)});
        }
        pages.add(page);

        int pageCount = pages.size();
        StringBuilder kids = new StringBuilder();
        for (int p = 0; p < pageCount; p++) {
            kids.append(6 + p * 2).append(" 0 R ");
        }

        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        write(buf, "%PDF-1.4\n");

        offsets.add(buf.size());
        write(buf, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        offsets.add(buf.size());
        write(buf, "2 0 obj\n<< /Type /Pages /Kids [" + kids + "] /Count " + pageCount + " >>\nendobj\n");
        offsets.add(buf.size());
        write(buf, "3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");
        offsets.add(buf.size());
        write(buf, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");
        offsets.add(buf.size());
        write(buf, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n");

        for (int p = 0; p < pageCount; p++) {
            int pageObj = 6 + p * 2;
            int contentObj = pageObj + 1;

            StringBuilder stream = new StringBuilder();
            List<String[]> pageLines = pages.get(p);
            for (int i = 0; i < pageLines.size(); i++) {
                String[] l = pageLines.get(i);
                stream.append("BT /").append(l[0]).append(" ").append(l[1]).append(" Tf 1 0 0 1 ")
                        .append(MARGIN).append(" ").append(l[3]).append(" Tm (")
                        .append(escape(l[2])).append(") Tj ET\n");
            }

            offsets.add(buf.size());
            write(buf, pageObj + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                    + PAGE_WIDTH + " " + PAGE_HEIGHT + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R /F3 5 0 R >> >> "
                    + "/Contents " + contentObj + " 0 R >>\nendobj\n");

            String content = stream.toString();
            offsets.add(buf.size());
            write(buf, contentObj + " 0 obj\n<< /Length " + content.length() + " >>\nstream\n"
                    + content + "endstream\nendobj\n");
        }

        int xrefPos = buf.size();
        int count = offsets.size();
        StringBuilder xref = new StringBuilder("xref\n0 " + (count + 1) + "\n0000000000 65535 f \n");
        for (int i = 0; i < count; i++) {
            xref.append(String.format("%010d 00000 n \n", offsets.get(i)));
        }
        write(buf, xref.toString());
        write(buf, "trailer\n<< /Size " + (count + 1) + " /Root 1 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF\n");

        out.write(buf.toByteArray());
    }

    private String cellAt(String[] row, int col) {
        if (col >= row.length || row[col] == null) {
            return "";
        }
        return row[col];
    }

    private String padRow(String[] cells, int[] widths) {
        StringBuilder sb = new StringBuilder();
        for (int c = 0; c < widths.length; c++) {
            String cell = cellAt(cells, c);
            sb.append(cell);
            for (int p = cell.length(); p < widths[c] + 2; p++) {
                sb.append(' ');
            }
        }
        return sb.toString();
    }

    private String escape(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' || c == '(' || c == ')') {
                sb.append('\\').append(c);
            } else if (c < 32 || c > 126) {
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private void write(ByteArrayOutputStream buf, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.US_ASCII);
        buf.write(bytes, 0, bytes.length);
    }
}