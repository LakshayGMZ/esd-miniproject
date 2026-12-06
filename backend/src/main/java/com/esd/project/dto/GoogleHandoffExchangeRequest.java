package com.esd.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GoogleHandoffExchangeRequest(
		@NotBlank @Size(max = 128) String code
) {
}
