package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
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
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kelas unit test untuk {PlanQueryRestController}.
 * Menguji endpoint untuk mengambil detail, update, delete, dan search
 * aktivitas yang tersedia untuk sebuah Plan.
 * Mem-mock dependency service dan repository.
 */
@SpringBootTest
@AutoConfigureMockMvc
public class PlanQueryRestControllerTest {

    @Autowired
    private MockMvc mockMvc; // Untuk simulasi request HTTP

    @Autowired
    private ObjectMapper objectMapper; // Untuk konversi Objek ke JSON string

    // Mock dependency dari controller
    @MockBean
    private PlanService planService;
    @MockBean
    private PlanRepository planRepository;
    @MockBean
    private ActivityRepository activityRepository;

    // Data mock global
    private UUID planId;
    private String planIdStr;
    private UpdatePlanRequestDTO validUpdateRequest;
    private Plan mockPlan; // Entity Plan palsu untuk tes 'available-activities'

    /**
     * Metode setup yang berjalan sebelum setiap tes (@Test).
     * Menginisialisasi data mock yang akan digunakan.
     */
    @BeforeEach
    void setUp() {
        planId = UUID.randomUUID();
        planIdStr = planId.toString();

        // DTO update yang valid
        validUpdateRequest = new UpdatePlanRequestDTO();
        validUpdateRequest.setPlanName("Updated Plan Name");
        validUpdateRequest.setStartDate(LocalDateTime.now().plusDays(1));
        validUpdateRequest.setEndDate(LocalDateTime.now().plusDays(2));
        validUpdateRequest.setStartLocation("Jakarta");
        validUpdateRequest.setEndLocation("Bali");

        // Entity Plan palsu
        mockPlan = Plan.builder()
                .id(planId)
                .activityType("Flight")
                .startDate(LocalDateTime.now())
                .endDate(LocalDateTime.now().plusDays(1))
                .startLocation("Jakarta")
                .endLocation("Bali")
                .build();
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk GET /api/plan/{id} (Get Detail).
     */
    @Test
    public void testGetPlanById_Success_200() throws Exception {
        // Siapkan DTO respons palsu dari service
        PlanDetailResponseDTO mockResponse = new PlanDetailResponseDTO();
        mockResponse.setId(planIdStr);
        mockResponse.setPlanName("Detail Plan Sukses");
        
        when(planService.getPlanById(planIdStr)).thenReturn(mockResponse);

        
        mockMvc.perform(get("/api/plan/" + planIdStr))
                .andExpect(status().isOk()) // Harapkan 200 OK
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Plan details retrieved successfully"))
                .andExpect(jsonPath("$.data.id").value(planIdStr))
                .andExpect(jsonPath("$.data.planName").value("Detail Plan Sukses"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk GET /api/plan/{id} (Get Detail).
     * Ini terjadi jika service melempar NoSuchElementException.
     */
    @Test
    public void testGetPlanById_Fail_NotFound_404() throws Exception {
        String errorMsg = "Plan tidak ditemukan";
        
        // Mock service agar melempar error
        when(planService.getPlanById(planIdStr)).thenThrow(new NoSuchElementException(errorMsg));

        
        mockMvc.perform(get("/api/plan/" + planIdStr))
                .andExpect(status().isNotFound()) // Harapkan 404 Not Found
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg))
                .andExpect(jsonPath("$.data").isEmpty()); // Data harus null/kosong
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk PUT /api/plan/{id}/edit.
     */
    @Test
    public void testUpdatePlan_Success_200() throws Exception {
        // Siapkan DTO respons palsu dari service
        PlanResponseDTO mockResponse = new PlanResponseDTO();
        mockResponse.setId(planId.toString());
        mockResponse.setName("Updated Plan Name");

        when(planService.updatePlan(eq(planId), any(UpdatePlanRequestDTO.class)))
                .thenReturn(mockResponse);

        
        mockMvc.perform(put("/api/plan/" + planId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isOk()) // Harapkan 200 OK
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Plan updated successfully"))
                .andExpect(jsonPath("$.data.name").value("Updated Plan Name"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk PUT /api/plan/{id}/edit.
     * Ini terjadi jika service melempar NoSuchElementException (ID tidak ditemukan).
     */
    @Test
    public void testUpdatePlan_Fail_NotFound_404() throws Exception {
        String errorMsg = "Plan not found with id: " + planId;
        // Mock service agar melempar error
        when(planService.updatePlan(eq(planId), any(UpdatePlanRequestDTO.class)))
                .thenThrow(new NoSuchElementException(errorMsg));

        
        mockMvc.perform(put("/api/plan/" + planId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isNotFound()) // Harapkan 404 Not Found
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk PUT /api/plan/{id}/edit.
     * Ini terjadi jika service melempar IllegalStateException (misal: sudah ada OQ).
     */
    @Test
    public void testUpdatePlan_Fail_IllegalState_400() throws Exception {
        String errorMsg = "Plan tidak dapat diubah karena telah memiliki Ordered Activities.";
        // Mock service agar melempar error
        when(planService.updatePlan(eq(planId), any(UpdatePlanRequestDTO.class)))
                .thenThrow(new IllegalStateException(errorMsg));

        
        mockMvc.perform(put("/api/plan/" + planId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isBadRequest()) // Harapkan 400 Bad Request
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk PUT /api/plan/{id}/edit.
     * Ini terjadi jika service melempar IllegalArgumentException (misal: validasi tanggal gagal).
     */
    @Test
    public void testUpdatePlan_Fail_IllegalArgument_400() throws Exception {
        String errorMsg = "Plan end date cannot be earlier than plan start date.";
        // Mock service agar melempar error
        when(planService.updatePlan(eq(planId), any(UpdatePlanRequestDTO.class)))
                .thenThrow(new IllegalArgumentException(errorMsg));

        
        mockMvc.perform(put("/api/plan/" + planId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isBadRequest()) // Harapkan 400 Bad Request
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk GET /api/plan/{id}/available-activities.
     */
    @Test
    public void testGetAvailableActivities_Success_200() throws Exception {
        
        // Buat mock entity Activity
        Activity mockActivityEntity = Activity.builder()
                .id("ACT-001")
                .activityName("Penerbangan Pagi")
                .activityType("Flight")
                .price(1000L)
                .startDate(LocalDateTime.now())
                .endDate(LocalDateTime.now().plusDays(1))
                .startLocation("Jakarta")
                .endLocation("Bali")
                .build();
        
        // Mock repository untuk menemukan Plan
        when(planRepository.findById(planId)).thenReturn(Optional.of(mockPlan));

        // Mock repository untuk menemukan Activity (mengembalikan entity)
        when(activityRepository.findAvailableActivities(
                eq("Flight"), any(LocalDateTime.class), any(LocalDateTime.class), eq("Jakarta"), eq("Bali")
        )).thenReturn(List.of(mockActivityEntity)); // Kembalikan ENTITY

        
        mockMvc.perform(get("/api/plan/" + planId + "/available-activities"))
                .andExpect(status().isOk()) // Harapkan 200 OK
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Available activities retrieved"))
                .andExpect(jsonPath("$.data[0].activityName").value("Penerbangan Pagi")); // Cek data
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk GET /api/plan/{id}/available-activities.
     * Ini terjadi jika Plan ID tidak ditemukan oleh repository.
     */
    @Test
    public void testGetAvailableActivities_Fail_PlanNotFound_404() throws Exception {
        // Mock repository mengembalikan Optional kosong (tidak menemukan plan)
        when(planRepository.findById(planId)).thenReturn(Optional.empty());

        
        mockMvc.perform(get("/api/plan/" + planId + "/available-activities"))
                .andExpect(status().isNotFound()) // Harapkan 404 Not Found
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Plan not found"));
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk DELETE /api/plan/{id}/delete.
     */
    @Test
    public void testDeletePlan_Success_200() throws Exception {
        // Mock service delete (void) agar tidak melakukan apa-apa
        doNothing().when(planService).deletePlan(planId);

        
        mockMvc.perform(delete("/api/plan/" + planId + "/delete"))
                .andExpect(status().isOk()) // Harapkan 200 OK
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Plan deleted successfully"))
                .andExpect(jsonPath("$.data").value("Plan with id " + planId + " has been soft-deleted."));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk DELETE /api/plan/{id}/delete.
     * Ini terjadi jika service melempar NoSuchElementException (ID tidak ditemukan).
     */
    @Test
    public void testDeletePlan_Fail_NotFound_404() throws Exception {
        String errorMsg = "Plan not found with id: " + planId;
        // Mock service delete agar melempar error
        doThrow(new NoSuchElementException(errorMsg)).when(planService).deletePlan(planId);

        
        mockMvc.perform(delete("/api/plan/" + planId + "/delete"))
                .andExpect(status().isNotFound()) // Harapkan 404 Not Found
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk DELETE /api/plan/{id}/delete.
     * Ini terjadi jika service melempar IllegalStateException (misal: status package bukan 'Pending').
     */
    @Test
    public void testDeletePlan_Fail_IllegalState_400() throws Exception {
        String errorMsg = "Hanya plan dari package berstatus 'Pending' yang dapat dihapus.";
        // Mock service delete agar melempar error
        doThrow(new IllegalStateException(errorMsg)).when(planService).deletePlan(planId);

        
        mockMvc.perform(delete("/api/plan/" + planId + "/delete"))
                .andExpect(status().isBadRequest()) // Harapkan 400 Bad Request
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }
}