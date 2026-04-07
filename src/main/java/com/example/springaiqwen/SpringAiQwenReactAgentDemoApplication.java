package com.example.springaiqwen;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SpringAiQwenReactAgentDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpringAiQwenReactAgentDemoApplication.class, args);
    }
}
