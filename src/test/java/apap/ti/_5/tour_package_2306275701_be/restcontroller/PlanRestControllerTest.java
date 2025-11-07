package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.PlanService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kelas unit test untuk {PlanRestController}.
 * Menguji endpoint 'nested' untuk *membuat* Plan baru
 * (POST /api/package/{packageId}/plan/create).
 * Mem-mock {PlanService} untuk mengisolasi tes.
 */
@SpringBootTest
@AutoConfigureMockMvc
public class PlanRestControllerTest {

    @Autowired
    private MockMvc mockMvc; // Untuk simulasi request HTTP

    @Autowired
    private ObjectMapper objectMapper; // Untuk konversi Objek ke JSON string

    @MockBean // Membuat mock dari PlanService
    private PlanService planService;

    private String packageId;
    private CreatePlanRequestDTO validCreateRequest;

    /**
     * Metode setup yang berjalan sebelum setiap tes (@Test).
     * Menginisialisasi data DTO yang valid untuk request.
     */
    @BeforeEach
    void setUp() {
        packageId = "PACK-123-001";

        // DTO request yang valid untuk tes
        validCreateRequest = new CreatePlanRequestDTO();
        validCreateRequest.setName("Test Plan");
        validCreateRequest.setActivityType("Flight");
        validCreateRequest.setStartDate(LocalDateTime.now().plusDays(1));
        validCreateRequest.setEndDate(LocalDateTime.now().plusDays(2));
        validCreateRequest.setStartLocation("Jakarta");
        validCreateRequest.setEndLocation("Bali");
    }

    /**
     * Tes skenario SUKSES (201 Created) untuk endpoint POST /create.
     */
    @Test
    public void testCreatePlan_Success_201() throws Exception {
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
                .andExpect(jsonPath("$.data.name").value("Test Plan")); // Cek data
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk endpoint POST /create.
     * Ini terjadi jika Package ID tidak ditemukan (service melempar NoSuchElementException).
     */
    @Test
    public void testCreatePlan_Fail_PackageNotFound_404() throws Exception {
        String errorMsg = "Package tidak ditemukan dengan id:" + packageId;
        
        // Mock service agar melempar error
        when(planService.createPlan(eq(packageId), any(CreatePlanRequestDTO.class)))
                .thenThrow(new NoSuchElementException(errorMsg));

        
        mockMvc.perform(post("/api/package/" + packageId + "/plan/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isNotFound()) // Harapkan 404 Not Found
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg)); // Cek pesan error
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk endpoint POST /create.
     * Ini terjadi jika service melempar IllegalStateException (misal: status package bukan 'Pending').
     */
    @Test
    public void testCreatePlan_Fail_IllegalState_400() throws Exception {
        String errorMsg = "Hanya package dengan status 'Pending' yang dapat ditambahkan plan.";
        
        // Mock service agar melempar error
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
     * Ini terjadi jika service melempar IllegalArgumentException (misal: validasi tanggal gagal).
     */
    @Test
    public void testCreatePlan_Fail_IllegalArgument_400() throws Exception {
        String errorMsg = "Plan end date cannot be earlier than plan start date.";
        
        // Mock service agar melempar error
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
    public void testCreatePlan_Fail_InvalidDTO_400() throws Exception {
        // Buat DTO request yang TIDAK VALID
        CreatePlanRequestDTO invalidRequest = new CreatePlanRequestDTO();
        invalidRequest.setName(null); // Akan gagal @NotBlank
        invalidRequest.setActivityType("Flight");
        invalidRequest.setStartDate(LocalDateTime.now().plusDays(1));
        // ... field lain yang @NotNull mungkin juga null

        
        mockMvc.perform(post("/api/package/" + packageId + "/plan/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest()); // Langsung 400 dari Spring Validation
    }
}