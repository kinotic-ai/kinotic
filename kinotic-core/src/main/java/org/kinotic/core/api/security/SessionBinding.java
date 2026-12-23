package org.kinotic.core.api.security;

import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.net.HostAndPort;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.Session;
import io.vertx.ext.web.handler.SessionHandler;
import org.kinotic.core.api.exceptions.AuthenticationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Binds each login in a browser session to the page that made it. One session cookie holds a login per
 * page origin, so a request is authenticated only by the login its own page made, and a session presented
 * on a host other than the one its logins were established on is destroyed.
 *
 * <p>The calling page is the request's {@code Origin}, or for a same-origin request, which carries no
 * {@code Origin}, the origin of its {@code Referer}. A request that names no page, as a client outside a
 * browser sends, has its own login slot.
 *
 * <p>{@link #handler(SessionHandler, String, SecurityService)} resolves the binding for each request and must be
 * mounted directly behind {@code sessionHandler} on every route that reads or writes a login; the other methods read
 * what it resolved.
 */
public final class SessionBinding {
    private static final Logger log = LoggerFactory.getLogger(SessionBinding.class);

    private static final String LOGIN_KEY_PREFIX = ConnectedInfo.class.getName() + "@";
    private static final String ORIGIN_KEY = SessionBinding.class.getName() + ".origin";
    private static final String PRESENTED_KEY = SessionBinding.class.getName() + ".presented";
    private static final String LOGIN_KEY = SessionBinding.class.getName() + ".login";
    private static final String SESSION_HANDLER_KEY = SessionBinding.class.getName() + ".sessionHandler";
    // The time of the latest activity a realtime connection recorded in the session, and the lastAccessed that
    // recording wrote, which tells it apart from a request: a request writes a later lastAccessed
    private static final String LAST_ACTIVITY_AT_KEY = SessionBinding.class.getName() + ".lastActivityAt";
    private static final String ACTIVITY_RECORDED_AT_KEY = SessionBinding.class.getName() + ".activityRecordedAt";

    private SessionBinding() {}

    /**
     * The handler that resolves each request's binding, for routes whose {@code sessionHandler} issues
     * {@code sessionCookieName}. It fails the request with {@code 401} and destroys the session when the
     * session holds a login established on another host; the session is gone from the store before the
     * response is sent. The calling page's login is re-established with
     * {@link SecurityService#reauthenticate} on every request, so every reader of it sees the participant its
     * identity acts as at the time of the request: a login whose identity may no longer act ends, and the request
     * proceeds as one from a page with no login. A security service that cannot answer fails the request with
     * {@code 503}.
     */
    public static Handler<RoutingContext> handler(SessionHandler sessionHandler,
                                                  String sessionCookieName,
                                                  SecurityService securityService) {
        return ctx -> {
            ctx.put(SESSION_HANDLER_KEY, sessionHandler);
            String origin = pageOrigin(ctx.request());
            if (origin != null) {
                ctx.put(ORIGIN_KEY, origin);
            }
            boolean hostMatches = true;
            ConnectedInfo login = null;
            // reading the session stores it, so a request without the cookie reads nothing
            if (ctx.request().getCookie(sessionCookieName) != null) {
                ctx.put(PRESENTED_KEY, Boolean.TRUE);
                Session session = ctx.session();
                String host = requestHost(ctx);
                hostMatches = logins(session).allMatch(bound -> host != null && host.equalsIgnoreCase(bound.getHost()));
                if (!hostMatches) {
                    // a cookie replayed against a host that did not issue it
                    session.destroy();
                } else if (session.get(loginKey(origin)) instanceof ConnectedInfo bound && bound.getParticipant() != null) {
                    login = bound;
                }
            }
            if (!hostMatches) {
                log.warn("The session was not issued by this host");
                flush(ctx).onComplete(flushed -> ctx.fail(401, new AuthenticationException("The session is not valid")));
            } else if (login == null) {
                ctx.next();
            } else if (ctx.request().canUpgradeToWebSocket()) {
                // HttpServerRequest#toWebSocket hangs on a request whose login was verified first, so an upgrade
                // takes the login as the session holds it; the page verified it on /api/auth/me before
                // connecting, and a revocation of the identity ends the connection
                ctx.put(LOGIN_KEY, login);
                ctx.next();
            } else {
                verify(ctx, login, securityService);
            }
        };
    }

    // The session outlives the disabling or removal of the identity it signed in, so the login is resolved against
    // the identity on each request rather than trusted for the session's life
    private static void verify(RoutingContext ctx, ConnectedInfo login, SecurityService securityService) {
        securityService.reauthenticate(login.getParticipant())
                       .onSuccess(participant -> {
                           login.setParticipant(participant);
                           ctx.put(LOGIN_KEY, login);
                           ctx.next();
                       })
                       .onFailure(error -> {
                           if (error instanceof AuthenticationException) {
                               log.debug("The login of {} ended with its identity", login.getParticipant().getId());
                               // left to the SessionHandler's own flush at the end of the response, since this
                               // request may still sign the page in again; a later request fails verify alike
                               removeLogin(ctx);
                               ctx.next();
                           } else {
                               log.warn("The security service could not re-establish a session login", error);
                               ctx.fail(503, error);
                           }
                       });
    }

    /** The origin of the page that sent the request, or {@code null} when it names none. */
    public static String origin(RoutingContext ctx) {
        return ctx.get(ORIGIN_KEY);
    }

    /** Whether the request presented the session cookie. */
    public static boolean sessionPresented(RoutingContext ctx) {
        return Boolean.TRUE.equals(ctx.get(PRESENTED_KEY));
    }

    /** The login bound to the page that sent the request, or {@code null} when that page has none. */
    public static ConnectedInfo connectedInfo(RoutingContext ctx) {
        return ctx.get(LOGIN_KEY);
    }

    /**
     * Binds {@code connectedInfo} to the page at {@code origin} in the request's session, stamped with the
     * host the request was addressed to and a new {@link ConnectedInfo#getLoginId() login id}. {@code origin}
     * is the calling page's for a login the page makes directly, and the page that started the flow for a
     * login completed by a redirect.
     */
    public static void bind(RoutingContext ctx, String origin, ConnectedInfo connectedInfo) {
        connectedInfo.setHost(requestHost(ctx));
        connectedInfo.setLoginId(UUID.randomUUID().toString());
        ctx.session().put(loginKey(origin), connectedInfo);
        if (Objects.equals(origin, origin(ctx))) {
            ctx.put(LOGIN_KEY, connectedInfo);
        }
    }

    /**
     * Signs {@code participant} in to the page at {@code origin}: binds it as {@link #bind} does, under a new
     * session id, so an id issued before the sign-in cannot ride the signed-in session.
     */
    public static void establish(RoutingContext ctx, String origin, Participant participant) {
        ctx.session().regenerateId();
        ConnectedInfo connectedInfo = new ConnectedInfo();
        connectedInfo.setParticipant(participant);
        bind(ctx, origin, connectedInfo);
    }

    /**
     * The path within a page that a completed sign-in returns to, or {@code null} when {@code referer} is
     * {@code null} or is not a path within the page.
     */
    public static String safeReturnPath(String referer) {
        String ret = null;
        // concatenated onto the page's URL, so a value that could open an authority ("//host") or break out of
        // the Location header is dropped rather than sanitized
        if (referer != null && referer.startsWith("/") && !referer.startsWith("//")
                && referer.indexOf('\\') < 0 && referer.chars().noneMatch(Character::isISOControl)) {
            ret = referer;
        }
        return ret;
    }

    /**
     * Ends the login of the page that sent the request. The session, and its cookie, end once it holds
     * nothing else: no page's login and no sign-in another page has in progress. The returned future completes
     * once the session store holds the change, so a request sent after the response sees it; nothing may change
     * the session after it.
     */
    public static Future<Void> unbind(RoutingContext ctx) {
        Future<Void> ret;
        if (sessionPresented(ctx)) {
            removeLogin(ctx);
            ret = flush(ctx);
        } else {
            ret = Future.succeededFuture();
        }
        return ret;
    }

    private static void removeLogin(RoutingContext ctx) {
        Session session = ctx.session();
        session.remove(loginKey(origin(ctx)));
        ctx.remove(LOGIN_KEY);
        // the activity a connection recorded is no state of a page's, so it keeps no session alive
        if (session.data().keySet().stream().allMatch(key -> key.equals(LAST_ACTIVITY_AT_KEY)
                                                              || key.equals(ACTIVITY_RECORDED_AT_KEY))) {
            session.destroy();
        }
    }

    // The SessionHandler writes, or deletes, the session in a headers-end handler without waiting for the store,
    // so a request sent right after the response could still read the session as it was. A flushed session is
    // not written again at the end of the request.
    private static Future<Void> flush(RoutingContext ctx) {
        SessionHandler sessionHandler = ctx.get(SESSION_HANDLER_KEY);
        return sessionHandler.flush(ctx, true)
                             .onFailure(error -> log.warn("The session could not be written to the store", error));
    }

    /**
     * Records in {@code session} that a realtime connection on it was last active at {@code activityAt}, so
     * {@link #lastUse} counts that activity wherever the session is read next. Marks the session accessed, as a
     * write of it to the store requires.
     */
    public static void recordActivity(Session session, long activityAt) {
        session.setAccessed();
        session.put(ACTIVITY_RECORDED_AT_KEY, session.lastAccessed());
        session.put(LAST_ACTIVITY_AT_KEY, activityAt);
    }

    /**
     * When {@code session} was last used: the latest request that wrote it, or the latest activity a connection
     * recorded with {@link #recordActivity}, whichever is later.
     */
    public static long lastUse(Session session) {
        Long lastActivityAt = session.get(LAST_ACTIVITY_AT_KEY);
        Long recordedAt = session.get(ACTIVITY_RECORDED_AT_KEY);
        // activity is recorded only when it is later than every use before it, so the lastAccessed the recording
        // wrote stands for no request
        long lastRequest = recordedAt == null || session.lastAccessed() != recordedAt ? session.lastAccessed() : 0;
        return Math.max(lastRequest, lastActivityAt != null ? lastActivityAt : 0);
    }

    /** Whether {@code session} holds the login identified by {@code loginId}, for any page. */
    public static boolean holdsLogin(Session session, String loginId) {
        return logins(session).anyMatch(login -> loginId.equals(login.getLoginId()));
    }

    private static String pageOrigin(HttpServerRequest request) {
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (origin == null && "same-origin".equals(request.getHeader("Sec-Fetch-Site"))) {
            // a same-origin GET carries no Origin, as when the vite proxy serves a UI and its API from one origin
            origin = originOf(request.getHeader(HttpHeaders.REFERER));
        }
        return origin;
    }

    private static String originOf(String url) {
        String ret = null;
        if (url != null) {
            try {
                URI uri = new URI(url);
                if (uri.getScheme() != null && uri.getHost() != null) {
                    ret = uri.getScheme() + "://" + uri.getHost() + (uri.getPort() != -1 ? ":" + uri.getPort() : "");
                }
            } catch (URISyntaxException e) {
                // an unparseable Referer names no page
            }
        }
        return ret;
    }

    private static String requestHost(RoutingContext ctx) {
        HostAndPort authority = ctx.request().authority();
        return authority != null ? authority.host() : null;
    }

    /**
     * The session key of the entry named {@code name} belonging to the page at {@code origin}: a session
     * serves every page that presents its cookie, so what a page's own sign-in leaves for it is keyed by the
     * page, as its login is. A request that names no page has its own slot.
     */
    public static String pageKey(String name, String origin) {
        return name + "@" + (origin != null ? origin : "");
    }

    private static String loginKey(String origin) {
        return pageKey(ConnectedInfo.class.getName(), origin);
    }

    private static Stream<ConnectedInfo> logins(Session session) {
        return session.data().entrySet().stream()
                      .filter(entry -> entry.getKey().startsWith(LOGIN_KEY_PREFIX))
                      .map(entry -> entry.getValue() instanceof ConnectedInfo login ? login : null)
                      .filter(Objects::nonNull);
    }
}
