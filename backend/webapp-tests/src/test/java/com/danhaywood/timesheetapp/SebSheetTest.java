package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class SebSheetTest {
    private static final String HEADER = "Date\tWork Item ID\tWI Description\tHours";
    private static final String ROW = "07/12/2026\t 001abc \tTitle\t1.5";

    private SebSheet parse(String text) {
        return SebSheet.parse(text, new TimesheetOwner("Seb", new BigDecimal("0.50")));
    }

    @Test void keepsOccurrencesAndLineNumbers() {
        var sheet = parse(HEADER + "\r\n\r\n" + ROW + "\r\n" + ROW);
        assertThat(sheet.errors()).isEmpty();
        assertThat(sheet.rows()).extracting(SebSheet.Row::line).containsExactly(3, 4);
        var row = sheet.rows().getFirst();
        assertThat(row.date()).isEqualTo("2026-12-07");
        assertThat(row.number()).isEqualTo("001ABC");
        assertThat(row.notes()).isEqualTo("Title");
        assertThat(row.hours()).isEqualByComparingTo("1.50");
    }

    @Test void ignoresDaysAndSeparatesSummaryFromNotes() {
        var sheet = parse(HEADER + "\tDays\tDescription\n" + ROW + "\t0.19\tPlanning\n" + ROW + "\t0.19\t");
        assertThat(sheet.errors()).isEmpty();
        assertThat(sheet.rows()).extracting(SebSheet.Row::notes).containsExactly("Planning", "Title");
        assertThat(sheet.rows()).extracting(SebSheet.Row::summary).containsOnly("Title");
    }

    @Test void collectsErrorsAndRejectsOversizePastes() {
        var sheet = parse(ROW + "\n31/02/2026\t\t\t1.25\n" + ROW + "\t0.19\tNotes\ninvalid");
        assertThat(sheet.errors()).hasSize(6);
        assertThat(sheet.errors().getLast()).startsWith("Line 4");
        for (String input : new String[]{"", HEADER, ROW.repeat(5000), (ROW + "\n").repeat(501),
                ROW + "1", ROW.replace("1.5", "0"), ROW.replace("1.5", "1e1"), ROW.replace("1.5", "-1")})
            assertThat(parse(input).errors()).isNotEmpty();
    }

    @Test void rejectsExcelCellsThatWouldMoveTheHoursColumn() {
        for (var title : new String[]{"\"Title\t1\tend\"", "\"Title\nend\"", "\"Title\t1\tend\"\""}) {
            var sheet = parse("07/12/2026\t001\t" + title + "\t6");
            assertThat(sheet.errors()).isNotEmpty();
            assertThat(sheet.rows()).isEmpty();
        }
        assertThat(parse(ROW.replace("Title", "\"A \"\"quote\"\"\"")).rows().getFirst().notes())
                .isEqualTo("A \"quote\"");
    }
}
