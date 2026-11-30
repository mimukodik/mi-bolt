package com.example.mi_bolt_backend.catalog;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.example.mi_bolt_backend.api.model.ShopAppearance;
import com.example.mi_bolt_backend.catalog.AppearanceService.Schedule;
import com.example.mi_bolt_backend.catalog.AppearanceService.Season;

@Service
public class ShopAppearanceService {
	private final AppearanceService settings;
	private final Clock clock;

	public ShopAppearanceService(AppearanceService settings, Clock clock) {
		this.settings = settings;
		this.clock = clock;
	}

	public ShopAppearance shop() {
		Schedule halloween = settings.read(Season.HALLOWEEN).schedule();
		Schedule christmas = settings.read(Season.CHRISTMAS).schedule();
		OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
		OffsetDateTime next = Stream.of(halloween.nextChangeAt(now), christmas.nextChangeAt(now))
				.filter(Objects::nonNull).min(OffsetDateTime.timeLineOrder()).orElse(null);
		return new ShopAppearance().halloweenActive(halloween.activeAt(now))
				.christmasActive(christmas.activeAt(now)).serverTime(now).nextChangeAt(next);
	}
}
