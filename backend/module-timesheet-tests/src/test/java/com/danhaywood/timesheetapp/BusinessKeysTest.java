package com.danhaywood.timesheetapp;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class BusinessKeysTest {
    private static List<String[]> rows(String name) throws IOException {
        return Files.readAllLines(Path.of("../../contract/identity", name + ".tsv"))
                .stream().skip(1).map(line -> line.split("\t", -1)).toList();
    }

    @Test void starterAliases() throws IOException {
        var codes = new java.util.HashSet<String>();
        for (var row : rows("starters")) {
            assertThat(BusinessKeys.starterCode(row[1])).isEqualTo(row[2]);
            assertThat(codes.add(row[2])).isTrue();
        }
        assertThat(codes).hasSize(13);
    }

    @Test void conformance() throws IOException {
        var dsp = new Client("DSP", true, Client.TicketPolicy.ITEMISED);
        for (var row : rows("examples")) {
            String input = row[1];
            String actual;
            try {
                actual = switch (row[0]) {
                    case "code" -> BusinessKeys.code(input);
                    case "entry" -> dsp.enteredNumber(input);
                    case "list" -> {
                        String text = BusinessKeys.format(List.of(input.split("\\|", -1)));
                        assertThat(BusinessKeys.format(BusinessKeys.parse(text))).isEqualTo(text);
                        yield text;
                    }
                    case "owners" -> {
                        BusinessKeys.format(Arrays.stream(input.split("\\|"))
                                .map(s -> s.substring(s.indexOf(':') + 1)).toList());
                        yield "VALID";
                    }
                    default -> throw new AssertionError(row[0]);
                };
            } catch (IllegalArgumentException invalid) {
                actual = "INVALID";
            }
            assertThat(actual).as(input).isEqualTo(row[2]);
        }
        assertThat(BusinessKeys.parse("")).isEmpty();
        assertThatIllegalArgumentException().isThrownBy(() -> BusinessKeys.number("a".repeat(254) + "ß"));
    }
}
