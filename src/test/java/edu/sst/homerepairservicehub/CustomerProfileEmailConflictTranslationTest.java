package edu.sst.homerepairservicehub;

import edu.sst.homerepairservicehub.controller.CustomerProfileController;
import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.exception.DuplicateCustomerProfileEmailException;
import edu.sst.homerepairservicehub.exception.GlobalExceptionHandler;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.service.CustomerProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerProfileController.class)
@Import({CustomerProfileService.class, GlobalExceptionHandler.class})
class CustomerProfileEmailConflictTranslationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private CustomerProfileService customerProfileService;

	@MockitoBean
	private CustomerProfileRepository customerProfileRepository;

	@Test
	void serviceTranslatesUniqueEmailViolationToDuplicateCustomerProfileEmailException() {
		stubConcurrentEmailViolation("RACE@example.com");

		CustomerProfileCreateRequest request = new CustomerProfileCreateRequest(
				"Race User",
				"RACE@example.com",
				"Koramangala service area",
				List.of("koramangala")
		);

		assertThatThrownBy(() -> customerProfileService.create(request))
				.isInstanceOf(DuplicateCustomerProfileEmailException.class)
				.hasMessageContaining("RACE@example.com");
	}

	@Test
	void apiReturns409ErrorResponseWhenUniqueEmailViolationOccursOnSaveAndFlush() throws Exception {
		stubConcurrentEmailViolation("RACE@example.com");

		CustomerProfileCreateRequest request = new CustomerProfileCreateRequest(
				"Race User",
				"RACE@example.com",
				"Koramangala service area",
				List.of("koramangala")
		);

		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.message").value("A customer profile with email 'RACE@example.com' already exists"))
				.andExpect(jsonPath("$.path").value("/api/profiles"))
				.andExpect(jsonPath("$.errors").isEmpty());
	}

	private void stubConcurrentEmailViolation(String email) {
		when(customerProfileRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.empty());
		SQLException postgresUniqueViolation = new SQLException(
				"ERROR: duplicate key value violates unique constraint \"uk_customer_profiles_email_lower\"",
				"23505"
		);
		when(customerProfileRepository.saveAndFlush(any(CustomerProfile.class)))
				.thenThrow(new DataIntegrityViolationException("could not execute statement", postgresUniqueViolation));
	}
}
