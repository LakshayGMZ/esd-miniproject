package com.esd.project.repository;

import java.util.Optional;

import com.esd.project.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {

	Optional<Account> findByUser_EmailIgnoreCase(String email);
}
