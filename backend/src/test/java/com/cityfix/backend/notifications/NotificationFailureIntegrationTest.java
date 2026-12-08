package com.cityfix.backend.notifications;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class NotificationFailureIntegrationTest extends AbstractIntegrationTest {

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

    @MockitoBean
    private JavaMailSender javaMailSender;

    private User citizen;
    private User employee;
    private String employeeToken;
    private Category category;
    private District district;

    @BeforeEach
    void setUp() {
        serviceRequestRepository.deleteAll();
        userRepository.deleteAll();

        citizen = userRepository.save(new User(
                "Citizen", "citizen@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.CITIZEN));
        employee = userRepository.save(new User(
                "Employee", "emp@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.EMPLOYEE));
        employeeToken = jwtService.generateToken(employee);
        category = categoryRepository.findAllByOrderByIdAsc().get(0);
        district = districtRepository.findAllByOrderByIdAsc().get(0);
    }

    @Test
    void t15SmtpFailureDoesNotRollbackStatusChangeAndRetriesBoundedTimes() throws Exception {
        doThrow(new MailSendException("Simulated SMTP outage"))
                .when(javaMailSender).send(any(SimpleMailMessage.class));

        ServiceRequest request = serviceRequestRepository.saveAndFlush(new ServiceRequest(
                "Переполненный контейнер",
                "Мусорный контейнер во дворе не вывозился неделю.",
                "ул. Зеленая, 7",
                citizen,
                category,
                district
        ));

        mockMvc.perform(post("/api/requests/{id}/assign", request.getId())
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        mockMvc.perform(patch("/api/requests/{id}/status", request.getId())
                        .header("Authorization", "Bearer " + employeeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        ServiceRequest persisted = serviceRequestRepository.findById(request.getId()).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo(RequestStatus.IN_PROGRESS);

        verify(javaMailSender, timeout(5000).times(6)).send(any(SimpleMailMessage.class));
    }
}
