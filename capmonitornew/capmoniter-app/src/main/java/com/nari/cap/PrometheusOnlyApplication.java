package com.nari.cap;

import com.nari.cap.config.ThreadPoolConfig;
import com.nari.cap.config.ThreadPoolConfigProperties;
import com.nari.cap.domain.prometheus.service.PrometheusService;
import com.nari.cap.infrastructure.adapter.repository.PrometheusRepository;
import com.nari.cap.trigger.http.PrometheusController;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.DispatcherServletAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.ServletWebServerFactoryAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;

@SpringBootConfiguration
@EnableConfigurationProperties(ThreadPoolConfigProperties.class)
@Import({
        ThreadPoolConfig.class,
        PrometheusRepository.class,
        PrometheusService.class,
        PrometheusController.class
})
@ImportAutoConfiguration({
        ConfigurationPropertiesAutoConfiguration.class,
        ServletWebServerFactoryAutoConfiguration.class,
        DispatcherServletAutoConfiguration.class,
        WebMvcAutoConfiguration.class,
        HttpMessageConvertersAutoConfiguration.class,
        JacksonAutoConfiguration.class
})
public class PrometheusOnlyApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(PrometheusOnlyApplication.class);
        app.setAdditionalProfiles("prometheus-only");
        app.run(args);
    }

}
