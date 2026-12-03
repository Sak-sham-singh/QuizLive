package com.Project.quizLive.config;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Serves the built frontend (copied into classpath:/static by the Docker build) from the same
 * origin as the API. Paths that are not files, such as /teacher/quizzes, get index.html so the
 * single-page app's router can handle them on a reload or a shared link.
 */
@Configuration
public class WebsiteConfig implements WebMvcConfigurer {

    private static final String STATIC = "classpath:/static/";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Vite puts a content hash in every asset name, so these can be cached for a long time.
        registry.addResourceHandler("/assets/**")
            .addResourceLocations(STATIC + "assets/")
            .setCacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable());

        registry.addResourceHandler("/**")
            .addResourceLocations(STATIC)
            .setCacheControl(CacheControl.noCache())
            .resourceChain(true)
            .addResolver(new SpaFallbackResolver());
    }

    static class SpaFallbackResolver extends PathResourceResolver {
        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            if (!resourcePath.isEmpty()) {
                Resource requested = location.createRelative(resourcePath);
                if (requested.exists() && requested.isReadable()) {
                    return requested;
                }
            }
            // API, WebSocket and missing files keep their 404 instead of getting the app page.
            if (resourcePath.startsWith("api/") || resourcePath.startsWith("ws/") || lastSegment(resourcePath).contains(".")) {
                return null;
            }
            Resource index = location.createRelative("index.html");
            return index.exists() && index.isReadable() ? index : null;
        }

        private static String lastSegment(String path) {
            return path.substring(path.lastIndexOf('/') + 1);
        }
    }
}
