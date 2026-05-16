package com.tini3d.common.util;

import com.tini3d.common.exception.AppException;
import com.tini3d.common.exception.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

public final class SecurityUtil {

    private SecurityUtil() {}

    /**
     * Returns the UUID of the currently authenticated principal (user or admin).
     * Throws UNAUTHORIZED if no authenticated user is bound to the SecurityContext.
     */
    public static UUID currentUserId() {
        return currentUserIdOptional()
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED));
    }

    /**
     * Returns the UUID of the currently authenticated principal if present.
     * Returns empty for anonymous requests (e.g. guest checkout via POST /api/orders).
     */
    public static Optional<UUID> currentUserIdOptional() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .filter(auth -> auth.isAuthenticated() && auth.getPrincipal() instanceof UUID)
                .map(Authentication::getPrincipal)
                .map(UUID.class::cast);
    }
}
