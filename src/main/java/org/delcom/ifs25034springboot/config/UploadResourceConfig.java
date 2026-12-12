package org.delcom.ifs25034springboot.config;

import org.delcom.ifs25034springboot.adapter.storage.FileStorage;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Melayani berkas unggahan (foto profil dan dokumen KYC) di /uploads/**. */
@Configuration
public class UploadResourceConfig implements WebMvcConfigurer {
    private final FileStorage storage;

    public UploadResourceConfig(FileStorage storage) {
        this.storage = storage;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**").addResourceLocations(storage.root().toUri().toString());
    }
}
