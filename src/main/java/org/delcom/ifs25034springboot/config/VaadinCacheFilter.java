package org.delcom.ifs25034springboot.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Menambahkan header Cache-Control jangka panjang untuk bundel statis Vaadin (/VAADIN/build/** dan /VAADIN/static/**). */
@Component
public class VaadinCacheFilter extends OncePerRequestFilter {
    static final String CACHE_VALUE = "public, max-age=31536000, immutable";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (isCacheableVaadinAsset(uri)) {
            response.setHeader("Cache-Control", CACHE_VALUE);
            HttpServletResponse wrapped = new HttpServletResponseWrapper(response) {
                @Override
                public void setHeader(String name, String value) {
                    if (!"Cache-Control".equalsIgnoreCase(name)) {
                        super.setHeader(name, value);
                    }
                }

                @Override
                public void addHeader(String name, String value) {
                    if (!"Cache-Control".equalsIgnoreCase(name)) {
                        super.addHeader(name, value);
                    }
                }
            };
            chain.doFilter(request, wrapped);
            return;
        }
        chain.doFilter(request, response);
    }

    static boolean isCacheableVaadinAsset(String uri) {
        return uri != null && (uri.startsWith("/VAADIN/build/") || uri.startsWith("/VAADIN/static/"));
    }
}
