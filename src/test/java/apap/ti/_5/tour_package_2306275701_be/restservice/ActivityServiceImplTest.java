package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateActivityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.ActivityResponseDTO;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtAuthenticationHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@DisplayName("Activity Service Implementation Tests")
class ActivityServiceImplTest {

    @Autowired
    private ActivityService activityService;

    @MockBean private ActivityRepository activityRepository;
    @MockBean private OrderedQuantityRepository orderedQuantityRepository;
    @MockBean private JwtAuthenticationHelper jwtAuthenticationHelper;
    @MockBean private SecurityContext securityContext;
    @MockBean private Authentication authentication;

    private final String TEST_USER_ID = "VENDOR-ID-123";
    private final String TEST_ACTIVITY_ID = "ACT-20251201-001";
    private final LocalDateTime SAFE_START = LocalDateTime.now().plusDays(1);
    private final LocalDateTime SAFE_END = LocalDateTime.now().plusDays(2);
    
    private CreateActivityRequestDTO validCreateRequest;
    private UpdateActivityRequestDTO validUpdateRequest;
    private Activity mockActivity;

    @BeforeEach
    void setUp() {
        clearInvocations(activityRepository, orderedQuantityRepository, jwtAuthenticationHelper);
        
        // Setup SecurityContext mock for all tests
        SecurityContextHolder.setContext(securityContext);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        
        mockActivity = Activity.builder()
                .id(TEST_ACTIVITY_ID)
                .activityName("Penerbangan Pagi")
                .activityItem("Tiket Pesawat")
                .activityType("Flight")
                .capacity(100)
                .price(2000L)
                .startDate(SAFE_START)
                .endDate(SAFE_END)
                .startLocation("Jakarta")
                .endLocation("Bali")
                .userId(TEST_USER_ID) // Default owner
                .isDeleted(false)
                .build();
        
        validCreateRequest = new CreateActivityRequestDTO();
        validCreateRequest.setActivityName("New Activity");
        validCreateRequest.setActivityItem("New Item");
        validCreateRequest.setActivityType("Flight");
        validCreateRequest.setCapacity(50);
        validCreateRequest.setPrice(100L);
        validCreateRequest.setStartDate(SAFE_START);
        validCreateRequest.setEndDate(SAFE_END);
        validCreateRequest.setStartLocation("Jakarta");
        validCreateRequest.setEndLocation("Bali");

        validUpdateRequest = new UpdateActivityRequestDTO();
        validUpdateRequest.setActivityName("Updated Activity");
        validUpdateRequest.setActivityItem("Updated Item");
        validUpdateRequest.setCapacity(60);
        validUpdateRequest.setPrice(150L);
        validUpdateRequest.setStartDate(SAFE_START.plusDays(1));
        validUpdateRequest.setEndDate(SAFE_END.plusDays(1));
        validUpdateRequest.setStartLocation("Bandung");
        validUpdateRequest.setEndLocation("Surabaya");
    }

    // ==================== GET ALL ACTIVITIES TESTS ====================

    @Test
    @DisplayName("GET All: Should return all active activities by default")
    void testGetAllActivities_DefaultFilter() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        when(activityRepository.findAll(any(Specification.class), any(Sort.class)))
            .thenReturn(List.of(mockActivity));
        
        List<ActivityResponseDTO> result = activityService.getAllActivities(
            null, null, null, null, null, null, null
        );
        
