package fr.formation.slowshop.config;

import fr.formation.slowshop.account.AuthInterceptor;
import fr.formation.slowshop.account.TokenStore;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Branche l'authentification (Bearer ou Basic) sur les seules routes qui en ont besoin. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final TokenStore tokenStore;
    private final LabSettings settings;

    public WebConfig(TokenStore tokenStore, LabSettings settings) {
        this.tokenStore = tokenStore;
        this.settings = settings;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor(tokenStore, settings))
                .addPathPatterns("/api/me", "/api/me/**", "/api/auth/logout", "/api/cart/checkout");
    }
}
