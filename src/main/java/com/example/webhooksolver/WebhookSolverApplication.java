package com.example.webhooksolver;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class WebhookSolverApplication {

    public static void main(String[] args) {
        SpringApplication.run(WebhookSolverApplication.class, args);
    }

    @Bean
    public CommandLineRunner run(WebhookService webhookService) {
        return args -> webhookService.executeFlow();
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
