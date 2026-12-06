package com.esd.project.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import com.esd.project.dto.LoginResponse;
import com.esd.project.exception.ApiException;
import com.esd.project.model.GoogleLoginHandoff;
import com.esd.project.model.User;
import com.esd.project.repository.GoogleLoginHandoffRepository;
import com.esd.project.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoogleLoginHandoffService {

	private static final Duration HANDOFF_TTL = Duration.ofMinutes(2);

	private final GoogleLoginHandoffRepository handoffRepository;
	private final UserRepository userRepository;
	private final JwtService jwtService;
	private final SecureRandom secureRandom = new SecureRandom();

	public GoogleLoginHandoffService(
			GoogleLoginHandoffRepository handoffRepository,
			UserRepository userRepository,
			JwtService jwtService
	) {
		this.handoffRepository = handoffRepository;
		this.userRepository = userRepository;
		this.jwtService = jwtService;
	}

	@Transactional
	public String create(Long userId) {
		Instant now = Instant.now();
		handoffRepository.deleteAllByExpiresAtBefore(now);
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ApiException("Google sign-in failed.", 401));

		byte[] randomBytes = new byte[32];
		secureRandom.nextBytes(randomBytes);
		String code = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
		handoffRepository.save(new GoogleLoginHandoff(hash(code), user, now.plus(HANDOFF_TTL)));
		return code;
	}

	@Transactional
	public LoginResponse exchange(String code) {
		if (code == null || code.isBlank() || code.length() > 128) {
			throw invalidCode();
		}

		GoogleLoginHandoff handoff = handoffRepository
				.findValidForUpdate(hash(code), Instant.now())
				.orElseThrow(GoogleLoginHandoffService::invalidCode);
		User user = handoff.getUser();
		handoffRepository.delete(handoff);

		return new LoginResponse(
				user.getId(),
				user.getEmail(),
				user.getRole(),
				jwtService.createAccessToken(user),
				JwtService.TOKEN_TTL_SECONDS,
				"Google sign-in successful."
		);
	}

	private static String hash(String code) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(code.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is not available.", exception);
		}
	}

	private static ApiException invalidCode() {
		return new ApiException("Google sign-in code is invalid or expired.", 401);
	}
}
