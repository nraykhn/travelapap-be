package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restservice.PackageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Rest Controller untuk menangani semua operasi terkait 'Package'.
 * Mencakup operasi CRUD (Create, Read, Update, Delete) serta
 * logika bisnis spesifik seperti 'process package'.
 * Base URL: /api/package
 */
@RestController
@RequestMapping("/api/package")
@RequiredArgsConstructor
public class PackageRestController {

    // Service yang menangani logika bisnis untuk Package
    private final PackageService packageService;


    // private static final String BILLING_SERVICE_API_KEY = "SECRET-BILLING-KEY-123";

    /**
     * Endpoint GET untuk mengambil daftar semua package.
     * URL: /api/package
     */
    @GetMapping
    public ResponseEntity<BaseResponseDTO<List<PackageResponseDTO>>> getAllPackages() {
        var data = packageService.getAllPackages();
        var response = new BaseResponseDTO<>(
                200,
                "Success",
                new Date(),
                data
        );
        return ResponseEntity.ok(response);
    }

    /**
     * Endpoint GET untuk mengambil detail spesifik dari satu package berdasarkan ID.
     * URL: /api/package/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<BaseResponseDTO<PackageDetailResponseDTO>> getDetailPackage(@PathVariable String id) {
        try {
            // Ambil data dari service
            PackageDetailResponseDTO data = packageService.getDetailById(id);
            
            // Bungkus dalam BaseResponseDTO (Success)
            BaseResponseDTO<PackageDetailResponseDTO> response = new BaseResponseDTO<>(
                    200, "Success", new Date(), data
            );
            return ResponseEntity.ok(response);
            
        } catch (RuntimeException e) { 
            // Tangani jika package not found (dari service)
            BaseResponseDTO<PackageDetailResponseDTO> response = new BaseResponseDTO<>(
                    404, e.getMessage(), new Date(), null
            );
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }

    /**
     * Endpoint POST untuk membuat package baru.
     * URL: /api/package/create
     */
    @PostMapping("/create")
    public ResponseEntity<BaseResponseDTO<PackageResponseDTO>> createPackage(@Valid @RequestBody CreatePackageRequestDTO request) {
        var created = packageService.createPackage(request);

        BaseResponseDTO<PackageResponseDTO> response = new BaseResponseDTO<>(
                201, // Status 201 Created
                "Package created successfully",
                new Date(),
                created
        );

        return ResponseEntity.status(201).body(response);
    }

    /**
     * Endpoint DELETE untuk menghapus (soft delete) sebuah package.
     * URL: /api/package/{id}/delete
     */
    @DeleteMapping("/{id}/delete")
    public ResponseEntity<BaseResponseDTO<String>> deletePackage(@PathVariable String id) {
        try {
            packageService.deletePackage(id);
            // Response sukses jika berhasil delete
            return ResponseEntity.ok(new BaseResponseDTO<>(
                    200, "Package deleted successfully", new Date(), "Package with id " + id + " has been soft-deleted."
            ));
        } catch (NoSuchElementException e) { // Handle jika ID tidak ditemukan
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(
                    404, "Not Found", new Date(), e.getMessage()
            ));
        } catch (IllegalStateException e) { // Handle jika tidak boleh delete (misal: status telah PROCESSED)
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BaseResponseDTO<>(
                    400, "Bad Request", new Date(), e.getMessage()
            ));
        }
    }

    /**
     * Endpoint PUT untuk memperbarui data sebuah package.
     * URL: /api/package/{id}/edit
     */
    @PutMapping("/{id}/edit")
    public ResponseEntity<BaseResponseDTO<PackageResponseDTO>> updatePackage(
            @PathVariable String id, @Valid
            @RequestBody UpdatePackageRequestDTO request) {
        try {
            var updatedPackage = packageService.updatePackage(id, request);
            var response = new BaseResponseDTO<>(
                    200,
                    "Package updated successfully",
                    new Date(),
                    updatedPackage
            );
            return ResponseEntity.ok(response);
        } catch (NoSuchElementException e) { // Handle jika ID tidak ditemukan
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
     * Endpoint PUT untuk memproses sebuah package (misal: mengubah status dari PENDING ke PROCESSED).
     * URL: /api/package/{id}/process
     */
    @PutMapping("/{id}/process")
    public ResponseEntity<BaseResponseDTO<PackageResponseDTO>> processPackage(@PathVariable String id) {
        try {
            var processedPackage = packageService.processPackage(id);
            var response = new BaseResponseDTO<>(
                    200,
                    "Package processed successfully",
                    new Date(),
                    processedPackage
            );
            return ResponseEntity.ok(response);
        } catch (NoSuchElementException e) { // Handle jika ID tidak ditemukan
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new BaseResponseDTO<>(
                    404, e.getMessage(), new Date(), null
            ));
        } catch (IllegalStateException e) { // Handle jika package tidak bisa diproses (misal: plan belum fulfilled)
             return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BaseResponseDTO<>(
                    400, e.getMessage(), new Date(), null
            ));
        }
    }

    @PutMapping("/internal/{id}/payment-confirmed")
    public ResponseEntity<BaseResponseDTO<PackageResponseDTO>> confirmPayment(
            @PathVariable String id
    ) {
        // Panggil service
        var confirmedPackage = packageService.confirmPayment(id);
        
        // Return response standard
        return ResponseEntity.ok(new BaseResponseDTO<>(
                200, "Payment Confirmed via Billing Service", new Date(), confirmedPackage
        ));
    }
}