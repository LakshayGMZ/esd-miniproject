package com.esd.project.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
		name = "grades",
		uniqueConstraints = @UniqueConstraint(
				name = "uk_grades_enrollment",
				columnNames = "enrollment_id"
		)
)
public class Grade {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "enrollment_id", nullable = false, unique = true)
	private Enrollment enrollment;

	@Column(name = "grade", nullable = false, precision = 5, scale = 2)
	private BigDecimal grade;

	protected Grade() {
	}

	public Grade(Enrollment enrollment, BigDecimal grade) {
		this.enrollment = enrollment;
		this.grade = grade;
	}

	public Long getId() {
		return id;
	}

	public Enrollment getEnrollment() {
		return enrollment;
	}

	public BigDecimal getGrade() {
		return grade;
	}

	public void setGrade(BigDecimal grade) {
		this.grade = grade;
	}
}
