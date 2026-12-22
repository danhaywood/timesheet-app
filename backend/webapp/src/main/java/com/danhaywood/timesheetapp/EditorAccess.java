package com.danhaywood.timesheetapp;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.apache.causeway.applib.services.user.UserMemento;
import org.apache.causeway.viewer.wicket.viewer.integration.AuthenticatedWebSessionForCauseway;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.graphql.server.*;
import reactor.core.publisher.Mono;

/** Only the fixed documents cross the browser boundary. All inputs are variables. */
@Component
@Order(10)
public class EditorAccess extends OncePerRequestFilter implements WebGraphQlInterceptor {
    static final String OWNERS = "query Owners{simple{timesheet_WeeklyEditor{ownerChoices}}}";
    static final String WEEK = "query Week($input:String!){simple{timesheet_WeeklyEditor{week(request:$input)}}}";
    static final String SAVE = "mutation Save($input:String!){timesheet_WeeklyEditor__submit(command:$input)}";
    static final String TYPED_WEEK = """
            query TypedWeek($owner: String!, $monday: String!) {
              simple {
                timesheet_WeeklyEditor {
                  typedWeek(owner: $owner, monday: $monday) {
                    owner { id revision name active incrementSeconds wholeMinutes }
                    clients { id revision name included ticketPolicy ticketPrefix }
                    projects {
                      id revision clientId name description aliases { value }
                      colour palettePosition active
                    }
                    tickets { id revision clientId number summary description }
                    days {
                      date id revision
                      activities {
                        id revision projectId startSecond durationSeconds notes ready
                        links { id revision ticketId allocatedSeconds }
                      }
                    }
                  }
                }
              }
            }
            """;
    private static final String TYPED_DOCUMENT = compact(TYPED_WEEK);
    static final String OPERATOR = EditorAccess.class.getName();
    private final HttpServletRequest request;

    public EditorAccess(HttpServletRequest request) { this.request = request; }

    // The SimpleRealm configured by this application has exactly one operator.
    private static boolean signedIn(HttpServletRequest req) {
        var session = req.getSession(false);
        if (session == null) return false;
        return Collections.list(session.getAttributeNames()).stream().map(session::getAttribute)
                .anyMatch(value -> value instanceof AuthenticatedWebSessionForCauseway wicket && wicket.isSignedIn());
    }

    @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getServletPath();
        // The Wicket sign-in form can save a remember-me cookie even with its checkbox hidden.
        if (path.startsWith("/wicket")) {
            chain.doFilter(new HttpServletRequestWrapper(req) {
                @Override public Cookie[] getCookies() {
                    var cookies = super.getCookies();
                    return cookies == null ? null : java.util.Arrays.stream(cookies)
                            .filter(c -> !c.getName().equals("causewayWicketRememberMe")).toArray(Cookie[]::new);
                }
            }, new HttpServletResponseWrapper(res) {
                @Override public void addCookie(Cookie cookie) {
                    if (!cookie.getName().equals("causewayWicketRememberMe")) super.addCookie(cookie);
                }
            });
            return;
        }
        if (path.startsWith("/timesheet") || path.startsWith("/graphql") || path.startsWith("/graphiql")) {
            res.setHeader("Cache-Control", "no-store");
            res.setHeader("X-Frame-Options", "DENY");
            if (!signedIn(req)) {
                if (path.equals("/timesheet/") || path.equals("/timesheet/index.html")
                        || path.equals("/graphiql") || path.equals("/graphiql/")) res.sendRedirect("/wicket/");
                else res.sendError(401);
                return;
            }
            if (path.equals("/timesheet/")) {
                res.sendRedirect("/timesheet/index.html");
                return;
            }
            if (path.equals("/timesheet/logout")) {
                if (!allowed(req)) { res.sendError(403); return; }
                var remembered = new Cookie("causewayWicketRememberMe", "");
                remembered.setMaxAge(0);
                remembered.setPath("/wicket/");
                remembered.setHttpOnly(true);
                remembered.setSecure(req.isSecure());
                res.addCookie(remembered);
                req.getSession(false).invalidate();
                res.setStatus(204);
                return;
            }
        }
        chain.doFilter(req, res);
    }

    private static boolean allowed(HttpServletRequest req) {
        // Browser requests require a custom header and an exact same-origin POST.
        var origin = req.getHeader("Origin");
        String url = req.getRequestURL().toString();
        return "POST".equals(req.getMethod()) && "1".equals(req.getHeader("X-Timesheet"))
                && origin != null && url.equals(origin + req.getRequestURI());
    }

    // Allow comments and formatting from GraphiQL without accepting other selections or actions.
    private static String compact(String document) {
        return graphql.language.AstPrinter.printAstCompact(graphql.parser.Parser.parse(document));
    }

    boolean permittedOperation(WebGraphQlRequest graph) {
        var document = graph.getDocument();
        if (document.length() > 4096) return false;
        var vars = graph.getVariables();
        try {
            var operation = compact(document);
            if (OWNERS.equals(operation))
                return vars.isEmpty() && (graph.getOperationName() == null || "Owners".equals(graph.getOperationName()));
            if (WEEK.equals(operation) || SAVE.equals(operation))
                return vars.get("input") instanceof String input && input.length() <= 250000;

            if (!TYPED_DOCUMENT.equals(operation)
                    || graph.getOperationName() != null && !"TypedWeek".equals(graph.getOperationName())
                    || !vars.keySet().equals(Set.of("owner", "monday"))
                    || !(vars.get("owner") instanceof String owner) || owner.length() != 36
                    || !(vars.get("monday") instanceof String monday) || monday.length() != 10)
                return false;
            return UUID.fromString(owner).toString().equals(owner)
                    && LocalDate.parse(monday).getDayOfWeek() == DayOfWeek.MONDAY;
        } catch (graphql.parser.InvalidSyntaxException | IllegalArgumentException | DateTimeParseException invalid) {
            return false;
        }
    }

    @Override public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest graph, Chain chain) {
        if (!signedIn(request) || !allowed(request)
                || !permittedOperation(graph))
            return Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN));
        graph.configureExecutionInput((original, builder) -> builder.graphQLContext(ctx ->
                ctx.put(OPERATOR, UserMemento.ofNameAndRoleNames("owner", "owner"))).build());
        return chain.next(graph);
    }
}
