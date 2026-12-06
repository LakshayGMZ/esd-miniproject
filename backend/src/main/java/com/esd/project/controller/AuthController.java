package com.esd.project.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import java.util.Arrays;
import java.util.List;

import com.esd.project.dto.GoogleHandoffExchangeRequest;
import com.esd.project.dto.LoginRequest;
import com.esd.project.dto.LoginResponse;
import com.esd.project.dto.SignupEmailRequest;
import com.esd.project.dto.SignupGoogleRequest;
import com.esd.project.dto.SignupResponse;
import com.esd.project.exception.ApiException;
import com.esd.project.service.AuthService;
import com.esd.project.service.GoogleLoginHandoffService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/auth")
public class AuthController {

	private final AuthService authService;
	private final GoogleLoginHandoffService handoffService;
	private final String frontendUrl;
	private final List<String> allowedOrigins;

	public AuthController(
			AuthService authService,
			GoogleLoginHandoffService handoffService,
			@Value("${app.frontend.url}") String frontendUrl,
			@Value("${app.cors.allowed-origins}") String allowedOrigins
	) {
		this.authService = authService;
		this.handoffService = handoffService;
		this.frontendUrl = frontendUrl;
		this.allowedOrigins = Arrays.stream(allowedOrigins.split(","))
				.map(AuthController::normalizeOrigin)
				.filter(origin -> !origin.isEmpty())
				.toList();
	}

	@PostMapping("/signup/email")
	public ResponseEntity<SignupResponse> signup(@Valid @RequestBody SignupEmailRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.signup(request));
	}

	@PostMapping({"/login", "/login/email"})
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@PostMapping("/login/google")
	public LoginResponse googleLogin(@Valid @RequestBody SignupGoogleRequest request) {
		return authService.googleLogin(request);
	}

	@PostMapping("/signup/google")
	public LoginResponse google(@Valid @RequestBody SignupGoogleRequest request) {
		return authService.googleLoginOrSignup(request);
	}

	@PostMapping(value = "/google/redirect/login", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	public ResponseEntity<Void> googleLoginRedirect(
			@RequestParam("credential") String credential,
			@RequestParam(name = "g_csrf_token", required = false) String formCsrfToken,
			@CookieValue(name = "g_csrf_token", required = false) String cookieCsrfToken,
			@RequestHeader(value = HttpHeaders.ORIGIN, required = false) String origin
	) {
		return handleGoogleRedirect(credential, formCsrfToken, cookieCsrfToken, origin, false);
	}

	@PostMapping(value = "/google/redirect/signup", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	public ResponseEntity<Void> googleSignupRedirect(
			@RequestParam("credential") String credential,
			@RequestParam(name = "g_csrf_token", required = false) String formCsrfToken,
			@CookieValue(name = "g_csrf_token", required = false) String cookieCsrfToken,
			@RequestHeader(value = HttpHeaders.ORIGIN, required = false) String origin
	) {
		return handleGoogleRedirect(credential, formCsrfToken, cookieCsrfToken, origin, true);
	}

	@PostMapping("/google/exchange")
	public LoginResponse exchangeGoogleHandoff(@Valid @RequestBody GoogleHandoffExchangeRequest request) {
		return handoffService.exchange(request.code());
	}

	private ResponseEntity<Void> handleGoogleRedirect(
			String credential,
			String formCsrfToken,
			String cookieCsrfToken,
			String origin,
			boolean signup
	) {
		if (!isValidGoogleRedirectRequest(formCsrfToken, cookieCsrfToken, origin)) {
			return redirectToFrontend("google_error", "sign_in_failed");
		}

		try {
			SignupGoogleRequest request = new SignupGoogleRequest(credential);
			LoginResponse loginResponse;
			if (signup) {
				loginResponse = authService.googleLoginOrSignup(request);
			} else {
				try {
					loginResponse = authService.googleLogin(request);
				} catch (ApiException exception) {
					if (!"Invalid Google sign-in.".equals(exception.getMessage())) throw exception;
					loginResponse = authService.googleLoginOrSignup(request);
				}
			}

			return redirectToFrontend("google_code", handoffService.create(loginResponse.userId()));
		} catch (ApiException exception) {
			return redirectToFrontend("google_error", "sign_in_failed");
		}
	}

	private ResponseEntity<Void> redirectToFrontend(String parameter, String value) {
		var destination = UriComponentsBuilder.fromUriString(frontendUrl)
				.queryParam(parameter, value)
				.build()
				.encode()
				.toUri();
		return ResponseEntity.status(HttpStatus.SEE_OTHER)
				.location(destination)
				.cacheControl(CacheControl.noStore())
				.build();
	}

	private static String normalizeOrigin(String origin) {
		if (origin == null) return "";
		String normalized = origin.trim();
		while (normalized.endsWith("/")) {
			normalized = normalized.substring(0, normalized.length() - 1);
		}
		return normalized;
	}

	private boolean isValidGoogleRedirectRequest(String formToken, String cookieToken, String origin) {
		if (formToken == null || formToken.isBlank()) return false;

		String normalizedOrigin = normalizeOrigin(origin);
		if (normalizedOrigin.isEmpty() || "null".equalsIgnoreCase(normalizedOrigin)) {
			return hasMatchingCsrfPair(formToken, cookieToken);
		}
		return allowedOrigins.contains(normalizedOrigin) && hasValidCsrfToken(formToken, cookieToken);
	}

	private static boolean hasValidCsrfToken(String formToken, String cookieToken) {
		if (formToken == null || formToken.isBlank()) return false;
		if (cookieToken == null || cookieToken.isBlank()) return true;
		return tokensMatch(formToken, cookieToken);
	}

	private static boolean hasMatchingCsrfPair(String formToken, String cookieToken) {
		return cookieToken != null && !cookieToken.isBlank() && tokensMatch(formToken, cookieToken);
	}

	private static boolean tokensMatch(String first, String second) {
		return MessageDigest.isEqual(
				first.getBytes(StandardCharsets.UTF_8),
				second.getBytes(StandardCharsets.UTF_8)
		);
	}
}
