package org.delcom.ifs25042springbootcrisissim.framework.auth;

import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import jakarta.servlet.http.Cookie;
import org.delcom.ifs25042springbootcrisissim.DotEnv;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.usecase.UserUseCase;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

public final class AuthSession {

    public static final String LOGGED_OUT_KEY = "AUTH_LOGGED_OUT";
    private static final String SESSION_USER_ID = "AUTH_USER_ID";
    private static final String AUTH_COOKIE_NAME = "CRISISSIM_AUTH";
    private static final int COOKIE_MAX_AGE_SECONDS = 7 * 24 * 60 * 60;
    private static final byte[] SIGNING_KEY = initSigningKey();

    private AuthSession() {
    }

    private static byte[] initSigningKey() {
        String configured = DotEnv.get("AUTH_COOKIE_SECRET", "");
        if (configured != null && configured.length() >= 32) {
            return configured.getBytes(StandardCharsets.UTF_8);
        }
        byte[] generated = new byte[32];
        new SecureRandom().nextBytes(generated);
        return generated;
    }

    public static void reinitializeSession() {
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request != null && request.getWrappedSession(false) != null) {
            VaadinService.reinitializeSession(request);
        }
    }

    public static void setCurrentUserId(String userId) {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(LOGGED_OUT_KEY, null);
            session.setAttribute(SESSION_USER_ID, userId);
        }
        writeAuthCookie(userId);
    }

    public static Optional<String> getCurrentUserId() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            Object attr = session.getAttribute(SESSION_USER_ID);
            if (attr instanceof String id && !id.isBlank()) {
                return Optional.of(id);
            }
            if (Boolean.TRUE.equals(session.getAttribute(LOGGED_OUT_KEY))) {
                return Optional.empty();
            }
        }
        Optional<String> fromCookie = readVerifiedCookieUserId();
        if (fromCookie.isPresent() && session != null) {
            session.setAttribute(SESSION_USER_ID, fromCookie.get());
        }
        return fromCookie;
    }

    public static Optional<User> getCurrentUser(UserUseCase userUseCase) {
        return getCurrentUserId().flatMap(id -> {
            try {
                return Optional.of(userUseCase.getById(id));
            } catch (RuntimeException ex) {
                logout();
                return Optional.empty();
            }
        });
    }

    public static boolean isAuthenticated() {
        return getCurrentUserId().isPresent();
    }

    public static boolean isAdmin(UserUseCase userUseCase) {
        return getCurrentUser(userUseCase).map(User::isAdmin).orElse(false);
    }

    public static void logout() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_USER_ID, null);
            session.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
        }
        expireAuthCookie();
    }

    private static void writeAuthCookie(String userId) {
        VaadinResponse response = VaadinService.getCurrentResponse();
        if (response == null || userId == null || userId.isBlank()) {
            return;
        }
        Cookie cookie = new Cookie(AUTH_COOKIE_NAME, sign(userId));
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(COOKIE_MAX_AGE_SECONDS);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }

    private static void expireAuthCookie() {
        VaadinResponse response = VaadinService.getCurrentResponse();
        if (response == null) {
            return;
        }
        Cookie cookie = new Cookie(AUTH_COOKIE_NAME, "");
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(0);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }

    private static Optional<String> readVerifiedCookieUserId() {
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request == null || request.getCookies() == null) {
            return Optional.empty();
        }
        for (Cookie cookie : request.getCookies()) {
            if (AUTH_COOKIE_NAME.equals(cookie.getName())) {
                return verifyToken(cookie.getValue());
            }
        }
        return Optional.empty();
    }

    private static String sign(String userId) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SIGNING_KEY, "HmacSHA256"));
            byte[] signature = mac.doFinal(userId.getBytes(StandardCharsets.UTF_8));
            return userId + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Gagal menandatangani token sesi.", ex);
        }
    }

    private static Optional<String> verifyToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        int dotIdx = token.lastIndexOf('.');
        if (dotIdx <= 0 || dotIdx >= token.length() - 1) {
            return Optional.empty();
        }
        String userId = token.substring(0, dotIdx);
        String expected = sign(userId);
        if (MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8))) {
            return Optional.of(userId);
        }
        return Optional.empty();
    }
}
