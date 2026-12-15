package org.delcom.ifs25034springboot.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Mengatur header Cache-Control jangka panjang untuk bundel statis Vaadin (/VAADIN/build/** dan /VAADIN/static/**)
 * serta menghapus direktif no-store pada halaman HTML agar browser mendukung back/forward cache (bfcache).
 */
@Component
public class VaadinCacheFilter extends OncePerRequestFilter {
    static final String CACHE_VALUE = "public, max-age=31536000, immutable";
    static final String BFCACHE_SAFE_HTML_CACHE = "no-cache, must-revalidate";
    private static final String VAADIN_BUILD_PREFIX = "/VAADIN/build/";
    private static final String VAADIN_STATIC_PREFIX = "/VAADIN/static/";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (isCacheableVaadinAsset(request.getRequestURI())) {
            response.setHeader(HttpHeaders.CACHE_CONTROL, CACHE_VALUE);
            chain.doFilter(request, new ImmutableCacheResponseWrapper(response));
            return;
        }
        chain.doFilter(request, new BfcacheFriendlyResponseWrapper(response));
    }

    static boolean isCacheableVaadinAsset(String uri) {
        return uri != null && (uri.startsWith(VAADIN_BUILD_PREFIX) || uri.startsWith(VAADIN_STATIC_PREFIX));
    }

    static String sanitizeCacheHeader(String value) {
        if (value != null && value.toLowerCase().contains("no-store")) {
            return BFCACHE_SAFE_HTML_CACHE;
        }
        return value;
    }

    private static final class ImmutableCacheResponseWrapper extends HttpServletResponseWrapper {
        private ImmutableCacheResponseWrapper(HttpServletResponse response) {
            super(response);
        }

        @Override
        public void setHeader(String name, String value) {
            if (!HttpHeaders.CACHE_CONTROL.equalsIgnoreCase(name)) {
                super.setHeader(name, value);
            }
        }

        @Override
        public void addHeader(String name, String value) {
            if (!HttpHeaders.CACHE_CONTROL.equalsIgnoreCase(name)) {
                super.addHeader(name, value);
            }
        }
    }

    private static final class BfcacheFriendlyResponseWrapper extends HttpServletResponseWrapper {
        private BfcacheFriendlyResponseWrapper(HttpServletResponse response) {
            super(response);
        }

        @Override
        public void setHeader(String name, String value) {
            super.setHeader(name, HttpHeaders.CACHE_CONTROL.equalsIgnoreCase(name) ? sanitizeCacheHeader(value) : value);
        }

        @Override
        public void addHeader(String name, String value) {
            super.addHeader(name, HttpHeaders.CACHE_CONTROL.equalsIgnoreCase(name) ? sanitizeCacheHeader(value) : value);
        }
    }
}
