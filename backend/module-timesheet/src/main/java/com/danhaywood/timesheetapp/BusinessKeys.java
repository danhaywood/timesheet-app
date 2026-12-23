package com.danhaywood.timesheetapp;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

final class BusinessKeys {
    private BusinessKeys() {}

    static String code(String input) {
        return RecordBase.name(RecordBase.required(input).toUpperCase(Locale.ROOT));
    }

    static String starterCode(String name) {
        return switch (code(name)) {
            case "BA-CM (MAINT)" -> "BA-CM (MNT)";
            case "BA-CM (ADMIN)" -> "BA_CM (ADM)";
            default -> code(name);
        };
    }

    static String number(String input) {
        String number = Ticket.normalizedNumber(input);
        if (number.contains(",")) throw new IllegalArgumentException("Ticket numbers cannot contain commas");
        return number;
    }

    static String format(List<String> numbers) {
        var seen = new LinkedHashSet<String>();
        for (String input : numbers) {
            String key = number(input);
            if (!seen.add(key)) throw new IllegalArgumentException("Duplicate ticket " + key);
        }
        return String.join(",", seen);
    }

    static List<String> parse(String stored) {
        if (stored.isEmpty()) return List.of();
        var numbers = List.of(stored.split(",", -1));
        if (!format(numbers).equals(stored)) throw new IllegalArgumentException("Invalid stored membership");
        return numbers;
    }
}
