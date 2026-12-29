package com.cravepulse.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
public class StartupSecretsValidator {

    private static final Logger log = LoggerFactory.getLogger(StartupSecretsValidator.class);

    private final Environment environment;
    private final String jwtSecret;
    private final String razorpayKeySecret;

    public StartupSecretsValidator(
            Environment environment,
            @Value("${app.jwt.secret}") String jwtSecret,
            @Value("${app.razorpay.key-secret}") String razorpayKeySecret) {
        this.environment = environment;
        this.jwtSecret = jwtSecret;
        this.razorpayKeySecret = razorpayKeySecret;
    }

    @PostConstruct
    public void validate() {
        if (jwtSecret == null || jwtSecret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 characters long");
        }
        boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (isProd) {
            if (jwtSecret.contains("dev-only") || jwtSecret.contains("change-me")) {
                throw new IllegalStateException("Production profile requires a real JWT_SECRET");
            }
            if (razorpayKeySecret == null || razorpayKeySecret.contains("dummy")) {
                throw new IllegalStateException("Production profile requires real RAZORPAY_KEY_SECRET");
            }
        } else {
            log.info("Startup secrets validated for local/test environment");
        }
    }
}
