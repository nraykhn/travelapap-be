package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanResponseDTO;
import jakarta.transaction.Transactional;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PackageRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/**
 * Implementasi dari {@link PackageService}.
 * Mengelola logika bisnis untuk entitas Package, termasuk kalkulasi harga,
 * pembuatan ID kustom, soft delete, dan pemrosesan status package.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class PackageServiceImpl implements PackageService {

    // Repositori untuk interaksi database
    private final PackageRepository packageRepository;
    private final PlanRepository planRepository;
    private final ActivityRepository activityRepository;
    private final OrderedQuantityRepository orderedQuantityRepository;

    /**
     * Mengambil semua package yang tidak berstatus 'Deleted'.
     * Harga yang ditampilkan bersifat dinamis:
     * - "Pending": Harga adalah jumlah harga semua plan aktif.
     * - "Processed": Harga adalah harga final yang disimpan di package.
     */
    @Override
    public List<PackageResponseDTO> getAllPackages() {
        return packageRepository.findAll().stream()
                // Filter package yang sudah di-soft-delete
                .filter(pkg -> !"Deleted".equalsIgnoreCase(pkg.getStatus()))
                .sorted(java.util.Comparator.comparing(Package::getStartDate))
                // Map ke DTO menggunakan helper yang menghitung harga dinamis
                .map(this::mapPackageToDynamicResponseDTO)
                .toList();
    }
    
    /**
     * Helper untuk mengubah entitas Package menjadi DTO,
     * dengan logika kalkulasi harga dinamis berdasarkan status.
     */
    private PackageResponseDTO mapPackageToDynamicResponseDTO(Package pkg) {
        long currentPrice = 0L;

        // Jika status "Pending", harga dihitung dari total harga Plan aktif
        if ("Pending".equalsIgnoreCase(pkg.getStatus())) {
            List<Plan> plans = planRepository.findByPackageEntityId(pkg.getId());
            currentPrice = plans.stream()
                    .filter(plan -> !"Deleted".equalsIgnoreCase(plan.getStatus())) // Hanya plan aktif
                    .mapToLong(Plan::getPrice) // Ambil harga plan (yang sudah dikalkulasi OQService)
                    .sum();
        } else {
            // Jika "Processed" atau status lain, gunakan harga final yang tersimpan
            currentPrice = pkg.getPrice();
        }

        return PackageResponseDTO.builder()
                .id(pkg.getId())
                .userId(pkg.getUserId())
                .packageName(pkg.getPackageName())
                .quota(pkg.getQuota())
                .price(currentPrice) // Set harga dinamis/final
                .status(pkg.getStatus())
                .startDate(pkg.getStartDate())
                .endDate(pkg.getEndDate())
                .build();
    }
    
    /**
     * Mengambil detail package berdasarkan ID, termasuk daftar Plannya.
     * Juga menerapkan logika harga dinamis seperti {@link #getAllPackages()}.
     */
    @Override
    public PackageDetailResponseDTO getDetailById(String id) {
        // Ambil package atau lempar error
        var pkg = packageRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Package not found"));

        // Jika di-soft-delete, anggap tidak ditemukan
        if ("Deleted".equalsIgnoreCase(pkg.getStatus())) {
            throw new RuntimeException("Package not found");
        }

        // Ambil semua plan terkait dan map ke PlanResponseDTO
        var plans = planRepository.findByPackageEntityId(id).stream()
                .map(plan -> PlanResponseDTO.builder()
                        .id(plan.getId().toString())
                        .name(plan.getName())
                        .activityType(plan.getActivityType())
                        .price(plan.getPrice()) // Harga plan (sudah dihitung OQService)
                        .startDate(plan.getStartDate().toString())
                        .endDate(plan.getEndDate().toString())
                        .startLocation(plan.getStartLocation())
                        .endLocation(plan.getEndLocation())
                        .status(plan.getStatus())
                        .build())
                .collect(Collectors.toList());

        // Kalkulasi harga dinamis
        long currentPrice;
        if ("Pending".equalsIgnoreCase(pkg.getStatus())) {
            // Hitung harga dari daftar DTO Plan yang sudah diambil
            currentPrice = plans.stream()
                    .filter(planDto -> !"Deleted".equalsIgnoreCase(planDto.getStatus()))
                    .mapToLong(PlanResponseDTO::getPrice)
                    .sum();
        } else {
            // Ambil harga final jika sudah "Processed"
            currentPrice = pkg.getPrice();
        }

        // Buat DTO detail
        return PackageDetailResponseDTO.builder()
                .id(pkg.getId())
                .packageName(pkg.getPackageName())
                .userId(pkg.getUserId())
                .quota(pkg.getQuota())
                .price(currentPrice) // Set harga dinamis/final
                .status(pkg.getStatus())
                .startDate(pkg.getStartDate() != null ? pkg.getStartDate().toString() : null)
                .endDate(pkg.getEndDate() != null ? pkg.getEndDate().toString() : null)
                .plans(plans) // Sertakan daftar plan
                .build();
    }
    
    /**
     * Membuat package baru dengan ID kustom (PACK-USERID-00X)
     * dan status default "Pending" serta harga awal 0.
     */
    @Override
    public PackageResponseDTO createPackage(CreatePackageRequestDTO request) {
        // Validasi tanggal
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be earlier than start date");
        }
        
        // Pembuatan ID Kustom
        // 1. Ambil tanggal hari ini (tanggal pembuatan)
        LocalDate now = LocalDate.now();
        // 2. Format menjadi YYYYMMDD (misal: 20231124)
        String dateStr = now.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        
        // 3. Buat Prefix: PKG-YYYYMMDD-
        String prefix = "PKG-" + dateStr + "-";

        // 4. Cari ID terakhir di database yang punya prefix tersebut
        String lastId = packageRepository.findLastIdByPrefix(prefix);
        
        // 5. Tentukan urutan angka (XXX)
        int nextNumber = 1;
        if (lastId != null) {
            // lastId contoh: PKG-20231124-005
            // Ambil 3 digit terakhir
            String lastNumberStr = lastId.substring(lastId.length() - 3);
            try {
                nextNumber = Integer.parseInt(lastNumberStr) + 1;
            } catch (NumberFormatException e) {
                // Fallback jika parsing gagal, kembali ke 1
                nextNumber = 1;
            }
        }

        // 6. Format angka menjadi 3 digit (001, 002, dst)
        String formattedNumber = String.format("%03d", nextNumber);
        
        // 7. Gabungkan menjadi ID Final
        String packageId = prefix + formattedNumber; 
        // Hasil: PKG-20231124-001

        Package newPackage = Package.builder()
                .id(packageId)
                .packageName(request.getPackageName())
                .userId(request.getUserId())
                .quota(request.getQuota())
                .price(0L) // Harga awal 0, akan dihitung dinamis
                .status("Pending") // Status awal
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();
        
        packageRepository.save(newPackage);

        // Map ke DTO standar (bukan yang dinamis, karena harganya pasti 0)
        return mapPackageToResponseDTO(newPackage);
    }


    /**
     * Menghapus (soft delete) sebuah package.
     * Hanya bisa dilakukan jika status "Pending".
     * (Aturan 7) TIDAK mengembalikan kapasitas, karena kapasitas belum diambil.
     */
    @Override
    public void deletePackage(String id) {
        Package pkg = packageRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Package not found with id: " + id));

        // Validasi status
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya package dengan status 'Pending' yang dapat dihapus.");
        }

        List<Plan> plans = planRepository.findByPackageEntityId(id);
        if (plans != null && !plans.isEmpty()) {
            
            // Loop setiap plan di dalam package
            for (Plan plan : plans) {
                // Ambil semua pesanan (OQ) yang aktif di plan ini
                List<OrderedQuantity> orders =
                        orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(plan.getId());
                
                if (orders != null && !orders.isEmpty()) {
                    // Loop setiap pesanan
                    for (OrderedQuantity order : orders) {
                        
                        // --- (DIHAPUS) Sesuai Aturan 7 ---
                        // (Kapasitas tidak dikembalikan)
                        // Activity activity = activityRepository.findById(order.getActivityId()).orElse(null);
                        // if (activity != null) { ... }
                        // ---

                        // Soft delete pesanan
                        order.setDeleted(true);
                        orderedQuantityRepository.save(order);
                    }
                }
                
                // Soft delete plan
                plan.setStatus("Deleted");
                plan.setPrice(0L); // Nol-kan harga plan
            }
            planRepository.saveAll(plans);
        }
        
        // Soft delete package
        pkg.setStatus("Deleted");
        packageRepository.save(pkg);
    }

    /**
     * Memperbarui data package.
     * Hanya bisa dilakukan jika status "Pending" DAN belum memiliki plan aktif.
     */
    @Override
    public PackageResponseDTO updatePackage(String id, UpdatePackageRequestDTO request) {
        Package pkg = packageRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Package not found with id: " + id));

        // Status harus "Pending"
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya package dengan status 'Pending' yang dapat diubah.");
        }

        // Tidak boleh punya plan aktif
        List<Plan> plans = planRepository.findByPackageEntityId(id);
        if (plans != null && !plans.isEmpty()) {
            List<Plan> activePlans = plans.stream()
                    .filter(plan -> !"Deleted".equalsIgnoreCase(plan.getStatus()))
                    .toList();
            // Jika ada plan yang tidak berstatus "Deleted", lempar error
            if (!activePlans.isEmpty()) {
                 throw new IllegalStateException("Package tidak dapat diubah karena telah memiliki plan.");
            }
        }
        
        // Tanggal
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("End date tidak boleh lebih awal dari start date.");
        }

        // Lakukan update
        pkg.setPackageName(request.getPackageName());
        pkg.setQuota(request.getQuota());
        pkg.setStartDate(request.getStartDate());
        pkg.setEndDate(request.getEndDate());
        packageRepository.save(pkg);

        // Kembalikan DTO dengan harga dinamis (yang mungkin 0 jika belum ada plan)
        return mapPackageToDynamicResponseDTO(pkg);
    }

    /**
     * Memproses package, mengubah status dari "Pending" ke "Processed".
     * Validasi:
     * 1. Status harus "Pending".
     * 2. Harus memiliki minimal 1 plan aktif.
     * 3. (Aturan 5) Semua plan aktif harus berstatus "Fulfilled".
     * Aksi:
     * 1. (Aturan 6) Mengurangi kapasitas Activity secara permanen.
     * 2. Mengunci harga total package (Price) berdasarkan jumlah harga plan.
     * 3. Mengubah status ke "Processed".
     */
    @Override
    public PackageResponseDTO processPackage(String id) {
        Package pkg = packageRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Package not found with id: " + id));

        // Validasi 1: Status "Pending"
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Only 'Pending' packages can be processed.");
        }

        List<Plan> allPlans = planRepository.findByPackageEntityId(id);

        // Ambil hanya plan yang aktif (tidak di-soft-delete)
        List<Plan> activePlans = allPlans.stream()
                .filter(plan -> !"Deleted".equalsIgnoreCase(plan.getStatus()))
                .collect(Collectors.toList());

        // Validasi 2: Minimal 1 plan aktif
        if (activePlans.isEmpty()) {
            throw new IllegalStateException("Cannot process a package with no active plans.");
        }

        // Validasi 3: (Aturan 5) Semua plan aktif harus "Fulfilled"
        boolean allFulfilled = activePlans.stream()
                .allMatch(plan -> "Fulfilled".equalsIgnoreCase(plan.getStatus()));
        if (!allFulfilled) {
            throw new IllegalStateException("All plans must be 'Fulfilled' to process the package.");
        }
        
        // --- AKSI 1 (Aturan 6): Kurangi Kapasitas Activity SEKARANG ---
        for (Plan plan : activePlans) {
            // Ambil semua OQ di plan ini
            List<OrderedQuantity> orders = orderedQuantityRepository.findByPlanIdAndIsDeletedFalse(plan.getId());
            for (OrderedQuantity order : orders) {
                // Cari Activity terkait
                Activity activity = activityRepository.findById(order.getActivityId())
                        .orElseThrow(() -> new IllegalStateException("Activity " + order.getActivityId() + " not found during processing. This should not happen."));
                
                // Hitung kapasitas baru
                int newCapacity = activity.getCapacity() - order.getOrderedQuota();
                
                // Validasi terakhir jika kapasitas tiba-tiba habis (misal: dibooking package lain)
                if (newCapacity < 0) {
                     throw new IllegalStateException("Failed to process: Capacity for activity " + activity.getActivityName() + " is insufficient.");
                }
                
                // Kurangi dan simpan kapasitas Activity
                activity.setCapacity(newCapacity);
                activityRepository.save(activity);
            }
        }
        // --- AKHIR AKSI 1 ---

        // Aksi 2: Hitung harga total final
        long totalPackagePrice = activePlans.stream()
                .mapToLong(Plan::getPrice)
                .sum();
        
        // Aksi 3: Update status dan kunci harga
        pkg.setStatus("Waiting for Payment");
        pkg.setPrice(totalPackagePrice); // Harga di-set permanen
        packageRepository.save(pkg);

        return mapPackageToResponseDTO(pkg);
    }

    /**
     * Helper mapper statis untuk mengubah Package ke DTO
     * (menggunakan harga yang tersimpan di entitas).
     */
    private PackageResponseDTO mapPackageToResponseDTO(Package pkg) {
        return PackageResponseDTO.builder()
                .id(pkg.getId())
                .userId(pkg.getUserId())
                .packageName(pkg.getPackageName())
                .quota(pkg.getQuota())
                .price(pkg.getPrice()) // Menggunakan harga dari entitas
                .status(pkg.getStatus())
                .startDate(pkg.getStartDate())
                .endDate(pkg.getEndDate())
                .build();
    }
}