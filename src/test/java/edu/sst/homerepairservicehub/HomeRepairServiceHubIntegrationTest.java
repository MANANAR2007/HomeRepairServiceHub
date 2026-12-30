package edu.sst.homerepairservicehub;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HomeRepairServiceHubIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private RepairRequestRepository repairRequestRepository;

	@Autowired
	private CustomerProfileRepository customerProfileRepository;

	@BeforeEach
	void cleanDatabase() {
		repairRequestRepository.deleteAll();
		customerProfileRepository.deleteAll();
	}

	@Test
	void customerProfileFullCrudSearchAndValidationFlow() throws Exception {
		// Create profile (201 Created)
		CustomerProfileCreateRequest createRequest = new CustomerProfileCreateRequest(
				"Aarav Sharma",
				"Aarav.Sharma@example.com",
				"Indiranagar and nearby east Bengaluru apartments",
				List.of("Indiranagar", "Koramangala")
		);

		MvcResult createResult = mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(createRequest)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.name").value("Aarav Sharma"))
				.andExpect(jsonPath("$.email").value("Aarav.Sharma@example.com"))
				.andExpect(jsonPath("$.tags", containsInAnyOrder("Indiranagar", "Koramangala")))
				.andReturn();

		long profileId = readId(createResult);

		// Duplicate email ignoring case returns 409 Conflict with ErrorResponse
		CustomerProfileCreateRequest duplicateEmail = new CustomerProfileCreateRequest(
				"Another Name",
				"aarav.sharma@EXAMPLE.COM",
				"Domlur area",
				List.of("Domlur")
		);
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(duplicateEmail)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.path").value("/api/profiles"))
				.andExpect(jsonPath("$.errors").isEmpty());

		// List all (200 OK, paginated)
		mockMvc.perform(get("/api/profiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id").value(profileId))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(10))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.totalPages").value(1))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		// Retrieve by ID (200 OK) and missing ID (404 Not Found)
		mockMvc.perform(get("/api/profiles/{id}", profileId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Aarav Sharma"));

		mockMvc.perform(get("/api/profiles/{id}", 999999L))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.path").value("/api/profiles/999999"))
				.andExpect(jsonPath("$.errors").isEmpty());

		// PUT replace preserves ID and replaces full editable state
		CustomerProfileReplaceRequest replaceRequest = new CustomerProfileReplaceRequest(
				"Aarav S.",
				"aarav.sharma@example.com",
				"Updated service area: HSR Layout",
				List.of("HSR-Layout", "Bellandur")
		);
		mockMvc.perform(put("/api/profiles/{id}", profileId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(replaceRequest)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(profileId))
				.andExpect(jsonPath("$.name").value("Aarav S."))
				.andExpect(jsonPath("$.email").value("aarav.sharma@example.com"))
				.andExpect(jsonPath("$.description").value("Updated service area: HSR Layout"))
				.andExpect(jsonPath("$.tags", containsInAnyOrder("HSR-Layout", "Bellandur")));

		// PATCH updates only supplied field; omitted fields remain unchanged
		mockMvc.perform(patch("/api/profiles/{id}", profileId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\": \"Aarav Sharma Updated\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(profileId))
				.andExpect(jsonPath("$.name").value("Aarav Sharma Updated"))
				.andExpect(jsonPath("$.email").value("aarav.sharma@example.com"))
				.andExpect(jsonPath("$.description").value("Updated service area: HSR Layout"))
				.andExpect(jsonPath("$.tags", containsInAnyOrder("HSR-Layout", "Bellandur")));

		// Mixed-case exact tag search returns match; partial tag and unknown tag return empty page
		mockMvc.perform(get("/api/profiles/search").param("tag", "hsr-layout"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id").value(profileId))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.totalPages").value(1));

		mockMvc.perform(get("/api/profiles/search").param("tag", "HSR"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		mockMvc.perform(get("/api/profiles/search").param("tag", "nonexistent-area"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		// Invalid input produces 400 Bad Request with field details
		CustomerProfileCreateRequest invalidProfile = new CustomerProfileCreateRequest(
				"",
				"not-an-email",
				"",
				List.of()
		);
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(invalidProfile)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.description").exists());

		// Lab 03: Explicit null tags and blank name in PATCH are both rejected and leave data unchanged
		mockMvc.perform(patch("/api/profiles/{id}", profileId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\": \"   \", \"tags\": null}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.tags").exists());

		mockMvc.perform(get("/api/profiles/{id}", profileId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Aarav Sharma Updated"))
				.andExpect(jsonPath("$.tags", containsInAnyOrder("HSR-Layout", "Bellandur")));
	}

	@Test
	void repairRequestFullCrudOwnerRelationshipSearchAndValidationFlow() throws Exception {
		long ownerOneId = createProfile("Priya Nair", "priya@example.com", "Whitefield villas", List.of("Whitefield"));
		long ownerTwoId = createProfile("Rohan Verma", "rohan@example.com", "Jayanagar homes", List.of("Jayanagar"));

		// Creating listing with unknown owner returns 404 Not Found
		RepairRequestCreateRequest unknownOwnerListing = new RepairRequestCreateRequest(
				"Fix kitchen tap",
				"Tap is dripping continuously",
				List.of("Plumbing"),
				999999L
		);
		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(unknownOwnerListing)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.errors").isEmpty());

		// Create listing for ownerOne (201 Created)
		RepairRequestCreateRequest createListing = new RepairRequestCreateRequest(
				"Kitchen Sink Leak",
				"Water leaks from the drain pipe under the kitchen sink",
				List.of("Plumbing", "Emergency"),
				ownerOneId
		);
		MvcResult listingResult = mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(createListing)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.title").value("Kitchen Sink Leak"))
				.andExpect(jsonPath("$.ownerId").value(ownerOneId))
				.andExpect(jsonPath("$.tags", containsInAnyOrder("Plumbing", "Emergency")))
				.andReturn();

		long listingId = readId(listingResult);

		// List all and retrieve by ID
		mockMvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.totalElements").value(1));

		mockMvc.perform(get("/api/listings/{id}", listingId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Kitchen Sink Leak"));

		mockMvc.perform(get("/api/listings/{id}", 999999L))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.errors").isEmpty());

		// List by existing owner (1 for ownerOne, 0 for ownerTwo) and unknown owner (404)
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerOneId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id").value(listingId))
				.andExpect(jsonPath("$.totalElements").value(1));

		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerTwoId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 999999L))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.errors").isEmpty());

		// PUT replace updates full state including ownerId while preserving listing ID
		RepairRequestReplaceRequest replaceListing = new RepairRequestReplaceRequest(
				"Bathroom Pipe Replacement",
				"Replace rusted copper pipe behind shower wall",
				List.of("Plumbing", "Bathroom"),
				ownerTwoId
		);
		mockMvc.perform(put("/api/listings/{id}", listingId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(replaceListing)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(listingId))
				.andExpect(jsonPath("$.title").value("Bathroom Pipe Replacement"))
				.andExpect(jsonPath("$.ownerId").value(ownerTwoId))
				.andExpect(jsonPath("$.tags", containsInAnyOrder("Plumbing", "Bathroom")));

		// PATCH updates only title; omitted fields remain unchanged
		mockMvc.perform(patch("/api/listings/{id}", listingId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\": \"Urgent Bathroom Pipe Replacement\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(listingId))
				.andExpect(jsonPath("$.title").value("Urgent Bathroom Pipe Replacement"))
				.andExpect(jsonPath("$.description").value("Replace rusted copper pipe behind shower wall"))
				.andExpect(jsonPath("$.ownerId").value(ownerTwoId))
				.andExpect(jsonPath("$.tags", containsInAnyOrder("Plumbing", "Bathroom")));

		// Mixed-case exact tag search, partial tag non-match, and unknown tag empty page
		mockMvc.perform(get("/api/listings/search").param("tag", "pLuMbInG"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id").value(listingId))
				.andExpect(jsonPath("$.totalElements").value(1));

		mockMvc.perform(get("/api/listings/search").param("tag", "Plum"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		mockMvc.perform(get("/api/listings/search").param("tag", "Roofing"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0));

		// Invalid input produces 400 Bad Request
		RepairRequestCreateRequest invalidListing = new RepairRequestCreateRequest(
				"",
				"",
				List.of(""),
				null
		);
		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(invalidListing)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.title").exists())
				.andExpect(jsonPath("$.errors.description").exists())
				.andExpect(jsonPath("$.errors['tags[0]']").exists())
				.andExpect(jsonPath("$.errors.ownerId").exists());
	}

	@Test
	void conflictCheckWorksAcrossPutAndPatchEmailUpdates() throws Exception {
		long profileOneId = createProfile("Meera", "meera@example.com", "BTM Layout", List.of("BTM"));
		long profileTwoId = createProfile("Karthik", "karthik@example.com", "Electronic City", List.of("E-City"));

		// PUT using another user's email (different case) -> 409 Conflict
		CustomerProfileReplaceRequest putConflict = new CustomerProfileReplaceRequest(
				"Karthik",
				"MEERA@example.com",
				"Electronic City",
				List.of("E-City")
		);
		mockMvc.perform(put("/api/profiles/{id}", profileTwoId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(putConflict)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.errors").isEmpty());

		// PATCH using another user's email -> 409 Conflict
		CustomerProfilePatchRequest patchConflict = new CustomerProfilePatchRequest(
				null,
				"Meera@example.com",
				null,
				null
		);
		mockMvc.perform(patch("/api/profiles/{id}", profileTwoId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\": \"Meera@example.com\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.errors").isEmpty());

		// Keeping profileOne's own email with different case on PUT succeeds
		CustomerProfileReplaceRequest sameOwnerPut = new CustomerProfileReplaceRequest(
				"Meera K",
				"MEERA@example.com",
				"BTM Layout Phase 2",
				List.of("BTM")
		);
		mockMvc.perform(put("/api/profiles/{id}", profileOneId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(sameOwnerPut)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("MEERA@example.com"));
	}

	private long createProfile(String name, String email, String description, List<String> tags) throws Exception {
		CustomerProfileCreateRequest request = new CustomerProfileCreateRequest(name, email, description, tags);
		MvcResult result = mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private long readId(MvcResult result) throws Exception {
		JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
		return node.get("id").asLong();
	}
}
