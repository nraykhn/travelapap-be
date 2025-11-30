package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.StatisticsService;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils; // Import JwtUtils
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kelas unit test untuk {StatisticsRestController}.
 * Menguji endpoint statistik revenue (Query Param, Yearly, Monthly).
 */
@WebMvcTest(controllers = StatisticsRestController.class)
@AutoConfigureMockMvc(addFilters = false) // Bypass security filters
@ActiveProfiles("test")
@DisplayName("Statistics REST Controller Tests")
class StatisticsRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StatisticsService statisticsService;

    // Tambahkan MockBean JwtUtils agar ApplicationContext berhasil dimuat (menghindari error Security)
    @MockBean
    private JwtUtils jwtUtils;

    /**
     * Tes endpoint GET /api/statistics/revenue (Query Params).
     * Skenario: Mengirim parameter month dan year.
     */
    @Test
    @DisplayName("Should retrieve revenue statistics with query params")
    void testGetRevenueStatistics_WithParams() throws Exception {
        // Mock data response
        List<StatisticsResponseDTO> mockStats = new ArrayList<>();
        // Anda bisa menambahkan objek dummy ke dalam list jika perlu validasi isi data
        
        // Mock behavior service
        when(statisticsService.getStatistics(11, 2025)).thenReturn(mockStats);

        // Perform request
        mockMvc.perform(get("/api/statistics/revenue")
                        .param("month", "11")
                        .param("year", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(jsonPath("$.data").isArray());

        // Verify service call
        verify(statisticsService, times(1)).getStatistics(11, 2025);
    }

    /**
     * Tes endpoint GET /api/statistics/revenue (Query Params).
     * Skenario: Tidak mengirim parameter (null), memastikan service menangani null.
     */
    @Test
    @DisplayName("Should retrieve revenue statistics without query params")
    void testGetRevenueStatistics_NoParams() throws Exception {
        // Mock behavior service untuk input null
        when(statisticsService.getStatistics(null, null)).thenReturn(new ArrayList<>());

        // Perform request tanpa param
        mockMvc.perform(get("/api/statistics/revenue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200));

        // Verify service call
        verify(statisticsService, times(1)).getStatistics(null, null);
    }

    /**
     * Tes endpoint GET /api/statistics/revenue/yearly/{year}.
     */
    @Test
    @DisplayName("Should retrieve yearly revenue statistics")
    void testGetYearlyRevenue() throws Exception {
        int year = 2025;
        List<StatisticsResponseDTO> mockStats = new ArrayList<>();

        // Mock behavior
        when(statisticsService.getYearlyStatistics(year)).thenReturn(mockStats);

        // Perform request
        mockMvc.perform(get("/api/statistics/revenue/yearly/" + year))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Yearly statistics retrieved"))
                .andExpect(jsonPath("$.data").isArray());

        // Verify service call
        verify(statisticsService, times(1)).getYearlyStatistics(year);
    }

    /**
     * Tes endpoint GET /api/statistics/revenue/monthly/{year}/{month}.
     */
    @Test
    @DisplayName("Should retrieve monthly revenue statistics")
    void testGetMonthlyRevenue() throws Exception {
        int year = 2025;
        int month = 11;
        List<StatisticsResponseDTO> mockStats = new ArrayList<>();

        // Mock behavior
        when(statisticsService.getMonthlyStatistics(year, month)).thenReturn(mockStats);

        // Perform request
        mockMvc.perform(get("/api/statistics/revenue/monthly/" + year + "/" + month))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Monthly statistics retrieved"))
                .andExpect(jsonPath("$.data").isArray());

        // Verify service call
        verify(statisticsService, times(1)).getMonthlyStatistics(year, month);
    }
}