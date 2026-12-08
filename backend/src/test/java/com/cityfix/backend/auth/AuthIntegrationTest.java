package com.cityfix.backend.auth;

import com.cityfix.backend.support.AbstractIntegrationTest;
import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.entity.User;
import com.cityfix.backend.users.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class AuthIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    void t01ValidRegistrationCreatesCitizenWithHashedPassword() throws Exception {
        String payload = """
                {
                  "name": "Amina Nurlan",
                  "email": "  AMINA@CityFix.Local ",
                  "password": "StrongPassword123!",
                  "role": "EMPLOYEE"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Amina Nurlan"))
                .andExpect(jsonPath("$.email").value("amina@cityfix.local"))
                .andExpect(jsonPath("$.role").value("CITIZEN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());

        User saved = userRepository.findByEmail("amina@cityfix.local").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(Role.CITIZEN);
        assertThat(saved.getPasswordHash()).isNotEqualTo("StrongPassword123!");
        assertThat(passwordEncoder.matches("StrongPassword123!", saved.getPasswordHash())).isTrue();
    }

    @Test
    void t02DuplicateEmailRegistrationReturnsConflict() throws Exception {
        userRepository.save(new User(
                "Existing User",
                "duplicate@cityfix.local",
                passwordEncoder.encode("StrongPassword123!"),
                Role.CITIZEN
        ));

        String payload = """
                {
                  "name": "Another User",
                  "email": "DUPLICATE@cityfix.local",
                  "password": "AnotherPassword123!"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void t03WrongPasswordLoginReturnsUnauthorized() throws Exception {
        userRepository.save(new User(
                "Amina Nurlan",
                "amina@cityfix.local",
                passwordEncoder.encode("CorrectPassword123!"),
                Role.CITIZEN
        ));

        String payload = """
                {
                  "email": "amina@cityfix.local",
                  "password": "WrongPassword123!"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void loginAndFetchProfileWorksForCitizenAndEmployee() throws Exception {
        userRepository.save(new User(
                "Staff Member",
                "staff@cityfix.local",
                passwordEncoder.encode("StaffPass123!"),
                Role.EMPLOYEE
        ));

        String loginPayload = """
                {
                  "email": "staff@cityfix.local",
                  "password": "StaffPass123!"
                }
                """;

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("EMPLOYEE"))
                .andReturn();

        JsonNode json = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = json.get("accessToken").asText();

        mockMvc.perform(get("/api/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("staff@cityfix.local"))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"));
    }

    @Test
    void meWithoutTokenOrWithInvalidTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/me")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
