package com.cityfix.backend.attachments;

import com.cityfix.backend.attachments.entity.Attachment;
import com.cityfix.backend.attachments.repository.AttachmentRepository;
import com.cityfix.backend.attachments.storage.LocalAttachmentStorage;
import com.cityfix.backend.auth.security.JwtService;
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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class AttachmentIntegrationTest extends AbstractIntegrationTest {

    private static final byte[] VALID_PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AttachmentRepository attachmentRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private DistrictRepository districtRepository;

    @Autowired
    private LocalAttachmentStorage storage;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User owner;
    private User otherCitizen;
    private User employee;
    private String ownerToken;
    private String otherCitizenToken;
    private String employeeToken;
    private Category category;
    private District district;

    @BeforeEach
    void setUp() {
        attachmentRepository.deleteAll();
        serviceRequestRepository.deleteAll();
        userRepository.deleteAll();

        owner = userRepository.save(new User(
                "Owner", "owner@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.CITIZEN));
        otherCitizen = userRepository.save(new User(
                "Other", "other@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.CITIZEN));
        employee = userRepository.save(new User(
                "Employee", "employee@cityfix.local", passwordEncoder.encode("Pass12345!"), Role.EMPLOYEE));

        ownerToken = jwtService.generateToken(owner);
        otherCitizenToken = jwtService.generateToken(otherCitizen);
        employeeToken = jwtService.generateToken(employee);
        category = categoryRepository.findAllByOrderByIdAsc().get(0);
        district = districtRepository.findAllByOrderByIdAsc().get(0);
    }

    @Test
    void t12UnsupportedFileTypeReturns415EvenWithSpoofedFilename() throws Exception {
        ServiceRequest request = createRequest();
        MockMultipartFile spoofed = new MockMultipartFile(
                "file",
                "malicious.jpg",
                MediaType.IMAGE_JPEG_VALUE,
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/requests/{id}/attachment", request.getId())
                        .file(spoofed)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void oversizedAttachmentReturns413() throws Exception {
        ServiceRequest request = createRequest();
        byte[] oversized = new byte[5 * 1024 * 1024 + 10];
        oversized[0] = (byte) 0xFF;
        oversized[1] = (byte) 0xD8;
        oversized[2] = (byte) 0xFF;

        MockMultipartFile bigFile = new MockMultipartFile("file", "big.jpg", MediaType.IMAGE_JPEG_VALUE, oversized);

        mockMvc.perform(multipart("/api/requests/{id}/attachment", request.getId())
                        .file(bigFile)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.status").value(413));
    }

    @Test
    void uploadDownloadAccessControlDuplicateConflictAndDeleteCleanup() throws Exception {
        ServiceRequest request = createRequest();
        MockMultipartFile pngFile = new MockMultipartFile(
                "file", "../street-lamp.png", MediaType.IMAGE_PNG_VALUE, VALID_PNG);

        mockMvc.perform(multipart("/api/requests/{id}/attachment", request.getId())
                        .file(pngFile)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mimeType").value("image/png"))
                .andExpect(jsonPath("$.originalName").value("street-lamp.png"));

        mockMvc.perform(multipart("/api/requests/{id}/attachment", request.getId())
                        .file(pngFile)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/requests/{id}/attachment", request.getId())
                        .header("Authorization", "Bearer " + otherCitizenToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/requests/{id}/attachment", request.getId())
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(VALID_PNG));

        Attachment saved = attachmentRepository.findByRequestId(request.getId()).orElseThrow();
        Path storedPath = storage.getRootDir().resolve(saved.getStorageKey());
        assertThat(Files.exists(storedPath)).isTrue();

        mockMvc.perform(delete("/api/requests/{id}", request.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());

        assertThat(attachmentRepository.findByRequestId(request.getId())).isEmpty();
        assertThat(Files.exists(storedPath)).isFalse();
    }

    private ServiceRequest createRequest() {
        return serviceRequestRepository.saveAndFlush(new ServiceRequest(
                "Не работает освещение",
                "Фонарь возле пешеходного перехода не светится.",
                "ул. Парковая, 3",
                owner,
                category,
                district
        ));
    }
}
