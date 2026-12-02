package com.agriquest.agriquest_backend;

import static org.hamcrest.Matchers.startsWith;
import com.agriquest.agriquest_backend.entity.User;
import com.agriquest.agriquest_backend.exception.ResourceNotFoundException;
import com.agriquest.agriquest_backend.service.AuthService;
import com.agriquest.agriquest_backend.service.SimulationService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AgriquestBackendApplicationTests {

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AuthService authService;

	@Autowired
	private SimulationService simulationService;

	@Test
	void contextLoads() {
	}

	@Test
	void userSerializationOmitsPasswordHash() throws Exception {
		User user = User.builder()
				.id(1L)
				.name("Test User")
				.email("test@example.com")
				.passwordHash("not-for-response")
				.role(User.Role.STUDENT)
				.build();

		String json = objectMapper.writeValueAsString(user);

		Assertions.assertFalse(json.contains("passwordHash"));
		Assertions.assertFalse(json.contains("not-for-response"));
	}

	@Test
	void privateEndpointsRequireAnAuthenticatedSession() throws Exception {
		mockMvc.perform(get("/api/gamification/stats/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void loginCreatesSessionThatCanAccessCurrentUser() throws Exception {
		String email = "session-" + java.util.UUID.randomUUID() + "@example.com";
		authService.register("Session User", email, "password123", User.Role.STUDENT);

		MvcResult csrfResult = mockMvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isOk())
				.andReturn();
		String token = objectMapper.readTree(csrfResult.getResponse().getContentAsString())
				.get("token").asString();
		Cookie csrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");
		Assertions.assertNotNull(csrfCookie);

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
						.cookie(csrfCookie)
						.header("X-XSRF-TOKEN", token)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								java.util.Map.of("email", email, "password", "password123"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email))
				.andReturn();

		MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
		Assertions.assertNotNull(session);
		mockMvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email));

		mockMvc.perform(get("/api/farm/workspace").session(session))
				.andExpect(status().isNoContent());
		mockMvc.perform(put("/api/farm/workspace")
						.session(session)
						.cookie(csrfCookie)
						.header("X-XSRF-TOKEN", token)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(java.util.Map.of(
								"version", 1,
								"state", java.util.Map.of(
										"plots", java.util.Map.of("A1", java.util.Map.of("cropId", "wheat")),
										"totalProfit", 125)))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.version").value(1));
		mockMvc.perform(get("/api/farm/workspace").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.state.totalProfit").value(125))
				.andExpect(jsonPath("$.state.plots.A1.cropId").value("wheat"));

		String otherEmail = "other-session-" + java.util.UUID.randomUUID() + "@example.com";
		authService.register("Other Session User", otherEmail, "password123", User.Role.STUDENT);
		MvcResult otherLogin = mockMvc.perform(post("/api/auth/login")
						.cookie(csrfCookie)
						.header("X-XSRF-TOKEN", token)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								java.util.Map.of("email", otherEmail, "password", "password123"))))
				.andExpect(status().isOk())
				.andReturn();
		MockHttpSession otherSession = (MockHttpSession) otherLogin.getRequest().getSession(false);
		Assertions.assertNotNull(otherSession);
		mockMvc.perform(get("/api/farm/workspace").session(otherSession))
				.andExpect(status().isNoContent());

		mockMvc.perform(post("/api/community/posts")
						.session(session)
						.cookie(csrfCookie)
						.header("X-XSRF-TOKEN", token)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(java.util.Map.of(
								"userId", 999L,
								"title", "Session-owned post",
								"questionText", "Who owns this post?",
								"category", "GENERAL"))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.user.id").value(
						objectMapper.readTree(loginResult.getResponse().getContentAsString())
								.get("id").asLong()));

		mockMvc.perform(post("/api/ai/chat").session(session)
						.cookie(csrfCookie).header("X-XSRF-TOKEN", token)
						.contentType(APPLICATION_JSON).content("{\"query\":\"nitrogen\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.response", startsWith("[Rule-based fallback] Nitrogen")))
				.andExpect(jsonPath("$.fallbackReason").value("The running backend has no Groq API key."));
		mockMvc.perform(get("/api/ai/history").session(session))
				.andExpect(jsonPath("$[0].query").value("nitrogen"));

		mockMvc.perform(post("/api/auth/logout")
						.session(session)
						.cookie(csrfCookie)
						.header("X-XSRF-TOKEN", token))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void validRegistrationCreatesSessionThatCanAccessCurrentUser() throws Exception {
		String email = "registration-" + java.util.UUID.randomUUID() + "@example.com";
		MvcResult csrfResult = mockMvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isOk())
				.andReturn();
		String token = objectMapper.readTree(csrfResult.getResponse().getContentAsString())
				.get("token").asString();
		Cookie csrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");

		MvcResult registrationResult = mockMvc.perform(post("/api/auth/register")
						.cookie(csrfCookie)
						.header("X-XSRF-TOKEN", token)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(java.util.Map.of(
								"name", "Registration User",
								"email", email,
								"password", "password123",
								"role", "STUDENT"))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.role").value("STUDENT"))
				.andReturn();

		MockHttpSession session = (MockHttpSession) registrationResult.getRequest().getSession(false);
		Assertions.assertNotNull(session);
		mockMvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email));
	}

	@Test
	void publicRegistrationCannotAssignTeacherRole() throws Exception {
		MvcResult csrfResult = mockMvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isOk())
				.andReturn();
		String token = objectMapper.readTree(csrfResult.getResponse().getContentAsString())
				.get("token").asString();
		Cookie csrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");

		mockMvc.perform(post("/api/auth/register")
						.cookie(csrfCookie)
						.header("X-XSRF-TOKEN", token)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(java.util.Map.of(
								"name", "Unapproved Teacher",
								"email", "teacher-" + java.util.UUID.randomUUID() + "@example.com",
								"password", "password123",
								"role", "TEACHER"))))
				.andExpect(status().isBadRequest());
	}

	@Test
	void invalidCredentialsReturnUnauthorized() throws Exception {
		MvcResult csrfResult = mockMvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isOk())
				.andReturn();
		String token = objectMapper.readTree(csrfResult.getResponse().getContentAsString())
				.get("token").asString();
		Cookie csrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");

		mockMvc.perform(post("/api/auth/login")
						.cookie(csrfCookie)
						.header("X-XSRF-TOKEN", token)
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(java.util.Map.of(
								"email", "missing-" + java.util.UUID.randomUUID() + "@example.com",
								"password", "incorrect"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid email or password"));
	}

	@Test
	void simulationCannotBeReadOrChangedByAnotherUser() {
		User owner = authService.register(
				"Simulation Owner",
				"owner-" + java.util.UUID.randomUUID() + "@example.com",
				"password123",
				User.Role.STUDENT);
		User otherUser = authService.register(
				"Other User",
				"other-" + java.util.UUID.randomUUID() + "@example.com",
				"password123",
				User.Role.STUDENT);
		var simulation = simulationService.startSimulation(owner.getId(), "Wheat");

		Assertions.assertThrows(ResourceNotFoundException.class,
				() -> simulationService.getSimulation(simulation.getId(), otherUser.getId()));
		Assertions.assertThrows(ResourceNotFoundException.class,
				() -> simulationService.makeDecision(
						simulation.getId(), otherUser.getId(), "DEEP_PLOUGHING", "Deep ploughing"));
	}

}
