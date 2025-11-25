package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.model.Activity;
import apap.ti._5.tour_package_2306275701_be.model.OrderedQuantity;
import apap.ti._5.tour_package_2306275701_be.model.Package;
import apap.ti._5.tour_package_2306275701_be.model.Plan;
import apap.ti._5.tour_package_2306275701_be.restdto.external.UserProfileDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.CreatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.request.UpdatePackageRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageDetailResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PackageResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.response.PlanResponseDTO;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import apap.ti._5.tour_package_2306275701_be.repository.ActivityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.OrderedQuantityRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PackageRepository;
import apap.ti._5.tour_package_2306275701_be.repository.PlanRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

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
    private final ExternalApiService externalApiService;
    private final JwtUtils jwtUtils;

    // --- HELPER 1: AMBIL USER ID (UUID String) DARI TOKEN ---
    private String getCurrentUserStringId() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            String authHeader = request.getHeader("Authorization");
            
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                // Mengambil Claim "id" (UUID) dari token, dan return sebagai String
                // Pastikan di database package, userId disimpan sebagai string UUID ini
                return jwtUtils.getIdFromJwtToken(token); 
            }
        }
        // Fallback (seharusnya tidak kena jika filter jalan)
        return null; 
    }

    // --- HELPER 2: AMBIL ROLE DARI TOKEN ---
    private String getCurrentUserRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth.getAuthorities().stream()
                .findFirst()
                .map(GrantedAuthority::getAuthority)
                .orElse("");
    }

    /**
     * Mengambil semua package yang tidak berstatus 'Deleted'.
     * Harga yang ditampilkan bersifat dinamis:
     * - "Pending": Harga adalah jumlah harga semua plan aktif.
     * - "Processed": Harga adalah harga final yang disimpan di package.
     */
    @Override
    public List<PackageResponseDTO> getAllPackages() {
        String currentUserId = getCurrentUserStringId(); // Pastikan ini UUID
        String currentUserRole = getCurrentUserRole();

        // 1. Ambil Semua Data (Sort StartDate Ascending)
        List<Package> allPackages = packageRepository.findAll(Sort.by(Sort.Direction.ASC, "startDate"));

        // 2. Filtering RBAC
        return allPackages.stream()
            .filter(pkg -> {
                // Filter Global: Jangan tampilkan yang dihapus
                if ("Deleted".equalsIgnoreCase(pkg.getStatus())) return false;

                // RULE A: Superadmin & Vendor Boleh Lihat SEMUA
                if ("Superadmin".equalsIgnoreCase(currentUserRole) || 
                    "Tour Package Vendor".equalsIgnoreCase(currentUserRole)) {
                    return true;
                }

                // RULE B: Customer
                if ("Customer".equalsIgnoreCase(currentUserRole)) {
                    // 1. Cek: Apakah ini Paket Saya? (Termasuk paket yang dibuatkan Admin untuk saya)
                    // Bandingkan UUID di Paket vs UUID di Token
                    if (pkg.getUserId().equals(currentUserId)) {
                        return true;
                    }

                    // 2. Cek: Apakah ini Paket Publik (Milik Vendor/Admin)?
                    // Cek Role pemilik paket (User ID di paket)
                    UserProfileDTO creatorProfile = externalApiService.getUserProfile(pkg.getUserId());
                    if (creatorProfile != null) {
                        String creatorRole = creatorProfile.getRoleName();
                        boolean isCreatedByVendorOrAdmin = 
                            "Superadmin".equalsIgnoreCase(creatorRole) || 
                            "Tour Package Vendor".equalsIgnoreCase(creatorRole);
                        
                        if (isCreatedByVendorOrAdmin) return true;
                    }
                    
                    // Jika bukan punya sendiri dan bukan punya admin -> Sembunyikan (Punya customer lain)
                    return false; 
                }

                return false; // Role tidak dikenal
            })
            .map(this::mapPackageToDynamicResponseDTO)
            .collect(Collectors.toList());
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
        // 1. Cari Package di Database
        Package pkg = packageRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Package dengan ID " + id + " tidak ditemukan."));

        // Cek apakah status Deleted (Soft Delete)
        if ("Deleted".equalsIgnoreCase(pkg.getStatus())) {
            throw new NoSuchElementException("Package dengan ID " + id + " tidak ditemukan.");
        }

        // 2. Ambil Info User yang Login
        String currentUserId = getCurrentUserStringId(); // UUID dari Token
        String currentUserRole = getCurrentUserRole();

        // 3. VALIDASI AKSES (RBAC Sesuai Backlog Detail Package)
        boolean isAuthorized = false;

        if ("Superadmin".equalsIgnoreCase(currentUserRole) || "Tour Package Vendor".equalsIgnoreCase(currentUserRole)) {
            // RULE: Superadmin dan Vendor Tour Package dapat melihat detail semua package -> TRUE
            isAuthorized = true;
        } else if ("Customer".equalsIgnoreCase(currentUserRole)) {
            // Cek A: Milik Sendiri?
            if (pkg.getUserId().equals(currentUserId)) {
                isAuthorized = true;
            } else {
                // Cek B: Milik Vendor/Admin? (Cek ke Service Teman)
                // Kita cek role dari user PEMBUAT paket (pkg.getUserId())
                UserProfileDTO creatorProfile = externalApiService.getUserProfile(pkg.getUserId());
                
                if (creatorProfile != null) {
                    String creatorRole = creatorProfile.getRoleName(); // Misal: "Tour Package Vendor"
                    
                    if ("Superadmin".equalsIgnoreCase(creatorRole) || 
                        "Tour Package Vendor".equalsIgnoreCase(creatorRole)) {
                        isAuthorized = true;
                    }
                } 
            }
        }

        // Jika tidak lolos validasi, lempar Exception
        if (!isAuthorized) {
            throw new SecurityException("Anda tidak memiliki akses untuk melihat detail package ini.");
        }

        // 4. Ambil List Plans Terkait (Sesuai Backlog: "beserta semua Plans yang terkait")
        // Kita filter plan yang statusnya "Deleted" agar tidak muncul
        List<PlanResponseDTO> planDTOs = planRepository.findByPackageEntityId(id).stream()
                .filter(plan -> !"Deleted".equalsIgnoreCase(plan.getStatus()))
                .map(plan -> PlanResponseDTO.builder()
                        .id(plan.getId().toString())
                        .name(plan.getName())
                        .activityType(plan.getActivityType())
                        .price(plan.getPrice())
                        .startDate(plan.getStartDate().toString())
                        .endDate(plan.getEndDate().toString())
                        .startLocation(plan.getStartLocation())
                        .endLocation(plan.getEndLocation())
                        .status(plan.getStatus())
                        .build())
                .collect(Collectors.toList());

        // 5. Hitung Harga Display (Logika bisnis: Jika pending, harga = sum harga plan)
        long currentPrice = pkg.getPrice();
        if ("Pending".equalsIgnoreCase(pkg.getStatus())) {
            currentPrice = planDTOs.stream().mapToLong(PlanResponseDTO::getPrice).sum();
        }

        // 6. Return Response DTO Lengkap
        return PackageDetailResponseDTO.builder()
                .id(pkg.getId())
                .packageName(pkg.getPackageName())
                .userId(pkg.getUserId())
                .quota(pkg.getQuota())
                .price(currentPrice)
                .status(pkg.getStatus())
                .startDate(pkg.getStartDate().toString())
                .endDate(pkg.getEndDate().toString())
                .plans(planDTOs) // Include Plans
                .build();
    }
    
    /**
     * Membuat package baru dengan ID kustom (PACK-USERID-00X)
     * dan status default "Pending" serta harga awal 0.
     */
    @Override
    public PackageResponseDTO createPackage(CreatePackageRequestDTO request) {
        // --- Validasi Input ---
        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new IllegalArgumentException("Start date and End date cannot be null");
        }
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be earlier than start date");
        }
        if (request.getQuota() == null || request.getQuota() <= 0) {
            throw new IllegalArgumentException("Quota must be greater than 0");
        }
        if (request.getStartDate().toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }
        
        // --- Generate ID (PKG-YYYYMMDD-XXX) ---
        LocalDate now = LocalDate.now();
        String dateStr = now.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "PKG-" + dateStr + "-";
        String lastId = packageRepository.findLastIdByPrefix(prefix);
        
        int nextNumber = 1;
        if (lastId != null) {
            try {
                String lastNumberStr = lastId.substring(lastId.length() - 3);
                nextNumber = Integer.parseInt(lastNumberStr) + 1;
            } catch (NumberFormatException e) {
                nextNumber = 1;
            }
        }
        String packageId = prefix + String.format("%03d", nextNumber);

        // --- TENTUKAN USER ID PEMILIK (Logic Penting) ---
        String currentUserId = getCurrentUserStringId(); // UUID Login
        String currentUserRole = getCurrentUserRole();
        String userIdToSave;

        if ("Customer".equalsIgnoreCase(currentUserRole)) {
            // Customer WAJIB pakai ID sendiri (abaikan input)
            userIdToSave = currentUserId;
        } else {
            // Admin/Vendor BISA input ID orang lain (misal buatkan paket untuk customer)
            if (request.getUserId() != null && !request.getUserId().trim().isEmpty()) {
                userIdToSave = request.getUserId(); 
            } else {
                // Jika kosong, pakai ID Admin sendiri (Paket Publik)
                userIdToSave = currentUserId; 
            }
        }

        // --- Simpan ---
        Package newPackage = Package.builder()
                .id(packageId)
                .packageName(request.getPackageName())
                .userId(userIdToSave) // ID yang sudah ditentukan di atas
                .quota(request.getQuota())
                .price(0L)
                .status("Pending")
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();
        
        packageRepository.save(newPackage);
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

            
        String currentUserId = getCurrentUserStringId(); // UUID dari Token
        String currentUserRole = getCurrentUserRole();
        
        // Validasi status
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya package dengan status 'Pending' yang dapat dihapus.");
        }

        // Backlog: Customer hanya hapus buatan sendiri
        // Cek kepemilikan: Apakah pkg.userId sama dengan currentUserId (UUID di token)
        if ("Customer".equalsIgnoreCase(currentUserRole) && !pkg.getUserId().equals(currentUserId)) {
            throw new SecurityException("Anda hanya dapat menghapus package buatan sendiri.");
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

        String currentUserId = getCurrentUserStringId(); // UUID dari Token
        String currentUserRole = getCurrentUserRole();

        // Status harus "Pending"
        if (!"Pending".equalsIgnoreCase(pkg.getStatus())) {
            throw new IllegalStateException("Hanya package dengan status 'Pending' yang dapat diubah.");
        }

        // Cek Kepemilikan
        if ("Customer".equalsIgnoreCase(currentUserRole) && !pkg.getUserId().equals(currentUserId)) {
            throw new SecurityException("Anda hanya dapat mengupdate package buatan sendiri.");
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

        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new IllegalArgumentException("Start date and End date cannot be null");
        }
        
        // 1. Validasi Quota > 0
        if (request.getQuota() == null || request.getQuota() <= 0) {
            throw new IllegalArgumentException("Quota must be greater than 0");
        }

        // 2. Validasi startDate >= now (Tidak boleh mengubah jadi tanggal lampau)
        if (request.getStartDate().toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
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

        // Kembalikan DTO dengan harga dinamis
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
        
        String currentUserRole = getCurrentUserRole();

        // Backlog: Hanya Customer yang bisa process (di deskripsi Process Package tertulis "Customer")
        if (!"Customer".equalsIgnoreCase(currentUserRole)) {
             throw new SecurityException("Hanya Customer yang dapat memproses package.");
        }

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