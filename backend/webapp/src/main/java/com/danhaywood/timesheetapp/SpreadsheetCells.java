package com.danhaywood.timesheetapp;

final class SpreadsheetCells {
    private SpreadsheetCells() {}

    static final int MAX_CHARS = 100_000;
    static final int MAX_ROWS = 500;

    // Excel quotes a cell containing a tab or newline. Never infer width from a split quoted cell.
    static boolean decodeCells(String[] cells) {
        for (int i = 0; i < cells.length; i++) {
            String value = cells[i].strip();
            if (value.startsWith("\"")) {
                if (value.length() < 2 || !value.endsWith("\"")) return false;
                value = value.substring(1, value.length() - 1);
                if (value.replace("\"\"", "").contains("\"")) return false;
                value = value.replace("\"\"", "\"").strip();
            }
            cells[i] = value;
        }
        return true;
    }
}
