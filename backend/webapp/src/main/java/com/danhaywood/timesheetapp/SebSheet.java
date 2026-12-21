package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A rectangular Excel clipboard range. Line numbers include headers and gaps. */
record SebSheet(List<Row> rows, List<Ignored> ignored, List<String> errors) {
    static final int MAX_CHARS = 100_000;
    static final int MAX_ROWS = 500;
    private static final String[] HEADER = {"Date", "Work Item ID", "WI Description", "Hours", "Days", "Description"};
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d/M/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    record Row(int line, LocalDate date, String number, String summary, BigDecimal hours, String notes) {}

    record Ignored(int line, LocalDate date, BigDecimal hours) {
        static Ignored from(int line, LocalDate date, String[] cells) {
            var amount = cells.length > 3 && cells[3].matches("[0-9]{0,12}(?:\\.[0-9]+)?") && !cells[3].isEmpty()
                    ? new BigDecimal(cells[3]) : null;
            return new Ignored(line, date, amount);
        }
    }

    static SebSheet parse(String text, TimesheetOwner seb, InvoicingPeriod.Scope period) {
        if (text.length() > MAX_CHARS) return invalid("Paste at most 100,000 characters");
        var rows = new ArrayList<Row>();
        var ignored = new ArrayList<Ignored>();
        var errors = new ArrayList<String>();
        var lines = text.split("\\r?\\n");
        int width = 0;
        int count = 0;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].isBlank()) continue;
            String prefix = "Line " + (i + 1) + " — ";
            String[] cells = lines[i].split("\\t", -1);
            if (++count > MAX_ROWS) return invalid("Paste at most 500 rows, splitting between dates");
            if (!decodeCells(cells)) {
                errors.add(prefix + "Remove embedded tabs, line breaks or unmatched quotes");
                continue;
            }
            if (count == 1 && width == 0 && (cells.length == 4 || cells.length == 6)
                    && Arrays.equals(cells, Arrays.copyOf(HEADER, cells.length))) {
                width = cells.length;
                count--;
                continue;
            }
            LocalDate date;
            try {
                date = LocalDate.parse(cells[0], DATE);
            } catch (DateTimeParseException ex) {
                errors.add(prefix + "Date must be a valid DD/MM/YYYY");
                continue;
            }
            if (!period.includes(date)) {
                ignored.add(Ignored.from(i + 1, date, cells));
                continue;
            }
            if (width == 0 && (cells.length == 4 || cells.length == 6)) width = cells.length;
            if (cells.length != width || lines[i].contains("\r")) {
                errors.add(prefix + "Use the same four or six columns on every line");
                continue;
            }
            int before = errors.size();
            String number = null;
            BigDecimal hours = null;
            try {
                number = Ticket.normalizedNumber(cells[1]);
            } catch (IllegalArgumentException ex) {
                errors.add(prefix + "Work Item ID — " + ex.getMessage());
            }
            if (cells[2].isBlank()) errors.add(prefix + "Enter WI Description");
            String notes = width == 6 && !cells[5].isBlank() ? cells[5] : cells[2];
            if (notes.length() > 2000) errors.add(prefix + "Limit activity notes to 2,000 characters");
            try {
                if (!cells[3].matches("[0-9]{0,12}(?:\\.[0-9]+)?")) throw new IllegalArgumentException();
                hours = BookingTime.hours(seb.decimalSeconds(new BigDecimal(cells[3])));
            } catch (IllegalArgumentException ex) {
                errors.add(prefix + "Hours must be positive multiples of 0.50");
            }
            if (errors.size() == before) rows.add(new Row(i + 1, date, number, cells[2], hours, notes));
        }
        if (count == 0) return invalid("Paste at least one data row");
        return new SebSheet(List.copyOf(rows), List.copyOf(ignored), List.copyOf(errors));
    }

    // Excel quotes a cell containing a tab or newline. Never infer width from a split quoted cell.
    private static boolean decodeCells(String[] cells) {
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

    private static SebSheet invalid(String error) {
        return new SebSheet(List.of(), List.of(), List.of(error));
    }
}
