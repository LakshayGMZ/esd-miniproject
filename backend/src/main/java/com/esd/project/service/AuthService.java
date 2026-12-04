package com.esd.project.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.esd.project.dto.LoginRequest;
import com.esd.project.dto.LoginResponse;
import com.esd.project.dto.SignupRequest;
import com.esd.project.dto.SignupResponse;
import com.esd.project.enums.LoginType;
import com.esd.project.enums.RoleType;
import com.esd.project.exception.ApiException;
import com.esd.project.model.Account;
import com.esd.project.model.Connection;
import com.esd.project.model.ConnectionData;
import com.esd.project.model.User;
import com.esd.project.model.auths.EmailConnectionData;
import com.esd.project.repository.AccountRepository;
import com.esd.project.repository.ConnectionRepository;
import com.esd.project.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private static final int BCRYPT_MAX_PASSWORD_BYTES = 72;

	private final UserRepository userRepository;
	private final AccountRepository accountRepository;
	private final ConnectionRepository connectionRepository;
	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public AuthService(
			UserRepository userRepository,
			AccountRepository accountRepository,
			ConnectionRepository connectionRepository
	) {
		this.userRepository = userRepository;
		this.accountRepository = accountRepository;
		this.connectionRepository = connectionRepository;
	}

	@Transactional
	public SignupResponse signup(SignupRequest request) {
		String email = normalizeEmail(request.email());
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new ApiException("An account with this email already exists.", 409);
		}
		if (request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES) {
			throw new ApiException("Password exceeds BCrypt's 72-byte limit.", 400);
		}

		User user = userRepository.save(new User(
				request.firstName().trim(),
				request.lastName().trim(),
				email,
				RoleType.USER
		));
		Account account = accountRepository.save(new Account(user));
		EmailConnectionData emailData = new EmailConnectionData(passwordEncoder.encode(request.password()));
		connectionRepository.save(new Connection(LoginType.EMAIL, emailData, account));

		return new SignupResponse(user.getId(), user.getEmail(), user.getRole(), "Signup successful.");
	}

	@Transactional(readOnly = true)
	public LoginResponse login(LoginRequest request) {
		String email = normalizeEmail(request.email());
		Connection connection = connectionRepository
				.findFirstByAccount_User_EmailIgnoreCaseAndType(email, LoginType.EMAIL)
				.orElseThrow(() -> invalidCredentials());

		ConnectionData connectionData = connection.getData();
		if (!(connectionData instanceof EmailConnectionData emailData)
				|| !passwordEncoder.matches(request.password(), emailData.passwordHash())) {
			throw invalidCredentials();
		}

		User user = connection.getAccount().getUser();
		return new LoginResponse(user.getId(), user.getEmail(), user.getRole(), "Login successful.");
	}

	private static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private static ApiException invalidCredentials() {
		return new ApiException("Invalid email or password.", 401);
	}
}
