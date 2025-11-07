package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.HomeResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.HomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

/**
 * Rest Controller untuk menangani endpoint-endpoint yang terkait dengan
 * halaman utama atau dashboard (Home).
 * base URL /api.
 */
@RestController
@RequiredArgsConstructor // Meng-inject dependency (HomeService) via constructor
@RequestMapping("/api")
public class HomeRestController {

    // Dependency ke service yang menangani logika bisnis home
    private final HomeService homeService;

    // Menangani request GET ke /api
    @GetMapping
    public ResponseEntity<BaseResponseDTO<HomeResponseDTO>> getHomePage() {
        // Memanggil service untuk mendapatkan data konten home
        HomeResponseDTO data = homeService.getHomeContent();

        // Membungkus data ke dalam format response standar (BaseResponseDTO)
        BaseResponseDTO<HomeResponseDTO> response = new BaseResponseDTO<>(
                200, 
                "Success", 
                new Date(), 
                data 
        );

        // Mengembalikan response dengan status HTTP 200 (OK)
        return ResponseEntity.ok(response);
    }
}