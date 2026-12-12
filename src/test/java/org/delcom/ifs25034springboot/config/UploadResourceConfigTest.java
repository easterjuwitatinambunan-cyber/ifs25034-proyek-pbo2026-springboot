package org.delcom.ifs25034springboot.config;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.delcom.ifs25034springboot.adapter.storage.FileStorage;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.support.GenericWebApplicationContext;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import java.nio.file.Files;

class UploadResourceConfigTest {
    @Test
    void registersUploadsHandler() throws Exception {
        FileStorage storage = new FileStorage(Files.createTempDirectory("upload-config"));
        ResourceHandlerRegistry registry = new ResourceHandlerRegistry(new GenericWebApplicationContext(), new MockServletContext());
        new UploadResourceConfig(storage).addResourceHandlers(registry);
        assertTrue(registry.hasMappingForPattern("/uploads/**"));
    }
}
