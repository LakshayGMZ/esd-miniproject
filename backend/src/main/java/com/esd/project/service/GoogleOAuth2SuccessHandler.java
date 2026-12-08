package com.esd.project.service;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.esd.project.enums.RoleType;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class GoogleOAuth2SuccessHandler implements AuthenticationSuccessHandler {

	private final AuthService authService;
	private final String frontendUrl;

	public GoogleOAuth2SuccessHandler(
			AuthService authService,
			@Value("${app.frontend.url}") String frontendUrl
	) {
		this.authService = authService;
		this.frontendUrl = frontendUrl;
	}

	@Override
	public void onAuthenticationSuccess(
			HttpServletRequest request,
			HttpServletResponse response,
			Authentication authentication
	) throws IOException, ServletException {
		try {
			if (!(authentication.getPrincipal() instanceof OidcUser oidcUser)) {
				throw new IllegalStateException("Google did not return an OpenID Connect user.");
			}

			var login = authService.googleSignIn(oidcUser.getIdToken().getTokenValue());
			if (login.role() == RoleType.STUDENT) {
				String fragment = "role=STUDENT&name=" + encode(userName(oidcUser, login.email()))
						+ "&email=" + encode(login.email());
				redirect(response, fragment);
				return;
			}

			String fragment = "access_token=" + encode(login.accessToken())
					+ "&email=" + encode(login.email());
			redirect(response, fragment);
		} catch (RuntimeException exception) {
			redirect(response, "google_error=sign_in_failed");
		} finally {
			SecurityContextHolder.clearContext();
			invalidateSession(request);
		}
	}

	public void onFailure(HttpServletRequest request, HttpServletResponse response) throws IOException {
		invalidateSession(request);
		redirect(response, "google_error=sign_in_failed");
	}

	private void redirect(HttpServletResponse response, String fragment) throws IOException {
		String destination = UriComponentsBuilder.fromUriString(frontendUrl)
				.fragment(fragment)
				.build(true)
				.toUriString();
		response.setHeader("Cache-Control", "no-store");
		response.setHeader("Pragma", "no-cache");
		response.setStatus(HttpServletResponse.SC_SEE_OTHER);
		response.setHeader("Location", destination);
	}

	private static String userName(OidcUser user, String email) {
		String name = user.getClaimAsString("name");
		if (name == null || name.isBlank()) {
			String firstName = user.getClaimAsString("given_name");
			String lastName = user.getClaimAsString("family_name");
			name = ((firstName == null ? "" : firstName) + " "
					+ (lastName == null ? "" : lastName)).trim();
		}
		return name.isBlank() ? email : name;
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

	private static void invalidateSession(HttpServletRequest request) {
		var session = request.getSession(false);
		if (session != null) session.invalidate();
	}
}
