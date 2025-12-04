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

/**
 * Service to manage user sessions and handle automatic logout after inactivity
 */
@Service
public class SessionManagementService {

	private static final Logger logger = LoggerFactory.getLogger(SessionManagementService.class);

	@Value("${jwt.session.timeout.hours:12}")
	private long sessionTimeoutHours;

	@Value("${jwt.session.cleanup.interval.minutes:30}")
	private long cleanupIntervalMinutes;

	@Value("${jwt.session.timeout.minutes:30}")
	private long sessionTimeoutMinutes;

	// In-memory session storage (consider using Redis for production)
	private final Map<String, UserSession> activeSessions = new ConcurrentHashMap<>();

	private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

	/**
	 * Inner class to represent user session data
	 */
	public static class UserSession {
		private String username;
		private String token;
		private LocalDateTime sessionStart;
		private LocalDateTime lastActivity;
		private LocalDateTime expirationTime;
		private boolean active;

		public UserSession(String username, String token, Date expiration) {
			this.username = username;
			this.token = token;
			this.sessionStart = LocalDateTime.now();
			this.lastActivity = LocalDateTime.now();
			this.expirationTime = expiration.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
			this.active = true;
		}

		// Getters and setters
		public String getUsername() {
			return username;
		}

		public String getToken() {
			return token;
		}

		public LocalDateTime getSessionStart() {
			return sessionStart;
		}

		public LocalDateTime getLastActivity() {
			return lastActivity;
		}

		public LocalDateTime getExpirationTime() {
			return expirationTime;
		}

		public boolean isActive() {
			return active;
		}

		public void setToken(String token) {
			this.token = token;
		}

		public void setLastActivity(LocalDateTime lastActivity) {
			this.lastActivity = lastActivity;
		}

		public void setExpirationTime(LocalDateTime expirationTime) {
			this.expirationTime = expirationTime;
		}

		public void setActive(boolean active) {
			this.active = active;
		}
	}

	/**
	 * Initialize the cleanup scheduler
	 */
	public void init() {
		// Schedule cleanup task to run every configured interval
		scheduler.scheduleAtFixedRate(this::cleanupExpiredSessions, cleanupIntervalMinutes, cleanupIntervalMinutes,
				TimeUnit.MINUTES);

		logger.info("Session management service initialized with {}h timeout and {}min cleanup interval",
				sessionTimeoutHours, cleanupIntervalMinutes);
	}

	/**
	 * Create a new session for a user
	 */
	public void createSession(String username, String token, Date expiration) {
		// Invalidate any existing session for this user
		invalidateSession(username);

		UserSession session = new UserSession(username, token, expiration);
		activeSessions.put(username, session);

		logger.info("Created new session for user: {}", username);
	}

	/**
	 * Update existing session with new token and expiration
	 */
	public void updateSession(String username, String newToken, Date newExpiration) {
		UserSession session = activeSessions.get(username);
		if (session != null && session.isActive()) {
			session.setToken(newToken);
			session.setLastActivity(LocalDateTime.now());
			session.setExpirationTime(newExpiration.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime());

			logger.debug("Updated session for user: {}", username);
		}
	}

	/**
	 * Update last activity timestamp for a user
	 */
	public void updateLastActivity(String username) {
		UserSession session = activeSessions.get(username);
		if (session != null && session.isActive()) {
			session.setLastActivity(LocalDateTime.now());
			logger.debug("Updated last activity for user: {}", username);
		}
	}

	/**
	 * Check if a user's session is valid (not expired and active)
	 */
	public boolean isSessionValid(String username) {
		UserSession session = activeSessions.get(username);
		if (session == null || !session.isActive()) {
			return false;
		}

		LocalDateTime now = LocalDateTime.now();

		// Check if session has expired
		if (now.isAfter(session.getExpirationTime())) {
			invalidateSession(username);
			return false;
		}

		// Check for inactivity timeout (12 hours of inactivity)
		LocalDateTime inactivityThreshold = session.getLastActivity().plusMinutes((long) (sessionTimeoutMinutes));
		if (now.isAfter(inactivityThreshold)) {
			invalidateSession(username);
			logger.info("Session expired due to inactivity for user: {}", username);
			return false;
		}

		return true;
	}

	/**
	 * Invalidate a user's session
	 */
	public void invalidateSession(String username) {
		UserSession session = activeSessions.get(username);
		if (session != null) {
			session.setActive(false);
			activeSessions.remove(username);
			logger.info("Invalidated session for user: {}", username);
		}
	}

	/**
	 * Get session information for a user
	 */
	public UserSession getSession(String username) {
		return activeSessions.get(username);
	}

	/**
	 * Check if user has an active session
	 */
	public boolean hasActiveSession(String username) {
		return isSessionValid(username);
	}

	/**
	 * Get the remaining time for a session in minutes
	 */
	public long getSessionRemainingMinutes(String username) {
		UserSession session = activeSessions.get(username);
		if (session == null || !session.isActive()) {
			return 0;
		}

		LocalDateTime now = LocalDateTime.now();
		LocalDateTime inactivityThreshold = session.getLastActivity().plusHours(sessionTimeoutHours);

		if (now.isAfter(inactivityThreshold)) {
			return 0;
		}

		return java.time.Duration.between(now, inactivityThreshold).toMinutes();
	}

	/**
	 * Cleanup expired sessions (scheduled task)
	 */
	private void cleanupExpiredSessions() {
		LocalDateTime now = LocalDateTime.now();
		AtomicInteger cleanedCount = new AtomicInteger(0);

		activeSessions.entrySet().removeIf(entry -> {
			UserSession session = entry.getValue();

			// Remove if session expired or inactive for too long
			if (!session.isActive() || now.isAfter(session.getExpirationTime())
					|| now.isAfter(session.getLastActivity().plusMinutes(sessionTimeoutMinutes))) {

				cleanedCount.incrementAndGet();
				return true;
			}
			return false;
		});

		if (cleanedCount.get() > 0) {
			logger.info("Cleaned up {} expired sessions", cleanedCount);
		}
	}

	/**
	 * Get total number of active sessions
	 */
	public int getActiveSessionCount() {
		return activeSessions.size();
	}

	/**
	 * Shutdown the service
	 */
	public void shutdown() {
		scheduler.shutdown();
		activeSessions.clear();
		logger.info("Session management service shutdown");
	}
}