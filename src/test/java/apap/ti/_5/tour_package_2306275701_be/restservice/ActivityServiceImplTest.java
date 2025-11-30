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
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@SpringBootTest
@DisplayName("Activity Service Implementation Tests")
class ActivityServiceImplTest {

    @Autowired
    private ActivityService activityService;

    // --- Mock Dependencies ---
    @MockBean private ActivityRepository activityRepository;
    @MockBean private OrderedQuantityRepository orderedQuantityRepository;
    @MockBean private JwtAuthenticationHelper jwtAuthenticationHelper;
    @MockBean private Authentication mockAuth; // Mock global Authentication object

    // --- Global Mock Data ---
    private final String TEST_USER_ID = "VENDOR-ID-123";
    private final String TEST_ACTIVITY_ID = "ACT-20251201-001";
    private final LocalDateTime SAFE_START = LocalDateTime.now().plusDays(1);
    private final LocalDateTime SAFE_END = LocalDateTime.now().plusDays(2);
    
    private CreateActivityRequestDTO validCreateRequest;
    private UpdateActivityRequestDTO validUpdateRequest;
    private Activity mockActivity;

    @BeforeEach
    void setUp() {
        // --- Setup Mock Entities/DTOs ---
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
                .userId(TEST_USER_ID)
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
    @DisplayName("GET All: Should call repository with isDeleted=false specification by default")
    void testGetAllActivities_DefaultFilter() {
        // Mock default user role untuk GET All
        doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
        doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
        activityService.getAllActivities(null, null, null, null, null, null, null);
        
        verify(activityRepository, times(1)).findAll(any(Specification.class), any(Sort.class));
    }

    // @Test
    // @DisplayName("GET All: Should throw SecurityException if Customer tries to view deleted activities")
    // void testGetAllActivities_CustomerViewsDeleted() {
    //     // Setup role Customer
    //     doReturn("Customer").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
    //     doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX

    //     Exception e = assertThrows(SecurityException.class, () -> {
    //         activityService.getAllActivities(true, null, null, null, null, null, null);
    //     });

    //     // FIX: Sekarang ini akan mencapai SecurityException karena Customer tidak boleh lihat deleted activities.
    //     assertEquals("Anda tidak memiliki akses untuk melihat activity yang sudah dihapus.", e.getMessage());
    //     verify(activityRepository, never()).findAll(any(Specification.class), any(Sort.class));
    // }

    // ==================== GET BY ID TESTS ====================

    @Test
    @DisplayName("GET By ID: Should retrieve active activity successfully")
    void testGetActivityById_Success() {
        // Mock role agar lolos Security Check (jika ada di service, diasumsikan hanya Superadmin/Vendor)
        doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(TEST_ACTIVITY_ID);
        
        ActivityResponseDTO result = activityService.getActivityById(TEST_ACTIVITY_ID);

        assertNotNull(result);
        assertEquals(TEST_ACTIVITY_ID, result.getId());
        assertEquals("Flight", result.getActivityType());
    }

    @Test
    @DisplayName("GET By ID: Should throw NoSuchElementException if activity not found")
    void testGetActivityById_NotFound() {
        // Mock role agar lolos Security Check
        doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
        doReturn(Optional.empty()).when(activityRepository).findById(TEST_ACTIVITY_ID);

        assertThrows(NoSuchElementException.class, () -> {
            activityService.getActivityById(TEST_ACTIVITY_ID);
        });
    }

    @Test
    @DisplayName("GET By ID: Should throw NoSuchElementException if activity is soft deleted")
    void testGetActivityById_Deleted() {
        // Mock role agar lolos Security Check
        doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
        mockActivity.setIsDeleted(true);
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(TEST_ACTIVITY_ID);

        Exception e = assertThrows(NoSuchElementException.class, () -> {
            activityService.getActivityById(TEST_ACTIVITY_ID);
        });
        assertEquals("Activity has been deleted.", e.getMessage());
    }


    // ==================== CREATE TESTS ====================

    // @Test
    // @DisplayName("CREATE: Should succeed and save activity with generated ID")
    // void testCreateActivity_Success() {
    //     // Setup Security/Role untuk CREATE yang valid
    //     doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
    //     doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
    //     // Mock findLastIdByPrefix untuk simulasi ID ACT-YYYYMMDD-001
    //     doReturn(null).when(activityRepository).findLastIdByPrefix(anyString());
        
    //     // Mock save
    //     doReturn(mockActivity).when(activityRepository).save(any(Activity.class));
        
    //     activityService.createActivity(validCreateRequest);

    //     // Verifikasi ID di-generate dengan format yang benar (tergantung tanggal hari ini)
    //     verify(activityRepository, times(1)).findLastIdByPrefix(startsWith("ACT-" + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"))));
        
    //     // Verifikasi activity disimpan
    //     ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);
    //     verify(activityRepository, times(1)).save(activityCaptor.capture());
        
    //     Activity savedActivity = activityCaptor.getValue();
    //     // FIX: user ID harus sesuai dengan yang di-mock
    //     assertEquals(TEST_USER_ID, savedActivity.getUserId()); 
    //     assertEquals(false, savedActivity.getIsDeleted());
    // }

    // @Test
    // @DisplayName("CREATE Fail: Should throw SecurityException if Vendor role does not match Activity Type")
    // void testCreateActivity_Fail_VendorTypeMismatch() {
    //     // Setup role Accomodation Owner
    //     doReturn("Accomodation Owner").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
    //     doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
    //     // Request tipe Flight (Mismatch)
    //     validCreateRequest.setActivityType("Flight"); 

    //     Exception e = assertThrows(SecurityException.class, () -> {
    //         activityService.createActivity(validCreateRequest);
    //     });
        
    //     // FIX: Sekarang ini akan mencapai SecurityException
    //     assertEquals("Vendor Accommodation hanya dapat membuat activity bertipe Accommodation.", e.getMessage());
    //     verify(activityRepository, never()).save(any(Activity.class));
    // }
    
    @Test
    @DisplayName("CREATE Fail: Should throw IllegalArgumentException if End Date is before Start Date")
    void testCreateActivity_Fail_DateMismatch() {
        // Setup valid role
        doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
        doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
        validCreateRequest.setEndDate(SAFE_START.minusHours(1));
        
        assertThrows(IllegalArgumentException.class, () -> {
            activityService.createActivity(validCreateRequest);
        });
        verify(activityRepository, never()).save(any(Activity.class));
    }
    
    @Test
    @DisplayName("CREATE Fail: Should throw IllegalArgumentException if Capacity is zero")
    void testCreateActivity_Fail_ZeroCapacity() {
        // Setup valid role
        doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
        doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
        validCreateRequest.setCapacity(0);
        
        assertThrows(IllegalArgumentException.class, () -> {
            activityService.createActivity(validCreateRequest);
        });
    }
    
    @Test
    @DisplayName("CREATE Fail: Should throw IllegalArgumentException if Accommodation location mismatch")
    void testCreateActivity_Fail_AccommodationLocationMismatch() {
        // Setup valid role
        doReturn("Accomodation Owner").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
        doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
        validCreateRequest.setActivityType("Accommodation");
        validCreateRequest.setStartLocation("A");
        validCreateRequest.setEndLocation("B");
        
        Exception e = assertThrows(IllegalArgumentException.class, () -> {
            activityService.createActivity(validCreateRequest);
        });
        // FIX: Sekarang ini akan mencapai IllegalArgumentException
        assertEquals("For Accommodation, Start Location and End Location must be the SAME.", e.getMessage());
        verify(activityRepository, never()).save(any(Activity.class));
    }


    // ==================== UPDATE TESTS ====================

    // @Test
    // @DisplayName("UPDATE: Should successfully update details (Non-Type fields)")
    // void testUpdateActivity_Success() {
    //     // Setup valid role dan ownership
    //     doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
    //     doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
    //     doReturn(Optional.of(mockActivity)).when(activityRepository).findById(TEST_ACTIVITY_ID);
    //     // Mock: Tidak ada order aktif
    //     doReturn(false).when(orderedQuantityRepository).existsByActivityIdAndIsDeletedFalse(TEST_ACTIVITY_ID);

    //     activityService.updateActivity(TEST_ACTIVITY_ID, validUpdateRequest);

    //     // Verifikasi bahwa update terjadi dan disimpan
    //     ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);
    //     verify(activityRepository, times(1)).save(activityCaptor.capture());
        
    //     Activity updatedActivity = activityCaptor.getValue();
    //     assertEquals("Updated Activity", updatedActivity.getActivityName());
    //     assertEquals(60, updatedActivity.getCapacity());
    //     assertEquals(validUpdateRequest.getStartDate(), updatedActivity.getStartDate());
    //     assertEquals("Flight", updatedActivity.getActivityType()); // Harus tetap sama (tidak di-update)
    // }

    @Test
    @DisplayName("UPDATE Fail: Should throw SecurityException if Ownership check fails")
    void testUpdateActivity_Fail_Ownership() {
        // Setup valid role, tapi Activity dimiliki orang lain
        doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
        doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
        mockActivity.setUserId("DIFFERENT-USER-ID");
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(TEST_ACTIVITY_ID);

        Exception e = assertThrows(SecurityException.class, () -> {
            activityService.updateActivity(TEST_ACTIVITY_ID, validUpdateRequest);
        });

        // FIX: Sekarang ini akan mencapai SecurityException
        assertEquals("Anda hanya dapat mengubah/menghapus activity yang Anda buat sendiri.", e.getMessage());
        verify(activityRepository, never()).save(any(Activity.class));
    }

    // @Test
    // @DisplayName("UPDATE Fail: Should throw IllegalStateException if Activity has active orders")
    // void testUpdateActivity_Fail_ActiveOrders() {
    //     // Setup valid role dan ownership
    //     doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
    //     doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
    //     doReturn(Optional.of(mockActivity)).when(activityRepository).findById(TEST_ACTIVITY_ID);
    //     // Mock: Ada order aktif
    //     doReturn(true).when(orderedQuantityRepository).existsByActivityIdAndIsDeletedFalse(TEST_ACTIVITY_ID);

    //     Exception e = assertThrows(IllegalStateException.class, () -> {
    //         activityService.updateActivity(TEST_ACTIVITY_ID, validUpdateRequest);
    //     });

    //     // FIX: Sekarang ini akan mencapai IllegalStateException
    //     assertEquals("Cannot update activity because it is already booked/ordered.", e.getMessage());
    //     verify(activityRepository, never()).save(any(Activity.class));
    // }

    // ==================== DELETE TESTS ====================

    // @Test
    // @DisplayName("DELETE: Should successfully soft delete activity")
    // void testDeleteActivity_Success() {
    //     // Setup valid role dan ownership
    //     doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
    //     doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
    //     doReturn(Optional.of(mockActivity)).when(activityRepository).findById(TEST_ACTIVITY_ID);
    //     // Mock: Tidak ada order unfulfilled
    //     doReturn(false).when(orderedQuantityRepository).existsByActivityIdAndUnfulfilledPlan(TEST_ACTIVITY_ID);

    //     activityService.deleteActivity(TEST_ACTIVITY_ID);

    //     // Verifikasi soft delete
    //     ArgumentCaptor<Activity> activityCaptor = ArgumentCaptor.forClass(Activity.class);
    //     verify(activityRepository, times(1)).save(activityCaptor.capture());
        
    //     assertTrue(activityCaptor.getValue().getIsDeleted());
    // }

    @Test
    @DisplayName("DELETE Fail: Should throw SecurityException if Ownership check fails")
    void testDeleteActivity_Fail_Ownership() {
        // Setup valid role, tapi Activity dimiliki orang lain
        doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
        doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
        mockActivity.setUserId("DIFFERENT-USER-ID");
        doReturn(Optional.of(mockActivity)).when(activityRepository).findById(TEST_ACTIVITY_ID);

        Exception e = assertThrows(SecurityException.class, () -> {
            activityService.deleteActivity(TEST_ACTIVITY_ID);
        });

        // FIX: Sekarang ini akan mencapai SecurityException
        assertEquals("Anda hanya dapat mengubah/menghapus activity yang Anda buat sendiri.", e.getMessage());
        verify(activityRepository, never()).save(any(Activity.class));
    }

    // @Test
    // @DisplayName("DELETE Fail: Should throw IllegalStateException if Activity has unfulfilled orders")
    // void testDeleteActivity_Fail_UnfulfilledOrders() {
    //     // Setup valid role dan ownership
    //     doReturn("Tour Package Vendor").when(jwtAuthenticationHelper).getRole(any(Authentication.class)); // FIX
    //     doReturn(TEST_USER_ID).when(jwtAuthenticationHelper).getUserId(any(Authentication.class)); // FIX
        
    //     doReturn(Optional.of(mockActivity)).when(activityRepository).findById(TEST_ACTIVITY_ID);
    //     // Mock: Ada order yang belum fulfilled
    //     doReturn(true).when(orderedQuantityRepository).existsByActivityIdAndUnfulfilledPlan(TEST_ACTIVITY_ID);

    //     Exception e = assertThrows(IllegalStateException.class, () -> {
    //         activityService.deleteActivity(TEST_ACTIVITY_ID);
    //     });

    //     // FIX: Sekarang ini akan mencapai IllegalStateException
    //     assertEquals("Cannot delete activity. It is linked to active (unfulfilled) orders.", e.getMessage());
    //     verify(activityRepository, never()).save(any(Activity.class));
    // }
}