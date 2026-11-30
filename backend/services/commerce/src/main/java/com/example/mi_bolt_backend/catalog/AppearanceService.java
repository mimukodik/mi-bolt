package com.example.mi_bolt_backend.catalog;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.mi_bolt_backend.api.model.FieldError;
import com.example.mi_bolt_backend.problem.DomainException;
import com.example.mi_bolt_backend.problem.ErrorCode;

/** Decoration runs on its own clock and persisted schedule, with no catalogue dependency. */
@Service
public class AppearanceService {
	enum Season {
		HALLOWEEN(1L), CHRISTMAS(2L);

		private final long id;

		Season(long id) { this.id = id; }

		long id() { return id; }
	}

	record Schedule(boolean enabled, OffsetDateTime startsAt, OffsetDateTime endsAt) {
		boolean valid() {
			return enabled && startsAt != null && endsAt != null && startsAt.isBefore(endsAt);
		}

		boolean activeAt(OffsetDateTime now) {
			return valid() && !now.isBefore(startsAt) && now.isBefore(endsAt);
		}

		OffsetDateTime nextChangeAt(OffsetDateTime now) {
			if (!valid() || !now.isBefore(endsAt)) {
				return null;
			}
			return now.isBefore(startsAt) ? startsAt : endsAt;
		}
	}

	record Snapshot(Schedule schedule, long version) { }

	private final AppearanceRepository repository;
	private final Schedule christmasDefault;

	public AppearanceService(AppearanceRepository repository,
			@Value("${mibolt.appearance.christmas.enabled}") boolean christmasEnabled,
			@Value("${mibolt.appearance.christmas.starts-at}") String christmasStartsAt,
			@Value("${mibolt.appearance.christmas.ends-at}") String christmasEndsAt) {
		this.repository = repository;
		this.christmasDefault = christmasEnabled
				? new Schedule(true, OffsetDateTime.parse(christmasStartsAt).withOffsetSameInstant(ZoneOffset.UTC),
							OffsetDateTime.parse(christmasEndsAt).withOffsetSameInstant(ZoneOffset.UTC))
				: new Schedule(false, null, null);
		if (christmasEnabled && !christmasDefault.valid()) {
			throw new IllegalArgumentException("Christmas appearance must end after it starts");
		}
	}

	@Transactional(readOnly = true)
	public Snapshot read(Season season) {
		AppearanceSettings settings = repository.findById(season.id())
				.orElseThrow(() -> new DomainException(ErrorCode.SERVICE_UNAVAILABLE));
		Schedule schedule = season == Season.CHRISTMAS && !settings.isOperatorManaged()
				? christmasDefault : new Schedule(settings.isEnabled(), settings.getStartsAt(), settings.getEndsAt());
		return new Snapshot(schedule, settings.getVersion());
	}

	@Transactional
	public Snapshot replace(Season season, Schedule schedule, String ifMatch) {
		AppearanceSettings settings = repository.lockSettings(season.id())
				.orElseThrow(() -> new DomainException(ErrorCode.SERVICE_UNAVAILABLE));
		expectVersion(settings.getVersion(), ifMatch);
		validate(schedule);
		settings.replace(schedule.enabled(), schedule.startsAt(), schedule.endsAt());
		repository.flush();
		return new Snapshot(schedule, settings.getVersion());
	}

	private static void validate(Schedule input) {
		List<FieldError> errors = new ArrayList<>();
		if (input.enabled()) {
			if (input.startsAt() == null) {
				errors.add(new FieldError("/startsAt", "REQUIRED"));
			}
			if (input.endsAt() == null) {
				errors.add(new FieldError("/endsAt", "REQUIRED"));
			}
		}
		if (input.startsAt() != null && input.startsAt().getNano() % 1_000 != 0) {
			errors.add(new FieldError("/startsAt", "DATETIME_PRECISION"));
		}
		if (input.endsAt() != null && input.endsAt().getNano() % 1_000 != 0) {
			errors.add(new FieldError("/endsAt", "DATETIME_PRECISION"));
		}
		if (input.startsAt() != null && input.endsAt() != null
				&& !input.startsAt().isBefore(input.endsAt())) {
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
