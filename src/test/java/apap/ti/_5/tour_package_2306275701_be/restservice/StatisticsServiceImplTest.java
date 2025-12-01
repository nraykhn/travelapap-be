package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.response.StatisticsResponseDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for StatisticsServiceImpl to verify correct behavior of statistics methods
 */
@SpringBootTest
@DisplayName("Statistics Service Implementation Tests")
public class StatisticsServiceImplTest {

    @Autowired
    private StatisticsService statisticsService;

    @MockBean
    private OrderedQuantityRepository orderedQuantityRepository;

    private List<StatisticsResponseDTO> sampleList;

    @BeforeEach
    void setUp() {
        // Clean slate for each test
        clearInvocations(orderedQuantityRepository);
        reset(orderedQuantityRepository);

        sampleList = List.of(new StatisticsResponseDTO("Sample", 123L));
    }


    // ==================== getYearlyStatistics TESTS ====================
    
    @Test
    @DisplayName("getYearlyStatistics: should return 12 months with complete data")
    public void testGetYearlyStatistics_Returns12Months() {
        // Arrange
        int year = 2024;
        List<Object[]> mockRawData = List.of(
            new Object[]{1, 100000L},  // January
            new Object[]{3, 200000L},  // March
            new Object[]{6, 150000L}   // June
        );
        
        when(orderedQuantityRepository.findMonthlyRevenueByYear(year))
            .thenReturn(mockRawData);

        // Act
        List<StatisticsResponseDTO> result = statisticsService.getYearlyStatistics(year);

        // Assert
        assertNotNull(result);
        assertEquals(12, result.size(), "Should return exactly 12 months");
        
        // Verify January has data
        assertEquals("Jan", result.get(0).getActivityType());
        assertEquals(100000L, result.get(0).getTotalRevenue());
        
        // Verify February has 0 (no data)
        assertEquals("Feb", result.get(1).getActivityType());
        assertEquals(0L, result.get(1).getTotalRevenue());
        
        // Verify March has data
        assertEquals("Mar", result.get(2).getActivityType());
        assertEquals(200000L, result.get(2).getTotalRevenue());
        
        verify(orderedQuantityRepository, times(1)).findMonthlyRevenueByYear(year);
    }

    @Test
    @DisplayName("getYearlyStatistics: should handle empty data (all months = 0)")
    public void testGetYearlyStatistics_EmptyData() {
        // Arrange
        int year = 2020;
        List<Object[]> emptyData = new ArrayList<>();
        
        when(orderedQuantityRepository.findMonthlyRevenueByYear(year))
            .thenReturn(emptyData);

        // Act
        List<StatisticsResponseDTO> result = statisticsService.getYearlyStatistics(year);

        // Assert
        assertNotNull(result);
        assertEquals(12, result.size());
        
        // All months should have 0 revenue
        for (StatisticsResponseDTO dto : result) {
            assertEquals(0L, dto.getTotalRevenue());
        }
    }

    // ==================== getStatistics TESTS ====================
    

    @Test
    @DisplayName("getStatistics: with only year (month=null) -> calls findRevenueGroupedByType")
    public void testGetStatistics_YearOnly() {
        // Arrange
        int year = 2023;
        
        when(orderedQuantityRepository.findRevenueGroupedByType())
            .thenReturn(sampleList);

        // Act
        List<StatisticsResponseDTO> result = statisticsService.getStatistics(null, year);

        // Assert
        assertNotNull(result);
        assertEquals(sampleList, result);
        verify(orderedQuantityRepository, times(1)).findRevenueGroupedByType();
        verify(orderedQuantityRepository, never())
            .findRevenueGroupedByTypeAndMonth(anyInt(), anyInt());
    }

    @Test
    @DisplayName("getStatistics: with null year -> throws IllegalArgumentException")
    public void testGetStatistics_NullYear_ThrowsException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> statisticsService.getStatistics(5, null)
        );

        assertTrue(exception.getMessage().contains("year"));
        verifyNoInteractions(orderedQuantityRepository);
    }

    @Test
    @DisplayName("getStatistics: with null year and null month -> throws IllegalArgumentException")
    public void testGetStatistics_BothNull_ThrowsException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> statisticsService.getStatistics(null, null)
        );

        assertTrue(exception.getMessage().contains("year"));
        verifyNoInteractions(orderedQuantityRepository);
    }
}