package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import java.util.List;

/**
 * Interface Service untuk logika bisnis yang terkait dengan entitas {Package}.
 * Untuk mengelola paket tur, termasuk operasi CRUD
 * dan aksi memproses paket.
 */
public interface PackageService {
    
    /**
     * Mengambil daftar semua package (dalam format DTO).
     * @return Daftar {PackageResponseDTO}.
     */
    List<PackageResponseDTO> getAllPackages();

    /**
     * Mengambil informasi detail dari package spesifik berdasarkan ID-nya.
     * @param id ID (String) dari package yang akan diambil.
     * @return Sebuah {PackageDetailResponseDTO} berisi informasi detail.
     */
    PackageDetailResponseDTO getDetailById(String id);

    /**
     * Membuat package baru berdasarkan data request yang diberikan.
     * @param request DTO yang berisi data untuk package baru.
     * @return Sebuah {PackageResponseDTO} dari package yang baru dibuat.
     */
    PackageResponseDTO createPackage(CreatePackageRequestDTO request);

    /**
     * Menghapus (soft delete) sebuah package berdasarkan ID-nya.
     * @param id ID dari package yang akan dihapus.
     */
    void deletePackage(String id);

    /**
     * Memperbarui package yang ada dengan data baru.
     * @param id ID dari package yang akan diperbarui.
     * @param request DTO yang berisi data package yang telah diperbarui.
     * @return Sebuah {PackageResponseDTO} dari package yang telah diperbarui.
     */
    PackageResponseDTO updatePackage(String id, UpdatePackageRequestDTO request);

    /**
     * Memproses sebuah package, biasanya mengubah statusnya dari 'Pending'
     * menjadi 'Published' atau status terproses lainnya.
     * @param id ID dari package yang akan diproses.
     * @return Sebuah {PackageResponseDTO} dari package yang telah diproses.
     */
    PackageResponseDTO processPackage(String id);

    PackageResponseDTO confirmPayment(String packageId);
}