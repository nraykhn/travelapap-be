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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Additional tests for StatisticsServiceImpl to assert argument ordering,
 * return values and isolate mock interactions to avoid cross-test interference.
 */
@SpringBootTest
@DisplayName("Statistics Service Implementation Additional Tests")
public class   StatisticsServiceImplTest {

    @Autowired
    private StatisticsService statisticsService;

    @MockBean
    private OrderedQuantityRepository orderedQuantityRepository;

    private List<StatisticsResponseDTO> sampleList;

    @BeforeEach
    void setUp() {
        // Ensure a clean slate for mock interactions before each test
        clearInvocations(orderedQuantityRepository);
        reset(orderedQuantityRepository);

        sampleList = List.of(new StatisticsResponseDTO("Sample", 123L));

        // Default safe stubbing
        doReturn(sampleList).when(orderedQuantityRepository).findRevenueGroupedByType();
        doReturn(sampleList).when(orderedQuantityRepository).findRevenueGroupedByTypeAndMonth(anyInt(), anyInt());
    }

    // @Test
    // @DisplayName("Monthly: should return repository result and call with (month, year) in correct order")
    // public void testGetMonthlyStatistics_ReturnsRepoResultAndCallsWithCorrectOrder() {
    //     // Arrange
    //     int year = 2024;
    //     int month = 10;
    //     doReturn(sampleList).when(orderedQuantityRepository).findRevenueGroupedByTypeAndMonth(month, year);

    //     // Act
    //     List<StatisticsResponseDTO> res = statisticsService.getMonthlyStatistics(year, month);

    //     // Assert return value forwarded from repository
    //     assertNotNull(res);
    //     assertEquals(1, res.size());
    //     assertEquals(sampleList, res);

    //     // Verify repository called once with month first, year second
    //     verify(orderedQuantityRepository, times(1)).findRevenueGroupedByTypeAndMonth(month, year);
    //     verifyNoMoreInteractions(orderedQuantityRepository);
    // }

    @Test
    @DisplayName("Monthly: capture arguments passed to repository to ensure ordering (month,year)")
    public void testGetMonthlyStatistics_ArgumentCaptorOrder() {
        // Arrange
        int year = 2022;
        int month = 7;
        doReturn(sampleList).when(orderedQuantityRepository).findRevenueGroupedByTypeAndMonth(anyInt(), anyInt());

        // Act
        statisticsService.getMonthlyStatistics(year, month);

        // Assert captured args
        ArgumentCaptor<Integer> captorMonth = ArgumentCaptor.forClass(Integer.class);
        ArgumentCaptor<Integer> captorYear = ArgumentCaptor.forClass(Integer.class);
        verify(orderedQuantityRepository).findRevenueGroupedByTypeAndMonth(captorMonth.capture(), captorYear.capture());

        assertEquals(Integer.valueOf(month), captorMonth.getValue(), "First arg should be month");
        assertEquals(Integer.valueOf(year), captorYear.getValue(), "Second arg should be year");
    }

    // @Test
    // @DisplayName("getStatistics: when both month and year provided -> calls findRevenueGroupedByTypeAndMonth")
    // public void testGetStatistics_WithMonthAndYear_DelegatesToMonthlyQuery() {
    //     // Arrange
    //     int month = 11;
    //     int year = 2025;
    //     doReturn(sampleList).when(orderedQuantityRepository).findRevenueGroupedByTypeAndMonth(month, year);

    //     // Act
    //     List<StatisticsResponseDTO> out = statisticsService.getStatistics(month, year);

    //     // Assert
    //     assertNotNull(out);
    //     assertEquals(sampleList, out);
    //     verify(orderedQuantityRepository, times(1)).findRevenueGroupedByTypeAndMonth(month, year);
    //     verify(orderedQuantityRepository, never()).findRevenueGroupedByType();
    // }

    @Test
    @DisplayName("getStatistics: when only year provided (month=null) -> calls findRevenueGroupedByType")
    public void testGetStatistics_YearOnly_UsesFindRevenueGroupedByType() {
        // Arrange
        int year = 2023;
        doReturn(sampleList).when(orderedQuantityRepository).findRevenueGroupedByType();

        // Act
        List<StatisticsResponseDTO> out = statisticsService.getStatistics(null, year);

        // Assert
        assertNotNull(out);
        assertEquals(sampleList, out);
        verify(orderedQuantityRepository, times(1)).findRevenueGroupedByType();
        verify(orderedQuantityRepository, never()).findRevenueGroupedByTypeAndMonth(anyInt(), anyInt());
    }
}