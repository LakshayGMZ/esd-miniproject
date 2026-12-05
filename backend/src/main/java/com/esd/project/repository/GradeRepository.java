package com.esd.project.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.esd.project.model.Grade;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GradeRepository extends JpaRepository<Grade, Long> {

	Optional<Grade> findByEnrollment_Id(Long enrollmentId);

	List<Grade> findByEnrollment_IdIn(Collection<Long> enrollmentIds);
}
