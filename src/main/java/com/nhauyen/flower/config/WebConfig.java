package com.nhauyen.flower.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir:uploads/images}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        String externalLocation = uploadPath.toUri().toString();
        if (!externalLocation.endsWith("/")) {
            externalLocation = externalLocation + "/";
        }

        registry.addResourceHandler("/images/**")
                .addResourceLocations(externalLocation, "classpath:/static/images/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        Resource direct = super.getResource(resourcePath, location);
                        if (direct != null) {
                            return direct;
                        }
                        String webpFallback = toWebpFallbackPath(resourcePath);
                        if (webpFallback != null) {
                            return super.getResource(webpFallback, location);
                        }
                        return null;
                    }
                });
    }

    private String toWebpFallbackPath(String resourcePath) {
        if (resourcePath == null) {
            return null;
        }
        String lower = resourcePath.toLowerCase(Locale.ROOT);
        int extIdx = -1;
        if (lower.endsWith(".png")) {
            extIdx = resourcePath.length() - 4;
        } else if (lower.endsWith(".jpg")) {
            extIdx = resourcePath.length() - 4;
        } else if (lower.endsWith(".jpeg")) {
            extIdx = resourcePath.length() - 5;
        }
        if (extIdx <= 0) {
            return null;
        }
        String base = resourcePath.substring(0, extIdx);
        while (base.endsWith(".")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + ".webp";
    }
}
