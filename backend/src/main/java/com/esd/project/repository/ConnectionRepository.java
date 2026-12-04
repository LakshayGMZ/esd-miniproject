package com.esd.project.repository;

import java.util.Optional;

import com.esd.project.enums.LoginType;
import com.esd.project.model.Connection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConnectionRepository extends JpaRepository<Connection, Long> {

	Optional<Connection> findFirstByAccount_User_EmailIgnoreCaseAndType(String email, LoginType type);
}
