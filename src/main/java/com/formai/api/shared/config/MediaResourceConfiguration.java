package com.formai.api.shared.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;

import java.nio.file.Path;

/**
 * MediaResourceConfiguration for the shared context.
 *
 * @author Gonzalo Quedena
 */
@Configuration
public class MediaResourceConfiguration implements WebMvcConfigurer {
    private final Path mediaRoot;

    public MediaResourceConfiguration(@Value("${formai.files.root:var}") String root) {
        mediaRoot = Path.of(root).toAbsolutePath().normalize().resolve("machine-media");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/media/**")
                .addResourceLocations(mediaRoot.toUri().toString().replaceAll("/+$", "") + "/");
    }
}
