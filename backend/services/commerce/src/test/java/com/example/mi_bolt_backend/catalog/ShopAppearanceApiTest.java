package com.example.mi_bolt_backend.catalog;

import static com.example.mi_bolt_backend.test.ContractValidation.validAgainstContract;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.example.mi_bolt_backend.test.AdminLogin;
import com.example.mi_bolt_backend.test.IntegrationTest;

import jakarta.persistence.EntityManager;

@IntegrationTest
@Transactional
@TestPropertySource(properties = {
		"spring.datasource.url=jdbc:h2:mem:shop-appearance;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
		"MIBOLT_APPEARANCE_CHRISTMAS_ENABLED=true",
		"MIBOLT_APPEARANCE_CHRISTMAS_STARTS_AT=2026-12-10T19:00:15.123456789+01:00:15",
		"MIBOLT_APPEARANCE_CHRISTMAS_ENDS_AT=2026-12-26T08:00:00.987654321Z"
})
class ShopAppearanceApiTest {
	private static final String CHRISTMAS_START = "2026-12-10T18:00:00.123456789Z";
	private static final String CHRISTMAS_END = "2026-12-26T08:00:00.987654321Z";
	private static final String EDITABLE_START = "2026-12-10T18:00:00.123456Z";
	private static final String EDITABLE_END = "2026-12-26T08:00:00.987654Z";
	private static final String HALLOWEEN_END = "2026-12-15T18:00:00Z";
	private static final String CHRISTMAS_ADMIN = "/admin/christmas-appearance";

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private JdbcTemplate jdbc;
	@Autowired
	private EntityManager entityManager;
	@MockitoSpyBean
	private Clock clock;

	@Test
	void publicAppearanceTracksBothWindowsAndUsesTheEarliestFutureBoundary() throws Exception {
		AdminLogin.Signed signed = AdminLogin.signIn(mockMvc);
		doReturn(Instant.parse(CHRISTMAS_START).minusNanos(1)).when(clock).instant();
		mockMvc.perform(put("/admin/halloween-appearance").with(signed).header("If-Match", "\"0\"")
				.contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true,"
						+ "\"startsAt\":\"2026-12-01T00:00:00Z\",\"endsAt\":\"" + HALLOWEEN_END + "\"}"))
				.andExpect(status().isOk());
		expectAppearance(true, false, CHRISTMAS_START);

		doReturn(Instant.parse(CHRISTMAS_START)).when(clock).instant();
		expectAppearance(true, true, HALLOWEEN_END);

		doReturn(Instant.parse(HALLOWEEN_END)).when(clock).instant();
		expectAppearance(false, true, CHRISTMAS_END);

