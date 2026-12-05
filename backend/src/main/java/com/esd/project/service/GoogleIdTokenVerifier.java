package com.esd.project.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;

import com.esd.project.exception.ApiException;

@Service
public class GoogleIdTokenVerifier {

	private static final String GOOGLE_JWK_SET_URI = "https://www.googleapis.com/oauth2/v3/certs";
	private static final String GOOGLE_ISSUER = "https://accounts.google.com";

	private final String clientId;
	private final JwtDecoder decoder;

	public GoogleIdTokenVerifier(@Value("${google.client-id:}") String clientId) {
		this.clientId = clientId.trim();
		this.decoder = this.clientId.isEmpty() ? null : createDecoder(this.clientId);
	}

	public GoogleIdentity verify(String idToken) {
		if (decoder == null) {
			throw new ApiException("Google sign-in is not configured.", 503);
		}

		final Jwt jwt;
		try {
			jwt = decoder.decode(idToken);
		} catch (JwtException exception) {
			throw new ApiException("Invalid Google ID token.", 401);
		}

		String email = jwt.getClaimAsString("email");
		String subject = jwt.getSubject();
		if (email == null || email.isBlank() || subject == null || subject.isBlank()
				|| !Boolean.TRUE.equals(jwt.getClaim("email_verified"))) {
			throw new ApiException("Google must provide a verified email address.", 401);
		}

		return new GoogleIdentity(
				subject,
				email,
				firstNonBlank(jwt.getClaimAsString("given_name"), "Google"),
				firstNonBlank(jwt.getClaimAsString("family_name"), "User")
		);
	}

	private JwtDecoder createDecoder(String clientId) {
		NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withJwkSetUri(GOOGLE_JWK_SET_URI).build();
		OAuth2TokenValidator<Jwt> audienceValidator = jwt -> jwt.getAudience().contains(clientId)
				? OAuth2TokenValidatorResult.success()
				: OAuth2TokenValidatorResult.failure(new OAuth2Error(
						"invalid_token",
						"Google ID token audience does not match this application.",
						null
				));
		jwtDecoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				JwtValidators.createDefaultWithIssuer(GOOGLE_ISSUER),
				audienceValidator
		));
		return jwtDecoder;
	}

	private static String firstNonBlank(String value, String fallback) {
		return value == null || value.isBlank() ? fallback : value;
	}

	public record GoogleIdentity(String subject, String email, String firstName, String lastName) {
	}
}
