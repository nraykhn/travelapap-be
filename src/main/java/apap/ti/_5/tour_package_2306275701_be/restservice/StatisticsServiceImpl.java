package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.text.DateFormatSymbols;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementasi dari {StatisticsService}.
 * Untuk mengambil data statistik pendapatan
 * berdasarkan filter waktu (bulan, tahun, atau semua waktu).
 */
@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    // Repository untuk mengakses query statistik pendapatan
    private final OrderedQuantityRepository orderedQuantityRepository;

    /**
     * Mengambil daftar statistik pendapatan yang dikelompokkan berdasarkan tipe aktivitas.
     *
     * @param month Bulan (Integer, opsional)
     * @param year Tahun (Integer, opsional)
     * @return Daftar {StatisticsResponseDTO} yang berisi hasil agregasi.
     */
    // @Override
    // public List<StatisticsResponseDTO> getStatistics(Integer month, Integer year) {
        
    //     // KASUS 1: Jika KEDUANYA diisi (Bulan DAN Tahun)
    //     if (month != null && year != null) {
    //         // Panggil query yang memfilter berdasarkan bulan dan tahun
    //         return orderedQuantityRepository.findRevenueGroupedByTypeAndMonth(month, year);
    //     } 
    //     // KASUS 2: Jika HANYA TAHUN diisi
    //     else if (year != null && month == null) {
    //         // Panggil query yang hanya memfilter berdasarkan tahun
    //         return orderedQuantityRepository.findRevenueByYear(year);
    //     }
    //     // KASUS 3: Jika KEDUANYA kosong (atau hanya bulan yang diisi, yang diabaikan)
    //     else {
    //         // Panggil query yang mengambil semua data (all time)
    //         return orderedQuantityRepository.findRevenueGroupedByType();
    //     }
    // }

    @Override
    public List<StatisticsResponseDTO> getStatistics(Integer month, Integer year) {
        // Logic lama (Opsional, jika masih dipakai oleh endpoint query params)
        if (year == null) {
            throw new IllegalArgumentException("Parameter 'year' wajib diisi.");
        }

        if (month != null && year != null) {
            return orderedQuantityRepository.findRevenueGroupedByTypeAndMonth(month, year);
        } else {
            return orderedQuantityRepository.findRevenueGroupedByType();
        }
        
    }

    // Endpoint: /monthly/{year}/{month}
    public List<StatisticsResponseDTO> getMonthlyStatistics(Integer year, Integer month) {
        return orderedQuantityRepository.findRevenueGroupedByTypeAndMonth(month, year);
    }

    // Endpoint: /yearly/{year}
    public List<StatisticsResponseDTO> getYearlyStatistics(Integer year) {
        // 1. Ambil data mentah dari DB: [ [1, 500000], [3, 200000] ] (Bulan, Total)
        List<Object[]> rawData = orderedQuantityRepository.findMonthlyRevenueByYear(year);

        // 2. Map ke HashMap agar mudah diakses: { 1: 500000, 3: 200000 }
        Map<Integer, Long> revenueMap = new HashMap<>();
        for (Object[] row : rawData) {
            Integer month = (Integer) row[0];
            Long total = (Long) row[1];
            revenueMap.put(month, total);
        }

        // 3. Buat List lengkap Jan-Des (1-12)
        List<StatisticsResponseDTO> result = new ArrayList<>();
        String[] monthNames = new DateFormatSymbols().getShortMonths(); // Jan, Feb, Mar...

        for (int i = 1; i <= 12; i++) {
            String label = monthNames[i - 1]; // "Jan", "Feb"
            Long revenue = revenueMap.getOrDefault(i, 0L); // Default 0 jika tidak ada data

            // Kita reuse StatisticsResponseDTO: activityType dipakai sebagai Label (Bulan)
            result.add(new StatisticsResponseDTO(label, revenue));
        }

        return result;
    }
}