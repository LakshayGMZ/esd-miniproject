package com.esd.project.controller;


import com.esd.project.dto.GoogleIdTokenRequest;
import com.esd.project.dto.LoginRequest;
import com.esd.project.dto.LoginResponse;
import com.esd.project.dto.SignupGoogleRequest;
import com.esd.project.dto.SignupResponse;
import com.esd.project.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/signup/email")
	public ResponseEntity<SignupResponse> signup(@Valid @RequestBody SignupGoogleRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.signup(request));
	}

	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@PostMapping("/signup/google")
	public LoginResponse google(@Valid @RequestBody GoogleIdTokenRequest request) {
		return authService.googleLoginOrSignup(request);
	}
}
