// package apap.ti._5.tour_package_2306275701_be.restservice;

// import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
// import apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO;
// import org.junit.jupiter.api.BeforeEach;
// import org.junit.jupiter.api.DisplayName;
// import org.junit.jupiter.api.Test;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.boot.test.context.SpringBootTest;
// import org.springframework.boot.test.mock.mockito.MockBean;

// import java.util.Collections;
// import java.util.List;

// import static org.junit.jupiter.api.Assertions.*;
// import static org.mockito.Mockito.*;

// /**
//  * Kelas unit test untuk {StatisticsServiceImpl}.
//  * Tes ini memverifikasi bahwa logika percabangan di dalam service
//  * memanggil metode repository yang benar dan memproses data dengan benar.
//  */
// @SpringBootTest
// @DisplayName("Statistics Service Implementation Tests")
// public class StatisticsServiceImplTest {

//     @Autowired
//     private StatisticsService statisticsService; // Service yang akan diuji

//     @MockBean // Mock dependensi repository
//     private OrderedQuantityRepository orderedQuantityRepository;
    
//     // Data mock response DTO
//     private List<StatisticsResponseDTO> mockDtoList;

//     @BeforeEach
//     void setUp() {
//         // FIX: Membersihkan invocations sebelum setiap tes untuk mencegah ambiguitas
//         clearInvocations(orderedQuantityRepository); 
        
//         // Data sederhana untuk mock response (digunakan saat tidak ada pemrosesan khusus)
//         mockDtoList = List.of(new StatisticsResponseDTO("Flight", 1000L));

//         // Default mock untuk semua metode repository agar tidak ada NullPointerException
//         doReturn(mockDtoList).when(orderedQuantityRepository).findRevenueGroupedByTypeAndMonth(anyInt(), anyInt());
//         doReturn(mockDtoList).when(orderedQuantityRepository).findRevenueGroupedByType();
//         doReturn(Collections.emptyList()).when(orderedQuantityRepository).findMonthlyRevenueByYear(anyInt());
//     }

//     // ==================== TEST getStatistics (Endpoint Lama: Filter Umum) ====================

//     /**
//      * Tes Kasus 1A: Ketika Bulan (month) DAN Tahun (year) diisi.
//      * Memverifikasi service memanggil findRevenueGroupedByTypeAndMonth.
//      */
//     @Test
//     @DisplayName("Stat-1A: Should call findRevenueGroupedByTypeAndMonth when both month and year are provided")
//     public void testGetStatistics_Case1A_MonthAndYear() {
//         statisticsService.getStatistics(11, 2025);
        
//         // Verifikasi repository memanggil metode yang benar (Case A)
//         // Kita paksa verifikasi hanya terjadi 1 kali
//         verify(orderedQuantityRepository, times(1))
//                 .findRevenueGroupedByTypeAndMonth(11, 2025);
//         // Pastikan metode findRevenueGroupedByType TIDAK dipanggil
//         verify(orderedQuantityRepository, never()).findRevenueGroupedByType();
//     }

//     /**
//      * Tes Kasus 1B: Ketika HANYA Bulan (month) diisi (year = null).
//      * Service seharusnya melempar IllegalArgumentException.
//      */
//     @Test
//     @DisplayName("Stat-1B: Should throw IllegalArgumentException when only month is provided")
//     public void testGetStatistics_Case1B_MonthOnly() {
//         Exception e = assertThrows(IllegalArgumentException.class, () -> {
//             statisticsService.getStatistics(11, null);
//         });
//         assertEquals("Parameter 'year' wajib diisi.", e.getMessage());
        
//         verify(orderedQuantityRepository, never()).findRevenueGroupedByTypeAndMonth(anyInt(), anyInt());
//         verify(orderedQuantityRepository, never()).findRevenueGroupedByType();
//     }

//     /**
//      * Tes Kasus 1C: Ketika HANYA Tahun (year) yang diisi (month = null).
//      * Service seharusnya memanggil findRevenueGroupedByType (Case C).
//      */
//     @Test
//     @DisplayName("Stat-1C: Should call findRevenueGroupedByType when only year is provided (default behavior)")
//     public void testGetStatistics_Case1C_YearOnly() {
//         // Service memanggil Case C karena month == null
//         statisticsService.getStatistics(null, 2025);
        
