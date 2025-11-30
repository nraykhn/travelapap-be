package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.OrderedQuantityService;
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

import java.util.NoSuchElementException;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertThrows; // Tambahkan import ini
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = OrderedQuantityRestController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@DisplayName("Ordered Quantity REST Controller Tests")
class OrderedQuantityRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderedQuantityService orderedQuantityService;

    // Tambahkan MockBean untuk JwtUtils agar dependency injection terpenuhi
    @MockBean
    private JwtUtils jwtUtils;

    private PlanDetailResponseDTO planDetailResponseDTO;
    private CreateOrderedQuantityRequestDTO createOrderedQuantityRequest;
    private UpdateOrderedQuantityRequestDTO updateOrderedQuantityRequest;
    private UUID mockId;
    private UUID planId;

    @BeforeEach
    void setUp() {
        mockId = UUID.randomUUID();
        planId = UUID.randomUUID();

        // Setup Mock Response
        planDetailResponseDTO = new PlanDetailResponseDTO();

        // Setup Create Request
        createOrderedQuantityRequest = new CreateOrderedQuantityRequestDTO();
        createOrderedQuantityRequest.setPlanId(planId);
        createOrderedQuantityRequest.setActivityId("ACT-123");
        createOrderedQuantityRequest.setOrderedQuota(5);

        // Setup Update Request
        updateOrderedQuantityRequest = new UpdateOrderedQuantityRequestDTO();
        updateOrderedQuantityRequest.setOrderedQuota(10);
    }

    // ==================== CREATE ORDERED QUANTITY TESTS ====================

    @Test
    @DisplayName("Should create ordered quantity successfully")
    void testAddActivityToPlan_Success() throws Exception {
        when(orderedQuantityService.createOrderedQuantity(any(CreateOrderedQuantityRequestDTO.class)))
                .thenReturn(planDetailResponseDTO);

        mockMvc.perform(post("/api/ordered-activities/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createOrderedQuantityRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value("Activity added to plan successfully"))
                .andExpect(jsonPath("$.data").exists());

        verify(orderedQuantityService, times(1)).createOrderedQuantity(any());
    }

    @Test
    @DisplayName("Should return bad request when creating with validation error")
    void testAddActivityToPlan_ValidationError() throws Exception {
        CreateOrderedQuantityRequestDTO invalidRequest = new CreateOrderedQuantityRequestDTO();
        // Field kosong untuk memicu @Valid error

        mockMvc.perform(post("/api/ordered-activities/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest()); 

        verify(orderedQuantityService, never()).createOrderedQuantity(any());
    }

    @Test
    @DisplayName("Should return not found when Plan or Activity does not exist")
    void testAddActivityToPlan_NotFound() throws Exception {
        when(orderedQuantityService.createOrderedQuantity(any(CreateOrderedQuantityRequestDTO.class)))
                .thenThrow(new NoSuchElementException("Plan ID not found"));

        mockMvc.perform(post("/api/ordered-activities/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createOrderedQuantityRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(containsString("Plan ID not found")));

        verify(orderedQuantityService, times(1)).createOrderedQuantity(any());
    }

    @Test
    @DisplayName("Should return bad request when logic error occurs (e.g., quota exceeded)")
    void testAddActivityToPlan_BadRequest() throws Exception {
        when(orderedQuantityService.createOrderedQuantity(any(CreateOrderedQuantityRequestDTO.class)))
                .thenThrow(new IllegalStateException("Not enough quota"));

        mockMvc.perform(post("/api/ordered-activities/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createOrderedQuantityRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(containsString("Not enough quota")));

        verify(orderedQuantityService, times(1)).createOrderedQuantity(any());
    }

    @Test
    @DisplayName("Should handle exception when creating ordered quantity")
    void testAddActivityToPlan_Exception() {
        when(orderedQuantityService.createOrderedQuantity(any(CreateOrderedQuantityRequestDTO.class)))
                .thenThrow(new RuntimeException("Database error"));

        // Menggunakan assertThrows karena Controller tidak menangkap RuntimeException
        assertThrows(Exception.class, () -> {
            mockMvc.perform(post("/api/ordered-activities/create")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createOrderedQuantityRequest)));
        });

        verify(orderedQuantityService, times(1)).createOrderedQuantity(any());
    }

    // ==================== UPDATE ORDERED QUANTITY TESTS ====================

    @Test
    @DisplayName("Should update ordered quantity successfully")
    void testUpdateActivityInPlan_Success() throws Exception {
        when(orderedQuantityService.updateOrderedQuantity(eq(mockId), any(UpdateOrderedQuantityRequestDTO.class)))
                .thenReturn(planDetailResponseDTO);

        mockMvc.perform(put("/api/ordered-activities/{id}/edit", mockId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateOrderedQuantityRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Ordered activity updated successfully"))
                .andExpect(jsonPath("$.data").exists());

        verify(orderedQuantityService, times(1)).updateOrderedQuantity(eq(mockId), any());
    }

    @Test
    @DisplayName("Should return not found when OrderedQuantity does not exist during update")
    void testUpdateActivityInPlan_NotFound() throws Exception {
        when(orderedQuantityService.updateOrderedQuantity(eq(mockId), any(UpdateOrderedQuantityRequestDTO.class)))
                .thenThrow(new NoSuchElementException("Ordered Quantity ID not found"));

        mockMvc.perform(put("/api/ordered-activities/{id}/edit", mockId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateOrderedQuantityRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(containsString("Ordered Quantity ID not found")));

        verify(orderedQuantityService, times(1)).updateOrderedQuantity(eq(mockId), any());
    }

    @Test
    @DisplayName("Should return bad request when update logic fails")
    void testUpdateActivityInPlan_BadRequest() throws Exception {
        when(orderedQuantityService.updateOrderedQuantity(eq(mockId), any(UpdateOrderedQuantityRequestDTO.class)))
                .thenThrow(new IllegalArgumentException("Invalid quota"));

        mockMvc.perform(put("/api/ordered-activities/{id}/edit", mockId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateOrderedQuantityRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(containsString("Invalid quota")));

        verify(orderedQuantityService, times(1)).updateOrderedQuantity(eq(mockId), any());
    }

    @Test
    @DisplayName("Should handle exception when updating ordered quantity")
    void testUpdateActivityInPlan_Exception() {
        when(orderedQuantityService.updateOrderedQuantity(eq(mockId), any(UpdateOrderedQuantityRequestDTO.class)))
                .thenThrow(new RuntimeException("Database error"));

        // Menggunakan assertThrows karena Controller tidak menangkap RuntimeException
        assertThrows(Exception.class, () -> {
            mockMvc.perform(put("/api/ordered-activities/{id}/edit", mockId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateOrderedQuantityRequest)));
        });

        verify(orderedQuantityService, times(1)).updateOrderedQuantity(eq(mockId), any());
    }

    // ==================== DELETE ORDERED QUANTITY TESTS ====================

    @Test
    @DisplayName("Should delete ordered quantity successfully")
    void testDeleteOrderedQuantity_Success() throws Exception {
        when(orderedQuantityService.deleteOrderedQuantity(mockId))
                .thenReturn(planDetailResponseDTO);

        mockMvc.perform(delete("/api/ordered-activities/{id}/delete", mockId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Activity removed from plan successfully"))
                .andExpect(jsonPath("$.data").exists());

        verify(orderedQuantityService, times(1)).deleteOrderedQuantity(mockId);
    }

    @Test
    @DisplayName("Should return not found when deleting non-existent ordered quantity")
    void testDeleteOrderedQuantity_NotFound() throws Exception {
        when(orderedQuantityService.deleteOrderedQuantity(mockId))
                .thenThrow(new NoSuchElementException("ID not found"));

        mockMvc.perform(delete("/api/ordered-activities/{id}/delete", mockId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(containsString("ID not found")));

        verify(orderedQuantityService, times(1)).deleteOrderedQuantity(mockId);
    }

    @Test
    @DisplayName("Should return bad request when deletion is not allowed")
    void testDeleteOrderedQuantity_NotAllowed() throws Exception {
        when(orderedQuantityService.deleteOrderedQuantity(mockId))
                .thenThrow(new IllegalStateException("Cannot delete processed activity"));

        mockMvc.perform(delete("/api/ordered-activities/{id}/delete", mockId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(containsString("Cannot delete processed activity")));

        verify(orderedQuantityService, times(1)).deleteOrderedQuantity(mockId);
    }

    @Test
    @DisplayName("Should handle exception when deleting ordered quantity")
    void testDeleteOrderedQuantity_Exception() {
        when(orderedQuantityService.deleteOrderedQuantity(mockId))
                .thenThrow(new RuntimeException("Database error"));

        // Menggunakan assertThrows karena Controller tidak menangkap RuntimeException
        assertThrows(Exception.class, () -> {
            mockMvc.perform(delete("/api/ordered-activities/{id}/delete", mockId));
        });

        verify(orderedQuantityService, times(1)).deleteOrderedQuantity(mockId);
    }
}