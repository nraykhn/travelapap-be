package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.ActivityResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.ActivityService;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils;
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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ActivityRestController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@DisplayName("Activity REST Controller Tests")
class ActivityRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ActivityService activityService;

    @MockBean
    private JwtUtils jwtUtils;

    private String activityId;
    private CreateActivityRequestDTO validCreateRequest;
    private UpdateActivityRequestDTO validUpdateRequest;
    private ActivityResponseDTO mockResponseDTO;

    @BeforeEach
    void setUp() {
        activityId = "ACT-001";

        // Asumsi minimal DTO Response
        mockResponseDTO = new ActivityResponseDTO();
        mockResponseDTO.setId(activityId);
        mockResponseDTO.setActivityName("Penerbangan Jakarta-Bali");
        mockResponseDTO.setActivityType("Flight");
        mockResponseDTO.setPrice(1000000L);
        mockResponseDTO.setCapacity(100); // Menggunakan capacity

        // --- DTO CREATE REQUEST (Dibuat lengkap agar lolos @Valid) ---
        validCreateRequest = new CreateActivityRequestDTO();
        validCreateRequest.setActivityName("Penerbangan Pagi");
        validCreateRequest.setActivityType("Flight");
        validCreateRequest.setPrice(1200L);
        validCreateRequest.setCapacity(50);
        validCreateRequest.setStartDate(LocalDateTime.now().plusDays(1));
        validCreateRequest.setEndDate(LocalDateTime.now().plusDays(1).plusHours(4));
        validCreateRequest.setStartLocation("Jakarta");
        validCreateRequest.setEndLocation("Bali");
        // FIX: Tambahkan field yang mungkin hilang (berdasarkan error: 'Activity Item')
        validCreateRequest.setActivityItem("Tiket Pesawat"); 
        
        // --- DTO UPDATE REQUEST (Dibuat lengkap agar lolos @Valid) ---
        validUpdateRequest = new UpdateActivityRequestDTO();
        validUpdateRequest.setActivityName("Penerbangan Siang");
        validUpdateRequest.setPrice(1500L);
        validUpdateRequest.setCapacity(60);
        // FIX: Tambahkan semua field wajib yang hilang dari validasi error
        validUpdateRequest.setStartDate(LocalDateTime.now().plusDays(1)); 
        validUpdateRequest.setEndDate(LocalDateTime.now().plusDays(2)); 
        validUpdateRequest.setStartLocation("Jakarta");
        validUpdateRequest.setEndLocation("Bali");
        // validUpdateRequest.setActivityType("Flight"); // Asumsi tipe aktivitas juga wajib
        validUpdateRequest.setActivityItem("Tiket Pesawat");
    }

    // ==================== GET ALL (WITH FILTERS) TESTS ====================

    @Test
    @DisplayName("Should retrieve all activities without filters")
    void testGetAllActivities_NoFilters() throws Exception {
        when(activityService.getAllActivities(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(mockResponseDTO));

        mockMvc.perform(get("/api/activity"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].id").value(activityId));

        verify(activityService, times(1)).getAllActivities(null, null, null, null, null, null, null);
    }

    @Test
    @DisplayName("Should retrieve activities filtered by type and location")
    void testGetAllActivities_WithFilters() throws Exception {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("activityType", "Flight");
        params.add("startLocation", "Jakarta");
        params.add("endLocation", "Surabaya");

        when(activityService.getAllActivities(
                eq(null), eq("Flight"), eq(null), eq("Jakarta"), eq("Surabaya"), eq(null), eq(null)))
                .thenReturn(List.of(mockResponseDTO));

        mockMvc.perform(get("/api/activity").params(params))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200));

        verify(activityService, times(1)).getAllActivities(eq(null), eq("Flight"), eq(null), eq("Jakarta"), eq("Surabaya"), eq(null), eq(null));
    }

    // ==================== GET BY ID TESTS ====================

    @Test
    @DisplayName("Should retrieve activity by ID successfully")
    void testGetActivityById_Success() throws Exception {
        when(activityService.getActivityById(activityId)).thenReturn(mockResponseDTO);

        mockMvc.perform(get("/api/activity/" + activityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.id").value(activityId));
    }

    @Test
    @DisplayName("Should return 404 when activity ID not found")
    void testGetActivityById_NotFound() throws Exception {
        String errorMsg = "Activity not found";
        when(activityService.getActivityById(activityId))
                .thenThrow(new NoSuchElementException(errorMsg));

        mockMvc.perform(get("/api/activity/" + activityId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    // ==================== CREATE TESTS ====================

    @Test
    @DisplayName("Should create activity successfully")
    void testCreateActivity_Success() throws Exception {
        when(activityService.createActivity(any(CreateActivityRequestDTO.class)))
                .thenReturn(mockResponseDTO);

        mockMvc.perform(post("/api/activity/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isCreated()) // FIX: Sekarang seharusnya 201
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value("Activity created"))
                .andExpect(jsonPath("$.data.activityName").value(mockResponseDTO.getActivityName()));

        verify(activityService, times(1)).createActivity(any(CreateActivityRequestDTO.class));
    }

    @Test
    @DisplayName("Should return 400 when creating with validation/illegal argument error")
    void testCreateActivity_BadRequest() throws Exception {
        String errorMsg = "Price must be positive"; // Ganti mock error message menjadi yang Anda harapkan
        when(activityService.createActivity(any(CreateActivityRequestDTO.class)))
                .thenThrow(new IllegalArgumentException(errorMsg));

        mockMvc.perform(post("/api/activity/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg)); // FIX: Cek pesan error yang dimock, bukan yang gagal validasi DTO
    }

    // ==================== UPDATE TESTS ====================

    @Test
    @DisplayName("Should update activity successfully")
    void testUpdateActivity_Success() throws Exception {
        // Mock response dengan nama baru
        ActivityResponseDTO updatedResponse = new ActivityResponseDTO();
        updatedResponse.setActivityName(validUpdateRequest.getActivityName());

        when(activityService.updateActivity(eq(activityId), any(UpdateActivityRequestDTO.class)))
                .thenReturn(updatedResponse);

        mockMvc.perform(put("/api/activity/" + activityId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isOk()) // FIX: Sekarang seharusnya 200
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Activity updated"))
                .andExpect(jsonPath("$.data.activityName").value(validUpdateRequest.getActivityName()));

        verify(activityService, times(1)).updateActivity(eq(activityId), any(UpdateActivityRequestDTO.class));
    }

    @Test
    @DisplayName("Should return 404 when updating non-existent activity")
    void testUpdateActivity_NotFound() throws Exception {
        String errorMsg = "Activity ID not found for update";
        when(activityService.updateActivity(eq(activityId), any(UpdateActivityRequestDTO.class)))
                .thenThrow(new NoSuchElementException(errorMsg));

        mockMvc.perform(put("/api/activity/" + activityId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isNotFound()) // FIX: Sekarang seharusnya 404
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    @Test
    @DisplayName("Should return 400 when updating activity fails logic check (IllegalStateException)")
    void testUpdateActivity_IllegalState() throws Exception {
        String errorMsg = "Cannot change activity type after creation";
        when(activityService.updateActivity(eq(activityId), any(UpdateActivityRequestDTO.class)))
                .thenThrow(new IllegalStateException(errorMsg));

        mockMvc.perform(put("/api/activity/" + activityId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isBadRequest()) // FIX: Sekarang seharusnya 400
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    // ==================== DELETE TESTS ====================

    @Test
    @DisplayName("Should delete (soft delete) activity successfully")
    void testDeleteActivity_Success() throws Exception {
        doNothing().when(activityService).deleteActivity(activityId);

        mockMvc.perform(delete("/api/activity/" + activityId + "/delete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Activity deleted"))
                .andExpect(jsonPath("$.data").value("Activity soft-deleted successfully"));

        verify(activityService, times(1)).deleteActivity(activityId);
    }

    @Test
    @DisplayName("Should return 404 when deleting non-existent activity")
    void testDeleteActivity_NotFound() throws Exception {
        String errorMsg = "Activity ID not found for deletion";
        doThrow(new NoSuchElementException(errorMsg)).when(activityService).deleteActivity(activityId);

        mockMvc.perform(delete("/api/activity/" + activityId + "/delete"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    @Test
    @DisplayName("Should return 400 when deleting activity fails logic check")
    void testDeleteActivity_BadRequest() throws Exception {
        String errorMsg = "Activity cannot be deleted as it has active orders";
        doThrow(new IllegalStateException(errorMsg)).when(activityService).deleteActivity(activityId);

        mockMvc.perform(delete("/api/activity/" + activityId + "/delete"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }
}