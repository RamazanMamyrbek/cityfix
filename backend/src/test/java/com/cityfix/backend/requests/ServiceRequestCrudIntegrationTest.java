package com.cityfix.backend.requests;

import com.cityfix.backend.auth.security.JwtService;
import com.cityfix.backend.catalogs.entity.Category;
import com.cityfix.backend.catalogs.entity.District;
import com.cityfix.backend.catalogs.repository.CategoryRepository;
import com.cityfix.backend.catalogs.repository.DistrictRepository;
import com.cityfix.backend.requests.repository.ServiceRequestRepository;
import com.cityfix.backend.support.AbstractIntegrationTest;
import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.entity.User;
import com.cityfix.backend.users.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class ServiceRequestCrudIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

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

    private User citizenOne;
    private User citizenTwo;
    private User employee;
    private String citizenOneToken;
    private String citizenTwoToken;
    private String employeeToken;
    private List<Category> categories;
    private List<District> districts;

    @BeforeEach
    void setUp() {
        serviceRequestRepository.deleteAll();
        userRepository.deleteAll();

        citizenOne = userRepository.save(new User(
                "Citizen One", "citizen1@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.CITIZEN));
        citizenTwo = userRepository.save(new User(
                "Citizen Two", "citizen2@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.CITIZEN));
        employee = userRepository.save(new User(
                "Employee One", "emp1@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.EMPLOYEE));

        citizenOneToken = jwtService.generateToken(citizenOne);
        citizenTwoToken = jwtService.generateToken(citizenTwo);
        employeeToken = jwtService.generateToken(employee);
        categories = categoryRepository.findAllByOrderByIdAsc();
        districts = districtRepository.findAllByOrderByIdAsc();
    }

    @Test
    void catalogsReturnSeededCategoriesAndDistricts() throws Exception {
        mockMvc.perform(get("/api/categories")
                        .header("Authorization", "Bearer " + citizenOneToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        mockMvc.perform(get("/api/districts")
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    void t04CreateValidRequestSetsNewAndOwnerFromToken() throws Exception {
        String payload = """
                {
                  "title": "Не работает фонарь",
                  "description": "Уличный фонарь не включается вечером возле дома.",
                  "address": "ул. Примерная, 12",
                  "categoryId": %d,
                  "districtId": %d,
                  "citizenId": %d
                }
                """.formatted(categories.get(0).getId(), districts.get(0).getId(), citizenTwo.getId());

        mockMvc.perform(post("/api/requests")
                        .header("Authorization", "Bearer " + citizenOneToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.citizen.id").value(citizenOne.getId()))
                .andExpect(jsonPath("$.employee").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.hasAttachment").value(false));
    }

    @Test
    void t05InvalidFieldsReturnBadRequestWithFieldErrors() throws Exception {
        String payload = """
                {
                  "title": "Ab",
                  "description": "Short",
                  "address": "123",
                  "categoryId": null,
                  "districtId": null
                }
                """;

        mockMvc.perform(post("/api/requests")
                        .header("Authorization", "Bearer " + citizenOneToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.title").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.description").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.address").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.categoryId").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.districtId").isNotEmpty());
    }

    @Test
    void t06CitizenCannotReadAnotherCitizensRequestAndListIsScoped() throws Exception {
        Long requestId = createRequest(citizenOneToken, "Яма на дороге", districts.get(0).getId());

        mockMvc.perform(get("/api/requests/{id}", requestId)
                        .header("Authorization", "Bearer " + citizenTwoToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/requests")
                        .header("Authorization", "Bearer " + citizenTwoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/requests/{id}", requestId)
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(requestId));
    }

    @Test
    void t13DistrictFilterReturnsOnlyMatchingRequests() throws Exception {
        createRequest(citizenOneToken, "Заявка в первом районе", districts.get(0).getId());
        createRequest(citizenTwoToken, "Заявка во втором районе", districts.get(1).getId());

        mockMvc.perform(get("/api/requests")
                        .param("districtId", String.valueOf(districts.get(1).getId()))
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].districtId").value(districts.get(1).getId()))
                .andExpect(jsonPath("$.items[0].title").value("Заявка во втором районе"));
    }

    @Test
    void ownerCanUpdateAndDeleteOwnUnassignedNewRequest() throws Exception {
        Long requestId = createRequest(citizenOneToken, "Сломана скамейка", districts.get(0).getId());

        String updatePayload = """
                {
                  "title": "Сломана скамейка во дворе",
                  "description": "Деревянная скамейка у детской площадки сломана полностью.",
                  "address": "ул. Примерная, 15",
                  "categoryId": %d,
                  "districtId": %d
                }
                """.formatted(categories.get(3).getId(), districts.get(2).getId());

        mockMvc.perform(put("/api/requests/{id}", requestId)
                        .header("Authorization", "Bearer " + citizenOneToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Сломана скамейка во дворе"))
                .andExpect(jsonPath("$.districtId").value(districts.get(2).getId()));

        mockMvc.perform(delete("/api/requests/{id}", requestId)
                        .header("Authorization", "Bearer " + citizenOneToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/requests/{id}", requestId)
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isNotFound());
    }

    private Long createRequest(String token, String title, Long districtId) throws Exception {
        String payload = """
                {
                  "title": "%s",
                  "description": "Подробное описание городской проблемы для проверки.",
                  "address": "ул. Тестовая, 10",
                  "categoryId": %d,
                  "districtId": %d
                }
                """.formatted(title, categories.get(0).getId(), districtId);

        MvcResult result = mockMvc.perform(post("/api/requests")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
