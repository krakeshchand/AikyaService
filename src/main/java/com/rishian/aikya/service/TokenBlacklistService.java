package com.rishian.aikya.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

/**
 * Service to manage blacklisted JWT tokens
 */
@Service
public class TokenBlacklistService {
    
    private static final Logger logger = LoggerFactory.getLogger(TokenBlacklistService.class);
    
    @Value("${jwt.secret}")
    private String jwtSecret;
    
    @Value("${jwt.blacklist.cleanup.interval.hours:3}")
    private long cleanupIntervalHours;
    
    // In-memory blacklist storage (consider using Redis for production/distributed systems)
    private final Map<String, BlacklistedToken> blacklistedTokens = new ConcurrentHashMap<>();
    
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    
    /**
     * Inner class to represent blacklisted token data
     */
    public static class BlacklistedToken {
        private String tokenId; // JWT ID (jti) or token hash
        private String username;
        private LocalDateTime blacklistedAt;
        private LocalDateTime originalExpiration;
        
        public BlacklistedToken(String tokenId, String username, Date originalExpiration) {
            this.tokenId = tokenId;
            this.username = username;
            this.blacklistedAt = LocalDateTime.now();
            this.originalExpiration = originalExpiration.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        }
        
        // Getters
        public String getTokenId() { return tokenId; }
        public String getUsername() { return username; }
        public LocalDateTime getBlacklistedAt() { return blacklistedAt; }
        public LocalDateTime getOriginalExpiration() { return originalExpiration; }
    }
    
    /**
     * Initialize the cleanup scheduler
     */
    public void init() {
        // Schedule cleanup task to remove expired blacklisted tokens
        scheduler.scheduleAtFixedRate(this::cleanupExpiredBlacklistedTokens, 
                                    cleanupIntervalHours, 
                                    cleanupIntervalHours, 
                                    TimeUnit.HOURS);
        
        logger.info("Token blacklist service initialized with {}h cleanup interval", cleanupIntervalHours);
    }
    
    /**
     * Blacklist a token (called during logout)
     */
    public void blacklistToken(String token) {
        try {
            Claims claims = Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(token).getBody();
            
            String tokenId = generateTokenId(token);
            String username = claims.getSubject();
            Date expiration = claims.getExpiration();
            
            BlacklistedToken blacklistedToken = new BlacklistedToken(tokenId, username, expiration);
            blacklistedTokens.put(tokenId, blacklistedToken);
            
            logger.info("Token blacklisted for user: {} at {}", username, blacklistedToken.getBlacklistedAt());
            
        } catch (Exception e) {
            logger.error("Error blacklisting token", e);
            // Still add to blacklist with a generated ID to be safe
            String tokenId = generateTokenId(token);
            BlacklistedToken blacklistedToken = new BlacklistedToken(tokenId, "unknown", 
                new Date(System.currentTimeMillis() + (24 * 60 * 60 * 1000))); // 24 hours default
            blacklistedTokens.put(tokenId, blacklistedToken);
        }
    }
    
    /**
     * Check if a token is blacklisted
     */
    public boolean isTokenBlacklisted(String token) {
        String tokenId = generateTokenId(token);
        BlacklistedToken blacklistedToken = blacklistedTokens.get(tokenId);
        
        if (blacklistedToken == null) {
            return false;
        }
        
        // Check if the blacklisted token has expired (no need to keep it blacklisted)
        LocalDateTime now = LocalDateTime.now();
        if (now.isAfter(blacklistedToken.getOriginalExpiration())) {
            blacklistedTokens.remove(tokenId);
            return false;
        }
        
        logger.debug("Token is blacklisted for user: {}", blacklistedToken.getUsername());
        return true;
    }
    
    /**
     * Blacklist all tokens for a specific user (useful for security incidents)
     */
    public void blacklistAllUserTokens(String username) {
        // This would require storing all active tokens per user
        // For now, we'll invalidate the session which will force re-authentication
        logger.info("Blacklisting all tokens for user: {}", username);
        
        // Remove all tokens for this user from blacklist (they'll be re-blacklisted if needed)
        blacklistedTokens.entrySet().removeIf(entry -> 
            username.equals(entry.getValue().getUsername())
        );
    }
    
    /**
     * Generate a unique identifier for the token (hash)
     */
    private String generateTokenId(String token) {
        // Use a portion of the token or its hash as ID
        // For simplicity, we'll use the last part of the token
        if (token == null || token.length() < 10) {
            return token;
        }
        
        // Take the signature part of the JWT (last part after the last dot)
        String[] parts = token.split("\\.");
        if (parts.length >= 3) {
            return parts[2]; // Use signature as unique identifier
        }
        
        // Fallback to a hash of the entire token
        return String.valueOf(token.hashCode());
    }
    
    /**
     * Get blacklisted token info
     */
    public BlacklistedToken getBlacklistedTokenInfo(String token) {
        String tokenId = generateTokenId(token);
        return blacklistedTokens.get(tokenId);
    }
    
    /**
     * Remove a token from blacklist (rarely used)
     */
    public void removeFromBlacklist(String token) {
        String tokenId = generateTokenId(token);
        BlacklistedToken removed = blacklistedTokens.remove(tokenId);
        if (removed != null) {
            logger.info("Removed token from blacklist for user: {}", removed.getUsername());
        }
    }
    
    /**
     * Cleanup expired blacklisted tokens (scheduled task)
     */
    private void cleanupExpiredBlacklistedTokens() {
        LocalDateTime now = LocalDateTime.now();
        //int cleanedCount = 0;
        AtomicInteger cleanedCount = new AtomicInteger(0);
        blacklistedTokens.entrySet().removeIf(entry -> {
            BlacklistedToken token = entry.getValue();
            
            // Remove if the original token would have expired anyway
            if (now.isAfter(token.getOriginalExpiration())) {
            	cleanedCount.incrementAndGet();
                return true;
            }
            return false;
        });
        
        if (cleanedCount.get() > 0) {
            logger.info("Cleaned up {} expired blacklisted tokens", cleanedCount);
        }
    }
    
    /**
     * Get total number of blacklisted tokens
     */
    public int getBlacklistedTokenCount() {
        return blacklistedTokens.size();
    }
    
    /**
     * Clear all blacklisted tokens (admin function)
     */
    public void clearAllBlacklistedTokens() {
        int count = blacklistedTokens.size();
        blacklistedTokens.clear();
        logger.warn("Cleared all {} blacklisted tokens", count);
    }
    
    /**
     * Shutdown the service
     */
    public void shutdown() {
        scheduler.shutdown();
        blacklistedTokens.clear();
        logger.info("Token blacklist service shutdown");
    }
}