package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.PackageService;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils; // Import JwtUtils
import com.fasterxml.jackson.databind.ObjectMapper;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kelas unit test untuk {PackageRestController}.
 * Menggunakan @WebMvcTest untuk isolasi controller dan @MockBean JwtUtils
 * untuk menghindari error dependency security.
 */
@WebMvcTest(controllers = PackageRestController.class)
@AutoConfigureMockMvc(addFilters = false) // Bypass security filter
@ActiveProfiles("test")
@DisplayName("Package REST Controller Tests")
public class PackageRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PackageService packageService;

    // Tambahkan MockBean JwtUtils agar ApplicationContext berhasil dimuat
    @MockBean
    private JwtUtils jwtUtils;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Tes skenario SUKSES (200 OK) untuk GET /api/package (Get All).
     */
    @Test
    @DisplayName("Should retrieve all packages successfully")
    public void testGetAllPackages_Success() throws Exception {
        when(packageService.getAllPackages()).thenReturn(List.of(new PackageResponseDTO()));

        mockMvc.perform(get("/api/package"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data").isArray());
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk GET /api/package/{id} (Get Detail).
     */
    @Test
    @DisplayName("Should retrieve package detail successfully")
    public void testGetDetailPackage_Success() throws Exception {
        String packageId = "PACK-123";
        PackageDetailResponseDTO mockResponse = new PackageDetailResponseDTO();
        mockResponse.setId(packageId);
        mockResponse.setPackageName("Detail Paket");

        when(packageService.getDetailById(packageId)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/package/" + packageId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(jsonPath("$.data.id").value(packageId));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk GET /api/package/{id}.
     * Controller menangkap RuntimeException dan mengubahnya menjadi 404.
     */
    @Test
    @DisplayName("Should return 404 when retrieving non-existent package detail")
    public void testGetDetailPackage_NotFound() throws Exception {
        String packageId = "PACK-999";
        String errorMsg = "Package not found";

        when(packageService.getDetailById(packageId)).thenThrow(new RuntimeException(errorMsg));

        mockMvc.perform(get("/api/package/" + packageId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }

    /**
     * Tes skenario SUKSES (201 Created) untuk POST /api/package/create.
     */
    @Test
    @DisplayName("Should create package successfully")
    public void testCreatePackage_Success() throws Exception {
        CreatePackageRequestDTO request = new CreatePackageRequestDTO();
        request.setPackageName("Test Package");
        // request.setUserId("user-123"); // Dihapus karena field userId di-comment di DTO
        request.setQuota(50);
        
        // PERBAIKAN: Gunakan waktu di masa depan yang aman (plus 1 hari)
        // agar tidak terkena validasi @FutureOrPresent karena pemotongan detik saat serialisasi JSON.
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setEndDate(LocalDateTime.now().plusDays(5));

        PackageResponseDTO mockResponse = new PackageResponseDTO();
        mockResponse.setId("PACK-NEW");
        mockResponse.setPrice(0L);

        when(packageService.createPackage(any(CreatePackageRequestDTO.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/api/package/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated()) // Sekarang seharusnya 201
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.data.price").value(0));
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk DELETE /api/package/{id}/delete.
     */
    @Test
    @DisplayName("Should delete package successfully")
    public void testDeletePackage_Success() throws Exception {
        String packageId = "PACK-123";
        doNothing().when(packageService).deletePackage(packageId);

        mockMvc.perform(delete("/api/package/" + packageId + "/delete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Package deleted successfully"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk DELETE /api/package/{id}/delete.
     * Controller menangkap NoSuchElementException -> return 404.
     */
    @Test
    @DisplayName("Should return 404 when deleting non-existent package")
    public void testDeletePackage_NotFound() throws Exception {
        String packageId = "PACK-999";
        String errorMsg = "Package not found";
        
        doThrow(new NoSuchElementException(errorMsg)).when(packageService).deletePackage(packageId);

        mockMvc.perform(delete("/api/package/" + packageId + "/delete"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.data").value(errorMsg));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk DELETE /api/package/{id}/delete.
     * Controller menangkap IllegalStateException -> return 400.
     */
    @Test
    @DisplayName("Should return 400 when deleting package not allowed")
    public void testDeletePackage_BadRequest() throws Exception {
        String packageId = "PACK-123";
        String errorMsg = "Cannot delete processed package";
        
        doThrow(new IllegalStateException(errorMsg)).when(packageService).deletePackage(packageId);

        mockMvc.perform(delete("/api/package/" + packageId + "/delete"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.data").value(errorMsg));
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk PUT /api/package/{id}/edit.
     */
    @Test
    @DisplayName("Should update package successfully")
    public void testUpdatePackage_Success() throws Exception {
        String packageId = "PACK-123";
        UpdatePackageRequestDTO request = new UpdatePackageRequestDTO();
        request.setPackageName("Updated Name");
        // request.setPrice(1000L); // Asumsi field valid

        PackageResponseDTO mockResponse = new PackageResponseDTO();
        mockResponse.setPackageName("Updated Name");

        when(packageService.updatePackage(eq(packageId), any(UpdatePackageRequestDTO.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/package/" + packageId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.packageName").value("Updated Name"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk PUT /api/package/{id}/edit.
     * Controller menangkap NoSuchElementException -> return 404.
     */
    @Test
    @DisplayName("Should return 404 when updating non-existent package")
    public void testUpdatePackage_NotFound() throws Exception {
        String packageId = "PACK-999";
        UpdatePackageRequestDTO request = new UpdatePackageRequestDTO();
        // Set field minimal agar lolos @Valid jika ada
        request.setPackageName("Name");

        when(packageService.updatePackage(eq(packageId), any(UpdatePackageRequestDTO.class)))
                .thenThrow(new NoSuchElementException("Package not found"));

        mockMvc.perform(put("/api/package/" + packageId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk PUT /api/package/{id}/edit.
     * Controller menangkap IllegalStateException/IllegalArgumentException -> return 400.
     */
    @Test
    @DisplayName("Should return 400 when updating package fails logic check")
    public void testUpdatePackage_BadRequest() throws Exception {
        String packageId = "PACK-123";
        UpdatePackageRequestDTO request = new UpdatePackageRequestDTO();
        request.setPackageName("Name");

        when(packageService.updatePackage(eq(packageId), any(UpdatePackageRequestDTO.class)))
                .thenThrow(new IllegalStateException("Cannot update processed package"));

        mockMvc.perform(put("/api/package/" + packageId + "/edit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    /**
     * Tes skenario SUKSES (200 OK) untuk PUT /api/package/{id}/process.
     */
    @Test
    @DisplayName("Should process package successfully")
    public void testProcessPackage_Success() throws Exception {
        String packageId = "PACK-123";
        PackageResponseDTO mockResponse = new PackageResponseDTO();
        mockResponse.setStatus("Processed");

        when(packageService.processPackage(packageId)).thenReturn(mockResponse);

        mockMvc.perform(put("/api/package/" + packageId + "/process"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Package processed successfully"));
    }

    /**
     * Tes skenario GAGAL (404 Not Found) untuk PUT /api/package/{id}/process.
     */
    @Test
    @DisplayName("Should return 404 when processing non-existent package")
    public void testProcessPackage_NotFound() throws Exception {
        String packageId = "PACK-999";
        when(packageService.processPackage(packageId))
                .thenThrow(new NoSuchElementException("Package not found"));

        mockMvc.perform(put("/api/package/" + packageId + "/process"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    /**
     * Tes skenario GAGAL (400 Bad Request) untuk PUT /api/package/{id}/process.
     */
    @Test
    @DisplayName("Should return 400 when processing package fails logic check")
    public void testProcessPackage_BadRequest() throws Exception {
        String packageId = "PACK-123";
        String errorMsg = "All plans must be fulfilled";
        when(packageService.processPackage(packageId))
                .thenThrow(new IllegalStateException(errorMsg));

        mockMvc.perform(put("/api/package/" + packageId + "/process"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(errorMsg));
    }
}