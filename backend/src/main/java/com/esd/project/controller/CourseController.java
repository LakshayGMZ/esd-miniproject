package com.esd.project.controller;

import java.util.List;

import com.esd.project.dto.BulkGradeUpdateRequest;
import com.esd.project.dto.CourseGradeResponse;
import com.esd.project.dto.CourseSummaryResponse;
import com.esd.project.dto.GradeUpdateRequest;
import com.esd.project.exception.ApiException;
import com.esd.project.model.Course;
import com.esd.project.repository.CourseRepository;
import com.esd.project.service.CourseGradeService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/courses")
public class CourseController {

	private final CourseGradeService courseGradeService;
	private final CourseRepository courseRepository;

	public CourseController(CourseGradeService courseGradeService, CourseRepository courseRepository) {
		this.courseGradeService = courseGradeService;
		this.courseRepository = courseRepository;
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
	public List<CourseSummaryResponse> getCourses(@AuthenticationPrincipal Jwt jwt) {
		Long userId = Long.valueOf(jwt.getSubject());
		List<Course> courses = "ADMIN".equals(jwt.getClaimAsString("role"))
				? courseRepository.findAllByOrderByCourseCodeAsc()
				: courseRepository.findAllTaughtByFacultyId(userId);
		return toCourseResponses(courses);
	}

	@GetMapping("/{courseId}/user/{userId}/grade")
	@PreAuthorize("hasAnyRole('FACULTY', 'ADMIN') or authentication.name == #userId.toString()")
	public CourseGradeResponse getStudentGrade(
			@PathVariable Long courseId,
			@PathVariable Long userId,
			@AuthenticationPrincipal Jwt jwt
	) {
		requireFacultyAssignment(courseId, jwt);
		return courseGradeService.getStudentGrade(courseId, userId);
	}

	@PatchMapping("/{courseId}/user/{userId}/grade")
	@PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
	public CourseGradeResponse updateStudentGrade(
			@PathVariable Long courseId,
			@PathVariable Long userId,
			@Valid @RequestBody GradeUpdateRequest request,
			@AuthenticationPrincipal Jwt jwt
	) {
		requireFacultyAssignment(courseId, jwt);
		return courseGradeService.updateStudentGrade(courseId, userId, request);
	}

	@GetMapping("/{courseId}/grades")
	@PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
	public List<CourseGradeResponse> getCourseGrades(
			@PathVariable Long courseId,
			@AuthenticationPrincipal Jwt jwt
	) {
		requireFacultyAssignment(courseId, jwt);
		return courseGradeService.getCourseGrades(courseId);
	}

	@PatchMapping("/{courseId}/grades")
	@PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
	public List<CourseGradeResponse> updateBulkGrades(
			@PathVariable Long courseId,
			@Valid @RequestBody BulkGradeUpdateRequest request,
			@AuthenticationPrincipal Jwt jwt
	) {
		requireFacultyAssignment(courseId, jwt);
		return courseGradeService.updateBulkGrades(courseId, request);
	}

	private void requireFacultyAssignment(Long courseId, Jwt jwt) {
		if ("FACULTY".equals(jwt.getClaimAsString("role"))
				&& !courseRepository.existsByIdAndFaculty_Id(courseId, Long.valueOf(jwt.getSubject()))) {
			throw new ApiException("You are not assigned to teach this course.", 403);
		}
	}

	private List<CourseSummaryResponse> toCourseResponses(List<Course> courses) {
		return courses.stream()
				.map(course -> new CourseSummaryResponse(
						course.getId(),
						course.getCourseCode(),
						course.getName()
				))
				.toList();
	}
}
