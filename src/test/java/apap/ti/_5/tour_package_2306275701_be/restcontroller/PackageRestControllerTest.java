package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePackageRequestDTO;

import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.PackageService;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kelas unit test untuk {PackageRestController}.
 * Menguji semua endpoint CRUD dan endpoint 'process' untuk Package,
 * mem-mock {PackageService} untuk mengisolasi tes di level controller.
 */
@SpringBootTest
@AutoConfigureMockMvc
public class PackageRestControllerTest {

    @Autowired
    private MockMvc mockMvc; // Untuk simulasi request HTTP

    @MockBean // Membuat mock dari PackageService
    private PackageService packageService;

    @Autowired
    private ObjectMapper objectMapper; // Untuk konversi Objek ke JSON string

    /**
     * Tes skenario SUKSES (200 OK) untuk GET /api/package (Get All).
     */
    @Test
    public void testGetAllPackages_Success() throws Exception {
        // Mock service mengembalikan list kosong (atau berisi DTO)
        when(packageService.getAllPackages()).thenReturn(List.of(new PackageResponseDTO()));

        mockMvc.perform(get("/api/package"))
                .andExpect(status().isOk()) // Harapkan 200 OK
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data").isArray()); // Harapkan data adalah array
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk GET /api/package/{id} (Get Detail).
     */
    @Test
    public void testGetDetailPackage_Success_200() throws Exception {
        String packageId = "PACK-123-001";
        PackageDetailResponseDTO mockResponse = new PackageDetailResponseDTO();
        mockResponse.setId(packageId);
        mockResponse.setPackageName("Detail Paket");

        // Mock service mengembalikan detail paket
        when(packageService.getDetailById(packageId)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/package/" + packageId))
                .andExpect(status().isOk()) // Harapkan 200 OK
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(jsonPath("$.data.id").value(packageId)); // Cek data
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk GET /api/package/{id} (Get Detail).
     * Ini terjadi jika service melempar error (misal: RuntimeException "Package not found").
     */
    @Test
    public void testGetDetailPackage_Fail_NotFound_404() throws Exception {
        String packageId = "PACK-999-999";
        String errorMsg = "Package not found";
        
        // Mock service melempar error saat ID tidak ditemukan
        when(packageService.getDetailById(packageId)).thenThrow(new RuntimeException(errorMsg)); 

        mockMvc.perform(get("/api/package/" + packageId))
                .andExpect(status().isNotFound()) // Harapkan 404 Not Found
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg)); // Cek pesan error
    }

    /**
     * Tes skenario SUKSES (201 Created) untuk POST /api/package/create.
     */
    @Test
    public void testCreatePackage_Success() throws Exception {
        // Buat DTO request yang valid
        CreatePackageRequestDTO request = new CreatePackageRequestDTO();
        request.setPackageName("Test Package");
        request.setUserId("user-123");
        request.setQuota(50);
        request.setStartDate(LocalDateTime.now());
        request.setEndDate(LocalDateTime.now().plusDays(5));
        
        // Buat mock response dari service
        PackageResponseDTO mockResponse = new PackageResponseDTO();
        mockResponse.setId("PACK-123-001");
        mockResponse.setPrice(0L); // Harga awal package adalah 0

        when(packageService.createPackage(any(CreatePackageRequestDTO.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/api/package/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))) // Kirim body JSON
                .andExpect(status().isCreated()) // Harapkan 201 Created
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.data.price").value(0)); // Cek harga awal
    }
    
    /**
     * Tes skenario SUKSES (200 OK) untuk DELETE /api/package/{id}/delete.
     */
    @Test
    public void testDeletePackage_Success() throws Exception {
        String packageId = "PACK-123-001";
        // Mock service delete (void) agar tidak melakukan apa-apa
        doNothing().when(packageService).deletePackage(packageId);

        mockMvc.perform(delete("/api/package/" + packageId + "/delete"))
                .andExpect(status().isOk()) // Harapkan 200 OK
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Package deleted successfully"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk DELETE /api/package/{id}/delete.
     * Ini terjadi jika service melempar NoSuchElementException (ID tidak ditemukan).
     */
    @Test
    public void testDeletePackage_NotFound() throws Exception {
        String packageId = "PACK-999-999";
        String errorMsg = "Package not found";
        // Mock service delete agar melempar error
        doThrow(new NoSuchElementException(errorMsg)).when(packageService).deletePackage(packageId);

        mockMvc.perform(delete("/api/package/" + packageId + "/delete"))
                .andExpect(status().isNotFound()) // Harapkan 404 Not Found
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Not Found")) // Cek 'message' standar controller
                .andExpect(jsonPath("$.data").value(errorMsg)); // Cek 'data' berisi pesan error
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk DELETE /api/package/{id}/delete.
     * Ini terjadi jika service melempar IllegalStateException (misal: status bukan 'Pending').
     */
    @Test
    public void testDeletePackage_BadRequest() throws Exception {
        String packageId = "PACK-123-001";
        String errorMsg = "Hanya package dengan status Pending yang dapat dihapus.";
        // Mock service delete agar melempar error
        doThrow(new IllegalStateException(errorMsg)).when(packageService).deletePackage(packageId);

        mockMvc.perform(delete("/api/package/" + packageId + "/delete"))
                .andExpect(status().isBadRequest()) // Harapkan 400 Bad Request
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Bad Request")) // Cek 'message' standar controller
                .andExpect(jsonPath("$.data").value(errorMsg)); // Cek 'data' berisi pesan error
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk PUT /api/package/{id}/edit.
     */
    @Test
    public void testUpdatePackage_Success() throws Exception {
        String packageId = "PACK-123-001";
        // Buat request DTO
        UpdatePackageRequestDTO request = new UpdatePackageRequestDTO();
        request.setPackageName("New Name");
        request.setStartDate(LocalDateTime.now());
        request.setEndDate(LocalDateTime.now().plusDays(5));

        // Buat mock response
        PackageResponseDTO mockResponse = new PackageResponseDTO();
        mockResponse.setPackageName("New Name");

        when(packageService.updatePackage(eq(packageId), any(UpdatePackageRequestDTO.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/package/" + packageId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk()) // Harapkan 200 OK
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.packageName").value("New Name")); // Cek data yg diupdate
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk PUT /api/package/{id}/edit.
     * Ini terjadi jika service melempar NoSuchElementException (ID tidak ditemukan).
     */
    @Test
    public void testUpdatePackage_Fail_NotFound_404() throws Exception {
        String packageId = "PACK-999-999";
        String errorMsg = "Package not found";
        
        UpdatePackageRequestDTO request = new UpdatePackageRequestDTO();
        request.setPackageName("New Name");
        request.setStartDate(LocalDateTime.now());
        request.setEndDate(LocalDateTime.now().plusDays(5));
        
        // Mock service update agar melempar error
        when(packageService.updatePackage(eq(packageId), any(UpdatePackageRequestDTO.class)))
            .thenThrow(new NoSuchElementException(errorMsg));
        
        mockMvc.perform(put("/api/package/" + packageId + "/edit")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound()) // Harapkan 404 Not Found
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk PUT /api/package/{id}/edit.
     * Ini terjadi jika service melempar error logika (misal: status bukan 'Pending').
     */
    @Test
    public void testUpdatePackage_Fail_IllegalState_400() throws Exception {
        String packageId = "PACK-123-001";
        String errorMsg = "Hanya package 'Pending' yang bisa diubah";
        
        UpdatePackageRequestDTO request = new UpdatePackageRequestDTO();
        request.setPackageName("New Name");
        request.setStartDate(LocalDateTime.now());
        request.setEndDate(LocalDateTime.now().plusDays(5));
        
        // Mock service update agar melempar error
        when(packageService.updatePackage(eq(packageId), any(UpdatePackageRequestDTO.class)))
            .thenThrow(new IllegalStateException(errorMsg));
        
        mockMvc.perform(put("/api/package/" + packageId + "/edit")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest()) // Harapkan 400 Bad Request
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk PUT /api/package/{id}/process.
     */
    @Test
    public void testProcessPackage_Success() throws Exception {
        String packageId = "PACK-123-001";
        PackageResponseDTO mockResponse = new PackageResponseDTO();
        mockResponse.setStatus("Processed");

        // Mock service process berhasil
        when(packageService.processPackage(packageId)).thenReturn(mockResponse);

        mockMvc.perform(put("/api/package/" + packageId + "/process"))
                .andExpect(status().isOk()) // Harapkan 200 OK
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Package processed successfully"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk PUT /api/package/{id}/process.
     * Ini terjadi jika ID package tidak ditemukan.
     */
    @Test
    public void testProcessPackage_Fail_NotFound_404() throws Exception {
        String packageId = "PACK-999-999";
        String errorMsg = "Package not found";
        
        // Mock service process melempar error
        when(packageService.processPackage(packageId))
            .thenThrow(new NoSuchElementException(errorMsg));
        
        mockMvc.perform(put("/api/package/" + packageId + "/process"))
                .andExpect(status().isNotFound()) // Harapkan 404 Not Found
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk PUT /api/package/{id}/process.
     * Ini terjadi jika service melempar error logika (misal: plan belum 'Fulfilled').
     */
    @Test
    public void testProcessPackage_Fail_IllegalState_400() throws Exception {
        String packageId = "PACK-123-001";
        String errorMsg = "Semua plan harus 'Fulfilled'";
        
        // Mock service process melempar error
        when(packageService.processPackage(packageId))
            .thenThrow(new IllegalStateException(errorMsg));
        
        mockMvc.perform(put("/api/package/" + packageId + "/process"))
                .andExpect(status().isBadRequest()) // Harapkan 400 Bad Request
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }
}