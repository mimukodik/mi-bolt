package com.example.mi_bolt_backend.catalog;

import static com.example.mi_bolt_backend.test.ContractValidation.validAgainstContract;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
		"MIBOLT_APPEARANCE_CHRISTMAS_STARTS_AT=2026-12-10T18:00:00Z",
		"MIBOLT_APPEARANCE_CHRISTMAS_ENDS_AT=2026-12-26T08:00:00Z"
})
class ShopAppearanceApiTest {
	private static final String CHRISTMAS_START = "2026-12-10T18:00:00Z";
	private static final String CHRISTMAS_END = "2026-12-26T08:00:00Z";
	private static final String HALLOWEEN_END = "2026-12-15T18:00:00Z";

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

	private void expectAppearance(boolean halloween, boolean christmas, String nextChangeAt) throws Exception {
		mockMvc.perform(get("/shop-appearance")).andExpect(status().isOk()).andExpect(validAgainstContract())
				.andExpect(jsonPath("$.halloweenActive").value(halloween))
				.andExpect(jsonPath("$.christmasActive").value(christmas))
				.andExpect(nextChangeAt == null ? jsonPath("$.nextChangeAt").doesNotExist()
						: jsonPath("$.nextChangeAt").value(nextChangeAt));
	}
}
