package edu.sst.homerepairservicehub;

import edu.sst.homerepairservicehub.controller.CustomerProfileController;
import edu.sst.homerepairservicehub.exception.GlobalExceptionHandler;
import edu.sst.homerepairservicehub.service.CustomerProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.SQLException;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerProfileController.class)
@Import(GlobalExceptionHandler.class)
class GlobalExceptionHandlerCatchAllTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CustomerProfileService customerProfileService;

	@Test
	void catchAllReturnsSafe500WithoutLeakingInternalDetails() throws Exception {
		when(customerProfileService.findById(42L))
				.thenThrow(new RuntimeException("SELECT * FROM secret_table failed: password=1234"));

		mockMvc.perform(get("/api/profiles/42"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.message").value("Internal server error"))
				.andExpect(jsonPath("$.path").value("/api/profiles/42"))
				.andExpect(jsonPath("$.errors").isEmpty())
				.andExpect(jsonPath("$.message", not(containsString("secret_table"))));
	}

	@Test
	void unexpectedSqlExceptionIsAlsoMaskedByCatchAll() throws Exception {
		when(customerProfileService.findById(43L))
				.thenThrow(new DataIntegrityViolationException("db error", new SQLException("sensitive SQL detail")));

		mockMvc.perform(get("/api/profiles/43"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.message").value("Internal server error"))
				.andExpect(jsonPath("$.path").value("/api/profiles/43"))
				.andExpect(jsonPath("$.errors").isEmpty());
	}
}
