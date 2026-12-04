package com.esd.project.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "accounts")
public class Account {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = true)
	@JoinColumn(name = "email", referencedColumnName = "email", nullable = true, unique = true)
	private User user;

	protected Account() {
	}

	public Account(User user) {
		this.user = user;
	}

	public Long getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public String getEmail() {
		return user == null ? null : user.getEmail();
	}

	@PrePersist
	@PreUpdate
	private void validateUser() {
		if (user == null) {
			throw new IllegalStateException("An account must be linked to a user.");
		}
	}
}
