package com.rishian.aikya.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

// CRITICAL: These imports must be present for the code to compile
import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorConfig;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;

@Service
public class MfaService {

	private static final Logger log = LoggerFactory.getLogger(MfaService.class);
	private static final String ISSUER = "WorkShine"; // Your App Name
	// 'final' ensures this variable is always set in the constructor
	private final GoogleAuthenticator gAuth;

	// Constructor: Configure the authenticator to allow for time drift
	public MfaService() {
		// This Builder class comes from GoogleAuthenticatorConfig
		GoogleAuthenticatorConfig config = new GoogleAuthenticatorConfig.GoogleAuthenticatorConfigBuilder()
				.setTimeStepSizeInMillis(30000) // 30-second time steps (Standard TOTP)
				.setWindowSize(3) // Allow 3 steps of variance (approx 1.5 mins drift tolerance)
				.build();

		this.gAuth = new GoogleAuthenticator(config);
	}

	// 1. Generate a Secret and QR Code URL for setup
	public MfaSetupDTO generateMfaSetup(String email) {
		final GoogleAuthenticatorKey key = gAuth.createCredentials();
		String secret = key.getKey();

		// FORMATTING FOR MICROSOFT & GOOGLE COMPATIBILITY:
		// The format "otpauth://totp/Issuer:Account?secret=...&issuer=Issuer"
		// ensures Microsoft Auth displays it cleanly as "WorkShine (email)"
		String qrCodeData = String.format("otpauth://totp/%s:%s?secret=%s&issuer=%s&algorithm=SHA1&digits=6&period=30",
				ISSUER, email, secret, ISSUER);

		return new MfaSetupDTO(secret, qrCodeData);
	}

	// 2. Validate the code entered by the user
	public boolean validateCode(String secret, int code) {
		if (secret == null)
			return false;

		// Sanitize the secret: remove whitespace which often causes validation failures
		String sanitizedSecret = secret.trim().replace(" ", "");

		// Optional: Add logs to see exactly what is being validated
		return gAuth.authorize(sanitizedSecret, code);
	}

	// DTO for Setup
	public static class MfaSetupDTO {
		public String secret;
		public String qrCodeUri;

		public MfaSetupDTO(String secret, String qrCodeUri) {
			this.secret = secret;
			this.qrCodeUri = qrCodeUri;
		}
	}
}