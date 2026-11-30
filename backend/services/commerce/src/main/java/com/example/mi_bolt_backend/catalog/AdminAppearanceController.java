package com.example.mi_bolt_backend.catalog;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.example.mi_bolt_backend.api.AdminCampaignSettingsApi;
import com.example.mi_bolt_backend.api.model.ChristmasAppearance;
import com.example.mi_bolt_backend.api.model.ChristmasAppearanceInput;
import com.example.mi_bolt_backend.api.model.HalloweenAppearance;
import com.example.mi_bolt_backend.api.model.HalloweenAppearanceInput;
import com.example.mi_bolt_backend.catalog.AppearanceService.Schedule;
import com.example.mi_bolt_backend.catalog.AppearanceService.Season;
import com.example.mi_bolt_backend.catalog.AppearanceService.Snapshot;

@RestController
public class AdminAppearanceController implements AdminCampaignSettingsApi {
	private final AppearanceService service;

	public AdminAppearanceController(AppearanceService service) {
		this.service = service;
	}

	@Override
	public ResponseEntity<HalloweenAppearance> getHalloweenAppearance() {
		return halloweenResponse(service.read(Season.HALLOWEEN));
	}

	@Override
	public ResponseEntity<HalloweenAppearance> updateHalloweenAppearance(HalloweenAppearanceInput input, String ifMatch) {
		return halloweenResponse(service.replace(Season.HALLOWEEN,
				new Schedule(Boolean.TRUE.equals(input.getEnabled()), input.getStartsAt(), input.getEndsAt()), ifMatch));
	}

	@Override
	public ResponseEntity<ChristmasAppearance> getChristmasAppearance() {
		return christmasResponse(service.read(Season.CHRISTMAS));
	}

	@Override
	public ResponseEntity<ChristmasAppearance> updateChristmasAppearance(ChristmasAppearanceInput input, String ifMatch) {
		return christmasResponse(service.replace(Season.CHRISTMAS,
				new Schedule(Boolean.TRUE.equals(input.getEnabled()), input.getStartsAt(), input.getEndsAt()), ifMatch));
	}

	private static ResponseEntity<HalloweenAppearance> halloweenResponse(Snapshot snapshot) {
		Schedule schedule = snapshot.schedule();
		return response(new HalloweenAppearance(schedule.enabled(), snapshot.version())
				.startsAt(schedule.startsAt()).endsAt(schedule.endsAt()), snapshot.version());
	}

	private static ResponseEntity<ChristmasAppearance> christmasResponse(Snapshot snapshot) {
		Schedule schedule = snapshot.schedule();
		OffsetDateTime startsAt = editorTime(schedule.startsAt());
		OffsetDateTime endsAt = editorTime(schedule.endsAt());
		// A legacy window shorter than the storage precision may have no editable date pair.
		if (startsAt != null && startsAt.equals(endsAt)) {
			startsAt = null;
			endsAt = null;
		}
		return response(new ChristmasAppearance(schedule.enabled(), snapshot.version())
				.startsAt(startsAt).endsAt(endsAt), snapshot.version());
	}

	private static OffsetDateTime editorTime(OffsetDateTime value) {
		return value == null ? null : value.withOffsetSameInstant(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
	}

	private static <T> ResponseEntity<T> response(T settings, long version) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.eTag("\"" + version + "\"").body(settings);
	}
}
