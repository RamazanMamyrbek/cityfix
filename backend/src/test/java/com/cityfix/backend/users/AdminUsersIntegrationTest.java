package com.cityfix.backend.users;

import com.cityfix.backend.catalogs.entity.Category;
import com.cityfix.backend.catalogs.entity.District;
import com.cityfix.backend.catalogs.repository.CategoryRepository;
import com.cityfix.backend.catalogs.repository.DistrictRepository;
import com.cityfix.backend.requests.entity.ServiceRequest;
import com.cityfix.backend.requests.repository.ServiceRequestRepository;
import com.cityfix.backend.support.AbstractIntegrationTest;
import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.entity.User;
import com.cityfix.backend.users.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class AdminUsersIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private DistrictRepository districtRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void adminCanListCreateUpdateResetPasswordAndDeleteUser() throws Exception {
        User admin = saveUser("System Administrator", "admin@gmail.com", "Qwerty12!", Role.ADMIN);
        String adminToken = login("admin@gmail.com", "Qwerty12!");

        MvcResult createResult = mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "New Staff",
                                  "email": "new.staff@cityfix.local",
                                  "password": "InitialPassword1!",
                                  "role": "EMPLOYEE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("new.staff@cityfix.local"))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andReturn();

        long createdId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("role", "EMPLOYEE")
                        .param("search", "new.staff"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(createdId));

        mockMvc.perform(put("/api/admin/users/{id}", createdId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Updated Citizen",
                                  "email": "updated.citizen@cityfix.local",
                                  "role": "CITIZEN"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Citizen"))
                .andExpect(jsonPath("$.email").value("updated.citizen@cityfix.local"))
                .andExpect(jsonPath("$.role").value("CITIZEN"));

        mockMvc.perform(patch("/api/admin/users/{id}/password", createdId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "newPassword": "Qwerty12!"
                                }
                                """))
                .andExpect(status().isNoContent());

        String updatedUserToken = login("updated.citizen@cityfix.local", "Qwerty12!");
        assertThat(updatedUserToken).isNotBlank();

        mockMvc.perform(delete("/api/admin/users/{id}", createdId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertThat(userRepository.findById(createdId)).isEmpty();
        assertThat(userRepository.findById(admin.getId())).isPresent();
    }

    @Test
    void singleAdminInvariantIsEnforcedInApiAndDatabase() throws Exception {
        User admin = saveUser("System Administrator", "admin@gmail.com", "Qwerty12!", Role.ADMIN);
        User citizen = saveUser("Demo Citizen", "citizen@cityfix.local", "Qwerty12!", Role.CITIZEN);
        String adminToken = login("admin@gmail.com", "Qwerty12!");

        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Second Admin",
                                  "email": "admin2@gmail.com",
                                  "password": "Qwerty12!",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/admin/users/{id}", citizen.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Promoted Admin",
                                  "email": "citizen@cityfix.local",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/admin/users/{id}", admin.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Demoted",
                                  "email": "admin@gmail.com",
                                  "role": "EMPLOYEE"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/admin/users/{id}", admin.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        assertThatThrownBy(() -> userRepository.saveAndFlush(new User(
                "Rogue Admin",
                "rogue@gmail.com",
                passwordEncoder.encode("Qwerty12!"),
                Role.ADMIN
        ))).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void nonAdminRolesAreForbiddenFromAdminEndpointsAndAdminIsScopedToUserManagement() throws Exception {
        saveUser("System Administrator", "admin@gmail.com", "Qwerty12!", Role.ADMIN);
        saveUser("Demo Citizen", "citizen@cityfix.local", "Qwerty12!", Role.CITIZEN);
        saveUser("Demo Employee", "employee@cityfix.local", "Qwerty12!", Role.EMPLOYEE);

        String adminToken = login("admin@gmail.com", "Qwerty12!");
        String citizenToken = login("citizen@cityfix.local", "Qwerty12!");
        String employeeToken = login("employee@cityfix.local", "Qwerty12!");

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/requests")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/requests/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void deletingUserWithExistingServiceRequestsReturnsConflict() throws Exception {
        saveUser("System Administrator", "admin@gmail.com", "Qwerty12!", Role.ADMIN);
        User citizen = saveUser("Active Citizen", "active@cityfix.local", "Qwerty12!", Role.CITIZEN);
        Category category = categoryRepository.findAll().get(0);
        District district = districtRepository.findAll().get(0);

        serviceRequestRepository.saveAndFlush(new ServiceRequest(
                "Broken lamp near park",
                "Street light is not working near the central park entrance.",
                "Abay Ave 15",
                citizen,
                category,
                district
        ));

        String adminToken = login("admin@gmail.com", "Qwerty12!");
        mockMvc.perform(delete("/api/admin/users/{id}", citizen.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        assertThat(userRepository.findById(citizen.getId())).isPresent();
    }

    private User saveUser(String name, String email, String rawPassword, Role role) {
        return userRepository.saveAndFlush(new User(name, email, passwordEncoder.encode(rawPassword), role));
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("accessToken").asText();
    }
}
