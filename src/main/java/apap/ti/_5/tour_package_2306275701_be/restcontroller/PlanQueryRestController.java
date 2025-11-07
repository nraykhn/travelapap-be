package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.ActivityResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.PlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Rest Controller untuk menangani operasi terkait entitas 'Plan'.
 * Fokus pada pengambilan detail, update, delete, dan query kustom
 * seperti mencari aktivitas yang tersedia untuk sebuah plan.
 * Base URL: /api/plan
 */
@RestController
@RequestMapping("/api/plan")
@RequiredArgsConstructor
public class PlanQueryRestController {

    // Service utama untuk logika bisnis Plan
    private final PlanService planService;

    // Repository untuk akses data Plan secara langsung
    private final PlanRepository planRepository;
    // Repository untuk mencari aktivitas
    private final ActivityRepository activityRepository;

    /**
     * Endpoint GET untuk mengambil detail lengkap dari sebuah Plan (termasuk ordered activities).
     * URL: /api/plan/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<BaseResponseDTO<PlanDetailResponseDTO>> getPlanById(
            @PathVariable("id") String planId
    ) {
        try {
            PlanDetailResponseDTO planDetail = planService.getPlanById(planId);
            BaseResponseDTO<PlanDetailResponseDTO> response = new BaseResponseDTO<>(
                    200, "Plan details retrieved successfully", new Date(), planDetail
            );
            return ResponseEntity.ok(response);
        } catch (NoSuchElementException e) { // Handle jika Plan tidak ditemukan
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(
                    404, e.getMessage(), new Date(), null
            ));
        }
    }

    /**
     * Endpoint PUT untuk memperbarui data sebuah Plan.
     * URL: /api/plan/{id}/edit
     */
    @PutMapping("/{id}/edit")
    public ResponseEntity<BaseResponseDTO<PlanResponseDTO>> updatePlan(
            @PathVariable("id") UUID planId,
            @RequestBody UpdatePlanRequestDTO request
    ) {
        try {
            PlanResponseDTO updatedPlan = planService.updatePlan(planId, request);
            BaseResponseDTO<PlanResponseDTO> response = new BaseResponseDTO<>(
                    200, "Plan updated successfully", new Date(), updatedPlan
            );
            return ResponseEntity.ok(response);
        } catch (NoSuchElementException e) { // Handle jika Plan tidak ditemukan
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(
                    404, e.getMessage(), new Date(), null
            ));
        } catch (IllegalStateException | IllegalArgumentException e) { // Handle error validasi atau status
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BaseResponseDTO<>(
                    400, e.getMessage(), new Date(), null
            ));
        }
    }

    /**
     * Endpoint GET baru untuk mencari aktivitas yang cocok (available)
     * berdasarkan kriteria dari sebuah Plan (tipe, tanggal, lokasi).
     * URL: /api/plan/{id}/available-activities
     */
    @GetMapping("/{id}/available-activities")
    public ResponseEntity<BaseResponseDTO<List<ActivityResponseDTO>>> getAvailableActivities(
            @PathVariable("id") UUID planId
    ) {
        try {
            // Ambil Plan dari repository
            Plan plan = planRepository.findById(planId)
                    .orElseThrow(() -> new NoSuchElementException("Plan not found"));

            // Cari activities yang cocok menggunakan query kustom
            List<ActivityResponseDTO> availableActivities = activityRepository.findAvailableActivities(
                    plan.getActivityType(),
                    plan.getStartDate(),
                    plan.getEndDate(),
                    plan.getStartLocation(),
                    plan.getEndLocation()
            ).stream().map(ActivityResponseDTO::fromEntity).collect(Collectors.toList()); // Konversi ke DTO

            // Kembalikan response sukses
            BaseResponseDTO<List<ActivityResponseDTO>> response = new BaseResponseDTO<>(
                    200, "Available activities retrieved", new Date(), availableActivities
            );
            return ResponseEntity.ok(response);

        } catch (NoSuchElementException e) { // Handle jika Plan ID tidak valid
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(
                    404, e.getMessage(), new Date(), null
            ));
        }
    }

    /**
     * Endpoint DELETE untuk menghapus (soft delete) sebuah Plan.
     * URL: /api/plan/{id}/delete
     */
    @DeleteMapping("/{id}/delete")
    public ResponseEntity<BaseResponseDTO<String>> deletePlan(
            @PathVariable("id") UUID id
    ) {
        try {
            planService.deletePlan(id);
            BaseResponseDTO<String> response = new BaseResponseDTO<>(
                    200, "Plan deleted successfully", new Date(),
                    "Plan with id " + id + " has been soft-deleted."
            );
            return ResponseEntity.ok(response);
        } catch (NoSuchElementException e) { // Handle jika Plan tidak ditemukan
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(
                    404, e.getMessage(), new Date(), null
            ));
        } catch (IllegalStateException e) { // Handle jika Plan tidak bisa dihapus (misal: status package PROCESSED)
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BaseResponseDTO<>(
                    400, e.getMessage(), new Date(), null
            ));
        }
    }
}