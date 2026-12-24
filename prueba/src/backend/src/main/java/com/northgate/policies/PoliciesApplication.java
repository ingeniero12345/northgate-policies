package com.northgate.policies;

import com.northgate.policies.common.NorthgateProperties;
import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableConfigurationProperties(NorthgateProperties.class)
public class PoliciesApplication {

    public static void main(String[] args) {
        SpringApplication.run(PoliciesApplication.class, args);
    }

    /** The only source of "now" and "today", so tests can move the date. */
    @Bean
    Clock clock(NorthgateProperties properties) {
        return Clock.system(properties.zone());
    }
}
