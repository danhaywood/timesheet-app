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
import org.springframework.web.util.ContentCachingRequestWrapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.graphql.server.*;
import reactor.core.publisher.Mono;

/** Only the fixed documents cross the browser boundary. All inputs are variables. */
@Component
@Order(10)
public class EditorAccess extends OncePerRequestFilter implements WebGraphQlInterceptor {
    static final String OWNERS = "query Owners{simple{timesheet_WeeklyEditor{ownerChoices}}}";
    static final String SAVE = "mutation Save($input:String!){timesheet_WeeklyEditor__submit(command:$input)}";
    static final String TYPED_WEEK = """
            query TypedWeek($owner: String!, $monday: String!) {
              simple {
                timesheet_WeeklyEditor {
                  typedWeek(owner: $owner, monday: $monday) {
                    owner { id revision name active incrementSeconds wholeMinutes recordsTimes }
                    clients { clientCode revision name included ticketPolicy ticketPrefix }
                    projects {
                      projectCode revision clientCode name description aliases { value }
                      colour palettePosition active
                    }
                    tickets { ticketNumber revision clientCode summary description }
                    days {
                      date persisted revision
                      activities {
                        id revision origin projectCode startSecond durationSeconds notes ready
                        ticketNumbers { value }
                      }
                    }
                  }
                }
              }
            }
            """;
    static final String MY_WEEK = TYPED_WEEK
            .replace("TypedWeek($owner: String!, ", "MyWeek(")
            .replace("typedWeek(owner: $owner, ", "typedWeek: myWeek(");
    static final String CATALOGUE = """
            query MyCatalogue {
              simple {
                timesheet_WeeklyEditor {
                  myCatalogue {
                    datasetId restoreId ownerId scope complete writable
                    clients { clientCode generation revision name included ticketPolicy ticketPrefix }
                    projects { projectCode generation revision clientCode name description aliases { value } colour palettePosition active }
                    tickets { ticketNumber generation revision clientCode summary description }
                    deletions { kind key generation clientCode }
                  }
                }
              }
            }
            """;
    static final String MYACTIVITYSNAPSHOT = "query MyActivitySnapshot { simple { timesheet_WeeklyEditor { myActivitySnapshot } } }";
    static final String MYACTIVITYCHANGES = "query MyActivityChanges($cursor: String!) { simple { timesheet_WeeklyEditor { myActivityChanges(cursor: $cursor) } } }";
    static final String APPLYACTIVITYCHANGE = "mutation ApplyActivityChange($input: String!) { timesheet_WeeklyEditor__applyActivityChange(command: $input) }";
    static final String APPLY = """
            mutation ApplyCatalogueChange($input: String!) {
              timesheet_WeeklyEditor__applyCatalogueChange(command: $input)
            }
            """;
    private static final String MOBILE_DOCUMENT = compact(MY_WEEK);
    private static final String MOBILE = "X-Timesheet-Mobile";
    private static final String IDENTITY = "Tailscale-User-Login";
    private static final String TYPED_DOCUMENT = compact(TYPED_WEEK);
    static final String OPERATOR = EditorAccess.class.getName();
    private static final JsonMapper ENVELOPE = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    private final HttpServletRequest request;
    private final MobileAccess mobile;

    public EditorAccess(HttpServletRequest request, MobileAccess mobile) {
        this.request = request;
        this.mobile = mobile;
    }

    private static boolean single(HttpServletRequest req, String name, String value) {
        return Collections.list(req.getHeaders(name)).equals(java.util.List.of(value));
    }

    private static boolean loopback(HttpServletRequest req) {
        // ForwardedHeaderFilter can replace the peer with a forwarded address.
        ServletRequest peer = req;
        while (peer instanceof ServletRequestWrapper wrapper) peer = wrapper.getRequest();
        return "127.0.0.1".equals(peer.getRemoteAddr()) || "0:0:0:0:0:0:0:1".equals(peer.getRemoteAddr());
    }

    private void mobileRequest(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        res.setHeader("Cache-Control", "no-store");
        if (mobile.origin.isEmpty() || !loopback(req) || !"/graphql".equals(req.getRequestURI())
                || !"POST".equals(req.getMethod()) || req.getQueryString() != null
                || !single(req, MOBILE, "1") || req.getHeader("X-Timesheet") != null
                || req.getHeader("Origin") != null || req.getHeader("Cookie") != null
                || req.getHeader("Authorization") != null || req.getRequestedSessionId() != null
                || req.getContentType() == null
                || !"application/json".equalsIgnoreCase(req.getContentType().split(";", 2)[0].trim())) {
            res.setStatus(403);
            return;
        }
        var login = req.getHeader(IDENTITY);
        if (login == null || login.isBlank()) { res.setStatus(401); return; }
        if (!single(req, IDENTITY, login)) { res.setStatus(403); return; }
        // Spring GraphQL discards unknown envelope fields before the operation interceptor.
        var body = new ContentCachingRequestWrapper(req, 512001);
        req.setAttribute(MOBILE, body);
        chain.doFilter(body, res);
    }

