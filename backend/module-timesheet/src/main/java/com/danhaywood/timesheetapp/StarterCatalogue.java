package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.util.List;

public final class StarterCatalogue {
    private StarterCatalogue() {}

    private static final List<String> COLOURS = List.of(
            "#4772E8", "#009579", "#E18A19", "#9153D6", "#DA526C", "#64778C");

    public static void install(Projects projects) {
        if (!projects.clients().isEmpty() || !projects.owners().isEmpty()) return;
        projects.createOwner("Dan", new BigDecimal("0.25"));
        projects.createOwner("Seb", new BigDecimal("0.01"));
        projects.createOwner("Andi", new BigDecimal("0.01"));
        add(projects, "DSP", "TDA1", "TDA2");
        add(projects, "ECP", "BA-CM (maint)", "BA-CM (admin)", "BA-CP-EINVFR", "BA-CP-GRANim",
                "BA-CS (incidents)", "BA-M-ESTUIX", "DP-CM-PFMAIN", "DP-CP-UPGDT");
        add(projects, "HAL", "HAL admin", "Causeway");
        add(projects, "Home", "Domestic");
    }

    private static void add(Projects projects, String name, String... codes) {
        var client = projects.createClient(name, !name.equals("Home"),
                name.equals("DSP") ? Client.TicketPolicy.ITEMISED : Client.TicketPolicy.OPTIONAL);
        for (String code : codes) {
            projects.create(client, code, COLOURS.get(projects.listAll().size() % COLOURS.size()), null);
        }
    }
}
