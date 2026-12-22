package com.danhaywood.timesheetapp;

import java.io.IOException;
import java.util.Collections;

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

/** Only the two fixed documents cross the browser boundary. All inputs are variables. */
@Component
@Order(10)
public class EditorAccess extends OncePerRequestFilter implements WebGraphQlInterceptor {
    static final String WEEK = "query Week($input:String!){simple{timesheet_WeeklyEditor{week(request:$input)}}}";
    static final String SAVE = "mutation Save($input:String!){timesheet_WeeklyEditor__submit(command:$input)}";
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
    private static boolean supported(String document) {
        if (WEEK.equals(document) || SAVE.equals(document)) return true;
        if (document.length() > 4096) return false;
        try {
            var compact = graphql.language.AstPrinter.printAstCompact(graphql.parser.Parser.parse(document));
            return WEEK.equals(compact) || SAVE.equals(compact);
        } catch (graphql.parser.InvalidSyntaxException invalid) {
            return false;
        }
    }

    boolean permittedOperation(WebGraphQlRequest graph) {
        return supported(graph.getDocument())
                && graph.getVariables().get("input") instanceof String input && input.length() <= 250000;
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
