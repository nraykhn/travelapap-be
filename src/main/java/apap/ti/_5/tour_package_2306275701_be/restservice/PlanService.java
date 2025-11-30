package apap.ti._5.tour_package_2306275701_be.restservice;

import java.util.List;
import java.util.UUID;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanResponseDTO;

/**
 * Interface Service untuk logika bisnis yang terkait dengan entitas {Plan}.
 * Untuk create, detail, update, dan delete Plan.
 */
public interface PlanService {

    /**
     * Membuat Plan baru di dalam sebuah Package.
     * @param packageId ID dari Package-nya.
     * @param request DTO yang berisi data untuk Plan baru.
     * @return {PlanResponseDTO} dari Plan yang baru dibuat.
     */
    PlanResponseDTO createPlan(String packageId, CreatePlanRequestDTO request);

    /**
     * Mengambil detail lengkap dari sebuah Plan berdasarkan ID-nya.
     * @param planId ID dari Plan.
     * @return {PlanDetailResponseDTO} yang berisi detail Plan dan Ordered Activities.
     */
    PlanDetailResponseDTO getPlanById(String planId);

    /**
     * Memperbarui data sebuah Plan yang ada.
     * @param planId ID dari Plan yang akan diperbarui.
     * @param request DTO yang berisi data pembaruan.
     * @return {PlanResponseDTO} dari Plan yang telah diperbarui.
     */
    PlanResponseDTO updatePlan(UUID planId, UpdatePlanRequestDTO request);

    /**
     * Menghapus (soft delete) sebuah Plan berdasarkan ID-nya.
     * @param planId ID dari Plan yang akan dihapus.
     */
    void deletePlan(UUID planId);

    // List<PlanResponseDTO> getAllPlansByPackageId(String packageId);
}