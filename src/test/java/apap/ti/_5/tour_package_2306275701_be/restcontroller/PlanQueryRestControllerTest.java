package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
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
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kelas unit test untuk {PlanQueryRestController}.
 * Menguji endpoint untuk mengambil detail, update, delete, dan search
 * aktivitas yang tersedia untuk sebuah Plan.
 */
@WebMvcTest(controllers = PlanQueryRestController.class)
@AutoConfigureMockMvc(addFilters = false) // Bypass security filters
@ActiveProfiles("test")
@DisplayName("Plan Query REST Controller Tests")
class PlanQueryRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // Mock dependency dari controller
    @MockBean
    private PlanService planService;

    @MockBean
    private PlanRepository planRepository;

    @MockBean
    private ActivityRepository activityRepository;

    // Tambahkan MockBean JwtUtils agar ApplicationContext berhasil dimuat
    @MockBean
    private JwtUtils jwtUtils;

    // Data mock global
    private UUID planId;
    private String planIdStr;
    private UpdatePlanRequestDTO validUpdateRequest;
    private Plan mockPlan;

    @BeforeEach
    void setUp() {
        planId = UUID.randomUUID();
        planIdStr = planId.toString();

        // DTO update yang valid
        validUpdateRequest = new UpdatePlanRequestDTO();
        validUpdateRequest.setPlanName("Updated Plan Name");
        // Gunakan waktu masa depan yang aman untuk menghindari validasi @FutureOrPresent jika ada
        validUpdateRequest.setStartDate(LocalDateTime.now().plusDays(1));
        validUpdateRequest.setEndDate(LocalDateTime.now().plusDays(2));
        validUpdateRequest.setStartLocation("Jakarta");
        validUpdateRequest.setEndLocation("Bali");

        // Entity Plan palsu
        mockPlan = new Plan();
        mockPlan.setId(planId);
        mockPlan.setActivityType("Flight");
        mockPlan.setStartDate(LocalDateTime.now().plusDays(1));
        mockPlan.setEndDate(LocalDateTime.now().plusDays(2));
        mockPlan.setStartLocation("Jakarta");
        mockPlan.setEndLocation("Bali");
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk GET /api/plan/{id} (Get Detail).
     */
    @Test
    @DisplayName("Should retrieve plan details successfully")
    void testGetPlanById_Success() throws Exception {
        PlanDetailResponseDTO mockResponse = new PlanDetailResponseDTO();
        mockResponse.setId(planIdStr); // Perbaikan: Gunakan String ID
        mockResponse.setPlanName("Detail Plan Sukses");

        when(planService.getPlanById(planIdStr)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/plan/" + planIdStr))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Plan details retrieved successfully"))
                .andExpect(jsonPath("$.data.planName").value("Detail Plan Sukses"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk GET /api/plan/{id}.
     */
    @Test
    @DisplayName("Should return 404 when plan details not found")
    void testGetPlanById_NotFound() throws Exception {
        String errorMsg = "Plan tidak ditemukan";
        when(planService.getPlanById(planIdStr)).thenThrow(new NoSuchElementException(errorMsg));

        mockMvc.perform(get("/api/plan/" + planIdStr))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk PUT /api/plan/{id}/edit.
     */
    @Test
    @DisplayName("Should update plan successfully")
    void testUpdatePlan_Success() throws Exception {
        PlanResponseDTO mockResponse = new PlanResponseDTO();
        mockResponse.setId(planIdStr); // Perbaikan: Gunakan String ID
        mockResponse.setName("Updated Plan Name");

        when(planService.updatePlan(eq(planId), any(UpdatePlanRequestDTO.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/plan/" + planId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Plan updated successfully"))
                .andExpect(jsonPath("$.data.name").value("Updated Plan Name"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk PUT /api/plan/{id}/edit.
     */
    @Test
    @DisplayName("Should return 404 when updating non-existent plan")
    void testUpdatePlan_NotFound() throws Exception {
        String errorMsg = "Plan not found with id: " + planId;
        when(planService.updatePlan(eq(planId), any(UpdatePlanRequestDTO.class)))
                .thenThrow(new NoSuchElementException(errorMsg));

        mockMvc.perform(put("/api/plan/" + planId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk PUT /api/plan/{id}/edit.
     * (IllegalStateException)
     */
    @Test
    @DisplayName("Should return 400 when updating plan fails due to illegal state")
    void testUpdatePlan_IllegalState() throws Exception {
        String errorMsg = "Plan tidak dapat diubah karena telah memiliki Ordered Activities.";
        when(planService.updatePlan(eq(planId), any(UpdatePlanRequestDTO.class)))
                .thenThrow(new IllegalStateException(errorMsg));

        mockMvc.perform(put("/api/plan/" + planId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk PUT /api/plan/{id}/edit.
     * (IllegalArgumentException)
     */
    @Test
    @DisplayName("Should return 400 when updating plan fails due to validation")
    void testUpdatePlan_IllegalArgument() throws Exception {
        String errorMsg = "Plan end date cannot be earlier than plan start date.";
        when(planService.updatePlan(eq(planId), any(UpdatePlanRequestDTO.class)))
                .thenThrow(new IllegalArgumentException(errorMsg));

        mockMvc.perform(put("/api/plan/" + planId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk GET /api/plan/{id}/available-activities.
     */
    @Test
    @DisplayName("Should retrieve available activities for a plan")
    void testGetAvailableActivities_Success() throws Exception {
        // Mock Entity Activity
        Activity mockActivityEntity = new Activity();
        mockActivityEntity.setId("ACT-001");
        mockActivityEntity.setActivityName("Penerbangan Pagi");
        mockActivityEntity.setActivityType("Flight");
        mockActivityEntity.setPrice(1000L);
        // Pastikan Activity memiliki field yang diperlukan oleh ActivityResponseDTO::fromEntity

        // 1. Mock Repository mencari Plan -> Ketemu
        when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));

        // 2. Mock Repository mencari Activity -> Mengembalikan List<Activity>
        when(activityRepository.findAvailableActivities(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class), anyString(), anyString()
        )).thenReturn(List.of(mockActivityEntity));

        mockMvc.perform(get("/api/plan/" + planId + "/available-activities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Available activities retrieved"))
                // Pastikan struktur JSON sesuai dengan ActivityResponseDTO
                .andExpect(jsonPath("$.data[0].activityName").value("Penerbangan Pagi"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk GET /api/plan/{id}/available-activities.
     */
    @Test
    @DisplayName("Should return 404 when getting available activities for non-existent plan")
    void testGetAvailableActivities_PlanNotFound() throws Exception {
        // Mock Repository mencari Plan -> Tidak Ketemu (Empty)
        when(planRepository.findById(planId)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/plan/" + planId + "/available-activities"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Plan not found"));
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk DELETE /api/plan/{id}/delete.
     */
    @Test
    @DisplayName("Should delete plan successfully")
    void testDeletePlan_Success() throws Exception {
        doNothing().when(planService).deletePlan(planId);

        mockMvc.perform(delete("/api/plan/" + planId + "/delete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Plan deleted successfully"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk DELETE /api/plan/{id}/delete.
     */
    @Test
    @DisplayName("Should return 404 when deleting non-existent plan")
    void testDeletePlan_NotFound() throws Exception {
        String errorMsg = "Plan not found with id: " + planId;
        doThrow(new NoSuchElementException(errorMsg)).when(planService).deletePlan(planId);

        mockMvc.perform(delete("/api/plan/" + planId + "/delete"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk DELETE /api/plan/{id}/delete.
     */
    @Test
    @DisplayName("Should return 400 when deleting plan not allowed")
    void testDeletePlan_IllegalState() throws Exception {
        String errorMsg = "Hanya plan dari package berstatus 'Pending' yang dapat dihapus.";
        doThrow(new IllegalStateException(errorMsg)).when(planService).deletePlan(planId);

        mockMvc.perform(delete("/api/plan/" + planId + "/delete"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }
}