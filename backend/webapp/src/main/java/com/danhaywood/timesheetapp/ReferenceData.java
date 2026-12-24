package com.danhaywood.timesheetapp;

import java.time.YearMonth;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

import com.danhaywood.timesheetapp.fixture.ClientPersona;
import com.danhaywood.timesheetapp.fixture.OwnerPersona;

class ReferenceData implements ApplicationRunner {
    @PersistenceContext EntityManager em;
    private final InteractionService interactions;
    private final Projects projects;
    private final InvoicingPeriods periods;

    ReferenceData(InteractionService interactions, Projects projects, InvoicingPeriods periods) {
        this.interactions = interactions;
        this.projects = projects;
        this.periods = periods;
    }

    @Override public void run(ApplicationArguments args) {
        interactions.runAnonymous(this::initialize);
    }

    private void initialize() {
        if (!em.createNativeQuery("SELECT 1 FROM startup_fixture WHERE name = 'reference-v1'")
                .getResultList().isEmpty()) return;
        // A competing transaction waits here until the winner commits or rolls back.
        if (em.createNativeQuery("INSERT INTO startup_fixture VALUES ('reference-v1') ON CONFLICT DO NOTHING")
                .executeUpdate() == 0) return;
        if (!em.createNativeQuery("""
                SELECT 1 FROM timesheetowner UNION ALL SELECT 1 FROM client
                UNION ALL SELECT 1 FROM project UNION ALL SELECT 1 FROM retired_project_codes
                UNION ALL SELECT 1 FROM invoicingperiod UNION ALL SELECT 1 FROM ticket
                UNION ALL SELECT 1 FROM workingday UNION ALL SELECT 1 FROM activity
                UNION ALL SELECT 1 FROM editorreceipt LIMIT 1
                """).getResultList().isEmpty()) {
            throw new IllegalStateException("Unmarked business data requires inspection");
        }
        OwnerPersona.DAN.create(projects).assignTailscaleLogin("dan@haywood-associates.co.uk");
        OwnerPersona.SEB.create(projects);
        OwnerPersona.ANDI.create(projects);
        for (var persona : ClientPersona.values()) {
            var client = persona.create(projects);
            if (persona == ClientPersona.DSP || persona == ClientPersona.ECP) {
                for (int i = 0; i < 7; i++) periods.createMonth(client, YearMonth.of(2026, 12).plusMonths(i));
            }
        }
    }
}
