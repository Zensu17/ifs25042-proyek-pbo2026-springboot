package org.delcom.ifs25042springbootcrisissim.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * Sets long-lived Cache-Control headers on immutable or versioned static assets
 * while preventing downstream handlers from overwriting them with no-cache.
 */
public class StaticAssetCacheFilter extends OncePerRequestFilter {

    static final String IMMUTABLE_CACHE_CONTROL = "public, max-age=31536000, immutable";
    static final String CACHE_CONTROL_HEADER = "Cache-Control";
    static final String SOURCE_MAP_CONTENT_TYPE = "application/json;charset=UTF-8";
    private static final String SOURCE_MAP_SUFFIX = ".map";
    private static final Set<String> EXACT_STATIC_PATHS = Set.of("/styles.css", "/favicon.svg", "/favicon.ico");

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (!isCacheableStaticAsset(uri)) {
            filterChain.doFilter(request, response);
            return;
        }
        response.setHeader(CACHE_CONTROL_HEADER, IMMUTABLE_CACHE_CONTROL);
        if (uri.endsWith(SOURCE_MAP_SUFFIX)) {
            response.setContentType(SOURCE_MAP_CONTENT_TYPE);
        }
        HttpServletResponseWrapper wrapped = new HttpServletResponseWrapper(response) {
            @Override
            public void setHeader(String name, String value) {
                if (!CACHE_CONTROL_HEADER.equalsIgnoreCase(name)) {
                    super.setHeader(name, value);
                }
            }

            @Override
            public void addHeader(String name, String value) {
                if (!CACHE_CONTROL_HEADER.equalsIgnoreCase(name)) {
                    super.addHeader(name, value);
                }
            }
        };
        filterChain.doFilter(request, wrapped);
    }

    static boolean isCacheableStaticAsset(String uri) {
        if (uri == null) {
            return false;
        }
        return uri.startsWith("/VAADIN/build/")
                || uri.startsWith("/VAADIN/static/")
                || uri.startsWith("/lumo/")
                || uri.startsWith("/icons/")
                || EXACT_STATIC_PATHS.contains(uri);
    }
}
