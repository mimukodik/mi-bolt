package com.example.mi_bolt_backend.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.mi_bolt_backend.api.model.FieldError;
import com.example.mi_bolt_backend.api.model.HalloweenAppearance;
import com.example.mi_bolt_backend.api.model.HalloweenAppearanceInput;
import com.example.mi_bolt_backend.problem.DomainException;
import com.example.mi_bolt_backend.problem.ErrorCode;

/** Decoration runs on its own clock and persisted schedule, with no catalogue dependency. */
@Service
public class HalloweenAppearanceService {
	private final HalloweenAppearanceRepository repository;

	public HalloweenAppearanceService(HalloweenAppearanceRepository repository) {
		this.repository = repository;
	}

	@Transactional(readOnly = true)
	public HalloweenAppearance read() {
		return model(repository.findById(1L).orElseThrow(() -> new DomainException(ErrorCode.SERVICE_UNAVAILABLE)));
	}

	@Transactional
	public HalloweenAppearance replace(HalloweenAppearanceInput input, String ifMatch) {
		HalloweenAppearanceSettings settings = repository.lockSettings()
				.orElseThrow(() -> new DomainException(ErrorCode.SERVICE_UNAVAILABLE));
		expectVersion(settings.getVersion(), ifMatch);
		validate(input);
		settings.replace(Boolean.TRUE.equals(input.getEnabled()), input.getStartsAt(), input.getEndsAt());
		repository.flush();
		return model(settings);
	}

	private static HalloweenAppearance model(HalloweenAppearanceSettings settings) {
		return new HalloweenAppearance(settings.isEnabled(), settings.getVersion())
				.startsAt(settings.getStartsAt()).endsAt(settings.getEndsAt());
	}

	private static void validate(HalloweenAppearanceInput input) {
		List<FieldError> errors = new ArrayList<>();
		if (Boolean.TRUE.equals(input.getEnabled())) {
			if (input.getStartsAt() == null) {
				errors.add(new FieldError("/startsAt", "REQUIRED"));
			}
			if (input.getEndsAt() == null) {
				errors.add(new FieldError("/endsAt", "REQUIRED"));
			}
		}
		if (input.getStartsAt() != null && input.getStartsAt().getNano() % 1_000 != 0) {
			errors.add(new FieldError("/startsAt", "DATETIME_PRECISION"));
		}
		if (input.getEndsAt() != null && input.getEndsAt().getNano() % 1_000 != 0) {
			errors.add(new FieldError("/endsAt", "DATETIME_PRECISION"));
		}
		if (input.getStartsAt() != null && input.getEndsAt() != null
				&& !input.getStartsAt().isBefore(input.getEndsAt())) {
			errors.add(new FieldError("/endsAt", "INVALID_PERIOD"));
		}
		if (!errors.isEmpty()) {
			throw new DomainException(ErrorCode.VALIDATION_FAILED, "Invalid decoration schedule", null, errors, null);
		}
	}

	private static void expectVersion(long expected, String ifMatch) {
		if (ifMatch == null || ifMatch.isBlank()) {
			throw new DomainException(ErrorCode.PRECONDITION_REQUIRED);
		}
		String quoted = "\"" + expected + "\"";
		if (!quoted.equals(ifMatch.trim())) {
			throw new DomainException(ErrorCode.APPEARANCE_VERSION_CONFLICT, "Appearance version conflict",
					Map.of("expected", expected, "received", ifMatch));
		}
	}
}
