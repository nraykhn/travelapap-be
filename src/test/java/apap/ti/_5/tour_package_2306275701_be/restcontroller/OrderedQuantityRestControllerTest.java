package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.OrderedQuantityService;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.NoSuchElementException;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq; 
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit test untuk {OrderedQuantityRestController}.
 * Menggunakan MockMvc untuk simulasi request HTTP dan mem-mock dependency
 */
@SpringBootTest
@AutoConfigureMockMvc
public class OrderedQuantityRestControllerTest {

    @Autowired
    private MockMvc mockMvc; // Untuk melakukan simulasi request HTTP

    @MockBean // Membuat mock dari OrderedQuantityService
    private OrderedQuantityService orderedQuantityService;

    @Autowired
    private ObjectMapper objectMapper; // Untuk konversi objek Java ke JSON String

    private CreateOrderedQuantityRequestDTO validCreateRequest; // DTO valid untuk tes POST
    private UpdateOrderedQuantityRequestDTO validUpdateRequest; // DTO valid untuk tes PUT
    private UUID mockOqId; // ID palsu untuk OrderedQuantity

    /**
     * Metode setup yang berjalan sebelum setiap tes (@Test).
     * Menginisialisasi data DTO yang valid untuk digunakan dalam tes.
     */
    @BeforeEach
    void setUp() {
        mockOqId = UUID.randomUUID();

        // Buat DTO yang VALID agar lolos validasi @Valid di controller
        validCreateRequest = new CreateOrderedQuantityRequestDTO();
        validCreateRequest.setPlanId(UUID.randomUUID());
        validCreateRequest.setActivityId("ACT-001");
        validCreateRequest.setOrderedQuota(10); 

        validUpdateRequest = new UpdateOrderedQuantityRequestDTO();
        validUpdateRequest.setOrderedQuota(5); 
    }

