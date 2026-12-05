package com.esd.project.repository;

import java.util.List;

import com.esd.project.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseRepository extends JpaRepository<Course, Long> {

	List<Course> findAllByOrderByCourseCodeAsc();

	boolean existsByIdAndFaculty_Id(Long courseId, Long facultyId);

	@Query("""
			select course
			from Course course
			join course.faculty faculty
			where faculty.id = :facultyId
			order by course.courseCode
			""")
	List<Course> findAllTaughtByFacultyId(@Param("facultyId") Long facultyId);
}
