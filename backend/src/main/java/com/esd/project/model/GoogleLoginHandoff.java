package com.esd.project.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(
		name = "google_login_handoffs",
		indexes = @Index(name = "idx_google_login_handoffs_expires_at", columnList = "expires_at")
)
public class GoogleLoginHandoff {

	@Id
	@Column(name = "code_hash", length = 64, nullable = false)
	private String codeHash;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	protected GoogleLoginHandoff() {
	}

	public GoogleLoginHandoff(String codeHash, User user, Instant expiresAt) {
		this.codeHash = codeHash;
		this.user = user;
		this.expiresAt = expiresAt;
	}

	public String getCodeHash() {
		return codeHash;
	}

	public User getUser() {
		return user;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}
}