//         // Verifikasi repository memanggil metode default (Case C)
//         verify(orderedQuantityRepository, times(1)).findRevenueGroupedByType();
//         verify(orderedQuantityRepository, never()).findRevenueGroupedByTypeAndMonth(anyInt(), anyInt());
//     }
    
//     /**
//      * Tes Kasus 1D: Ketika Keduanya (month dan year) null.
//      * Service seharusnya melempar IllegalArgumentException karena year == null.
//      */
//     @Test
//     @DisplayName("Stat-1D: Should throw IllegalArgumentException when both parameters are null")
//     public void testGetStatistics_Case1D_Neither() {
//         Exception e = assertThrows(IllegalArgumentException.class, () -> {
//             statisticsService.getStatistics(null, null);
//         });
//         assertEquals("Parameter 'year' wajib diisi.", e.getMessage());
        
//         verify(orderedQuantityRepository, never()).findRevenueGroupedByType();
//     }

//     // ==================== TEST getMonthlyStatistics (Endpoint /monthly/{year}/{month}) ====================

//     /**
//      * Tes endpoint getMonthlyStatistics.
//      * Seharusnya hanya memanggil findRevenueGroupedByTypeAndMonth.
//      */
//     @Test
//     @DisplayName("Monthly: Should call findRevenueGroupedByTypeAndMonth correctly")
//     public void testGetMonthlyStatistics_Success() {
//         statisticsService.getMonthlyStatistics(2024, 10);
        
//         // Verifikasi repository memanggil metode yang benar
//         verify(orderedQuantityRepository, times(1))
//                 .findRevenueGroupedByTypeAndMonth(10, 2024);
//         verify(orderedQuantityRepository, never()).findRevenueGroupedByType();
//     }

//     // ==================== TEST getYearlyStatistics (Endpoint /yearly/{year}) ====================

//     /**
//      * Tes endpoint getYearlyStatistics.
//      * Skenario: Data tersedia untuk beberapa bulan (Jan, Mar, Dec).
//      */
//     @Test
//     @DisplayName("Yearly: Should return 12 months with calculated revenue")
//     public void testGetYearlyStatistics_DataAvailable() {
//         // Data mentah dari repository: [ [Bulan 1, Total], [Bulan 3, Total], [Bulan 12, Total] ]
//         List<Object[]> rawData = List.of(
//             new Object[]{1, 500000L},
//             new Object[]{3, 200000L},
//             new Object[]{12, 1000000L}
//         );

//         doReturn(rawData).when(orderedQuantityRepository).findMonthlyRevenueByYear(2025);
        
//         List<StatisticsResponseDTO> result = statisticsService.getYearlyStatistics(2025);

//         // Verifikasi
//         assertNotNull(result);
//         assertEquals(12, result.size(), "Result list should contain exactly 12 months");
        
//         // Cek bulan yang ada datanya
//         assertEquals("Jan", result.get(0).getActivityType()); // Bulan 1 (Jan)
//         assertEquals(500000L, result.get(0).getTotalRevenue());

//         // Cek bulan yang kosong (Feb, Index 1)
//         assertEquals("Feb", result.get(1).getActivityType());
//         assertEquals(0L, result.get(1).getTotalRevenue(), "Revenue should be 0 for missing months");
        
//         // Cek bulan terakhir
//         assertEquals("Dec", result.get(11).getActivityType()); // Bulan 12 (Dec)
//         assertEquals(1000000L, result.get(11).getTotalRevenue());
        
//         verify(orderedQuantityRepository, times(1)).findMonthlyRevenueByYear(2025);
//     }
    
//     /**
//      * Tes endpoint getYearlyStatistics.
//      * Skenario: Repository mengembalikan List kosong.
//      */
//     @Test
//     @DisplayName("Yearly: Should return 12 months with zero revenue if repository returns empty list")
//     public void testGetYearlyStatistics_NoData() {
//         doReturn(Collections.emptyList()).when(orderedQuantityRepository).findMonthlyRevenueByYear(2024);
        
//         List<StatisticsResponseDTO> result = statisticsService.getYearlyStatistics(2024);

//         // Verifikasi
//         assertNotNull(result);
//         assertEquals(12, result.size(), "Result list should contain exactly 12 months");
        
//         // Cek semua revenue nol
//         assertTrue(result.stream().allMatch(s -> s.getTotalRevenue() == 0L), "All revenue should be zero");
        
//         verify(orderedQuantityRepository, times(1)).findMonthlyRevenueByYear(2024);
//     }
// }