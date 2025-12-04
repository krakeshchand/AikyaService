package com.rishian.aikya.controller;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.rishian.aikya.constants.Constants;
import com.rishian.aikya.dto.LoginResponseDTO;
import com.rishian.aikya.dto.LoginUserDTO;
import com.rishian.aikya.dto.LogoutMessage;
import com.rishian.aikya.dto.UsersDTO;
import com.rishian.aikya.exceptions.GlobalException;
import com.rishian.aikya.service.ILoginService;
import com.rishian.aikya.service.JwtTokenGenerator;
import com.rishian.aikya.service.MfaService;
import com.rishian.aikya.service.SessionManagementService;
import com.rishian.aikya.service.TokenBlacklistService;
import com.rishian.aikya.util.TransformationUtil;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api/identity")
public class IdentityController {

	private static final Logger log = LoggerFactory.getLogger(IdentityController.class);

	private static final String JWT_COOKIE_NAME = "ACCESS_TOKEN";
	private static final String REFRESH_COOKIE_NAME = "REFRESH_ACCESS_TOKEN";

	@Autowired
	private ILoginService service;

	@Autowired
	private SessionManagementService sessionManagementService;

	@Autowired
	private JwtTokenGenerator jwtTokenGenerator;

	@Autowired
	private TokenBlacklistService tokenBlacklistService;

	@Autowired
	private MfaService mfaService;

	@Value("${jwt.secret}")
	private String jwtSecret;

	@Autowired
	private KafkaTemplate<String, Object> kafkaTemplate;

	@Value("${kafka.topic.logoutnotification}")
	private String logoutNotificationTopic;

	@Value("${kafka.topic.logoutnotificationmobile}")
	private String logoutNotificationTopicMobile;

	@Value("${app.cookie.secure:true}")
	private boolean secureCookie;

	@Value("${app.cookie.domain:}")
	private String cookieDomain;

