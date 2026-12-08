package com.esd.project.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;

@Configuration
@ConditionalOnProperty(prefix = "google.oauth2", name = "enabled", havingValue = "true")
public class GoogleOAuth2ClientConfiguration {

	@Bean
	ClientRegistrationRepository clientRegistrationRepository(
			@Value("${google.oauth2.client-id}") String clientId,
			@Value("${google.oauth2.client-secret}") String clientSecret,
			@Value("${google.oauth2.redirect-uri}") String redirectUri
	) {
		if (clientId.isBlank() || clientSecret.isBlank()) {
			throw new IllegalStateException(
					"GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET are required when Google OAuth is enabled.");
		}

		ClientRegistration google = ClientRegistration.withRegistrationId("google")
				.clientId(clientId)
				.clientSecret(clientSecret)
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.redirectUri(redirectUri)
				.scope("openid", "profile", "email")
				.authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
				.tokenUri("https://oauth2.googleapis.com/token")
				.userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
				.userNameAttributeName("sub")
				.jwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
				.clientName("Google")
				.build();
		return new InMemoryClientRegistrationRepository(google);
	}
}
