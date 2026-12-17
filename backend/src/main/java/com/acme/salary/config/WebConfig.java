package com.acme.salary.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * CORS for the Vite dev server, and (when {@code app.static-dir} is set, as in the Docker image)
 * serving the built React app: real files are served as-is, any other non-API path returns
 * index.html so client-side routes like /insights survive a page refresh.
 */
@Configuration
class WebConfig implements WebMvcConfigurer {

  private final String[] corsOrigins;
  private final String staticDir;

  WebConfig(
      @Value("${app.cors-origins}") String[] corsOrigins,
      @Value("${app.static-dir}") String staticDir) {
    this.corsOrigins = corsOrigins;
    this.staticDir = staticDir;
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry
        .addMapping("/api/**")
        .allowedOrigins(corsOrigins)
        .allowedMethods("GET", "POST", "PATCH", "DELETE");
  }

  private boolean servesSpa() {
    return staticDir != null && !staticDir.isBlank() && Files.isDirectory(Path.of(staticDir));
  }

  @Override
  public void addViewControllers(ViewControllerRegistry registry) {
    if (servesSpa()) {
      // The resource resolver is not consulted for an empty path, so map "/" explicitly.
      registry.addViewController("/").setViewName("forward:/index.html");
    }
  }

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    if (!servesSpa()) {
      return;
    }
    Path root = Path.of(staticDir).toAbsolutePath().normalize();
    Resource index = new FileSystemResource(root.resolve("index.html"));
    registry
        .addResourceHandler("/**")
        .addResourceLocations(root.toUri().toString())
        .resourceChain(true)
        .addResolver(
            new PathResourceResolver() {
              @Override
              protected Resource getResource(String path, Resource location) throws IOException {
                if (path.startsWith("api/")) {
                  return null; // unknown API routes stay 404s, never the SPA
                }
                // Spring's resolver rejects paths escaping the location (no traversal).
                Resource file = super.getResource(path, location);
                return file != null ? file : index;
              }
            });
  }
}
