package com.example.mi_bolt_backend.catalog;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.mi_bolt_backend.api.model.HalloweenAppearance;
import com.example.mi_bolt_backend.api.model.ShopAppearance;

@Service
public class ShopAppearanceService {
	private final HalloweenAppearanceService halloween;
	private final Clock clock;
	private final Schedule christmas;

	public ShopAppearanceService(HalloweenAppearanceService halloween, Clock clock,
			@Value("${mibolt.appearance.christmas.enabled}") boolean christmasEnabled,
			@Value("${mibolt.appearance.christmas.starts-at}") String christmasStartsAt,
			@Value("${mibolt.appearance.christmas.ends-at}") String christmasEndsAt) {
		this.halloween = halloween;
		this.clock = clock;
		this.christmas = christmasEnabled
				? new Schedule(true, OffsetDateTime.parse(christmasStartsAt), OffsetDateTime.parse(christmasEndsAt))
				: new Schedule(false, null, null);
		if (christmasEnabled && !christmas.valid()) {
			throw new IllegalArgumentException("Christmas appearance must end after it starts");
		}
	}

	public ShopAppearance shop() {
		HalloweenAppearance saved = halloween.read();
		Schedule halloweenSchedule = new Schedule(Boolean.TRUE.equals(saved.getEnabled()), saved.getStartsAt(), saved.getEndsAt());
		OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
		OffsetDateTime next = Stream.of(halloweenSchedule.nextChangeAt(now), christmas.nextChangeAt(now))
				.filter(Objects::nonNull).min(OffsetDateTime.timeLineOrder()).orElse(null);
		return new ShopAppearance().halloweenActive(halloweenSchedule.activeAt(now))
				.christmasActive(christmas.activeAt(now)).serverTime(now).nextChangeAt(next);
	}

	private record Schedule(boolean enabled, OffsetDateTime startsAt, OffsetDateTime endsAt) {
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
}
