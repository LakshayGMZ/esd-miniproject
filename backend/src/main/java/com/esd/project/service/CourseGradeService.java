package com.esd.project.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.esd.project.dto.BulkGradeUpdateRequest;
import com.esd.project.dto.CourseGradeResponse;
import com.esd.project.dto.GradeUpdateRequest;
import com.esd.project.exception.ApiException;

import com.esd.project.model.Enrollment;
import com.esd.project.model.Grade;
import com.esd.project.repository.CourseRepository;
import com.esd.project.repository.EnrollmentRepository;
import com.esd.project.repository.GradeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseGradeService {

	private final CourseRepository courseRepository;
	private final EnrollmentRepository enrollmentRepository;
	private final GradeRepository gradeRepository;

	public CourseGradeService(
			CourseRepository courseRepository,
			EnrollmentRepository enrollmentRepository,
			GradeRepository gradeRepository
	) {
		this.courseRepository = courseRepository;
		this.enrollmentRepository = enrollmentRepository;
		this.gradeRepository = gradeRepository;
	}

	@Transactional(readOnly = true)
	public CourseGradeResponse getStudentGrade(Long courseId, Long userId) {
		Enrollment enrollment = requireEnrollment(courseId, userId);
		Grade grade = gradeRepository.findByEnrollment_Id(enrollment.getId()).orElse(null);
		return toResponse(enrollment, grade);
	}

	@Transactional(readOnly = true)
	public List<CourseGradeResponse> getCourseGrades(Long courseId) {
		requireCourse(courseId);
		List<Enrollment> enrollments = enrollmentRepository.findAllWithStudentByCourseId(courseId);
		if (enrollments.isEmpty()) {
			return List.of();
		}

		List<Long> enrollmentIds = enrollments.stream().map(Enrollment::getId).toList();
		Map<Long, Grade> gradesByEnrollmentId = new HashMap<>();
		for (Grade grade : gradeRepository.findByEnrollment_IdIn(enrollmentIds)) {
			gradesByEnrollmentId.put(grade.getEnrollment().getId(), grade);
		}

		return enrollments.stream()
				.map(enrollment -> toResponse(enrollment, gradesByEnrollmentId.get(enrollment.getId())))
				.toList();
	}

	@Transactional
	public CourseGradeResponse updateStudentGrade(Long courseId, Long userId, GradeUpdateRequest request) {
		Enrollment enrollment = requireEnrollment(courseId, userId);
		Grade grade = gradeRepository.findByEnrollment_Id(enrollment.getId())
				.orElseGet(() -> new Grade(enrollment, request.grade()));
		grade.setGrade(request.grade());
		gradeRepository.save(grade);
		return toResponse(enrollment, grade);
	}

	@Transactional
	public List<CourseGradeResponse> updateBulkGrades(Long courseId, BulkGradeUpdateRequest request) {
		requireCourse(courseId);
		Set<Long> userIds = new HashSet<>();
		List<Grade> gradesToSave = new ArrayList<>();

		for (BulkGradeUpdateRequest.GradeEntry entry : request.grades()) {
			if (!userIds.add(entry.userId())) {
				throw new ApiException("A student can only appear once in a bulk grade update.", 400);
			}

			Enrollment enrollment = requireEnrollment(courseId, entry.userId());
			Grade grade = gradeRepository.findByEnrollment_Id(enrollment.getId())
					.orElseGet(() -> new Grade(enrollment, entry.grade()));
			grade.setGrade(entry.grade());
			gradesToSave.add(grade);
		}

		gradeRepository.saveAll(gradesToSave);
		return gradesToSave.stream()
				.map(grade -> toResponse(grade.getEnrollment(), grade))
				.toList();
	}

	private Enrollment requireEnrollment(Long courseId, Long userId) {
		requireCourse(courseId);
		return enrollmentRepository.findByCourse_IdAndStudent_Id(courseId, userId)
				.orElseThrow(() -> new ApiException("Student is not enrolled in this course.", 404));
	}

	private void requireCourse(Long courseId) {
		if (!courseRepository.existsById(courseId)) {
			throw new ApiException("Course not found.", 404);
		}
	}

	private CourseGradeResponse toResponse(Enrollment enrollment, Grade grade) {
		return new CourseGradeResponse(
				enrollment.getCourse().getId(),
				enrollment.getStudent().getId(),
				enrollment.getStudent().getFirstName(),
				enrollment.getStudent().getLastName(),
				enrollment.getStudent().getEmail(),
				grade == null ? null : grade.getGrade()
		);
	}
}
