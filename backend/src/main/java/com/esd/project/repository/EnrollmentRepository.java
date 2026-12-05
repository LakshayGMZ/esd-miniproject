package com.esd.project.repository;

import java.util.List;
import java.util.Optional;

import com.esd.project.model.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

	Optional<Enrollment> findByCourse_IdAndStudent_Id(Long courseId, Long studentId);

	@Query("""
			select enrollment
			from Enrollment enrollment
			join fetch enrollment.student
			where enrollment.course.id = :courseId
			order by enrollment.student.lastName, enrollment.student.firstName
			""")
	List<Enrollment> findAllWithStudentByCourseId(@Param("courseId") Long courseId);
}