    private boolean mobileEnvelope() {
        if (!(request.getAttribute(MOBILE) instanceof ContentCachingRequestWrapper body)) return false;
        var bytes = body.getContentAsByteArray();
        if (bytes.length > 512000) return false;
        try {
            var json = ENVELOPE.readTree(bytes);
            return (bytes.length <= 16384 || "ApplyActivityChange".equals(json.path("operationName").asString("")))
                    && json.isObject() && json.size() == 3 && json.has("operationName")
                    && json.path("variables").isObject() && json.has("query");
        } catch (tools.jackson.core.JacksonException invalid) {
            return false;
        }
    }

    // The SimpleRealm configured by this application has exactly one operator.
    private static boolean signedIn(HttpServletRequest req) {
        var session = req.getSession(false);
        if (session == null) return false;
        return Collections.list(session.getAttributeNames()).stream().map(session::getAttribute)
                .anyMatch(value -> value instanceof AuthenticatedWebSessionForCauseway wicket && wicket.isSignedIn());
    }

    @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if (req.getHeader(MOBILE) != null) {
            mobileRequest(req, res, chain);
            return;
        }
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

    private boolean allowed(HttpServletRequest req) {
        // Browser requests require a custom header and an exact same-origin POST.
        var origin = req.getHeader("Origin");
        String url = req.getRequestURL().toString();
        return "POST".equals(req.getMethod()) && "1".equals(req.getHeader("X-Timesheet"))
                && origin != null && single(req, "Origin", origin)
                && (mobile.origin.isEmpty() ? url.equals(origin + req.getRequestURI()) : mobile.origin.equals(origin));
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
            if (SAVE.equals(operation))
                return (graph.getOperationName() == null || "Save".equals(graph.getOperationName()))
                        && vars.size() == 1 && vars.get("input") instanceof String input && input.length() <= 250000;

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
        if (request.getHeader(MOBILE) != null) {
            try {
                if (!mobileEnvelope() || !graph.getExtensions().isEmpty() || graph.getDocument().length() > 4096)
                    return Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN));
                var operation = compact(graph.getDocument());
                var vars = graph.getVariables();
                boolean write = "ApplyCatalogueChange".equals(graph.getOperationName()) && compact(APPLY).equals(operation)
                        && vars.size() == 1 && vars.get("input") instanceof String input && !input.isBlank();
                boolean catalogue = "MyCatalogue".equals(graph.getOperationName()) && compact(CATALOGUE).equals(operation)
                        && vars.isEmpty();
                boolean week = "MyWeek".equals(graph.getOperationName()) && MOBILE_DOCUMENT.equals(operation)
                        && vars.size() == 1 && vars.get("monday") instanceof String date
                        && date.length() == 10 && LocalDate.parse(date).getDayOfWeek() == DayOfWeek.MONDAY;
                boolean snapshot = "MyActivitySnapshot".equals(graph.getOperationName())
                        && compact(MYACTIVITYSNAPSHOT).equals(operation) && vars.isEmpty();
                boolean changes = "MyActivityChanges".equals(graph.getOperationName())
                        && compact(MYACTIVITYCHANGES).equals(operation) && vars.size() == 1
                        && vars.get("cursor") instanceof String token && UUID.fromString(token).toString().equals(token);
                boolean activity = "ApplyActivityChange".equals(graph.getOperationName())
                        && compact(APPLYACTIVITYCHANGE).equals(operation) && vars.size() == 1
                        && vars.get("input") instanceof String data && !data.isBlank() && data.length() <= 250000;
                if (!week && !catalogue && !write && !snapshot && !changes && !activity)
                    return Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN));
                var grant = mobile.resolve(request.getHeader(IDENTITY));
                if (write && !grant.writable() || activity && !grant.activityWritable())
                    return Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN));
                graph.configureExecutionInput((original, builder) -> builder.graphQLContext(ctx ->
                        ctx.put(OPERATOR, UserMemento.ofNameAndRoleNames(grant.principal(), "mobile"))).build());
            } catch (graphql.parser.InvalidSyntaxException | SecurityException | IllegalArgumentException | DateTimeParseException invalid) {
                return Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN));
            }
            return chain.next(graph);
        }
        if (!signedIn(request) || !allowed(request)
                || !permittedOperation(graph))
            return Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN));
        graph.configureExecutionInput((original, builder) -> builder.graphQLContext(ctx ->
                ctx.put(OPERATOR, UserMemento.ofNameAndRoleNames("owner", "owner"))).build());
        return chain.next(graph);
    }
}
