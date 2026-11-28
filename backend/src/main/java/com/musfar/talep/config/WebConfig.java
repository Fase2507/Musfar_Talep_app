package com.musfar.talep.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.Locale;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final Locale VARSAYILAN_DIL = Locale.forLanguageTag("tr");

    private final String corsOrigin;

    public WebConfig(@Value("${app.cors-origin:}") String corsOrigin) {
        this.corsOrigin = corsOrigin;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        CorsRegistration registration = registry.addMapping("/api/**")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*");
        String origin = corsOrigin == null ? "" : corsOrigin.trim();
        if (origin.isEmpty()) {
            registration.allowedOriginPatterns("http://localhost:[*]", "http://127.0.0.1:[*]");
            return;
        }
        if (!origin.matches("https://[A-Za-z0-9.-]+(:[0-9]{1,5})?")) {
            throw new IllegalStateException("APP_CORS_ORIGIN yalnızca https://<domain> biçiminde tek bir origin olmalıdır");
        }
        registration.allowedOrigins(origin);
    }

    @Bean
    public LocaleResolver localeResolver() {
        return new AcceptHeaderLocaleResolver() {
            @Override
            public Locale resolveLocale(HttpServletRequest request) {
                String baslik = request.getHeader(HttpHeaders.ACCEPT_LANGUAGE);
                if (baslik == null || baslik.isBlank()) {
                    return VARSAYILAN_DIL;
                }
                Locale locale = request.getLocale();
                return locale == null ? VARSAYILAN_DIL : locale;
            }
        };
    }
}
