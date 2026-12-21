package com.danhaywood.timesheetapp;

import java.time.*;
import java.util.*;

import static com.danhaywood.timesheetapp.SpreadsheetCells.*;

/** Excel's displayed values. Keep original endpoints alongside the proposed bookings. */
record AndiSheet(List<Row> rows, List<Ignored> ignored, List<String> warnings, List<String> errors) {
    record Ignored(int line, LocalDate date) {}

    record Row(int line, LocalDate date, LocalTime start, LocalTime originalEnd, LocalTime end,
               int supplied, String notes) {
        int elapsed() { return BookingTime.interval(start, originalEnd) / 60; }
        int minutes() { return BookingTime.interval(start, end) / 60; }
        int endSecond() { return start.toSecondOfDay() + minutes() * 60; }
        Row endingAt(LocalTime adjusted) {
            return new Row(line, date, start, originalEnd, adjusted, supplied, notes);
        }
    }

    static String total(int minutes) {
        return minutes + " min (" + BookingTime.hours(minutes * 60L) + " h)";
    }

    static String totals(List<Row> rows) {
        int supplied = rows.stream().mapToInt(Row::supplied).sum();
        int elapsed = rows.stream().mapToInt(Row::elapsed).sum();
        int adjusted = rows.stream().mapToInt(Row::minutes).sum();
        return "Supplied " + total(supplied) + " · elapsed " + total(elapsed)
                + " · trimmed " + (elapsed - adjusted) + " min · adjusted " + total(adjusted);
    }

    static AndiSheet parse(String text, InvoicingPeriod.Scope period) {
        if (text.length() > MAX_CHARS) return invalid("Paste at most 100,000 characters");
        var rows = new ArrayList<Row>();
        var ignored = new ArrayList<Ignored>();
        var errors = new ArrayList<String>();
        var warnings = new ArrayList<String>();
        var lines = text.split("\\r?\\n");
        int width = 0;
        int count = 0;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].isBlank()) continue;
            String prefix = "Line " + (i + 1) + " — ";
            // Keep empty cells through Activity (P) and discard the entire remaining suffix.
            var cells = lines[i].split("\\t", 17);
            if (cells.length > 16) cells = Arrays.copyOf(cells, 16);
            if (++count > MAX_ROWS) return invalid("Paste at most 500 rows, splitting between dates");
            if (lines[i].contains("\r") || !decodeCells(cells)) {
                errors.add(prefix + "Remove embedded tabs, line breaks or unmatched quotes");
                continue;
            }
            if (count == 1 && width == 0 && isHeader(cells)) {
                width = cells.length;
                count--;
                continue;
            }
            LocalDate date;
            try {
                date = LocalDate.parse(cells[0]);
            } catch (DateTimeException ex) {
                errors.add(prefix + "Use a valid YYYY-MM-DD date");
                continue;
            }
            if (!period.includes(date)) {
                ignored.add(new Ignored(i + 1, date));
                continue;
            }
            if (width == 0 && (cells.length == 4 || cells.length == 16)) width = cells.length;
            if (cells.length != width) {
                errors.add(prefix + "Use the same Excel columns A–P or A–D on every line");
                continue;
            }
            try {
                var start = clock(cells[1], "From");
                var end = clock(cells[2], "To");
                int elapsed = BookingTime.interval(start, end) / 60;
                if (!cells[3].matches("[0-9]{2}:[0-5][0-9]"))
                    throw new IllegalArgumentException("Use HH:mm for Duration");
                int supplied = Integer.parseInt(cells[3].substring(0, 2)) * 60 + Integer.parseInt(cells[3].substring(3));
                String notes = width == 16 && !cells[15].isBlank() ? cells[15] : null;
                if (notes != null && notes.length() > 2000)
                    throw new IllegalArgumentException("Limit Activity to 2,000 characters");
                if (supplied != elapsed)
                    warnings.add(prefix + "supplied " + cells[3] + ", using elapsed %02d:%02d (%d min)"
                            .formatted(elapsed / 60, elapsed % 60, elapsed));
                rows.add(new Row(i + 1, date, start, end, end, supplied, notes));
            } catch (IllegalArgumentException invalid) {
                errors.add(prefix + invalid.getMessage());
            }
        }
        if (count == 0) return invalid("Paste at least one data row");
        rows.sort(Comparator.comparing(Row::date).thenComparing(Row::start));
        for (int i = 1; i < rows.size(); i++) {
            var earlier = rows.get(i - 1);
            var later = rows.get(i);
            if (!earlier.date.equals(later.date)) continue;
            int overlap = earlier.endSecond() - later.start.toSecondOfDay();
            if (overlap <= 0) continue;
            String pair = "Lines " + earlier.line + " and " + later.line + " · " + earlier.date;
            if (overlap == 60 && earlier.start.isBefore(later.start) && earlier.endSecond() < later.endSecond()) {
                rows.set(i - 1, earlier.endingAt(later.start));
                warnings.add(pair + " — trimmed 1 min from line " + earlier.line + ", end "
                        + earlier.end + " → " + later.start);
            } else {
                errors.add(pair + " — overlapping or duplicate intervals");
            }
        }
        return new AndiSheet(List.copyOf(rows), List.copyOf(ignored), List.copyOf(warnings), List.copyOf(errors));
    }

    private static boolean isHeader(String[] cells) {
        return (cells.length == 4 || cells.length == 16 && cells[15].equals("Activity"))
                && cells[0].equals("Date") && cells[1].equals("From")
                && cells[2].equals("To") && cells[3].equals("Duration");
    }

    private static LocalTime clock(String value, String column) {
        if (!value.matches("([01][0-9]|2[0-3]):[0-5][0-9]"))
            throw new IllegalArgumentException("Use HH:mm for " + column);
        return LocalTime.parse(value);
    }

    private static AndiSheet invalid(String error) {
        return new AndiSheet(List.of(), List.of(), List.of(), List.of(error));
    }
}
