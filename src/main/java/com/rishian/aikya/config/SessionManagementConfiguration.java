package com.rishian.aikya.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.rishian.aikya.service.SessionManagementService;
import com.rishian.aikya.service.TokenBlacklistService;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * Configuration class for session management
 */
@Configuration
@EnableScheduling
@ConfigurationProperties(prefix = "jwt.session")
public class SessionManagementConfiguration {
    
    private static final Logger logger = LoggerFactory.getLogger(SessionManagementConfiguration.class);
    
    @Autowired
    private SessionManagementService sessionManagementService;
    
    @Autowired
    private TokenBlacklistService tokenBlacklistService;
    
    // Configuration properties (will be injected from application.properties)
    private long timeoutHours = 12;
    private long cleanupIntervalMinutes = 30;
    private boolean refreshOnActivity = true;
    private long warningThresholdMinutes = 60;
    private long maxIdleMinutes = 720;
    
    /**
     * Initialize session management service after bean creation
     */
    @PostConstruct
    public void init() {
        logger.info("Initializing session management with configuration:");
        logger.info("- Session timeout: {} hours", timeoutHours);
        logger.info("- Cleanup interval: {} minutes", cleanupIntervalMinutes);
        logger.info("- Refresh on activity: {}", refreshOnActivity);
        logger.info("- Warning threshold: {} minutes", warningThresholdMinutes);
        logger.info("- Max idle time: {} minutes", maxIdleMinutes);
        
        sessionManagementService.init();
        tokenBlacklistService.init();
    }
    
    /**
     * Cleanup when application shuts down
     */
    @PreDestroy
    public void destroy() {
        logger.info("Shutting down session management service");
        sessionManagementService.shutdown();
        tokenBlacklistService.shutdown();
    }
    
    // Getters and setters for configuration properties
    public long getTimeoutHours() {
        return timeoutHours;
    }
    
    public void setTimeoutHours(long timeoutHours) {
        this.timeoutHours = timeoutHours;
    }
    
    public long getCleanupIntervalMinutes() {
        return cleanupIntervalMinutes;
    }
    
    public void setCleanupIntervalMinutes(long cleanupIntervalMinutes) {
        this.cleanupIntervalMinutes = cleanupIntervalMinutes;
    }
    
    public boolean isRefreshOnActivity() {
        return refreshOnActivity;
    }
    
    public void setRefreshOnActivity(boolean refreshOnActivity) {
        this.refreshOnActivity = refreshOnActivity;
    }
    
    public long getWarningThresholdMinutes() {
        return warningThresholdMinutes;
    }
    
    public void setWarningThresholdMinutes(long warningThresholdMinutes) {
        this.warningThresholdMinutes = warningThresholdMinutes;
    }
    
    public long getMaxIdleMinutes() {
        return maxIdleMinutes;
    }
    
    public void setMaxIdleMinutes(long maxIdleMinutes) {
        this.maxIdleMinutes = maxIdleMinutes;
    }
}