        assertNotNull(result);
        assertEquals(1, result.size());
        verify(activityRepository, times(1)).findAll(any(Specification.class), any(Sort.class));
    }

    @Test
    @DisplayName("GET All: Should filter by activityType")
    void testGetAllActivities_FilterByType() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Superadmin");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        when(activityRepository.findAll(any(Specification.class), any(Sort.class)))
            .thenReturn(List.of(mockActivity));
        
        List<ActivityResponseDTO> result = activityService.getAllActivities(
            null, "Flight", null, null, null, null, null
        );
        
        assertNotNull(result);
        verify(activityRepository, times(1)).findAll(any(Specification.class), any(Sort.class));
    }

    @Test
    @DisplayName("GET All: Customer cannot view deleted activities")
    void testGetAllActivities_CustomerCannotViewDeleted() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Customer");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn("CUSTOMER-123");
        when(activityRepository.findAll(any(Specification.class), any(Sort.class)))
            .thenReturn(Collections.emptyList());
        
        SecurityException exception = assertThrows(SecurityException.class, () -> {
            activityService.getAllActivities(true, null, null, null, null, null, null);
        });
        
        assertTrue(exception.getMessage().contains("tidak memiliki akses"));
    }

    @Test
    @DisplayName("GET All: Flight Airline can only see Flight type when viewing deleted")
    void testGetAllActivities_FlightVendorDeletedFilter() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Flight Airline");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        when(activityRepository.findAll(any(Specification.class), any(Sort.class)))
            .thenReturn(Collections.emptyList());
        
        List<ActivityResponseDTO> result = activityService.getAllActivities(
            true, null, null, null, null, null, null
        );
        
        assertNotNull(result);
        verify(activityRepository, times(1)).findAll(any(Specification.class), any(Sort.class));
    }

    // ==================== GET BY ID TESTS ====================

    @Test
    @DisplayName("GET By ID: Should retrieve active activity successfully")
    void testGetActivityById_Success() {
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.of(mockActivity));
        
        ActivityResponseDTO result = activityService.getActivityById(TEST_ACTIVITY_ID);

        assertNotNull(result);
        assertEquals(TEST_ACTIVITY_ID, result.getId());
        assertEquals("Flight", result.getActivityType());
    }

    @Test
    @DisplayName("GET By ID: Should throw NoSuchElementException if not found")
    void testGetActivityById_NotFound() {
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> {
            activityService.getActivityById(TEST_ACTIVITY_ID);
        });
    }

    @Test
    @DisplayName("GET By ID: Should throw exception if activity is deleted")
    void testGetActivityById_Deleted() {
        mockActivity.setIsDeleted(true);
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.of(mockActivity));

        NoSuchElementException exception = assertThrows(NoSuchElementException.class, () -> {
            activityService.getActivityById(TEST_ACTIVITY_ID);
        });
        
        assertEquals("Activity has been deleted.", exception.getMessage());
    }

    // ==================== CREATE TESTS ====================

    @Test
    @DisplayName("CREATE Success: Tour Package Vendor can create any type")
    void testCreateActivity_Success_TourPackageVendor() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        when(activityRepository.findLastIdByPrefix(anyString())).thenReturn(null);
        when(activityRepository.save(any(Activity.class))).thenReturn(mockActivity);
        
        ActivityResponseDTO result = activityService.createActivity(validCreateRequest);
        
        assertNotNull(result);
        verify(activityRepository, times(1)).save(any(Activity.class));
    }

    @Test
    @DisplayName("CREATE Success: Superadmin can create any type")
    void testCreateActivity_Success_Superadmin() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Superadmin");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        when(activityRepository.findLastIdByPrefix(anyString())).thenReturn(null);
        when(activityRepository.save(any(Activity.class))).thenReturn(mockActivity);
        
        ActivityResponseDTO result = activityService.createActivity(validCreateRequest);
        
        assertNotNull(result);
        verify(activityRepository, times(1)).save(any(Activity.class));
    }

    @Test
    @DisplayName("CREATE Fail: End date before start date")
    void testCreateActivity_Fail_DateMismatch() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        validCreateRequest.setEndDate(SAFE_START.minusHours(1));
        
        assertThrows(IllegalArgumentException.class, () -> {
            activityService.createActivity(validCreateRequest);
        });
        verify(activityRepository, never()).save(any(Activity.class));
    }
    
    @Test
    @DisplayName("CREATE Fail: Zero capacity")
    void testCreateActivity_Fail_ZeroCapacity() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        validCreateRequest.setCapacity(0);
        
        assertThrows(IllegalArgumentException.class, () -> {
            activityService.createActivity(validCreateRequest);
        });
        verify(activityRepository, never()).save(any(Activity.class));
    }

    @Test
    @DisplayName("CREATE Fail: Negative price")
    void testCreateActivity_Fail_NegativePrice() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        validCreateRequest.setPrice(-100L);
        
        assertThrows(IllegalArgumentException.class, () -> {
            activityService.createActivity(validCreateRequest);
        });
        verify(activityRepository, never()).save(any(Activity.class));
    }

    @Test
    @DisplayName("CREATE Fail: Start date in the past")
    void testCreateActivity_Fail_PastDate() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        validCreateRequest.setStartDate(LocalDateTime.now().minusDays(1));
        
        assertThrows(IllegalArgumentException.class, () -> {
            activityService.createActivity(validCreateRequest);
        });
        verify(activityRepository, never()).save(any(Activity.class));
    }
    
    @Test
    @DisplayName("CREATE Fail: Accommodation location mismatch")
    void testCreateActivity_Fail_AccommodationLocationMismatch() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Accomodation Owner");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        validCreateRequest.setActivityType("Accommodation");
        validCreateRequest.setStartLocation("Jakarta");
        validCreateRequest.setEndLocation("Bali");
        
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            activityService.createActivity(validCreateRequest);
        });
        
        assertEquals("For Accommodation, Start Location and End Location must be the SAME.", 
                     exception.getMessage());
        verify(activityRepository, never()).save(any(Activity.class));
    }

    @Test
    @DisplayName("CREATE Fail: Flight Vendor cannot create Accommodation")
    void testCreateActivity_Fail_FlightVendorAccommodation() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Flight Airline");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        when(activityRepository.findLastIdByPrefix(anyString())).thenReturn(null);
        
        validCreateRequest.setActivityType("Accommodation");
        validCreateRequest.setStartLocation("Jakarta");
        validCreateRequest.setEndLocation("Jakarta");
        
        SecurityException exception = assertThrows(SecurityException.class, () -> {
            activityService.createActivity(validCreateRequest);
        });
        
        assertTrue(exception.getMessage().contains("Flight"));
    }

    @Test
    @DisplayName("CREATE Fail: Accommodation Vendor cannot create Flight")
    void testCreateActivity_Fail_AccommodationVendorFlight() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Accomodation Owner");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        when(activityRepository.findLastIdByPrefix(anyString())).thenReturn(null);
        
        validCreateRequest.setActivityType("Flight");
        
        SecurityException exception = assertThrows(SecurityException.class, () -> {
            activityService.createActivity(validCreateRequest);
        });
        
        assertTrue(exception.getMessage().contains("Accommodation"));
    }

    @Test
    @DisplayName("CREATE Fail: Customer cannot create activity")
    void testCreateActivity_Fail_Customer() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Customer");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn("CUSTOMER-123");
        when(activityRepository.findLastIdByPrefix(anyString())).thenReturn(null);
        
        SecurityException exception = assertThrows(SecurityException.class, () -> {
            activityService.createActivity(validCreateRequest);
        });
        
        assertTrue(exception.getMessage().contains("Customer"));
    }

    // ==================== UPDATE TESTS ====================

    @Test
    @DisplayName("UPDATE Success: Owner can update their own activity")
    void testUpdateActivity_Success() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        // Set correct userId to pass ownership check
        mockActivity.setUserId(TEST_USER_ID);
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.of(mockActivity));
        when(orderedQuantityRepository.existsByActivityIdAndIsDeletedFalse(TEST_ACTIVITY_ID))
            .thenReturn(false);
        when(activityRepository.save(any(Activity.class))).thenReturn(mockActivity);
        
        ActivityResponseDTO result = activityService.updateActivity(TEST_ACTIVITY_ID, validUpdateRequest);
        
        assertNotNull(result);
        verify(activityRepository, times(1)).save(any(Activity.class));
    }

    @Test
    @DisplayName("UPDATE Fail: Ownership check fails")
    void testUpdateActivity_Fail_Ownership() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        mockActivity.setUserId("DIFFERENT-USER-ID");
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.of(mockActivity));

        SecurityException exception = assertThrows(SecurityException.class, () -> {
            activityService.updateActivity(TEST_ACTIVITY_ID, validUpdateRequest);
        });

        assertEquals("Anda hanya dapat mengubah/menghapus activity yang Anda buat sendiri.", 
                     exception.getMessage());
        verify(activityRepository, never()).save(any(Activity.class));
    }

    @Test
    @DisplayName("UPDATE Fail: Activity is deleted")
    void testUpdateActivity_Fail_Deleted() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        mockActivity.setIsDeleted(true);
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.of(mockActivity));

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            activityService.updateActivity(TEST_ACTIVITY_ID, validUpdateRequest);
        });
        
        assertTrue(exception.getMessage().contains("deleted"));
    }

    @Test
    @DisplayName("UPDATE Fail: Activity already has orders")
    void testUpdateActivity_Fail_HasOrders() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        // Set correct userId to pass ownership check
        mockActivity.setUserId(TEST_USER_ID);
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.of(mockActivity));
        when(orderedQuantityRepository.existsByActivityIdAndIsDeletedFalse(TEST_ACTIVITY_ID))
            .thenReturn(true);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            activityService.updateActivity(TEST_ACTIVITY_ID, validUpdateRequest);
        });
        
        assertTrue(exception.getMessage().contains("booked"));
        verify(activityRepository, never()).save(any(Activity.class));
    }

    @Test
    @DisplayName("UPDATE Fail: Invalid date range")
    void testUpdateActivity_Fail_InvalidDateRange() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        // Set correct userId to pass ownership check
        mockActivity.setUserId(TEST_USER_ID);
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.of(mockActivity));
        when(orderedQuantityRepository.existsByActivityIdAndIsDeletedFalse(TEST_ACTIVITY_ID))
            .thenReturn(false);
        
        validUpdateRequest.setEndDate(SAFE_START.minusHours(1));

        assertThrows(IllegalArgumentException.class, () -> {
            activityService.updateActivity(TEST_ACTIVITY_ID, validUpdateRequest);
        });
    }

    // ==================== DELETE TESTS ====================

    @Test
    @DisplayName("DELETE Success: Owner can delete their own activity")
    void testDeleteActivity_Success() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        // Set correct userId to pass ownership check
        mockActivity.setUserId(TEST_USER_ID);
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.of(mockActivity));
        when(orderedQuantityRepository.existsByActivityIdAndUnfulfilledPlan(TEST_ACTIVITY_ID))
            .thenReturn(false);
        
        activityService.deleteActivity(TEST_ACTIVITY_ID);
        
        ArgumentCaptor<Activity> captor = ArgumentCaptor.forClass(Activity.class);
        verify(activityRepository, times(1)).save(captor.capture());
        assertTrue(captor.getValue().getIsDeleted());
    }

    @Test
    @DisplayName("DELETE Fail: Ownership check fails")
    void testDeleteActivity_Fail_Ownership() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        mockActivity.setUserId("DIFFERENT-USER-ID");
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.of(mockActivity));

        SecurityException exception = assertThrows(SecurityException.class, () -> {
            activityService.deleteActivity(TEST_ACTIVITY_ID);
        });

        assertEquals("Anda hanya dapat mengubah/menghapus activity yang Anda buat sendiri.", 
                     exception.getMessage());
        verify(activityRepository, never()).save(any(Activity.class));
    }

    @Test
    @DisplayName("DELETE Fail: Activity already deleted")
    void testDeleteActivity_Fail_AlreadyDeleted() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        mockActivity.setIsDeleted(true);
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.of(mockActivity));

        NoSuchElementException exception = assertThrows(NoSuchElementException.class, () -> {
            activityService.deleteActivity(TEST_ACTIVITY_ID);
        });
        
        assertTrue(exception.getMessage().contains("already deleted"));
    }

    @Test
    @DisplayName("DELETE Fail: Has unfulfilled orders")
    void testDeleteActivity_Fail_HasUnfulfilledOrders() {
        when(jwtAuthenticationHelper.getRole(any(Authentication.class))).thenReturn("Tour Package Vendor");
        when(jwtAuthenticationHelper.getUserId(any(Authentication.class))).thenReturn(TEST_USER_ID);
        
        // Set correct userId to pass ownership check
        mockActivity.setUserId(TEST_USER_ID);
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.of(mockActivity));
        when(orderedQuantityRepository.existsByActivityIdAndUnfulfilledPlan(TEST_ACTIVITY_ID))
            .thenReturn(true);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            activityService.deleteActivity(TEST_ACTIVITY_ID);
        });
        
        assertTrue(exception.getMessage().contains("unfulfilled"));
        verify(activityRepository, never()).save(any(Activity.class));
    }

    @Test
    @DisplayName("DELETE Fail: Activity not found")
    void testDeleteActivity_Fail_NotFound() {
        when(activityRepository.findById(TEST_ACTIVITY_ID)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> {
            activityService.deleteActivity(TEST_ACTIVITY_ID);
        });
    }
}