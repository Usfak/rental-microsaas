package com.rentalsaas.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppConfig {
    
    private Jwt jwt = new Jwt();
    private Cors cors = new Cors();
    private Organization organization = new Organization();
    
    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private Long expiration;
        private Long refreshExpiration;
    }
    
    @Getter
    @Setter
    public static class Cors {
        private String allowedOrigins;
        private String allowedMethods;
        private String allowedHeaders;
        private Boolean allowCredentials;
    }
    
    @Getter
    @Setter
    public static class Organization {
        private Integer trialDays;
    }
}