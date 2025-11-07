package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.response.HomeResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.HomeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kelas unit test untuk {HomeRestController}.
 * Menggunakan MockMvc untuk menguji endpoint controller
 * dan me-mocking dependency {HomeService}.
 */
@SpringBootTest 
@AutoConfigureMockMvc
public class HomeRestControllerTest {

    @Autowired
    private MockMvc mockMvc; // Untuk melakukan request HTTP (mock)

    @MockBean // Membuat mock dari HomeService
    private HomeService homeService;

    /**
     * Menguji endpoint GET /api untuk respons sukses (HTTP 200 OK).
     * Mem-mock respons HomeService dan memverifikasi output JSON.
     */
    @Test
    public void testGetHomePage_Success() throws Exception {
        // Tentukan respons palsu dari service
        HomeResponseDTO mockResponse = new HomeResponseDTO(
                "Test Title", "Test Subtitle", new String[]{"Menu1"}
        );
        // Atur agar saat homeService.getHomeContent() dipanggil, kembalikan mockResponse
        when(homeService.getHomeContent()).thenReturn(mockResponse);

        // Lakukan request dan validasi
        mockMvc.perform(get("/api")) // Lakukan request GET ke /api
                .andExpect(status().isOk()) // Harapkan status HTTP 200 OK
                .andExpect(jsonPath("$.status").value(200)); // Harapkan body JSON memiliki "status": 200
    }
}