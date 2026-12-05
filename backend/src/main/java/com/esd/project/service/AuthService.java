package com.esd.project.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.esd.project.dto.LoginRequest;
import com.esd.project.dto.LoginResponse;
import com.esd.project.dto.SignupEmailRequest;
import com.esd.project.dto.SignupGoogleRequest;
import com.esd.project.dto.SignupResponse;
import com.esd.project.enums.LoginType;
import com.esd.project.enums.RoleType;
import com.esd.project.exception.ApiException;
import com.esd.project.model.Account;
import com.esd.project.model.Connection;
import com.esd.project.model.ConnectionData;
import com.esd.project.model.User;
import com.esd.project.model.auths.EmailConnectionData;
import com.esd.project.model.auths.GoogleOAuthConnectionData;
import com.esd.project.repository.AccountRepository;
import com.esd.project.repository.ConnectionRepository;
import com.esd.project.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private static final int BCRYPT_MAX_PASSWORD_BYTES = 72;

	private final UserRepository userRepository;
	private final AccountRepository accountRepository;
	private final ConnectionRepository connectionRepository;
	private final JwtService jwtService;
	private final GoogleIdTokenVerifier googleIdTokenVerifier;
	private final PasswordEncoder passwordEncoder;

	public AuthService(
			UserRepository userRepository,
			AccountRepository accountRepository,
			ConnectionRepository connectionRepository,
			JwtService jwtService,
			GoogleIdTokenVerifier googleIdTokenVerifier,
			PasswordEncoder passwordEncoder
	) {
		this.userRepository = userRepository;
		this.accountRepository = accountRepository;
		this.connectionRepository = connectionRepository;
		this.jwtService = jwtService;
		this.googleIdTokenVerifier = googleIdTokenVerifier;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public SignupResponse signup(SignupEmailRequest request) {
		String email = normalizeEmail(request.email());
		if (userRepository.existsByEmailIgnoreCase(email)) {
			throw new ApiException("An account with this email already exists.", 400);
		}
		if (request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES) {
			throw new ApiException("Password exceeds BCrypt's 72-byte limit.", 400);
		}

		User user = userRepository.save(new User(
				request.firstName().trim(),
				request.lastName().trim(),
				email,
				RoleType.STUDENT
		));
		Account account = accountRepository.save(new Account(user));
		EmailConnectionData emailData = new EmailConnectionData(passwordEncoder.encode(request.password()));
		connectionRepository.save(new Connection(LoginType.EMAIL, emailData, account));

		return new SignupResponse(
				user.getId(),
				user.getEmail(),
				user.getRole(),
				jwtService.createAccessToken(user),
				JwtService.TOKEN_TTL_SECONDS,
				"Signup successful."
		);
	}

	@Transactional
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
		if (passwordEncoder.upgradeEncoding(emailData.passwordHash())) {
			connection.setData(new EmailConnectionData(passwordEncoder.encode(request.password())));
		}

		User user = connection.getAccount().getUser();
		return new LoginResponse(
				user.getId(),
				user.getEmail(),
				user.getRole(),
				jwtService.createAccessToken(user),
				JwtService.TOKEN_TTL_SECONDS,
				"Login successful."
		);
	}

	@Transactional(readOnly = true)
	public LoginResponse googleLogin(SignupGoogleRequest request) {
		GoogleIdTokenVerifier.GoogleIdentity identity = googleIdTokenVerifier.verify(request.idToken());
		String email = normalizeEmail(identity.email());
		Connection connection = connectionRepository
				.findFirstByAccount_User_EmailIgnoreCaseAndType(email, LoginType.GOOGLE_OAUTH)
				.orElseThrow(() -> new ApiException("Invalid Google sign-in.", 401));

		if (!(connection.getData() instanceof GoogleOAuthConnectionData googleData)
				|| !identity.subject().equals(googleData.subject())) {
			throw new ApiException("Invalid Google sign-in.", 401);
		}

		User user = connection.getAccount().getUser();
		return new LoginResponse(
				user.getId(),
				user.getEmail(),
				user.getRole(),
				jwtService.createAccessToken(user),
				JwtService.TOKEN_TTL_SECONDS,
				"Google login successful."
		);
	}

	@Transactional
	public LoginResponse googleLoginOrSignup(SignupGoogleRequest request) {
		GoogleIdTokenVerifier.GoogleIdentity identity = googleIdTokenVerifier.verify(request.idToken());
		String email = normalizeEmail(identity.email());

		User user = userRepository.findByEmailIgnoreCase(email)
				.orElseGet(() -> userRepository.save(new User(
						identity.firstName(), identity.lastName(), email, RoleType.STUDENT)));
		Account account = accountRepository.findByUser_EmailIgnoreCase(email)
				.orElseGet(() -> accountRepository.save(new Account(user)));

		Connection googleConnection = connectionRepository
				.findFirstByAccount_User_EmailIgnoreCaseAndType(email, LoginType.GOOGLE_OAUTH)
				.orElse(null);
		if (googleConnection == null) {
			GoogleOAuthConnectionData googleData = new GoogleOAuthConnectionData(
					identity.subject(), null, null, null);
			connectionRepository.save(new Connection(LoginType.GOOGLE_OAUTH, googleData, account));
		} else if (!(googleConnection.getData() instanceof GoogleOAuthConnectionData googleData)
				|| !identity.subject().equals(googleData.subject())) {
			throw new ApiException("A different Google account is already linked to this email.", 400);
		}

		return new LoginResponse(
				user.getId(),
				user.getEmail(),
				user.getRole(),
				jwtService.createAccessToken(user),
				JwtService.TOKEN_TTL_SECONDS,
				"Google sign-in successful."
		);
	}

	private static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private static ApiException invalidCredentials() {
		return new ApiException("Invalid email or password.", 401);
	}
}
