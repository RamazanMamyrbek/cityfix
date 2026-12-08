package com.cityfix.backend.requests;

import com.cityfix.backend.auth.security.JwtService;
import com.cityfix.backend.catalogs.entity.Category;
import com.cityfix.backend.catalogs.entity.District;
import com.cityfix.backend.catalogs.repository.CategoryRepository;
import com.cityfix.backend.catalogs.repository.DistrictRepository;
import com.cityfix.backend.requests.repository.RequestStatusHistoryRepository;
import com.cityfix.backend.requests.repository.ServiceRequestRepository;
import com.cityfix.backend.support.AbstractIntegrationTest;
import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.entity.User;
import com.cityfix.backend.users.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.List;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class ServiceRequestEnhancementsIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RequestStatusHistoryRepository historyRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private DistrictRepository districtRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    private String citizenOneToken;
    private String citizenTwoToken;
    private String employeeToken;
    private List<Category> categories;
    private List<District> districts;

    @BeforeEach
    void setUp() {
        historyRepository.deleteAll();
        serviceRequestRepository.deleteAll();
        userRepository.deleteAll();

        User citizenOne = userRepository.save(new User(
                "Citizen One", "c1@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.CITIZEN));
        User citizenTwo = userRepository.save(new User(
                "Citizen Two", "c2@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.CITIZEN));
        User employee = userRepository.save(new User(
                "Staff Member", "staff@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.EMPLOYEE));

        citizenOneToken = jwtService.generateToken(citizenOne);
        citizenTwoToken = jwtService.generateToken(citizenTwo);
        employeeToken = jwtService.generateToken(employee);
        categories = categoryRepository.findAllByOrderByIdAsc();
        districts = districtRepository.findAllByOrderByIdAsc();
    }

    @Test
    void statusHistoryRecordsFullLifecycleAndEnforcesAccessControl() throws Exception {
        Long requestId = createRequest(citizenOneToken, "Ремонт уличного освещения", 1, 0);

        mockMvc.perform(post("/api/requests/{id}/assign", requestId)
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/requests/{id}/status", requestId)
                        .header("Authorization", "Bearer " + employeeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\",\"resolutionNote\":\"Начат ремонт\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/requests/{id}/status", requestId)
                        .header("Authorization", "Bearer " + employeeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"resolutionNote\":\"Освещение восстановлено\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/requests/{id}/history", requestId)
                        .header("Authorization", "Bearer " + citizenOneToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].oldStatus").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$[0].newStatus").value("NEW"))
                .andExpect(jsonPath("$[1].oldStatus").value("NEW"))
                .andExpect(jsonPath("$[1].newStatus").value("ACCEPTED"))
                .andExpect(jsonPath("$[2].oldStatus").value("ACCEPTED"))
                .andExpect(jsonPath("$[2].newStatus").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[2].comment").value("Начат ремонт"))
                .andExpect(jsonPath("$[3].oldStatus").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[3].newStatus").value("RESOLVED"))
                .andExpect(jsonPath("$[3].comment").value("Освещение восстановлено"));

        mockMvc.perform(get("/api/requests/{id}/history", requestId)
                        .header("Authorization", "Bearer " + citizenTwoToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffDashboardStatsAggregatesByStatusAndCategoryAndBlocksCitizens() throws Exception {
        Long r1 = createRequest(citizenOneToken, "Яма на дороге", 0, 0);
        Long r2 = createRequest(citizenOneToken, "Не горит фонарь", 1, 1);
        Long r3 = createRequest(citizenTwoToken, "Переполнен контейнер", 2, 0);

        mockMvc.perform(post("/api/requests/{id}/assign", r2)
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/requests/{id}/assign", r3)
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/requests/{id}/status", r3)
                        .header("Authorization", "Bearer " + employeeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/requests/{id}/status", r3)
                        .header("Authorization", "Bearer " + employeeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());

        assertThat(r1).isPositive();

        mockMvc.perform(get("/api/requests/stats")
                        .header("Authorization", "Bearer " + citizenOneToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/requests/stats")
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRequests").value(3))
                .andExpect(jsonPath("$.newCount").value(1))
                .andExpect(jsonPath("$.inProcessingCount").value(1))
                .andExpect(jsonPath("$.resolvedCount").value(1))
                .andExpect(jsonPath("$.rejectedCount").value(0))
                .andExpect(jsonPath("$.byCategory.length()").value(4));
    }

    @Test
    void employeeCanPrioritizeSortFilterAndExportCsv() throws Exception {
        Long lowId = createRequest(citizenOneToken, "Повреждённая скамейка", 3, 0);
        Long criticalId = createRequest(citizenOneToken, "Открытый канализационный люк", 0, 1);

        mockMvc.perform(patch("/api/requests/{id}/priority", lowId)
                        .header("Authorization", "Bearer " + citizenOneToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priority\":\"CRITICAL\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/requests/{id}/priority", lowId)
                        .header("Authorization", "Bearer " + employeeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priority\":\"LOW\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priority").value("LOW"));

        mockMvc.perform(patch("/api/requests/{id}/priority", criticalId)
                        .header("Authorization", "Bearer " + employeeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priority\":\"CRITICAL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priority").value("CRITICAL"));

        mockMvc.perform(get("/api/requests")
                        .param("sort", "priority,desc")
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(criticalId))
                .andExpect(jsonPath("$.items[0].priority").value("CRITICAL"))
                .andExpect(jsonPath("$.items[1].id").value(lowId))
                .andExpect(jsonPath("$.items[1].priority").value("LOW"));

        mockMvc.perform(get("/api/requests/export")
                        .header("Authorization", "Bearer " + citizenOneToken))
                .andExpect(status().isForbidden());

        MvcResult csvResult = mockMvc.perform(get("/api/requests/export")
                        .param("priority", "CRITICAL")
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("text/csv")))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("cityfix-requests.csv")))
                .andReturn();

        String csv = new String(csvResult.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(csv).startsWith("\uFEFFID,Title,Status,Priority,");
        assertThat(csv).contains("Открытый канализационный люк");
        assertThat(csv).doesNotContain("Повреждённая скамейка");
    }

    private Long createRequest(String token, String title, int categoryIdx, int districtIdx) throws Exception {
        String payload = """
                {
                  "title": "%s",
                  "description": "Подробное описание городской проблемы для проверки расширений.",
                  "address": "ул. Тестовая, 25",
                  "categoryId": %d,
                  "districtId": %d
                }
                """.formatted(title, categories.get(categoryIdx).getId(), districts.get(districtIdx).getId());

        MvcResult result = mockMvc.perform(post("/api/requests")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
