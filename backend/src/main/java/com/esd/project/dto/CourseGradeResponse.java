package com.esd.project.dto;

import java.math.BigDecimal;

public record CourseGradeResponse(
		Long courseId,
		Long userId,
		String firstName,
		String lastName,
		String email,
		BigDecimal grade
) {
}
