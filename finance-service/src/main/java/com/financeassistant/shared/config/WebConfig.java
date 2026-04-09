package com.financeassistant.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// CORS is handled at the gateway (CorsWebFilter). No CORS config needed here.
@Configuration
public class WebConfig implements WebMvcConfigurer {
}
