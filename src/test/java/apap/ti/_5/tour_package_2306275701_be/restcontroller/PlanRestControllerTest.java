package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.PlanService;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils; // Import JwtUtils
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kelas unit test untuk {PlanRestController}.
 * Menguji endpoint 'nested' untuk membuat Plan baru.
 */
@WebMvcTest(controllers = PlanRestController.class)
@AutoConfigureMockMvc(addFilters = false) // Bypass security filters
@ActiveProfiles("test")
@DisplayName("Plan REST Controller Tests")
class PlanRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PlanService planService;

    // Tambahkan MockBean JwtUtils agar ApplicationContext berhasil dimuat
    @MockBean
    private JwtUtils jwtUtils;

    private String packageId;
    private CreatePlanRequestDTO validCreateRequest;

    @BeforeEach
    void setUp() {
        packageId = "PACK-123-001";

        // DTO request yang valid untuk tes
        validCreateRequest = new CreatePlanRequestDTO();
        validCreateRequest.setName("Test Plan");
        validCreateRequest.setActivityType("Flight");
        // Gunakan waktu masa depan yang aman
        validCreateRequest.setStartDate(LocalDateTime.now().plusDays(1));
        validCreateRequest.setEndDate(LocalDateTime.now().plusDays(2));
        validCreateRequest.setStartLocation("Jakarta");
        validCreateRequest.setEndLocation("Bali");
    }

    /**
     * Tes skenario SUKSES (201 Created) untuk endpoint POST /create.
     */
    @Test
    @DisplayName("Should create plan successfully")
    void testCreatePlan_Success() throws Exception {
        // Siapkan DTO respons palsu dari service
        PlanResponseDTO mockResponse = new PlanResponseDTO();
        mockResponse.setId(UUID.randomUUID().toString());
        mockResponse.setName("Test Plan");
        mockResponse.setStatus("Unfulfilled");

        when(planService.createPlan(eq(packageId), any(CreatePlanRequestDTO.class)))
                .thenReturn(mockResponse);

        // Lakukan request POST dan validasi respons
        mockMvc.perform(post("/api/package/" + packageId + "/plan/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isCreated()) // Harapkan 201 Created
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value("Plan created successfully"))
                .andExpect(jsonPath("$.data.name").value("Test Plan"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk endpoint POST /create.
     * Ini terjadi jika Package ID tidak ditemukan.
     */
    @Test
    @DisplayName("Should return 404 when creating plan for non-existent package")
    void testCreatePlan_PackageNotFound() throws Exception {
        String errorMsg = "Package tidak ditemukan dengan id:" + packageId;
        
        // Mock service agar melempar error
        when(planService.createPlan(eq(packageId), any(CreatePlanRequestDTO.class)))
                .thenThrow(new NoSuchElementException(errorMsg));

        mockMvc.perform(post("/api/package/" + packageId + "/plan/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isNotFound()) // Harapkan 404 Not Found
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk endpoint POST /create.
     * (IllegalStateException)
     */
    @Test
    @DisplayName("Should return 400 when creating plan fails due to illegal state")
    void testCreatePlan_IllegalState() throws Exception {
        String errorMsg = "Hanya package dengan status 'Pending' yang dapat ditambahkan plan.";
        
        when(planService.createPlan(eq(packageId), any(CreatePlanRequestDTO.class)))
                .thenThrow(new IllegalStateException(errorMsg));

        mockMvc.perform(post("/api/package/" + packageId + "/plan/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isBadRequest()) // Harapkan 400 Bad Request
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk endpoint POST /create.
     * (IllegalArgumentException)
     */
    @Test
    @DisplayName("Should return 400 when creating plan fails due to validation logic")
    void testCreatePlan_IllegalArgument() throws Exception {
        String errorMsg = "Plan end date cannot be earlier than plan start date.";
        
        when(planService.createPlan(eq(packageId), any(CreatePlanRequestDTO.class)))
                .thenThrow(new IllegalArgumentException(errorMsg));

        mockMvc.perform(post("/api/package/" + packageId + "/plan/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isBadRequest()) // Harapkan 400 Bad Request
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk endpoint POST /create.
     * Ini terjadi jika DTO yang dikirim tidak lolos anotasi validasi (@Valid).
     */
    @Test
    @DisplayName("Should return 400 when request body is invalid")
    void testCreatePlan_InvalidDTO() throws Exception {
        // Buat DTO request yang TIDAK VALID (field mandatory null)
        CreatePlanRequestDTO invalidRequest = new CreatePlanRequestDTO();
        invalidRequest.setActivityType("Flight");
        // Name, StartDate, EndDate, Location null -> akan gagal validasi

        mockMvc.perform(post("/api/package/" + packageId + "/plan/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest()); // Langsung 400 dari Spring Validation
    }
}