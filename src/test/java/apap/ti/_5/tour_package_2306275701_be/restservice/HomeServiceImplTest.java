package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.restdto.response.HomeResponseDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Kelas unit test untuk {HomeServiceImpl}.
 */
@SpringBootTest
public class HomeServiceImplTest {

    @Autowired
    private HomeService homeService; // Meng-inject implementasi service (HomeServiceImpl)

    /**
     * Tes ini verifikasi metode getHomeContent()
     * mengembalikan data hardcoded yang diharapkan (judul, dll.).
     */
    @Test
    public void testGetHomeContent() {
        // Panggil metode yang akan diuji
        HomeResponseDTO response = homeService.getHomeContent();
        
        // Lakukan pengecekan (assertions)
        assertNotNull(response); // Pastikan respons tidak null
        // Pastikan judul sesuai dengan yang di-hardcode di service
        assertEquals("Tour Package Management System", response.getTitle());
    }
}