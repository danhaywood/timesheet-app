package com.danhaywood.timesheetapp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Map;

import graphql.GraphQL;
import graphql.introspection.IntrospectionQuery;
import graphql.language.AstPrinter;
import graphql.parser.Parser;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.UnExecutableSchemaGenerator;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ApplicationPages {
    private final Environment environment;

    ApplicationPages(Environment environment) {
        this.environment = environment;
    }

    static boolean editorAvailable() {
        return new ClassPathResource("static/timesheet/index.html").exists();
    }

    private static String page(String name) throws IOException {
        return new ClassPathResource("pages/" + name + ".html").getContentAsString(StandardCharsets.UTF_8);
    }

    @GetMapping(value = {"/", "/index.html"}, produces = "text/html")
    String home() throws IOException {
        return page("index").replace("EDITOR_LINK", editorAvailable()
                ? "href=\"/timesheet/index.html\"" : "aria-disabled=\"true\"")
                .replace("EDITOR_DETAIL", editorAvailable()
                        ? "Record activities, adjust times and link tickets."
                        : "Build with -Peditor to include the weekly view.");
    }

    @GetMapping(value = {"/graphiql", "/graphiql/"}, produces = "text/html")
    String graphiql() throws IOException {
        var monday = environment.matchesProfiles("demo & !prod & !production")
                ? "2026-12-14" : LocalDate.now().with(DayOfWeek.MONDAY).toString();
        return page("graphiql").replace("START_MONDAY", monday)
                .replace("OWNERS_DOCUMENT", AstPrinter.printAst(Parser.parse(EditorAccess.OWNERS)))
                .replace("WEEK_DOCUMENT", AstPrinter.printAst(Parser.parse(EditorAccess.TYPED_WEEK)))
                .replace("SAVE_DOCUMENT", AstPrinter.printAst(Parser.parse(EditorAccess.SAVE)));
    }

    // GraphiQL documents the operations used by the current browser editor.
    // Never forward introspection requests to the generated Causeway schema.
    @GetMapping("/graphiql/schema")
    Map<String, Object> schema() {
        return Documentation.INTROSPECTION;
    }

    private static class Documentation {
        static final Map<String, Object> INTROSPECTION = GraphQL.newGraphQL(
                UnExecutableSchemaGenerator.makeUnExecutableSchema(new SchemaParser().parse("""
                    type Query { simple: Simple }
                    type Simple { timesheet_WeeklyEditor: WeeklyEditor }
                    type WeeklyEditor {
                      ownerChoices: String
                      typedWeek(owner: String!, monday: String!): Week
                    }
                    scalar Long
                    type Week { owner: Owner! clients: [Client] projects: [Project] tickets: [Ticket] days: [Day] }
                    type Owner { id: String! revision: Long! name: String! active: Boolean!
                      incrementSeconds: Long! wholeMinutes: Boolean! }
                    type Client { id: String! revision: Long! name: String! included: Boolean!
                      ticketPolicy: String! ticketPrefix: String }
                    type Project { id: String! revision: Long! clientId: String! name: String! description: String
                      aliases: [Alias] colour: String! palettePosition: Int! active: Boolean! }
                    type Alias { value: String! }
                    type Ticket { id: String! revision: Long! clientId: String! number: String!
                      summary: String description: String }
                    type Day { date: String! id: String revision: Long! activities: [Activity] }
                    type Activity { id: String! revision: Long! projectId: String! startSecond: Int
                      durationSeconds: Long! notes: String ready: Boolean! links: [Link] }
                    type Link { id: String! revision: Long! ticketId: String! allocatedSeconds: Long }
                    type Mutation {
                      "Run Save with the editor command as a JSON string. This writes to the current database."
                      timesheet_WeeklyEditor__submit(command: String!): String
                    }
                    """))).build().execute(IntrospectionQuery.INTROSPECTION_QUERY).toSpecification();
    }
}
