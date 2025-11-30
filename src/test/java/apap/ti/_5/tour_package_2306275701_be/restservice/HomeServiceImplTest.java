package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.restdto.response.HomeResponseDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kelas unit test untuk {HomeServiceImpl}.
 * Menggunakan @SpringBootTest untuk menguji implementasi service yang nyata.
 */
@SpringBootTest
@DisplayName("Home Service Implementation Tests")
public class HomeServiceImplTest {

    @Autowired
    private HomeService homeService; // Meng-inject implementasi service (HomeServiceImpl)

    /**
     * Tes ini verifikasi metode getHomeContent()
     * mengembalikan data hardcoded yang diharapkan (judul, dll.).
     */
    @Test
    @DisplayName("Should return hardcoded home content and verify data integrity")
    public void testGetHomeContent() {
        // Panggil metode yang akan diuji
        HomeResponseDTO response = homeService.getHomeContent();
        
        // --- Lakukan Pengecekan (Assertions) ---
        
        // 1. Pastikan respons tidak null
        assertNotNull(response, "Response DTO should not be null"); 
        
        // 2. Verifikasi konten utama
        assertEquals("Tour Package Management System", response.getTitle(), "Title should match the hardcoded value");
        assertNotNull(response.getSubtitle(), "Subtitle should not be null");

        // 3. Verifikasi list menu
        assertNotNull(response.getMenus(), "Menu items should not be null");
        assertEquals(3, response.getMenus().length, "Menu items length should be 3");
        assertTrue(response.getMenus()[0].equals("Activities") || response.getMenus()[0].equals("Package") || response.getMenus()[0].equals("Reports"), 
                   "Menu items should contain expected values");
    }
}