		doReturn(Instant.parse(CHRISTMAS_END)).when(clock).instant();
		expectAppearance(false, false, null);
	}

	@Test
	void christmasDecorationAndProductPromotionsRunIndependently() throws Exception {
		doReturn(Instant.parse(CHRISTMAS_START)).when(clock).instant();
		mockMvc.perform(get("/products").param("activePromotion", "true")).andExpect(status().isOk())
				.andExpect(jsonPath("$.items").isEmpty());
		expectAppearance(false, true, CHRISTMAS_END);

		jdbc.update("update product set promotion_enabled = true, promotion_text = 'Sale',"
				+ " promotion_starts_at = '2026-12-26T08:00:00Z', promotion_ends_at = '2026-12-27T08:00:00Z'");
		jdbc.update("update product_variant set sale_price_huf = 1, promotion_reference_price_huf = price_huf");
		entityManager.clear();
		doReturn(Instant.parse(CHRISTMAS_END)).when(clock).instant();
		mockMvc.perform(get("/products").param("activePromotion", "true")).andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].priceMetadata.activePromotion").value(true));
		expectAppearance(false, false, null);
	}

	@Test
	void adminScheduleReplacesDeploymentDefaultsAndOnlyChangesChristmas() throws Exception {
		AdminLogin.Signed signed = AdminLogin.signIn(mockMvc);
		String start = "2026-12-04T17:00:00Z";
		mockMvc.perform(get(CHRISTMAS_ADMIN)).andExpect(status().isUnauthorized());
		mockMvc.perform(get(CHRISTMAS_ADMIN).with(signed)).andExpect(status().isOk())
				.andExpect(validAgainstContract()).andExpect(header().string("ETag", "\"0\""))
				.andExpect(jsonPath("$.startsAt").value(EDITABLE_START))
					.andExpect(jsonPath("$.endsAt").value(EDITABLE_END));
		mockMvc.perform(put(CHRISTMAS_ADMIN).with(signed).header("If-Match", "\"0\"")
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"enabled":true,"startsAt":"2026-12-04T18:00:00+01:00","endsAt":"2026-12-26T00:00:00+01:00"}
						"""))
				.andExpect(status().isOk()).andExpect(validAgainstContract())
				.andExpect(header().string("ETag", "\"1\""));
		entityManager.clear();

		doReturn(Instant.parse(start).minusNanos(1)).when(clock).instant();
		expectAppearance(false, false, start);
		doReturn(Instant.parse(start)).when(clock).instant();
		expectAppearance(false, true, "2026-12-25T23:00:00Z");
		doReturn(Instant.parse("2026-12-25T23:00:00Z")).when(clock).instant();
		expectAppearance(false, false, null);

		mockMvc.perform(get("/admin/halloween-appearance").with(signed)).andExpect(status().isOk())
				.andExpect(header().string("ETag", "\"0\"")).andExpect(jsonPath("$.enabled").value(false));
		mockMvc.perform(put(CHRISTMAS_ADMIN).with(signed).header("If-Match", "\"0\"")
				.contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
				.andExpect(status().isPreconditionFailed())
				.andExpect(jsonPath("$.code").value("APPEARANCE_VERSION_CONFLICT"));
	}

	@Test
	void firstAdminSaveCanExplicitlyDisableAnActiveDeploymentDefault() throws Exception {
		AdminLogin.Signed signed = AdminLogin.signIn(mockMvc);
		doReturn(Instant.parse(CHRISTMAS_START)).when(clock).instant();
		expectAppearance(false, true, CHRISTMAS_END);

		mockMvc.perform(put(CHRISTMAS_ADMIN).with(signed).header("If-Match", "\"0\"")
				.contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true}"))
				.andExpect(status().isUnprocessableContent()).andExpect(validAgainstContract());
		expectAppearance(false, true, CHRISTMAS_END);
		mockMvc.perform(put(CHRISTMAS_ADMIN).with(signed).header("If-Match", "\"0\"")
					.contentType(MediaType.APPLICATION_JSON).content("""
							{"enabled":false,"startsAt":"%s","endsAt":"%s"}
							""".formatted(EDITABLE_START, EDITABLE_END)))
					.andExpect(status().isOk()).andExpect(header().string("ETag", "\"1\""))
					.andExpect(jsonPath("$.enabled").value(false))
					.andExpect(jsonPath("$.startsAt").value(EDITABLE_START))
					.andExpect(jsonPath("$.endsAt").value(EDITABLE_END));
		entityManager.clear();
		expectAppearance(false, false, null);
	}

	private void expectAppearance(boolean halloween, boolean christmas, String nextChangeAt) throws Exception {
		mockMvc.perform(get("/shop-appearance")).andExpect(status().isOk()).andExpect(validAgainstContract())
				.andExpect(jsonPath("$.halloweenActive").value(halloween))
				.andExpect(jsonPath("$.christmasActive").value(christmas))
				.andExpect(nextChangeAt == null ? jsonPath("$.nextChangeAt").doesNotExist()
						: jsonPath("$.nextChangeAt").value(nextChangeAt));
	}
}
