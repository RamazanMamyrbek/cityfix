package com.cityfix.backend.requests;

import com.cityfix.backend.auth.security.JwtService;
import com.cityfix.backend.catalogs.entity.Category;
import com.cityfix.backend.catalogs.entity.District;
import com.cityfix.backend.catalogs.repository.CategoryRepository;
import com.cityfix.backend.catalogs.repository.DistrictRepository;
import com.cityfix.backend.requests.entity.RequestStatus;
import com.cityfix.backend.requests.entity.ServiceRequest;
import com.cityfix.backend.requests.repository.ServiceRequestRepository;
import com.cityfix.backend.support.AbstractIntegrationTest;
import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.entity.User;
import com.cityfix.backend.users.repository.UserRepository;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class ServiceRequestWorkflowIntegrationTest extends AbstractIntegrationTest {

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

    private User citizen;
    private User employeeOne;
    private User employeeTwo;
    private String citizenToken;
    private String employeeOneToken;
    private String employeeTwoToken;
    private Category category;
    private District district;

    @BeforeEach
    void setUp() {
        serviceRequestRepository.deleteAll();
        userRepository.deleteAll();

        citizen = userRepository.save(new User(
                "Citizen", "citizen@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.CITIZEN));
        employeeOne = userRepository.save(new User(
                "Employee One", "emp1@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.EMPLOYEE));
        employeeTwo = userRepository.save(new User(
                "Employee Two", "emp2@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.EMPLOYEE));

        citizenToken = jwtService.generateToken(citizen);
        employeeOneToken = jwtService.generateToken(employeeOne);
        employeeTwoToken = jwtService.generateToken(employeeTwo);
        category = categoryRepository.findAllByOrderByIdAsc().get(0);
        district = districtRepository.findAllByOrderByIdAsc().get(0);
    }

    @Test
    void t07CitizenCannotChangeStatusOrAssign() throws Exception {
        ServiceRequest request = createRequest();

        mockMvc.perform(post("/api/requests/{id}/assign", request.getId())
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/requests/{id}/status", request.getId())
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void t08EmployeeClaimsRequestAndCitizenCannotModifyAfterClaim() throws Exception {
        ServiceRequest request = createRequest();

        mockMvc.perform(post("/api/requests/{id}/assign", request.getId())
                        .header("Authorization", "Bearer " + employeeOneToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.employee.id").value(employeeOne.getId()));

        String updatePayload = """
                {
                  "title": "Updated title",
                  "description": "Updated detailed description text.",
                  "address": "ул. Новая, 10",
                  "categoryId": %d,
                  "districtId": %d
                }
                """.formatted(category.getId(), district.getId());

        mockMvc.perform(put("/api/requests/{id}", request.getId())
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/requests/{id}", request.getId())
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isConflict());
    }

    @Test
    void t09CompetingEmployeeAssignmentsHaveSingleWinnerAndOneConflict() throws Exception {
        ServiceRequest request = createRequest();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        try {
            Callable<Integer> claimOne = () -> {
                ready.countDown();
                start.await();
                return mockMvc.perform(post("/api/requests/{id}/assign", request.getId())
                                .header("Authorization", "Bearer " + employeeOneToken))
                        .andReturn().getResponse().getStatus();
            };
            Callable<Integer> claimTwo = () -> {
                ready.countDown();
                start.await();
                return mockMvc.perform(post("/api/requests/{id}/assign", request.getId())
                                .header("Authorization", "Bearer " + employeeTwoToken))
                        .andReturn().getResponse().getStatus();
            };

            Future<Integer> f1 = pool.submit(claimOne);
            Future<Integer> f2 = pool.submit(claimTwo);
            ready.await();
            start.countDown();

            List<Integer> statuses = List.of(f1.get(), f2.get());
            assertThat(statuses).containsExactlyInAnyOrder(200, 409);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void t10ValidTransitionsReachResolvedAndRejectionRequiresNote() throws Exception {
        ServiceRequest request = createRequest();

        mockMvc.perform(post("/api/requests/{id}/assign", request.getId())
                        .header("Authorization", "Bearer " + employeeOneToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/requests/{id}/status", request.getId())
                        .header("Authorization", "Bearer " + employeeOneToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(patch("/api/requests/{id}/status", request.getId())
                        .header("Authorization", "Bearer " + employeeOneToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"resolutionNote\":\"Фонарь заменен\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNote").value("Фонарь заменен"));

        ServiceRequest second = createRequest();
        mockMvc.perform(post("/api/requests/{id}/assign", second.getId())
                        .header("Authorization", "Bearer " + employeeOneToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/requests/{id}/status", second.getId())
                        .header("Authorization", "Bearer " + employeeOneToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/requests/{id}/status", second.getId())
                        .header("Authorization", "Bearer " + employeeOneToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\",\"resolutionNote\":\"Дубликат существующей заявки\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.resolutionNote").value("Дубликат существующей заявки"));
    }

    @Test
    void t11InvalidTransitionReturnsConflict() throws Exception {
        ServiceRequest request = createRequest();
        mockMvc.perform(post("/api/requests/{id}/assign", request.getId())
                        .header("Authorization", "Bearer " + employeeOneToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/requests/{id}/status", request.getId())
                        .header("Authorization", "Bearer " + employeeOneToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void t14DifferentEmployeeCannotUpdateAssignedRequest() throws Exception {
        ServiceRequest request = createRequest();
        mockMvc.perform(post("/api/requests/{id}/assign", request.getId())
                        .header("Authorization", "Bearer " + employeeOneToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/requests/{id}/status", request.getId())
                        .header("Authorization", "Bearer " + employeeTwoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isForbidden());

        ServiceRequest reloaded = serviceRequestRepository.findById(request.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(RequestStatus.ACCEPTED);
    }

    private ServiceRequest createRequest() {
        return serviceRequestRepository.saveAndFlush(new ServiceRequest(
                "Яма на дороге",
                "Глубокая яма на проезжей части возле перекрестка.",
                "ул. Центральная, 5",
                citizen,
                category,
                district
        ));
    }
}
