package com.esd.project.dto;

import com.esd.project.enums.RoleType;

public record LoginResponse(
		Long userId,
		String email,
		RoleType role,
		String accessToken,
		long expiresInSeconds,
		String message
) {
}
