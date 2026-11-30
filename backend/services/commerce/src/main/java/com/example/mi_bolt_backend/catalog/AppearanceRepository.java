package com.example.mi_bolt_backend.catalog;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface AppearanceRepository extends JpaRepository<AppearanceSettings, Long> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from AppearanceSettings a where a.id = :id")
	Optional<AppearanceSettings> lockSettings(@Param("id") long id);
}
