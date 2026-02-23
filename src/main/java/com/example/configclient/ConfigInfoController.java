package com.example.configclient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class ConfigInfoController {

    private static final Logger logger = LoggerFactory.getLogger(ConfigInfoController.class);

    @Autowired
    private Environment environment;

    // This will be injected from config server if available
    @Value("${message:NO_CONFIG_RECEIVED}")
    private String message;

    @Value("${spring.cloud.config.label:NOT_SET}")
    private String configLabel;

    @Value("${spring.application.name:unknown}")
    private String appName;

    /**
     * Main endpoint - shows config status
     */
    @GetMapping("/")
    public Map<String, Object> home() {
        logger.info("GET / - Returning config info");

        Map<String, Object> result = new HashMap<>();
        result.put("status", "UP");
        result.put("app_name", appName);
        result.put("message_from_config", message);
        result.put("config_label", configLabel);
        result.put("active_profiles", environment.getActiveProfiles());

        // Indicate if config was successfully fetched
        if ("NO_CONFIG_RECEIVED".equals(message)) {
            result.put("config_status", "FAILED - No config received from server");
        } else {
            result.put("config_status", "SUCCESS - Config received from server");
        }

        return result;
    }

    /**
     * Detailed config info
     */
    @GetMapping("/config")
    public Map<String, Object> configDetails() {
        logger.info("GET /config - Returning detailed config info");

        Map<String, Object> result = new HashMap<>();

        // Config Server settings
        Map<String, String> configServer = new HashMap<>();
        configServer.put("uri", environment.getProperty("spring.cloud.config.uri", "NOT_SET"));
        configServer.put("label", environment.getProperty("spring.cloud.config.label", "NOT_SET"));
        configServer.put("profile", environment.getProperty("spring.cloud.config.profile", "NOT_SET"));
        configServer.put("name", environment.getProperty("spring.cloud.config.name", "NOT_SET"));
        configServer.put("enabled", environment.getProperty("spring.cloud.config.enabled", "true"));
        configServer.put("fail-fast", environment.getProperty("spring.cloud.config.fail-fast", "false"));
        result.put("config_server_settings", configServer);

        // Properties fetched from config server
        Map<String, String> fetchedProps = new HashMap<>();
        fetchedProps.put("message", environment.getProperty("message", "NOT_FOUND"));
        fetchedProps.put("custom.property", environment.getProperty("custom.property", "NOT_FOUND"));
        result.put("fetched_properties", fetchedProps);

        // Environment info
        Map<String, Object> envInfo = new HashMap<>();
        envInfo.put("active_profiles", environment.getActiveProfiles());
        envInfo.put("default_profiles", environment.getDefaultProfiles());
        result.put("environment", envInfo);

        return result;
    }

    /**
     * Simple health check
     */
    @GetMapping("/health")
    public Map<String, String> health() {
        Map<String, String> result = new HashMap<>();
        result.put("status", "UP");
        result.put("message", message);
        return result;
    }

    /**
     * Debug endpoint - shows what label was used
     */
    @GetMapping("/debug/label")
    public Map<String, String> debugLabel() {
        logger.info("GET /debug/label - Checking config label");

        Map<String, String> result = new HashMap<>();
        result.put("spring.cloud.config.label", configLabel);
        result.put("SPRING_CLOUD_CONFIG_LABEL_env", System.getenv("SPRING_CLOUD_CONFIG_LABEL"));

        // Try to determine which branch the config came from based on message content
        if (message.contains("MASTER")) {
            result.put("detected_branch", "master");
        } else if (message.contains("MAIN")) {
            result.put("detected_branch", "main");
        } else if (message.contains("CUSTOM")) {
            result.put("detected_branch", "custom-branch");
        } else {
            result.put("detected_branch", "unknown");
        }

        result.put("message", message);
        return result;
    }
}
