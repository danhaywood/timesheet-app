package com.danhaywood.timesheetapp.fixture;

import java.util.List;

import jakarta.inject.Inject;
import org.apache.causeway.applib.services.registry.ServiceRegistry;
import org.apache.causeway.testing.fixtures.applib.personas.BuilderScriptWithResult;
import org.apache.causeway.testing.fixtures.applib.personas.Persona;

import com.danhaywood.timesheetapp.Client;
import com.danhaywood.timesheetapp.Projects;

import static com.danhaywood.timesheetapp.Client.TicketPolicy.*;

public enum ClientPersona implements Persona<Client, ClientPersona.Builder> {
    DSP("DSP", true, ITEMISED, "TDA1", "TDA2"),
    ECP("ECP", true, OPTIONAL, "BA-CM (MAINT)", "BA-CM (ADMIN)", "BA-CP-EINVFR", "BA-CP-GRANIM",
            "BA-CS (INCIDENTS)", "BA-M-ESTUIX", "DP-CM-PFMAIN", "DP-CP-UPGDT"),
    HAL("HAL", true, OPTIONAL, "HAL ADMIN", "CAUSEWAY"),
    HOME("Home", false, OPTIONAL, "DOMESTIC");

    private final String name;
    private final boolean included;
    private final Client.TicketPolicy policy;
    private final String[] codes;

    ClientPersona(String name, boolean included, Client.TicketPolicy policy, String... codes) {
        this.name = name;
        this.included = included;
        this.policy = policy;
        this.codes = codes;
    }

    @Override public Builder builder() { return new Builder(this); }

    @Override public Client findUsing(ServiceRegistry services) {
        return services.lookupService(Projects.class).orElseThrow().clients().stream()
                .filter(client -> client.getName().equals(name)).findFirst().orElseThrow();
    }

    public Client create(Projects projects) {
        var client = projects.createClient(name, included, policy);
        int index = projects.listAll().size();
        for (String code : codes) {
            projects.create(client, code, Builder.COLOURS.get(index++ % Builder.COLOURS.size()), null);
        }
        return client;
    }

    public static class Builder extends BuilderScriptWithResult<Client> {
        private static final List<String> COLOURS = List.of(
                "#4772E8", "#009579", "#E18A19", "#9153D6", "#DA526C", "#64778C");
        @Inject Projects projects;
        private final ClientPersona persona;

        Builder(ClientPersona persona) { this.persona = persona; }

        @Override protected Client buildResult(ExecutionContext ec) {
            return persona.create(projects);
        }
    }
}
