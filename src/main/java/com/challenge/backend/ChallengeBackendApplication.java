package com.challenge.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ChallengeBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChallengeBackendApplication.class, args);
    }
}
