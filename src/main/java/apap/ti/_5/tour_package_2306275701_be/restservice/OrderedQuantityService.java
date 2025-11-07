package apap.ti._5.tour_package_2306275701_be.restservice;

import java.util.UUID;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;

/**
 * Interface Service untuk logika bisnis yang terkait dengan {OrderedQuantity}.
 * Ini menangani create, update, dan delete (soft delete) aktivitas yang dipesan
 * dalam sebuah rencana (Plan).
 */
public interface OrderedQuantityService {
    
    /**
     * Membuat OrderedQuantity baru (menambahkan aktivitas ke plan) berdasarkan request.
     * @param request DTO yang berisi planId, activityId, dan orderedQuota.
     * @return {PlanDetailResponseDTO} yang ter-update setelah aktivitas ditambahkan.
     */
    PlanDetailResponseDTO createOrderedQuantity(CreateOrderedQuantityRequestDTO request);

    /**
     * Menghapus (soft delete) sebuah OrderedQuantity berdasarkan ID-nya.
     * @param orderedQuantityId ID dari OrderedQuantity yang akan dihapus.
     * @return {PlanDetailResponseDTO} yang ter-update setelah aktivitas dihapus.
     */
    PlanDetailResponseDTO deleteOrderedQuantity(UUID orderedQuantityId);

    /**
     * Memperbarui kuota dari OrderedQuantity yang ada.
     * @param orderedQuantityId ID dari OrderedQuantity yang akan diperbarui.
     * @param request DTO yang berisi orderedQuota baru.
     * @return {PlanDetailResponseDTO} yang ter-update setelah kuota diubah.
     */
    PlanDetailResponseDTO updateOrderedQuantity(UUID orderedQuantityId, UpdateOrderedQuantityRequestDTO request);
}