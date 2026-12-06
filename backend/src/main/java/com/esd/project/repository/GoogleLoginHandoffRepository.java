package com.esd.project.repository;

import java.time.Instant;
import java.util.Optional;

import com.esd.project.model.GoogleLoginHandoff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface GoogleLoginHandoffRepository extends JpaRepository<GoogleLoginHandoff, String> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select handoff
			from GoogleLoginHandoff handoff
			join fetch handoff.user
			where handoff.codeHash = :codeHash
			  and handoff.expiresAt > :now
			""")
	Optional<GoogleLoginHandoff> findValidForUpdate(
			@Param("codeHash") String codeHash,
			@Param("now") Instant now
	);

	void deleteAllByExpiresAtBefore(Instant expiresAt);
}
