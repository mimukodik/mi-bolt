package com.example.mi_bolt_backend.catalog;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** One row per decoration. The Halloween table name is retained for schema compatibility. */
@Entity
@Table(name = "halloween_appearance")
public class AppearanceSettings {
	@Id
	private Long id;
	@Column(nullable = false)
	private boolean enabled;
	@Column(name = "starts_at")
	private OffsetDateTime startsAt;
	@Column(name = "ends_at")
	private OffsetDateTime endsAt;
	@Version
	@Column(nullable = false)
	private long version;
	@Column(name = "operator_managed", nullable = false)
	private boolean operatorManaged;

	public boolean isEnabled() { return enabled; }
	public OffsetDateTime getStartsAt() { return startsAt; }
	public OffsetDateTime getEndsAt() { return endsAt; }
	public long getVersion() { return version; }
	public boolean isOperatorManaged() { return operatorManaged; }

	public void replace(boolean enabled, OffsetDateTime startsAt, OffsetDateTime endsAt) {
		this.operatorManaged = true;
		this.enabled = enabled;
		this.startsAt = startsAt;
		this.endsAt = endsAt;
	}
}
