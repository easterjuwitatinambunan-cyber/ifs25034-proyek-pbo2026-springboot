package org.delcom.ifs25034springboot.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class VaadinCacheFilterTest {
    @Test
    void setsImmutableCacheControlForVaadinBuildAndStaticAssets() throws Exception {
        VaadinCacheFilter filter = new VaadinCacheFilter();

        MockHttpServletRequest reqBuild = new MockHttpServletRequest("GET", "/VAADIN/build/app.js");
        MockHttpServletResponse resBuild = new MockHttpServletResponse();
        FilterChain chainOverrides = (req, res) -> {
            HttpServletResponse httpRes = (HttpServletResponse) res;
            httpRes.setHeader("Cache-Control", "no-cache");
            httpRes.addHeader("Cache-Control", "no-store");
            httpRes.setHeader("X-Custom", "ok");
            httpRes.addHeader("X-Extra", "yes");
        };
        filter.doFilter(reqBuild, resBuild, chainOverrides);
        assertEquals(VaadinCacheFilter.CACHE_VALUE, resBuild.getHeader("Cache-Control"));
        assertEquals("ok", resBuild.getHeader("X-Custom"));
        assertEquals("yes", resBuild.getHeader("X-Extra"));

        MockHttpServletRequest reqStatic = new MockHttpServletRequest("GET", "/VAADIN/static/push/vaadinPush-min.js");
        MockHttpServletResponse resStatic = new MockHttpServletResponse();
        filter.doFilter(reqStatic, resStatic, (req, res) -> { });
        assertEquals(VaadinCacheFilter.CACHE_VALUE, resStatic.getHeader("Cache-Control"));
    }

    @Test
    void ignoresNonVaadinOrNullPaths() throws Exception {
        VaadinCacheFilter filter = new VaadinCacheFilter();
        MockHttpServletRequest reqLogin = new MockHttpServletRequest("GET", "/login");
        MockHttpServletResponse resLogin = new MockHttpServletResponse();
        filter.doFilter(reqLogin, resLogin, (req, res) -> { });
        assertNull(resLogin.getHeader("Cache-Control"));

        assertFalse(VaadinCacheFilter.isCacheableVaadinAsset(null));
        assertFalse(VaadinCacheFilter.isCacheableVaadinAsset("/styles.css"));
        assertTrue(VaadinCacheFilter.isCacheableVaadinAsset("/VAADIN/build/chunk.js"));
        assertTrue(VaadinCacheFilter.isCacheableVaadinAsset("/VAADIN/static/push.js"));
    }
}
