package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.mockito.Mockito.*;

/**
 * Kelas unit test untuk {StatisticsServiceImpl}.
 * Tes ini memverifikasi bahwa logika branching (percabangan) di dalam service
 * memanggil metode repository yang benar berdasarkan parameter (month, year)
 * yang diberikan.
 */
@SpringBootTest
public class StatisticsServiceImplTest {

    @Autowired
    private StatisticsService statisticsService; // Service yang akan diuji

    @MockBean // Mock dependensi repository
    private OrderedQuantityRepository orderedQuantityRepository;

    /**
     * Tes Kasus 1: Ketika Bulan (month) DAN Tahun (year) diisi.
     * Memverifikasi bahwa service memanggil query
     * {findRevenueGroupedByTypeAndMonth}.
     */
    @Test
    public void testGetStatistics_Case1_MonthAndYear() {
        // Panggil service dengan month dan year
        statisticsService.getStatistics(11, 2025);
        
        // Verifikasi repository memanggil metode yang benar
        verify(orderedQuantityRepository, times(1))
                .findRevenueGroupedByTypeAndMonth(11, 2025);
    }

    /**
     * Tes Kasus 2: Ketika HANYA Tahun (year) yang diisi (month = null).
     * Memverifikasi bahwa service memanggil query {findRevenueByYear}.
     */
    @Test
    public void testGetStatistics_Case2_YearOnly() {
        // Panggil service dengan null month dan year
        statisticsService.getStatistics(null, 2025);
        
        // Verifikasi repository memanggil metode yang benar
        verify(orderedQuantityRepository, times(1)).findRevenueByYear(2025);
    }

    /**
     * Tes Kasus 3: Ketika Keduanya (month dan year) null.
     * Memverifikasi bahwa service memanggil query default {findRevenueGroupedByType}.
     */
    @Test
    public void testGetStatistics_Case3_Neither() {
        // Panggil service dengan null month dan null year
        statisticsService.getStatistics(null, null);
        
        // Verifikasi repository memanggil metode yang benar
        verify(orderedQuantityRepository, times(1)).findRevenueGroupedByType();
    }
}