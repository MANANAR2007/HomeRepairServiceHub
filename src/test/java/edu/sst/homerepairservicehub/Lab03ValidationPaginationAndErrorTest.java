package edu.sst.homerepairservicehub;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Lab03ValidationPaginationAndErrorTest {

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
	void dtoTrimmedBoundariesAndTagRulesWorkForCreateAndReplace() throws Exception {
		// Exact trimmed boundary values succeed (name=2, description=5, tags=[], padded to valid trimmed length)
		String validPaddedName = "  " + "A".repeat(100) + "  ";
		String validPaddedDesc = "  " + "D".repeat(1000) + "  ";
		String exactMaxTag = "  " + "T".repeat(40) + "  ";
		String exactMaxEmail = "a".repeat(60) + "@" + "b".repeat(60) + "." + "c".repeat(60) + "."
				+ "d".repeat(59) + ".example.com"; // 254 chars (RFC-valid label lengths)

		CustomerProfileCreateRequest validMin = new CustomerProfileCreateRequest(
				"  Al  ",
				"al@example.com",
				"  12345  ",
				List.of()
		);
		long profileId = readId(mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(validMin)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Al"))
				.andExpect(jsonPath("$.description").value("12345"))
				.andExpect(jsonPath("$.tags", hasSize(0)))
				.andReturn());

		// Valid max boundaries on PUT including 10 tags of 40 trimmed chars & 254 char email
		List<String> tenTags = new ArrayList<>();
		for (int i = 1; i <= 10; i++) {
			tenTags.add(i == 1 ? exactMaxTag : "tag-" + i);
		}
		CustomerProfileReplaceRequest validMaxPut = new CustomerProfileReplaceRequest(
				validPaddedName,
				exactMaxEmail,
				validPaddedDesc,
				tenTags
		);
		mockMvc.perform(put("/api/profiles/{id}", profileId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(validMaxPut)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("A".repeat(100)))
				.andExpect(jsonPath("$.email").value(exactMaxEmail))
				.andExpect(jsonPath("$.tags", hasSize(10)));

		// Trimmed too-short name (" a "), too-short description (" 1234 "), email=255, 11 tags, tag=41 chars
		List<String> elevenTags = new ArrayList<>();
		for (int i = 1; i <= 11; i++) {
			elevenTags.add("t" + i);
		}
		CustomerProfileCreateRequest invalidProfile = new CustomerProfileCreateRequest(
				" a ",
				"a".repeat(60) + "@" + "b".repeat(60) + "." + "c".repeat(60) + "." + "d".repeat(60) + ".example.com",
				" 1234 ",
				elevenTags
		);
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(invalidProfile)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.description").exists())
				.andExpect(jsonPath("$.errors.tags").exists());

		// Name 101 trimmed, description 1001 trimmed, tag 41 trimmed, null tag element
		List<String> badTags = new ArrayList<>();
		badTags.add("x".repeat(41));
		badTags.add(null);
		badTags.add("   ");
		CustomerProfileReplaceRequest invalidPut = new CustomerProfileReplaceRequest(
				"N".repeat(101),
				"valid@example.com",
				"D".repeat(1001),
				badTags
		);
		mockMvc.perform(put("/api/profiles/{id}", profileId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(invalidPut)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.description").exists())
				.andExpect(jsonPath("$.errors['tags[0]']").exists())
				.andExpect(jsonPath("$.errors['tags[1]']").exists())
				.andExpect(jsonPath("$.errors['tags[2]']").exists());

		// Failed PUT did not modify stored profile
		mockMvc.perform(get("/api/profiles/{id}", profileId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("A".repeat(100)))
				.andExpect(jsonPath("$.email").value(exactMaxEmail));

		// Missing tags array rejected
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Ravi\",\"email\":\"ravi@example.com\",\"description\":\"Valid description\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.tags").exists());

		// RepairRequest: empty tags accepted, zero/negative ownerId rejected, description > 1000 rejected
		RepairRequestCreateRequest validListing = new RepairRequestCreateRequest(
				"AC Fix",
				"Air conditioner cooling issue",
				Collections.emptyList(),
				profileId
		);
		long listingId = readId(mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(validListing)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.tags", hasSize(0)))
				.andReturn());

		RepairRequestCreateRequest zeroOwner = new RepairRequestCreateRequest(
				"AC Fix",
				"Air conditioner cooling issue",
				List.of("hvac"),
				0L
		);
		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(zeroOwner)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.ownerId").exists());

		RepairRequestReplaceRequest negativeOwnerAndLongDesc = new RepairRequestReplaceRequest(
				"a",
				"D".repeat(1001),
				List.of("hvac"),
				-5L
		);
		mockMvc.perform(put("/api/listings/{id}", listingId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(negativeOwnerAndLongDesc)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.title").exists())
				.andExpect(jsonPath("$.errors.description").exists())
				.andExpect(jsonPath("$.errors.ownerId").exists());
	}

	@Test
	void patchSemanticsRejectExplicitNullAllowEmptyObjectAndClearTags() throws Exception {
		long ownerId = createProfile("Ananya", "ananya@example.com", "Indiranagar service area", List.of("plumbing", "electrical"));
		long otherOwnerId = createProfile("Vikram", "vikram@example.com", "Koramangala service area", List.of("painting"));
		long listingId = createListing("Sink Leak", "Fix leaking pipe under sink", List.of("plumbing", "urgent"), ownerId);

		// Empty PATCH {} is a valid no-op on both modules
		mockMvc.perform(patch("/api/profiles/{id}", ownerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Ananya"))
				.andExpect(jsonPath("$.tags", containsInAnyOrder("plumbing", "electrical")));

		mockMvc.perform(patch("/api/listings/{id}", listingId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Sink Leak"))
				.andExpect(jsonPath("$.ownerId").value(ownerId))
				.andExpect(jsonPath("$.tags", containsInAnyOrder("plumbing", "urgent")));

		// Explicit null for EVERY required profile field is rejected with 400 and field errors
		mockMvc.perform(patch("/api/profiles/{id}", ownerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":null,\"email\":null,\"description\":null,\"tags\":null}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.description").exists())
				.andExpect(jsonPath("$.errors.tags").exists());

		// Explicit null for EVERY required listing field is rejected with 400 and field errors
		mockMvc.perform(patch("/api/listings/{id}", listingId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":null,\"description\":null,\"tags\":null,\"ownerId\":null}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.title").exists())
				.andExpect(jsonPath("$.errors.description").exists())
				.andExpect(jsonPath("$.errors.tags").exists())
				.andExpect(jsonPath("$.errors.ownerId").exists());

		// Partial PATCH with one valid field + one invalid field leaves DB completely unchanged
		mockMvc.perform(patch("/api/profiles/{id}", ownerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Should Not Persist\",\"email\":\"vikram@example.com\"}"))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/api/profiles/{id}", ownerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Ananya"))
				.andExpect(jsonPath("$.email").value("ananya@example.com"));

		// Blank email in PATCH rejected
		mockMvc.perform(patch("/api/profiles/{id}", ownerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"   \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.email").exists());

		// Empty tags array [] clears tags on both profile and listing
		mockMvc.perform(patch("/api/profiles/{id}", ownerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"tags\":[]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tags", hasSize(0)))
				.andExpect(jsonPath("$.name").value("Ananya"));

		mockMvc.perform(patch("/api/listings/{id}", listingId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"tags\":[],\"ownerId\":" + otherOwnerId + "}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tags", hasSize(0)))
				.andExpect(jsonPath("$.ownerId").value(otherOwnerId))
				.andExpect(jsonPath("$.title").value("Sink Leak"));

		// Invalid ownerId in PATCH rejected with 400
		mockMvc.perform(patch("/api/listings/{id}", listingId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"ownerId\":-2}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.ownerId").exists());
	}

	@Test
	void paginationAcrossAllFiveEndpointsHandlesOrderingDistinctCountsEmptyAndOutOfRange() throws Exception {
		// Empty dataset checks on all applicable routes
		mockMvc.perform(get("/api/profiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(10))
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		mockMvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		// Seed 3 profiles & 5 listings (3 match plumbing tag across multiple tags; 4 belong to p1)
		long p1 = createProfile("Profile One", "p1@example.com", "Indiranagar zone", List.of("Plumbing", "Emergency"));
		long p2 = createProfile("Profile Two", "p2@example.com", "Koramangala zone", List.of("plumbing", "Bath"));
		long p3 = createProfile("Profile Three", "p3@example.com", "Whitefield zone", List.of("Electrical"));

		long l1 = createListing("Listing One", "Description for listing one", List.of("Plumbing", "Kitchen"), p1);
		long l2 = createListing("Listing Two", "Description for listing two", List.of("Electrical", "Wiring"), p1);
		long l3 = createListing("Listing Three", "Description for listing three", List.of("plumbing", "PLUMBING", "Bath"), p1);
		long l4 = createListing("Listing Four", "Description for listing four", List.of("Plumbing", "Pipe"), p2);
		long l5 = createListing("Listing Five", "Description for listing five", List.of("Painting", "Wall"), p1);

		// 1. GET /api/profiles with page & size + ascending ID sort
		mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].id").value(p1))
				.andExpect(jsonPath("$.content[1].id").value(p2))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(false));

		mockMvc.perform(get("/api/profiles").param("page", "1").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id").value(p3))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(true));

		// Out-of-range page returns 200 empty content with accurate totals
		mockMvc.perform(get("/api/profiles").param("page", "5").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.page").value(5))
				.andExpect(jsonPath("$.size").value(2))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(true));

		// 2. GET /api/profiles/search distinct tag search with trimming & pagination
		mockMvc.perform(get("/api/profiles/search").param("tag", "  plumbing  ").param("page", "0").param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id").value(p1))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(false));

		// 3. GET /api/listings with size=100 accepted and middle page flags checked
		mockMvc.perform(get("/api/listings").param("page", "0").param("size", "100"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(5)))
				.andExpect(jsonPath("$.size").value(100))
				.andExpect(jsonPath("$.totalElements").value(5))
				.andExpect(jsonPath("$.totalPages").value(1))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		mockMvc.perform(get("/api/listings").param("page", "1").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].id").value(l3))
				.andExpect(jsonPath("$.content[1].id").value(l4))
				.andExpect(jsonPath("$.totalElements").value(5))
				.andExpect(jsonPath("$.totalPages").value(3))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(false));

		// 4. GET /api/listings/search distinct plumbing count (3 matches, no dupes)
		mockMvc.perform(get("/api/listings/search").param("tag", "plumbing").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].id").value(l1))
				.andExpect(jsonPath("$.content[1].id").value(l3))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(false));

		mockMvc.perform(get("/api/listings/search").param("tag", "plumbing").param("page", "1").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id").value(l4))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(true));

		// 5. GET /api/listings/by-owner/{ownerId} filters before pagination
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", p1).param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].id").value(l1))
				.andExpect(jsonPath("$.content[1].id").value(l2))
				.andExpect(jsonPath("$.totalElements").value(4))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(false));

		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", p1).param("page", "1").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].id").value(l3))
				.andExpect(jsonPath("$.content[1].id").value(l5))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(true));
	}

	@Test
	void parameterValidationMalformedRequestsAndFrameworkHttpErrorsAreHandledProperly() throws Exception {
		// Invalid path IDs (0, negative, non-numeric) return 400
		mockMvc.perform(get("/api/profiles/0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.id").exists());

		mockMvc.perform(get("/api/listings/-3"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.id").exists());

		mockMvc.perform(get("/api/listings/by-owner/0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.ownerId").exists());

		mockMvc.perform(get("/api/profiles/abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.id").exists());

		// Invalid page and size
		mockMvc.perform(get("/api/profiles").param("page", "-1"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.page").exists());

		mockMvc.perform(get("/api/profiles").param("size", "0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.size").exists());

		mockMvc.perform(get("/api/listings").param("size", "101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.size").exists());

		mockMvc.perform(get("/api/listings").param("page", "notANumber"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.page").exists());

		// Missing, blank, and oversized search tag
		mockMvc.perform(get("/api/profiles/search"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.tag").exists());

		mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.tag").exists());

		mockMvc.perform(get("/api/listings/search").param("tag", "x".repeat(41)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.tag").exists());

		// Malformed JSON
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{not-valid-json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors").isEmpty());

		// 405 Method Not Allowed preserved (not turned into 500)
		mockMvc.perform(delete("/api/profiles/1"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.status").value(405))
				.andExpect(jsonPath("$.errors").isEmpty());

		// 415 Unsupported Media Type preserved (not turned into 500)
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.TEXT_PLAIN)
						.content("plain text"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.status").value(415))
				.andExpect(jsonPath("$.errors").isEmpty());
	}

	@Test
	void databaseEnforcesCaseInsensitiveEmailUniqueness() {
		CustomerProfile first = new CustomerProfile(
				"First User",
				"CaseCheck@example.com",
				"Koramangala area",
				Set.of("koramangala")
		);
		customerProfileRepository.saveAndFlush(first);

		CustomerProfile duplicateDifferentCase = new CustomerProfile(
				"Second User",
				"casecheck@EXAMPLE.com",
				"Indiranagar area",
				Set.of("indiranagar")
		);
		assertThatThrownBy(() -> customerProfileRepository.saveAndFlush(duplicateDifferentCase))
				.isInstanceOf(DataIntegrityViolationException.class);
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

	private long createListing(String title, String description, List<String> tags, long ownerId) throws Exception {
		RepairRequestCreateRequest request = new RepairRequestCreateRequest(title, description, tags, ownerId);
		MvcResult result = mockMvc.perform(post("/api/listings")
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
