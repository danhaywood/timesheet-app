package com.danhaywood.timesheetapp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AndiSheetTest {
    private static final String HEADER = "Date\tFrom\tTo\tDuration";
    private static final String ROW = "2026-04-01\t07:30\t10:00\t02:30";

    // Displayed cells from ahuber-apr2026.xlsx, Sheet1 A1:P58, excluding the subtotal.
    static String april() throws IOException {
        try (var file = AndiSheetTest.class.getResourceAsStream("/andi-april.tsv")) {
            return new String(file.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private AndiSheet parse(String text) {
        return AndiSheet.parse(text, new InvoicingPeriod.Scope("id", 1L, "ecp", "April",
                LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30)));
    }

    @Test void reconcilesApril() throws IOException {
        var sheet = parse(april());
        assertThat(sheet.errors()).isEmpty();
        assertThat(sheet.rows()).hasSize(57);
        assertThat(sheet.rows().stream().map(AndiSheet.Row::date).distinct()).hasSize(23);
        assertThat(sheet.rows().stream().map(AndiSheet.Row::notes).distinct()).hasSize(7).doesNotContainNull();
        assertThat(sheet.warnings()).hasSize(2);
        assertThat(sheet.warnings().getFirst()).contains("54 and 53", "09:58 → 09:57");
        assertThat(sheet.warnings().getLast()).contains("47 and 46", "10:00 → 09:59");
        assertThat(sheet.rows()).filteredOn(r -> r.elapsed() != r.minutes())
                .extracting(AndiSheet.Row::minutes).containsExactly(219, 149);
        assertThat(AndiSheet.totals(sheet.rows())).contains("5827 min (97.12 h)", "trimmed 2 min", "5825 min (97.08 h)");
        var last = sheet.rows().stream().filter(r -> r.date().getDayOfMonth() >= 28).toList();
        assertThat(AndiSheet.totals(last)).contains("593 min (9.88 h)");
        assertThat(AndiSheet.totals(last.subList(0, 4))).contains("249 min (4.15 h)");
        assertThat(AndiSheet.totals(last.subList(4, 6))).contains("344 min (5.73 h)");
        assertThat(last.get(4).notes()).isEqualTo("CAUSEWAY-3996/3997 Layout Patching");
        assertThat(last.get(5).notes()).isEqualTo("ESPCWY-43 Command Replay Tooling");
    }

    @Test void filtersBeforeCheckingTimes() {
        var sheet = parse(HEADER + "\r\n\r\n2026-03-31\tbad\n" + ROW
                + "\n2026-04-30\t23:59\t00:00\t00:01\n2026-05-01\tbad");
        assertThat(sheet.errors()).isEmpty();
        assertThat(sheet.ignored()).extracting(AndiSheet.Ignored::line).containsExactly(3, 6);
        assertThat(sheet.rows()).extracting(AndiSheet.Row::minutes).containsExactly(150, 1);
        assertThat(parse("2026-03-31").rows()).isEmpty();
        assertThat(parse("\t01:00\t02:00\t01:00\n2026-04-31").errors()).hasSize(2);
    }

    @Test void preservesColumnsAndLimits() {
        String wide = ROW + "\t".repeat(11) + "ignore\t";
        assertThat(parse(wide + "  ID-1   text ").rows().getFirst().notes()).isEqualTo("ID-1   text");
        for (var text : new String[]{wide, ROW}) assertThat(parse(text).rows().getFirst().notes()).isNull();
        for (var text : new String[]{"", HEADER, wide + "x".repeat(2001), wide + "\"bad\n" + ROW,
                ROW + "\t", (ROW + "\n").repeat(501), "x".repeat(100001)})
            assertThat(parse(text).errors()).isNotEmpty();
    }

    @Test void ignoresColumnsAfterActivityWithOrWithoutAHeader() throws IOException {
        var original = april();
        var wider = original.replace("\n", "\tignored\t\textra\n");
        assertThat(parse(wider)).isEqualTo(parse(original));
        var blankActivity = ROW + "\t".repeat(12);
        assertThat(parse(blankActivity + "\tkeep out of notes")).isEqualTo(parse(blankActivity));
        assertThat(parse(blankActivity + "Work\t\t")).isEqualTo(parse(blankActivity + "Work"));
    }

    @Test void comparesDurationBeforeAdjusting() {
        var sheet = parse("2026-04-01\t09:59\t10:29\t00:30\n\n" + ROW.replace("02:30", "02:29"));
        assertThat(sheet.errors()).isEmpty();
        assertThat(sheet.warnings().getFirst()).contains("Line 3", "02:29", "02:30", "150 min");
        assertThat(sheet.warnings().getLast()).contains("3 and 1", "10:00 → 09:59");
        assertThat(sheet.rows().getFirst().minutes()).isEqualTo(149);
        assertThat(parse("2026-04-01\t10:00\t10:26\t00:26\n" + ROW).warnings()).isEmpty();
    }

    @Test void rejectsBadClocksAndUnsafeOverlaps() {
        for (String times : new String[]{"07:30\t10:00", "07:30\t10:01", "09:59\t10:00", "09:58\t10:01",
                "23:30\t01:00", "08:30\t08:30", "01:00\t", "01:00:01\t02:00", "01:60\t02:00"})
            assertThat(parse(ROW + "\n2026-04-01\t" + times + "\t00:01").errors()).as(times).isNotEmpty();
        assertThat(parse(ROW.replace("02:30", "00:60")).errors()).isNotEmpty();
    }
}
