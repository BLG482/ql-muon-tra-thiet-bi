package vn.ptit.qlthietbi.security;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenBlacklistService {

    private final ConcurrentHashMap<String, Instant> revokedTokens = new ConcurrentHashMap<>();

    public void blacklist(String token, Instant expiresAt) {
        purgeExpired();
        if (token != null && expiresAt != null && expiresAt.isAfter(Instant.now())) {
            revokedTokens.put(token, expiresAt);
        }
    }

    public boolean isBlacklisted(String token) {
        Instant exp = revokedTokens.get(token);
        if (exp == null) {
            return false;
        }
        if (!exp.isAfter(Instant.now())) {
            revokedTokens.remove(token);
            return false;
        }
        return true;
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        revokedTokens.entrySet().removeIf(entry -> !entry.getValue().isAfter(now));
    }
}
