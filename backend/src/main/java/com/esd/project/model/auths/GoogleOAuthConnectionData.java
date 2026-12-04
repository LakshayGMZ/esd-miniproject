package com.esd.project.model.auths;

import java.time.Instant;

import com.esd.project.model.ConnectionData;

public record GoogleOAuthConnectionData(
    String subject,
    String accessToken,
    String refreshToken,
    Instant accessTokenExpiresAt
) implements ConnectionData {}
