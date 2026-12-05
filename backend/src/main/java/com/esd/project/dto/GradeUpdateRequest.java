package com.esd.project.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record GradeUpdateRequest(
		@NotNull
		@DecimalMin("0.00")
		@DecimalMax("100.00")
		@Digits(integer = 3, fraction = 2)
		BigDecimal grade
) {
}
