package com.danhaywood.timesheetapp;

import java.util.List;
import java.util.UUID;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

record CatalogueCommand(String operation, String datasetId, String restoreId, String ownerId,
                        Kind kind, String key, Action action, String generation, Long revision,
                        Parent parent, JsonNode values) {
    enum Kind { CLIENT, PROJECT, TICKET }
    enum Action { CREATE, UPDATE, DELETE }
    record Parent(String clientCode, String generation, long revision) {}
    record ClientValues(String name, boolean included, Client.TicketPolicy ticketPolicy, String ticketPrefix) {}
    record ProjectValues(String name, String description, List<String> aliases, String colour,
                         int palettePosition, boolean active) {}
    record TicketValues(String summary, String description) {}

    private static final JsonMapper STRICT = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

    static void require(boolean condition) {
        if (!condition) throw new IllegalArgumentException("Invalid catalogue command");
    }

    private static void uuid(String value) {
        require(value != null && UUID.fromString(value).toString().equals(value));
    }

    // Round-trip the complete shape to reject scalar coercion, missing nulls and implicit defaults.
    private static <T> T exact(JsonNode node, Class<T> type) {
        T value = STRICT.treeToValue(node, type);
        require(value != null && STRICT.readTree(STRICT.writeValueAsString(value)).equals(node));
        return value;
    }

    static CatalogueCommand decode(String input) {
        var c = exact(STRICT.readTree(input), CatalogueCommand.class);
        uuid(c.operation);
        uuid(c.datasetId);
        uuid(c.restoreId);
        uuid(c.ownerId);
        require(c.kind != null && c.action != null && c.key != null && !c.key.isBlank());
        if (c.generation != null) uuid(c.generation);
        if (c.action == Action.CREATE) require(c.revision == null);
        else require(c.generation != null && c.revision != null && c.revision >= 0);
        require((c.kind == Kind.CLIENT) == (c.parent == null));
        if (c.parent != null) {
            uuid(c.parent.generation);
            require(c.parent.revision >= 0 && c.parent.clientCode != null && !c.parent.clientCode.isBlank());
        }
        if (c.action == Action.DELETE) require(c.values == null || c.values.isNull());
        else {
            require(c.values != null && c.values.isObject());
            switch (c.kind) {
                case CLIENT -> {
                    var v = exact(c.values, ClientValues.class);
                    require(v.name != null && v.ticketPolicy != null);
                }
                case PROJECT -> {
                    var v = exact(c.values, ProjectValues.class);
                    require(v.name != null && v.colour != null && v.aliases != null
                            && v.aliases.stream().allMatch(a -> a != null && !a.contains(",") && !a.isBlank()));
                }
                case TICKET -> exact(c.values, TicketValues.class);
            }
        }
        return c;
    }
}
