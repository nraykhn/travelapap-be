package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
    // Endpoint Lama (Query Params)
    @GetMapping("/revenue")
    public ResponseEntity<BaseResponseDTO<List<StatisticsResponseDTO>>> getRevenueStatistics(
            @RequestParam(name = "month", required = false) Integer month,
            @RequestParam(name = "year", required = false) Integer year
    ) {
        var stats = statisticsService.getStatistics(month, year);
        return ResponseEntity.ok(new BaseResponseDTO<>(200, "Success", new Date(), stats));
    }

    // 1. Endpoint Yearly: Statistik per Bulan dalam 1 Tahun
    // URL: /api/statistics/revenue/yearly/{year}
    @GetMapping("/revenue/yearly/{year}")
    public ResponseEntity<BaseResponseDTO<List<StatisticsResponseDTO>>> getYearlyRevenue(
            @PathVariable("year") Integer year
    ) {
        var stats = statisticsService.getYearlyStatistics(year);
        return ResponseEntity.ok(new BaseResponseDTO<>(200, "Yearly statistics retrieved", new Date(), stats));
    }

    // 2. Endpoint Monthly: Statistik per Activity Type dalam 1 Bulan
    // URL: /api/statistics/revenue/monthly/{year}/{month}
    @GetMapping("/revenue/monthly/{year}/{month}")
    public ResponseEntity<BaseResponseDTO<List<StatisticsResponseDTO>>> getMonthlyRevenue(
            @PathVariable("year") Integer year,
            @PathVariable("month") Integer month
    ) {
        var stats = statisticsService.getMonthlyStatistics(year, month);
        return ResponseEntity.ok(new BaseResponseDTO<>(200, "Monthly statistics retrieved", new Date(), stats));
    }
}