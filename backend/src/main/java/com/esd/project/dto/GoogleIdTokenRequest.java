package com.esd.project.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GoogleIdTokenRequest(
		@NotBlank
		@Size(max = 10000)
		@JsonAlias("credential")
		String idToken
) {
}
