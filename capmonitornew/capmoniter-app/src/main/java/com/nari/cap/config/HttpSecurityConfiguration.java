package com.nari.cap.config;


import com.nari.dp.security.config.web.configuration.common.httpsecurity.GridSecurityHttpSecurityCustomizers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
public class HttpSecurityConfiguration {

    @Bean(name = "portalSecurityFilterChain")
    public SecurityFilterChain securityFilterChain(HttpSecurity http, GridSecurityHttpSecurityCustomizers customizers)
            throws Exception {
        customizers.customize(http);
        return http.build();
    }
}
