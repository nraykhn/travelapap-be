package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdateOrderedQuantityRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.OrderedQuantityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Rest Controller untuk menangani operasi CRUD (Create, Update, Delete)
 * pada entitas OrderedQuantity (aktivitas yang dipesan dalam sebuah Plan).
 * Base URL: /api/ordered-activities
 */
@RestController
@RequestMapping("/api/ordered-activities")
@RequiredArgsConstructor
public class OrderedQuantityRestController {

    // Service yang menangani logika bisnis untuk OrderedQuantity
    private final OrderedQuantityService orderedQuantityService;

    /**
     * Endpoint POST untuk menambahkan aktivitas baru ke dalam sebuah Plan.
     * URL: /api/ordered-activities/create
     */
    @PostMapping("/create")
    public ResponseEntity<BaseResponseDTO<PlanDetailResponseDTO>> addActivityToPlan(
            @Valid @RequestBody CreateOrderedQuantityRequestDTO request // Validasi request body
    ) {
        try {
            // Memanggil service untuk membuat entitas baru
            PlanDetailResponseDTO updatedPlan = orderedQuantityService.createOrderedQuantity(request);
            
            // Membuat response sukses (HTTP 201 Created)
            BaseResponseDTO<PlanDetailResponseDTO> response = new BaseResponseDTO<>(
                    201, "Activity added to plan successfully", new Date(), updatedPlan
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
            
        } catch (NoSuchElementException e) { // Handle jika Plan/Activity tidak ditemukan
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(
                    404, e.getMessage(), new Date(), null
            ));
        } catch (IllegalArgumentException | IllegalStateException e) { // Handle error validasi/logika (misal: kuota habis)
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BaseResponseDTO<>(
                    400, e.getMessage(), new Date(), null
            ));
        }
    }

    /**
     * Endpoint PUT untuk mengubah data pesanan aktivitas (kuota) dalam sebuah Plan.
     * URL: /api/ordered-activities/{id}/edit
     */
    @PutMapping("/{id}/edit")
    public ResponseEntity<BaseResponseDTO<PlanDetailResponseDTO>> updateActivityInPlan(
            @PathVariable("id") UUID id, // ID dari OrderedQuantity yang akan diubah
            @Valid @RequestBody UpdateOrderedQuantityRequestDTO request
    ) {
        try {
            // Memanggil service untuk update
            PlanDetailResponseDTO updatedPlan = orderedQuantityService.updateOrderedQuantity(id, request);
            
            // Membuat response sukses (HTTP 200 OK)
            BaseResponseDTO<PlanDetailResponseDTO> response = new BaseResponseDTO<>(
                    200, "Ordered activity updated successfully", new Date(),
                    updatedPlan
            );
            return ResponseEntity.ok(response);
            
        } catch (NoSuchElementException e) { // Handle jika OrderedQuantity/Plan tidak ditemukan
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(
                    404, e.getMessage(), new Date(), null
            ));
        } catch (IllegalArgumentException | IllegalStateException e) { // Handle error validasi/logika (misal: kuota > kapasitas)
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BaseResponseDTO<>(
                    400, e.getMessage(), new Date(), null
            ));
        }
    }

    /**
     * Endpoint DELETE untuk menghapus (soft delete) pesanan aktivitas dari sebuah Plan.
     * URL: /api/ordered-activities/{id}/delete
     */
    @DeleteMapping("/{id}/delete")
    public ResponseEntity<BaseResponseDTO<PlanDetailResponseDTO>> deleteOrderedQuantity(
            @PathVariable("id") UUID id // ID dari OrderedQuantity yang akan di-delete
    ) {
        try {
            // Memanggil service untuk soft delete
            PlanDetailResponseDTO updatedPlan = orderedQuantityService.deleteOrderedQuantity(id);
            
            // Membuat response sukses (HTTP 200 OK)
            BaseResponseDTO<PlanDetailResponseDTO> response = new BaseResponseDTO<>(
                    200, "Activity removed from plan successfully", new Date(), updatedPlan
            );
            return ResponseEntity.ok(response);
            
        } catch (NoSuchElementException e) { // Handle jika OrderedQuantity/Plan tidak ditemukan
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(
                    404, e.getMessage(), new Date(), null
            ));
        } catch (IllegalStateException e) { // Handle error logika (misal: Plan sudah Selesai)
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BaseResponseDTO<>(
                    400, e.getMessage(), new Date(), null
            ));
        }
    }
}