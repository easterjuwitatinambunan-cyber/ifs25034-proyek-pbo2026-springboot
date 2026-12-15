package org.delcom.ifs25034springboot.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class VaadinCacheFilterTest {
    private static final FilterChain PASS_THROUGH_CHAIN = (req, res) -> res.setContentType("application/javascript");

    @Test
    void setsImmutableCacheControlForVaadinBuildAndStaticAssets() throws Exception {
        VaadinCacheFilter filter = new VaadinCacheFilter();

        MockHttpServletRequest reqBuild = new MockHttpServletRequest("GET", "/VAADIN/build/app.js");
        MockHttpServletResponse resBuild = new MockHttpServletResponse();
        FilterChain chainOverrides = (req, res) -> {
            HttpServletResponse httpRes = (HttpServletResponse) res;
            httpRes.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache");
            httpRes.addHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            httpRes.setHeader("X-Custom", "ok");
            httpRes.addHeader("X-Extra", "yes");
        };
        filter.doFilter(reqBuild, resBuild, chainOverrides);
        assertEquals(VaadinCacheFilter.CACHE_VALUE, resBuild.getHeader(HttpHeaders.CACHE_CONTROL));
        assertEquals("ok", resBuild.getHeader("X-Custom"));
        assertEquals("yes", resBuild.getHeader("X-Extra"));

        MockHttpServletRequest reqStatic = new MockHttpServletRequest("GET", "/VAADIN/static/push/vaadinPush-min.js");
        MockHttpServletResponse resStatic = new MockHttpServletResponse();
        filter.doFilter(reqStatic, resStatic, PASS_THROUGH_CHAIN);
        assertEquals(VaadinCacheFilter.CACHE_VALUE, resStatic.getHeader(HttpHeaders.CACHE_CONTROL));
    }

    @Test
    void ignoresNonVaadinOrNullPaths() throws Exception {
        VaadinCacheFilter filter = new VaadinCacheFilter();
        MockHttpServletRequest reqLogin = new MockHttpServletRequest("GET", "/login");
        MockHttpServletResponse resLogin = new MockHttpServletResponse();
        filter.doFilter(reqLogin, resLogin, PASS_THROUGH_CHAIN);
        assertNull(resLogin.getHeader(HttpHeaders.CACHE_CONTROL));

        assertFalse(VaadinCacheFilter.isCacheableVaadinAsset(null));
        assertFalse(VaadinCacheFilter.isCacheableVaadinAsset("/styles.css"));
        assertTrue(VaadinCacheFilter.isCacheableVaadinAsset("/VAADIN/build/chunk.js"));
        assertTrue(VaadinCacheFilter.isCacheableVaadinAsset("/VAADIN/static/push.js"));
    }
}