	@PostMapping("/login")
	public ResponseEntity<?> login(@RequestBody LoginUserDTO loginUserDto, HttpServletResponse response)
			throws JsonProcessingException {
		try {
			log.info("Enter in to the login method of IdentityController");

			LoginResponseDTO dto = service.userLogin(loginUserDto);

			// String accessToken = dto.getToken();
			// String refreshToken = jwtTokenGenerator.refreshToken(accessToken,
			// dto.getUsername());

			return TransformationUtil.getResponseEntityWithHeader(ResponseEntity.ok(dto));
		} catch (GlobalException e) {
			log.error(e.getMessage());
			return TransformationUtil.getResponseEntityWithError(new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR),
					e.getMessage());
		} catch (Exception e) {
			log.error(e.getMessage());
			return TransformationUtil.getResponseEntityWithError(new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR),
					Constants.GENERIC_ERROR_MESSAGE);
		}
	}

	@PostMapping("/logout")
	public ResponseEntity<?> logout(HttpServletRequest request, @RequestParam(required = false) String id,
			@RequestParam(required = false) String env, @RequestParam(required = false) String type) {
		try {

			String token = extractTokenFromRequest(request);

			log.info("Received token: {}", token);
			String username = null;

			if (token != null) {
				try {
					Claims claims = Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(token).getBody();
					log.info("Parsed claims: {}", claims);
					username = claims.getSubject();
					log.info("Username from token: {}", username);
					// Blacklist the token immediately
					tokenBlacklistService.blacklistToken(token);
					log.info("Token blacklisted for user: {}", username);
				} catch (Exception e) {
					log.warn("Could not extract username from token during logout", e);
				}
			}

			if (username == null) {
				Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
				if (authentication != null) {
					username = authentication.getName();
				}
			}

			if (username != null) {
				sessionManagementService.invalidateSession(username);
				log.info("User logged out: {}", username);
			}

			SecurityContextHolder.clearContext();

			Map<String, String> response = new HashMap<>();
			response.put("message", "Logged out successfully");
			response.put("status", "success");

			LogoutMessage logoutMessage = new LogoutMessage(id, env, type);
			log.info("Sending Kafka logout notification: {}", logoutMessage);
			kafkaTemplate.send(logoutNotificationTopic, logoutMessage);

			return ResponseEntity.ok(response);

		} catch (Exception e) {
			log.error("Error during logout", e);
			Map<String, String> response = new HashMap<>();
			response.put("message", "Logout completed with warnings");
			response.put("error", e.getMessage());
			response.put("status", "partial_success");
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
		}
	}

	@GetMapping("/refresh")
	public ResponseEntity<?> refreshToken(HttpServletRequest request) {
		try {
			String token = extractTokenFromRequest(request);

			if (token == null) {
				return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No token provided"));
			}

			Claims claims = Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(token).getBody();
			String username = claims.getSubject();

			if (!sessionManagementService.isSessionValid(username)) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
						.body(Map.of("error", "Session expired", "message", "Please login again"));
			}

			String refreshedToken = jwtTokenGenerator.refreshToken(token, username);

			if (refreshedToken != null) {
				Map<String, Object> response = new HashMap<>();
				response.put("token", refreshedToken);
				response.put("message", "Token refreshed successfully");
				response.put("remainingMinutes", sessionManagementService.getSessionRemainingMinutes(username));
				return ResponseEntity.ok(response);
			} else {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
						.body(Map.of("error", "Unable to refresh token", "message", "Please login again"));
			}

		} catch (Exception e) {
			log.error("Error during token refresh", e);
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(Map.of("error", "Token refresh failed", "message", "Please login again"));
		}
	}

	@GetMapping("/status")
	public ResponseEntity<?> getSessionStatus(HttpServletRequest request) {
		try {
			log.info("Enter in to the status method of IdentityController");
			String token = extractTokenFromRequest(request);

			if (token == null) {
				return TransformationUtil.getResponseEntityWithHeader(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
						.body(Map.of("active", false, "message", "No token provided")));
			}

			Claims claims = Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(token).getBody();
			String username = claims.getSubject();

			boolean isValid = sessionManagementService.isSessionValid(username);
			long remainingMinutes = sessionManagementService.getSessionRemainingMinutes(username);

			Map<String, Object> response = new HashMap<>();
			response.put("active", isValid);
			response.put("username", username);
			response.put("remainingMinutes", remainingMinutes);
			log.info("Enter in to the status method of IdentityController -> isValid : {} ", isValid);
			if (isValid) {
				SessionManagementService.UserSession session = sessionManagementService.getSession(username);
				if (session != null) {
					response.put("sessionStart", session.getSessionStart());
					response.put("lastActivity", session.getLastActivity());
				}
			}
			return TransformationUtil.getResponseEntityWithHeader(ResponseEntity.ok(response));

		} catch (Exception e) {
			log.error("Error checking session status", e);
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(Map.of("active", false, "error", "Invalid token"));
		}
	}

	@GetMapping("/extend")
	public ResponseEntity<?> extendSession(HttpServletRequest request) {
		try {
			String token = extractTokenFromRequest(request);

			if (token == null) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
						.body(Map.of("success", false, "message", "No token provided"));
			}

			Claims claims = Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(token).getBody();
			String username = claims.getSubject();

			if (!sessionManagementService.isSessionValid(username)) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
						.body(Map.of("success", false, "message", "Session expired"));
			}

			sessionManagementService.updateLastActivity(username);
			long remainingMinutes = sessionManagementService.getSessionRemainingMinutes(username);

			Map<String, Object> response = new HashMap<>();
			response.put("success", true);
			response.put("message", "Session extended successfully");
			response.put("remainingMinutes", remainingMinutes);

			return ResponseEntity.ok(response);

		} catch (Exception e) {
			log.error("Error extending session", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(Map.of("success", false, "error", "Failed to extend session"));
		}
	}

	@GetMapping("/count")
	public ResponseEntity<?> getActiveSessionsCount() {
		try {
			int count = sessionManagementService.getActiveSessionCount();
			Map<String, Object> response = new HashMap<>();
			response.put("activeSessionsCount", count);
			response.put("timestamp", System.currentTimeMillis());

			return ResponseEntity.ok(response);

		} catch (Exception e) {
			log.error("Error getting active sessions count", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(Map.of("error", "Failed to get sessions count"));
		}
	}

	// 1. Endpoint to initiate MFA Setup
	@GetMapping("/mfa/setup")
	public ResponseEntity<?> setupMfa(HttpServletRequest request) {
		// Note: ensure extractUsername is secure or token based
		String bearerToken = extractTokenFromRequest(request);
		String username = null;
		if (bearerToken != null) {
			username = jwtTokenGenerator.getUsernameFromToken(bearerToken);
		}

		if (username == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User must be logged in to setup MFA");
		}

		MfaService.MfaSetupDTO data = mfaService.generateMfaSetup(username);
		return ResponseEntity.ok(data);
	}

	// 2. Endpoint to Confirm MFA Setup
	@PostMapping("/mfa/enable")
	public ResponseEntity<?> enableMfa(@RequestBody Map<String, String> payload, HttpServletResponse response) {
		// This part assumes you have logic to handle the DB update as per original request context
		String secret = payload.get("secret");
		String codeStr = payload.get("code");
		String tempToken = payload.get("tempToken"); // <--- MUST READ TEMP TOKEN

		if (codeStr == null || tempToken == null) {
			return ResponseEntity.badRequest().body("Code and Token are required");
		}

		// 1. Validate Session
		if (!jwtTokenGenerator.validatePreAuthToken(tempToken)) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or Expired Session");
		}
		String username = jwtTokenGenerator.getUsernameFromToken(tempToken);
		int code = Integer.parseInt(codeStr);

		if (mfaService.validateCode(secret, code)) {
			// 1. Get the current logged-in user
			LoginResponseDTO finalResponse = null;
			// 2. Call your service to update the User's DB record
			// You need to implement this method in your service
			service.enableUserMfa(username, secret);
			// 4. AUTO-LOGIN Logic (Copied from verifyMfa)
			UsersDTO user = service.fetchUserContext(username);
			try {
				finalResponse = service.finishLogin(user);
			} catch (JsonMappingException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (JsonProcessingException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}

			// Set Cookies
			String accessToken = finalResponse.getToken();
			String refreshToken = jwtTokenGenerator.refreshToken(accessToken, username);

			setTokenCookie(response, JWT_COOKIE_NAME, accessToken, 900);
			setTokenCookie(response, REFRESH_COOKIE_NAME, refreshToken, 1800);
			return TransformationUtil.getResponseEntityWithHeader(ResponseEntity.ok(finalResponse));
		}
		return ResponseEntity.badRequest().body("Invalid Code");
	}

	// 3. Endpoint to Verify MFA during Login (Second factor)
	@PostMapping("/mfa/verify")
	public ResponseEntity<?> verifyMfaLogin(@RequestBody Map<String, String> payload, HttpServletResponse response) {
		try {
			String tempToken = payload.get("tempToken");
			String codeStr = payload.get("code");

			if (tempToken == null || codeStr == null) {
				return ResponseEntity.badRequest().body("Missing token or code");
			}

			int code = Integer.parseInt(codeStr);

			// 1. Validate the Temporary Token
			if (!jwtTokenGenerator.validatePreAuthToken(tempToken)) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or Expired Session");
			}

			// 2. Extract Username
			String username = jwtTokenGenerator.getUsernameFromToken(tempToken);

			// 3. Fetch the User Context (Compiles now because ILoginService has this
			// method)
			UsersDTO user = service.fetchUserContext(username);

			if (user == null) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User not found");
			}else {
				user.setUsername(username);
			}

			// 4. Validate the OTP Code against the User's Secret
			if (mfaService.validateCode(user.getMfaSecret(), code)) {

				// 5. SUCCESS! Generate the Final Response (Compiles now because ILoginService has this method)
				LoginResponseDTO finalResponse = service.finishLogin(user);

				// 6. Set Cookies
				String accessToken = finalResponse.getToken();
				String refreshToken = jwtTokenGenerator.refreshToken(accessToken, username);

				setTokenCookie(response, JWT_COOKIE_NAME, accessToken, 900);
				setTokenCookie(response, REFRESH_COOKIE_NAME, refreshToken, 1800);

				// Clear token from body to rely on cookies (optional, based on your preference)
				// finalResponse.setToken("");

				return TransformationUtil.getResponseEntityWithHeader(ResponseEntity.ok(finalResponse));
			}

			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid OTP Code");

		} catch (Exception e) {
			log.error("MFA Verification failed", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Verification failed");
		}
	}

	private String extractTokenFromRequest(HttpServletRequest request) {
		String bearerToken = request.getHeader("Authorization");
		if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
			return bearerToken.substring(7);
		}
		return null;
	}

	private void setTokenCookie(HttpServletResponse response, String name, String value, int maxAge) {
		Cookie cookie = new Cookie(name, value);
		cookie.setHttpOnly(true);
		cookie.setSecure(secureCookie);
		cookie.setPath("/");
		cookie.setMaxAge(maxAge);
		cookie.setAttribute("SameSite", "Lax");
		if (cookieDomain != null && !cookieDomain.isEmpty()) {
			cookie.setDomain(cookieDomain);
		}
		response.addCookie(cookie);
	}
}