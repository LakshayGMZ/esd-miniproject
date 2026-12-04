package com.esd.project.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.esd.project.enums.LoginType;
import com.esd.project.model.auths.EmailConnectionData;
import com.esd.project.model.auths.GoogleOAuthConnectionData;

@Entity
@Table(
		name = "connections",
		uniqueConstraints = @UniqueConstraint(
				name = "uk_connections_account_email_type",
				columnNames = {"account_email", "type"}
		)
)
public class Connection {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false, length = 32)
	private LoginType type;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "data", nullable = false, columnDefinition = "jsonb")
	private ConnectionData data;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "account_email", referencedColumnName = "email", nullable = false)
	private Account account;

	protected Connection() {
	}

	public Connection(LoginType type, ConnectionData data, Account account) {
		this.type = type;
		this.data = data;
		this.account = account;
		validateTypeAndData();
	}

	public Long getId() {
		return id;
	}

	public LoginType getType() {
		return type;
	}

	public void setType(LoginType type) {
		this.type = type;
	}

	public ConnectionData getData() {
		return data;
	}

	public void setData(ConnectionData data) {
		this.data = data;
	}

	public Account getAccount() {
		return account;
	}

	public void setAccount(Account account) {
		this.account = account;
	}

	@PrePersist
	@PreUpdate
	private void validateTypeAndData() {
		boolean matches = switch (type == null ? null : type) {
			case EMAIL -> data instanceof EmailConnectionData;
			case GOOGLE_OAUTH -> data instanceof GoogleOAuthConnectionData;
			case null -> false;
		};

		if (!matches || account == null) {
			throw new IllegalStateException("Connection type, data, and account must be valid and consistent.");
		}
	}
}
