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

@WebMvcTest(controllers = StatisticsRestController.class)
@AutoConfigureMockMvc(addFilters = false) // Bypass security filters
@ActiveProfiles("test")
@DisplayName("Statistics REST Controller Tests")
class StatisticsRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StatisticsService statisticsService;
    @MockBean
    private JwtUtils jwtUtils;

    @Test
    @DisplayName("Should retrieve revenue statistics with query params")
    void testGetRevenueStatistics_WithParams() throws Exception {
        List<StatisticsResponseDTO> mockStats = new ArrayList<>();
       
        when(statisticsService.getStatistics(11, 2025)).thenReturn(mockStats);

        
        mockMvc.perform(get("/api/statistics/revenue")
                        .param("month", "11")
                        .param("year", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(jsonPath("$.data").isArray());

        verify(statisticsService, times(1)).getStatistics(11, 2025);
    }

    @Test
    @DisplayName("Should retrieve revenue statistics without query params")
    void testGetRevenueStatistics_NoParams() throws Exception {
        when(statisticsService.getStatistics(null, null)).thenReturn(new ArrayList<>());

        mockMvc.perform(get("/api/statistics/revenue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200));

        verify(statisticsService, times(1)).getStatistics(null, null);
    }

    @Test
    @DisplayName("Should retrieve yearly revenue statistics")
    void testGetYearlyRevenue() throws Exception {
        int year = 2025;
        List<StatisticsResponseDTO> mockStats = new ArrayList<>();

        when(statisticsService.getYearlyStatistics(year)).thenReturn(mockStats);

        mockMvc.perform(get("/api/statistics/revenue/yearly/" + year))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Yearly statistics retrieved"))
                .andExpect(jsonPath("$.data").isArray());

        verify(statisticsService, times(1)).getYearlyStatistics(year);
    }

    
    @Test
    @DisplayName("Should retrieve monthly revenue statistics")
    void testGetMonthlyRevenue() throws Exception {
        int year = 2025;
        int month = 11;
        List<StatisticsResponseDTO> mockStats = new ArrayList<>();

        when(statisticsService.getMonthlyStatistics(year, month)).thenReturn(mockStats);

        mockMvc.perform(get("/api/statistics/revenue/monthly/" + year + "/" + month))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Monthly statistics retrieved"))
                .andExpect(jsonPath("$.data").isArray());

        verify(statisticsService, times(1)).getMonthlyStatistics(year, month);
    }
}