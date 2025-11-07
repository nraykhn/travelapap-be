package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePlanRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.PlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.Date;
import java.util.NoSuchElementException;

/**
 * Rest Controller untuk menangani pembuatan entitas 'Plan' baru.
 * Endpoint ini 'nested' di dalam 'Package',
 * yang menunjukkan bahwa Plan dibuat dalam konteks Package tertentu.
 * Base URL: /api/package/{packageId}/plan
 */
@RestController
@RequestMapping("/api/package/{packageId}/plan") // Endpoint di bawah package
@RequiredArgsConstructor
public class PlanRestController {

    // Service yang menangani logika bisnis Plan
    private final PlanService planService;

    /**
     * Endpoint POST untuk membuat 'Plan' baru yang terkait dengan 'Package' spesifik.
     * URL: /api/package/{packageId}/plan/create
     */
    @PostMapping("/create")
    public ResponseEntity<BaseResponseDTO<PlanResponseDTO>> createPlan(
            @PathVariable String packageId, // ID dari Package
            @Valid @RequestBody CreatePlanRequestDTO request // Data untuk plan baru
    ) {
        try {
            // Memanggil service untuk membuat Plan baru
            PlanResponseDTO newPlan = planService.createPlan(packageId, request);
            
            // Menyiapkan response sukses (HTTP 201 Created)
            BaseResponseDTO<PlanResponseDTO> response = new BaseResponseDTO<>(
                    201,
                    "Plan created successfully",
                    new Date(),
                    newPlan
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
            
        } catch (NoSuchElementException e) {
            // Handle jika Package dengan 'packageId' tidak ditemukan
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(
                    404, e.getMessage(), new Date(), null
            ));
        } catch (IllegalStateException | IllegalArgumentException e) {
            // Handle error validasi (status package, tanggal, lokasi)
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BaseResponseDTO<>(
                    400, e.getMessage(), new Date(), null
            ));
        }
    }
}