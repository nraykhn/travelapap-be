package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO;
import java.util.List;

public interface StatisticsService {
    /**
     * Mengambil data statistik revenue.
     * Jika month dan year null, ambil semua data.
     * Jika month dan year diisi, filter berdasarkan bulan dan tahun.
     */
    List<StatisticsResponseDTO> getStatistics(Integer month, Integer year);
}