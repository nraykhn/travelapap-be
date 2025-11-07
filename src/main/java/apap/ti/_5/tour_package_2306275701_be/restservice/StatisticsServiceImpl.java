package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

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
    @Override
    public List<StatisticsResponseDTO> getStatistics(Integer month, Integer year) {
        
        // KASUS 1: Jika KEDUANYA diisi (Bulan DAN Tahun)
        if (month != null && year != null) {
            // Panggil query yang memfilter berdasarkan bulan dan tahun
            return orderedQuantityRepository.findRevenueGroupedByTypeAndMonth(month, year);
        } 
        // KASUS 2: Jika HANYA TAHUN diisi
        else if (year != null && month == null) {
            // Panggil query yang hanya memfilter berdasarkan tahun
            return orderedQuantityRepository.findRevenueByYear(year);
        }
        // KASUS 3: Jika KEDUANYA kosong (atau hanya bulan yang diisi, yang diabaikan)
        else {
            // Panggil query yang mengambil semua data (all time)
            return orderedQuantityRepository.findRevenueGroupedByType();
        }
    }
}