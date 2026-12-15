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

/** Menambahkan header Cache-Control jangka panjang untuk bundel statis Vaadin (/VAADIN/build/**, /VAADIN/static/**, /lumo/**, /styles.css). */
@Component
public class VaadinCacheFilter extends OncePerRequestFilter {
    static final String CACHE_VALUE = "public, max-age=31536000, immutable";
    private static final String VAADIN_BUILD_PREFIX = "/VAADIN/build/";
    private static final String VAADIN_STATIC_PREFIX = "/VAADIN/static/";
    private static final String LUMO_PREFIX = "/lumo/";
    private static final String ICONS_PREFIX = "/icons/";
    private static final String STYLES_CSS_PATH = "/styles.css";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (isCacheableStaticAsset(request.getRequestURI())) {
            response.setHeader(HttpHeaders.CACHE_CONTROL, CACHE_VALUE);
            chain.doFilter(request, new ImmutableCacheResponseWrapper(response));
            return;
        }
        chain.doFilter(request, response);
    }

    static boolean isCacheableStaticAsset(String uri) {
        return uri != null && (uri.startsWith(VAADIN_BUILD_PREFIX)
                || uri.startsWith(VAADIN_STATIC_PREFIX)
                || uri.startsWith(LUMO_PREFIX)
                || uri.startsWith(ICONS_PREFIX)
                || STYLES_CSS_PATH.equals(uri));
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
}
