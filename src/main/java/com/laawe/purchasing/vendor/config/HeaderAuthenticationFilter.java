package com.laawe.purchasing.vendor.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static com.laawe.purchasing.vendor.constant.AppConstant.*;

public class HeaderAuthenticationFilter extends OncePerRequestFilter {

    private static final String ROLE_PREFIX = "ROLE_";

    private final List<String> trustedProxyAddresses;

    public HeaderAuthenticationFilter(List<String> trustedProxyAddresses) {
        this.trustedProxyAddresses = trustedProxyAddresses;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        if (!trustedProxyAddresses.contains(request.getRemoteAddr())) {
            filterChain.doFilter(request, response);
            return;
        }

        String userId = request.getHeader(HEADER_X_USER_ID);
        if (StringUtils.hasText(userId) && SecurityContextHolder.getContext().getAuthentication() == null) {
            String userRoles = request.getHeader(HEADER_X_USER_ROLES);
            List<SimpleGrantedAuthority> authorities = StringUtils.hasText(userRoles)
                    ? Arrays.stream(userRoles.split(","))
                            .map(String::trim)
                            .filter(StringUtils::hasText)
                            .map(role -> role.startsWith(ROLE_PREFIX) ? role.substring(ROLE_PREFIX.length()) : role)
                            .map(role -> ROLE_PREFIX + role.toUpperCase(Locale.ROOT))
                            .map(SimpleGrantedAuthority::new)
                            .toList()
                    : List.of();

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userId, null, authorities);
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }
}
