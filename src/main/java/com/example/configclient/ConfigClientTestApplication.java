package com.example.configclient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.beans.factory.annotation.Autowired;

@SpringBootApplication
public class ConfigClientTestApplication {

    private static final Logger logger = LoggerFactory.getLogger(ConfigClientTestApplication.class);

    @Autowired
    private Environment environment;

    public static void main(String[] args) {
        logger.info("========================================");
        logger.info("CONFIG CLIENT TEST APP - STARTING");
        logger.info("========================================");
        logger.info("This app tests Spring Cloud Config Server communication");
        logger.info("Watch the logs for config fetching details...");
        logger.info("========================================");

        SpringApplication.run(ConfigClientTestApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        logger.info("========================================");
        logger.info("APPLICATION STARTED SUCCESSFULLY");
        logger.info("========================================");

        // Log all the config properties we care about
        logger.info("Config Server Label (spring.cloud.config.label): {}",
            environment.getProperty("spring.cloud.config.label", "NOT SET"));

        logger.info("Config Server URI (spring.cloud.config.uri): {}",
            environment.getProperty("spring.cloud.config.uri", "NOT SET"));

        logger.info("Application Name (spring.application.name): {}",
            environment.getProperty("spring.application.name", "NOT SET"));

        logger.info("Active Profiles: {}",
            String.join(", ", environment.getActiveProfiles()));

        // Log the message property from config server (if fetched)
        String message = environment.getProperty("message");
        if (message != null) {
            logger.info("========================================");
            logger.info("CONFIG FROM SERVER - message: {}", message);
            logger.info("========================================");
        } else {
            logger.warn("========================================");
            logger.warn("WARNING: 'message' property NOT FOUND in config!");
            logger.warn("This might indicate config fetch failed.");
            logger.warn("========================================");
        }

        // Log any other custom properties
        String customProp = environment.getProperty("custom.property");
        if (customProp != null) {
            logger.info("CONFIG FROM SERVER - custom.property: {}", customProp);
        }
    }
}
