package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restservice.StatisticsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kelas unit test untuk {StatisticsRestController}.
 * Menguji endpoint statistik (GET /api/statistics) dan memverifikasi
 * bahwa parameter opsional (month, year) diteruskan dengan benar ke service.
 */
@SpringBootTest
@AutoConfigureMockMvc
public class StatisticsRestControllerTest {

    @Autowired
    private MockMvc mockMvc; // Untuk simulasi request HTTP

    @MockBean // Membuat mock dari StatisticsService
    private StatisticsService statisticsService;

    /**
     * Tes skenario pemanggilan endpoint statistik dengan parameter
     * bulan (month) dan tahun (year).
     * Memverifikasi bahwa service dipanggil dengan argumen yang benar.
     */
    @Test
    public void testGetStatistics_WithMonthAndYear() throws Exception {
        // Lakukan request GET ke /api/statistics dengan query params
        mockMvc.perform(get("/api/statistics?month=11&year=2025"))
                .andExpect(status().isOk()); // Harapkan status 200 OK

        // Verifikasi bahwa statisticsService.getStatistics()
        // dipanggil tepat dengan nilai (11, 2025)
        verify(statisticsService).getStatistics(11, 2025);
    }
}