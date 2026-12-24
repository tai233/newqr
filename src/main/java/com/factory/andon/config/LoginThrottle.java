package com.factory.andon.config;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;

@Component
public class LoginThrottle {
    private static final int MAX = 8;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private record Fail(Instant at, String user) {}

    private final Map<String, Deque<Fail>> fails = new ConcurrentHashMap<>();

    public boolean isBlocked(String ip) {
        Deque<Fail> d = fails.get(ip);
        if (d == null) return false;
        synchronized (d) { prune(d); return d.size() >= MAX; }
    }

    private void prune(Deque<Fail> d) {
        Instant cut = Instant.now().minus(WINDOW);
        while (!d.isEmpty() && d.peekFirst().at().isBefore(cut)) d.pollFirst();
    }

    @EventListener
    public void onFailure(AuthenticationFailureBadCredentialsEvent e) {
        record(ip(e.getAuthentication()), e.getAuthentication().getName());
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent e) {
        clear(ip(e.getAuthentication()), e.getAuthentication().getName());
    }

    void record(String ip, String user) {
        Deque<Fail> d = fails.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (d) { prune(d); d.addLast(new Fail(Instant.now(), user.toLowerCase(Locale.ROOT))); }
    }

    void clear(String ip, String user) {
        Deque<Fail> d = fails.get(ip);
        if (d == null) return;
        synchronized (d) { d.removeIf(f -> f.user().equals(user.toLowerCase(Locale.ROOT))); }
    }

    private String ip(Authentication a) {
        return a.getDetails() instanceof WebAuthenticationDetails w ? w.getRemoteAddress() : "unknown";
    }
}
