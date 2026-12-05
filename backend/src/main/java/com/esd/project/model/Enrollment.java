package com.esd.project.model;

import com.esd.project.enums.RoleType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
		name = "enrollments",
		uniqueConstraints = @UniqueConstraint(
				name = "uk_enrollments_course_student",
				columnNames = {"course_id", "student_id"}
		)
)
public class Enrollment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "course_id", nullable = false)
	private Course course;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "student_id", nullable = false)
	private User student;

	protected Enrollment() {
	}

	public Enrollment(Course course, User student) {
		this.course = course;
		this.student = student;
		validateStudent();
	}

	public Long getId() {
		return id;
	}

	public Course getCourse() {
		return course;
	}

	public User getStudent() {
		return student;
	}

	@PrePersist
	@PreUpdate
	private void validateStudent() {
		if (student == null || student.getRole() != RoleType.STUDENT) {
			throw new IllegalStateException("Only student users can be enrolled in a course.");
		}
	}
}
