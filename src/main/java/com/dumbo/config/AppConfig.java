package com.dumbo.config;

import com.dumbo.patrones.observer.CentralAvisos;
import com.dumbo.web.SesionInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AppConfig implements WebMvcConfigurer {

    /** Una sola central de avisos para toda la aplicación (Observer). */
    @Bean
    public CentralAvisos centralAvisos() {
        return new CentralAvisos();
    }

    /** Solo BCrypt (sin Spring Security): las claves de la BD ya vienen en $2b$. */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SesionInterceptor())
                .addPathPatterns("/api/admin/**", "/api/mesero/**", "/api/avisos/**");
    }
}
