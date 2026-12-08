package com.rideiq.util;

import java.util.List;

/**
 * Generates RFC 4180 CSV output while neutralizing spreadsheet formula injection.
 */
public final class CsvExportUtil {

    private CsvExportUtil() {
    }

    public static String toCsv(List<String> headers, List<List<String>> rows) {
        StringBuilder sb = new StringBuilder();
        appendRow(sb, headers);
        for (List<String> row : rows) {
            appendRow(sb, row);
        }
        return sb.toString();
    }

    private static void appendRow(StringBuilder sb, List<String> columns) {
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCell(columns.get(i)));
        }
        sb.append("\r\n");
    }

    /**
     * Neutralizes values starting with =, +, -, @, tab, or CR to prevent Excel/Sheets formula injection.
     */
    public static String escapeCell(String raw) {
        if (raw == null) {
            return "\"\"";
        }
        String value = raw;
        if (!value.isEmpty()) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                value = "'" + value;
            }
        }
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
