package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;
import java.util.List;

/**
 * Rest Controller untuk menangani endpoint yang berkaitan dengan statistik,
 * untuk menampilkan data pendapatan (revenue).
 * Base URL: /api/statistics
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsRestController {

    // Service yang menangani logika kalkulasi statistik
    private final StatisticsService statisticsService;

    /**
     * Endpoint GET untuk mengambil data statistik pendapatan.
     * Dapat difilter berdasarkan bulan dan/atau tahun.
     * URL: /api/statistics
     */
    @GetMapping
    public ResponseEntity<BaseResponseDTO<List<StatisticsResponseDTO>>> getRevenueStatistics(
            // Parameter 'month', tidak wajib (opsional)
            @RequestParam(name = "month", required = false) Integer month,
            // Parameter 'year', tidak wajib (opsional)
            @RequestParam(name = "year", required = false) Integer year
    ) {
        // Memanggil service untuk mengambil data statistik berdasarkan filter
        List<StatisticsResponseDTO> stats = statisticsService.getStatistics(month, year);
        
        // Membungkus data statistik ke dalam BaseResponseDTO
        BaseResponseDTO<List<StatisticsResponseDTO>> response = new BaseResponseDTO<>(
                200,
                "Statistics retrieved successfully",
                new Date(),
                stats
        );
        
        // Mengembalikan response dengan status HTTP 200 (OK)
        return ResponseEntity.ok(response);
    }
}