    /**
     * Tes skenario SUKSES (201 Created) untuk endpoint POST /create.
     */
    @Test
    public void testAddActivityToPlan_Success_201() throws Exception {
        // DTO valid, service berhasil
        // Atur mock service untuk mengembalikan DTO kosong saat dipanggil
        when(orderedQuantityService.createOrderedQuantity(any(CreateOrderedQuantityRequestDTO.class)))
                .thenReturn(new PlanDetailResponseDTO());

        // Lakukan request POST dan validasi respons
        mockMvc.perform(post("/api/ordered-activities/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest))) // Kirim DTO valid sbg body
                .andExpect(status().isCreated()) // Harapkan status 201
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value("Activity added to plan successfully"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk endpoint POST /create.
     * Ini terjadi jika service melempar NoSuchElementException.
     */
    @Test
    public void testAddActivityToPlan_Fail_NotFound_404() throws Exception {
        //  DTO valid, service melempar NoSuchElementException
        String errorMsg = "Plan not found";
        // Atur mock service untuk melempar error saat dipanggil
        when(orderedQuantityService.createOrderedQuantity(any(CreateOrderedQuantityRequestDTO.class)))
                .thenThrow(new NoSuchElementException(errorMsg));

        // Lakukan request POST dan validasi respons error 404
        mockMvc.perform(post("/api/ordered-activities/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isNotFound()) // Harapkan status 404
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk endpoint POST /create.
     * Ini terjadi jika service melempar error logika (misal: kuota tidak cukup).
     */
    @Test
    public void testAddActivityToPlan_Fail_BadRequest_400() throws Exception {
        // DTO valid, service melempar IllegalStateException (misal: kuota tidak cukup)
        String errorMsg = "Total Ordered Quantity melebihi kuota Package";
        // Atur mock service untuk melempar error saat dipanggil
        when(orderedQuantityService.createOrderedQuantity(any(CreateOrderedQuantityRequestDTO.class)))
                .thenThrow(new IllegalStateException(errorMsg));

        // Lakukan request POST dan validasi respons error 400
        mockMvc.perform(post("/api/ordered-activities/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isBadRequest()) // Harapkan status 400
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk endpoint POST /create.
     * Ini terjadi jika DTO yang dikirim tidak lolos anotasi validasi (@Valid).
     */
    @Test
    public void testAddActivityToPlan_Fail_Validation_400() throws Exception {
        // DTO tidak valid (misal: quota 0), ditangkap oleh @Valid
        CreateOrderedQuantityRequestDTO invalidRequest = new CreateOrderedQuantityRequestDTO();
        invalidRequest.setPlanId(null); // Gagal @NotNull
        invalidRequest.setOrderedQuota(0); // Gagal @Min(1)

        // Lakukan request POST dengan DTO tidak valid
        mockMvc.perform(post("/api/ordered-activities/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest()); // Langsung 400 dari Spring Validation
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk endpoint PUT /{id}/edit.
     */
    @Test
    public void testUpdateActivity_Success_200() throws Exception {
        // DTO valid, service berhasil
        // Atur mock service untuk berhasil saat dipanggil dengan ID dan DTO yang sesuai
        when(orderedQuantityService.updateOrderedQuantity(eq(mockOqId), any(UpdateOrderedQuantityRequestDTO.class)))
                .thenReturn(new PlanDetailResponseDTO());

        // Lakukan request PUT dan validasi respons
        mockMvc.perform(put("/api/ordered-activities/" + mockOqId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isOk()) // Harapkan status 200 OK
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Ordered activity updated successfully"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk endpoint PUT /{id}/edit.
     * Ini terjadi jika OQ ID tidak ditemukan (service melempar NoSuchElementException).
     */
    @Test
    public void testUpdateActivity_Fail_NotFound_404() throws Exception {
        // DTO valid, service melempar NoSuchElementException
        String errorMsg = "Ordered Quantity not found";
        // Atur mock service untuk melempar error
        when(orderedQuantityService.updateOrderedQuantity(eq(mockOqId), any(UpdateOrderedQuantityRequestDTO.class)))
                .thenThrow(new NoSuchElementException(errorMsg));

        // Lakukan request PUT dan validasi respons error 404
        mockMvc.perform(put("/api/ordered-activities/" + mockOqId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isNotFound()) // Harapkan status 404
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk endpoint PUT /{id}/edit.
     * Ini terjadi jika service melempar error logika (misal: kuota tidak cukup).
     */
    @Test
    public void testUpdateActivity_Fail_BadRequest_400() throws Exception {
        // DTO valid, service melempar IllegalArgumentException (misal: kuota activity tidak cukup)
        String errorMsg = "Ordered Quantity melebihi sisa kapasitas Activity.";
        // Atur mock service untuk melempar error
        when(orderedQuantityService.updateOrderedQuantity(eq(mockOqId), any(UpdateOrderedQuantityRequestDTO.class)))
                .thenThrow(new IllegalArgumentException(errorMsg));

        // Lakukan request PUT dan validasi respons error 400
        mockMvc.perform(put("/api/ordered-activities/" + mockOqId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest)))
                .andExpect(status().isBadRequest()) // Harapkan status 400
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk endpoint DELETE /{id}/delete.
     */
    @Test
    public void testDeleteActivity_Success_200() throws Exception {
        // Service berhasil
        // Atur mock service untuk berhasil saat dipanggil
        when(orderedQuantityService.deleteOrderedQuantity(mockOqId))
                .thenReturn(new PlanDetailResponseDTO());

        // Lakukan request DELETE dan validasi respons
        mockMvc.perform(delete("/api/ordered-activities/" + mockOqId + "/delete"))
                .andExpect(status().isOk()) // Harapkan status 200 OK
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Activity removed from plan successfully"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk endpoint DELETE /{id}/delete.
     * Ini terjadi jika OQ ID tidak ditemukan (service melempar NoSuchElementException).
     */
    @Test
    public void testDeleteActivity_Fail_NotFound_404() throws Exception {
        // Service melempar NoSuchElementException
        String errorMsg = "Ordered Quantity not found";
        // Atur mock service untuk melempar error
        when(orderedQuantityService.deleteOrderedQuantity(mockOqId))
                .thenThrow(new NoSuchElementException(errorMsg));

        // Lakukan request DELETE dan validasi respons error 404
        mockMvc.perform(delete("/api/ordered-activities/" + mockOqId + "/delete"))
                .andExpect(status().isNotFound()) // Harapkan status 404
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk endpoint DELETE /{id}/delete.
     * Ini terjadi jika service melempar error logika (misal: package sudah "Processed").
     */
    @Test
    public void testDeleteActivity_Fail_BadRequest_400() throws Exception {
        // Service melempar IllegalStateException (misal: package sudah "Processed")
        String errorMsg = "Hanya dapat menghapus dari package berstatus 'Pending'.";
        // Atur mock service untuk melempar error
        when(orderedQuantityService.deleteOrderedQuantity(mockOqId))
                .thenThrow(new IllegalStateException(errorMsg));

        // Lakukan request DELETE dan validasi respons error 400
        mockMvc.perform(delete("/api/ordered-activities/" + mockOqId + "/delete"))
                .andExpect(status().isBadRequest()) // Harapkan status 400
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }
}