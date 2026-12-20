package com.danhaywood.timesheetapp;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class CatalogueTest {
    @Test void normalizePastedWhitespaceBeforeCheckingUniqueness() {
        assertThat(RecordBase.key("\u00a0DSP\u00a0")).isEqualTo("dsp");
        assertThat(RecordBase.key("BA-CM\u00a0  (maint)")).isEqualTo("ba-cm (maint)");
        assertThatIllegalArgumentException().isThrownBy(() -> RecordBase.name("\u00a0"));
    }

    @Test void rejectAliasesThatExpandBeyondStorageBeforeChangingProject() {
        var client = new Client("DSP", true, Client.TicketPolicy.ITEMISED);
        var project = new Project(client, "TDA1", "#123456", "Original", 0);
        var aliases = java.util.stream.IntStream.range(0, 10).mapToObj(i -> "a".repeat(98) + i)
                .collect(java.util.stream.Collectors.joining(","));
        assertThat(aliases).hasSize(999);
        assertThatIllegalArgumentException().isThrownBy(() -> project.edit("Changed", "#222222", aliases));
        assertThat(project.getAliases()).isEqualTo("Original");
        assertThat(project.getColour()).isEqualTo("#123456");
    }

    @Test void projectRetainsClientAndIdentityAcrossEveryEdit() {
        var client = new Client(" DSP ", true, Client.TicketPolicy.ITEMISED);
        var project = new Project(client, "TDA1", "#123456", null, 2);
        String id = project.getUuid();
        project.toggleActive().edit(" TDA   one ", "#abcdef", "Alpha, First");
        assertThat(project.isActive()).isFalse();
        assertThat(project.getName()).isEqualTo("TDA one");
        assertThat(project.getClient()).isSameAs(client);
        project.toggleActive();
        assertThat(project.getUuid()).isEqualTo(id);
        assertThat(project.getPalettePosition()).isEqualTo(2);
        assertThat(project.getClient()).isSameAs(client);
        assertThatIllegalArgumentException().isThrownBy(() -> project.edit("X", "#123456", "a, A"));
        assertThat(project.getName()).isEqualTo("TDA one");
        assertThat(Project.class.getMethods()).noneMatch(m -> m.getName().equals("setClient"));
    }

    @Test void ticketNumberIsTextAndClientScoped() {
        var dsp = new Client("DSP", true, Client.TicketPolicy.ITEMISED);
        var ecp = new Client("ECP", true, Client.TicketPolicy.OPTIONAL);
        var a = new Ticket(dsp, "WI#000123");
        var b = new Ticket(ecp, "WI#000123");
        assertThat(a.getNumber()).isEqualTo("WI#000123");
        assertThat(a.getUuid()).isNotEqualTo(b.getUuid());
    }
}
