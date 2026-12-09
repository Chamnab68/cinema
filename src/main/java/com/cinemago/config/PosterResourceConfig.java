package com.cinemago.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class PosterResourceConfig implements WebMvcConfigurer {
    private final String posterLocation;

    public PosterResourceConfig(@Value("${cinemago.upload-dir:uploads/posters}") String uploadDirectory) {
        this.posterLocation = Path.of(uploadDirectory).toAbsolutePath().normalize().toUri() + "/";
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/posters/**")
                .addResourceLocations(posterLocation);
    }
}
