package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.response.HomeResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.HomeService;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils; // Import JwtUtils
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertThrows; // Added import for assertThrows
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = HomeRestController.class) 
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@DisplayName("Home REST Controller Tests")
class HomeRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HomeService homeService;

    
    @MockBean
    private JwtUtils jwtUtils;

    @Test
    @DisplayName("Should retrieve home page content successfully")
    void testGetHomePage_Success() throws Exception {
        // 1. Setup Mock Data
        HomeResponseDTO mockData = new HomeResponseDTO(
                "Explore Indonesia",
                "Beautiful destinations await you",
                new String[]{"Bali", "Komodo"}
        );

        // 2. Define Behavior
        when(homeService.getHomeContent()).thenReturn(mockData);

        // 3. Execute & Verify
        mockMvc.perform(get("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(jsonPath("$.data.title").value("Explore Indonesia"))
                .andExpect(jsonPath("$.data.subtitle").value("Beautiful destinations await you"));

        verify(homeService, times(1)).getHomeContent();
    }

    @Test
    @DisplayName("Should handle exception when home service fails")
    void testGetHomePage_ServiceFails() {
        when(homeService.getHomeContent())
                .thenThrow(new RuntimeException("Database error or Service unavailable"));

        assertThrows(Exception.class, () -> {
            mockMvc.perform(get("/api"));
        });

        verify(homeService, times(1)).getHomeContent();
    }

    @Test
    @DisplayName("Should return empty/null content when service returns null")
    void testGetHomePage_EmptyData() throws Exception {
        when(homeService.getHomeContent()).thenReturn(null);

        mockMvc.perform(get("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(jsonPath("$.data").doesNotExist());

        verify(homeService, times(1)).getHomeContent();
    }
}