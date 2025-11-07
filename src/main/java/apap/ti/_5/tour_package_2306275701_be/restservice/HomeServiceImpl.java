package apap.ti._5.tour_package_2306275701_be.restservice;
import apap.ti._5.tour_package_2306275701_be.restdto.response.HomeResponseDTO;
import org.springframework.stereotype.Service;

/**
 * Implementasi dari {HomeService}.
 * Menyediakan data statis (hardcoded) untuk konten halaman 'Home'.
 */
@Service
public class HomeServiceImpl implements HomeService {

    /**
     * Mengembalikan data konten untuk halaman beranda.
     * Data bersifat statis.
     */
    @Override
    public HomeResponseDTO getHomeContent() {
        // Membuat dan mengembalikan DTO dengan data hardcoded
        return new HomeResponseDTO(
                "Tour Package Management System", 
                "Manage your tour packages, activities, and plans efficiently",
                new String[] { "Activities", "Package", "Reports" } 
        );
    }
}