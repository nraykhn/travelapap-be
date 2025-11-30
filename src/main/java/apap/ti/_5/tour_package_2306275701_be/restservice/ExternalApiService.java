package apap.ti._5.tour_package_2306275701_be.restservice;

import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.external.BillCreateRequestDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.external.MinEndUserResponseDTO;
import apap.ti._5.tour_package_2306275701_be.restdto.external.UserProfileDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class ExternalApiService {

    @Autowired
    private RestTemplate restTemplate;

    @Value("${external.vehicle-rental-url}") // Pastikan ini ada di application.properties
    private String profileServiceUrl;
    @Value("${external.bill-service-url}")
    private String billServiceUrl;

    @Value("${bill-service-be.app.apiKey}") // Gunakan API Key yang sama/valid
    private String apiKeyBill;
    @Value("${tour-package-be.app.apiKey}") // Gunakan API Key yang sama/valid
    private String apiKey;

    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        
        // Ambil token dari request saat ini untuk diteruskan ke service teman
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                headers.set("Authorization", authHeader);
            }
        }
        return headers;
    }

    // Method untuk mendapatkan profil user dari service eksternal (hanya admin yang dapat akses)
    public UserProfileDTO getUserProfile(String userId) {
        try {
            String url = profileServiceUrl + "/api/user/" + userId;
            HttpEntity<?> entity = new HttpEntity<>(createHeaders());

            ResponseEntity<BaseResponseDTO<UserProfileDTO>> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity,
                new ParameterizedTypeReference<BaseResponseDTO<UserProfileDTO>>() {}
            );

            if (response.getBody() != null && response.getBody().getData() != null) {
                return response.getBody().getData();
            }
            return null;
        } catch (Exception e) {
            // Log error tapi jangan throw exception agar flow utama tidak crash total
            System.err.println("Gagal mengambil profil user " + userId + ": " + e.getMessage());
            return null; 
        }
    }

    public List<String> getAdminAndVendorIds() {
        List<String> trustedIds = new ArrayList<>();
        try {
            HttpEntity<?> entity = new HttpEntity<>(createHeaders());
            
            // 1. Ambil List Superadmin
            String urlAdmin = profileServiceUrl + "/api/user/minimum?role=Superadmin";
            ResponseEntity<BaseResponseDTO<List<MinEndUserResponseDTO>>> responseAdmin = restTemplate.exchange(
                urlAdmin, HttpMethod.GET, entity, 
                new ParameterizedTypeReference<BaseResponseDTO<List<MinEndUserResponseDTO>>>() {}
            );
            
            if (responseAdmin.getBody() != null && responseAdmin.getBody().getData() != null) {
                responseAdmin.getBody().getData().forEach(user -> trustedIds.add(user.getId()));
            }

            // 2. Ambil List Tour Package Vendor
            String urlVendor = profileServiceUrl + "/api/user/minimum?role=Tour Package Vendor";
            ResponseEntity<BaseResponseDTO<List<MinEndUserResponseDTO>>> responseVendor = restTemplate.exchange(
                urlVendor, HttpMethod.GET, entity, 
                new ParameterizedTypeReference<BaseResponseDTO<List<MinEndUserResponseDTO>>>() {}
            );

            if (responseVendor.getBody() != null && responseVendor.getBody().getData() != null) {
                responseVendor.getBody().getData().forEach(user -> trustedIds.add(user.getId()));
            }

        } catch (Exception e) {
            System.err.println("Gagal mengambil list Admin/Vendor IDs: " + e.getMessage());
        }
        return trustedIds;
    }

    public void createBill(String customerId, String packageId, Long amount, String packageName) {
        String url = billServiceUrl + "/api/bill/create";

        // 1. Buat Body Request
        BillCreateRequestDTO request = new BillCreateRequestDTO();
            request.setCustomerId(customerId);
            request.setServiceName("TourPackage");
            request.setServiceReferenceId(packageId);
            request.setDescription("Payment for Tour Package: " + packageName);
            request.setAmount(amount);

        // 2. Buat Header (PENTING: Masukkan API KEY)
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("API-KEY", apiKeyBill); 

        HttpEntity<BillCreateRequestDTO> entity = new HttpEntity<>(request, headers);

        // 3. Kirim Request
        try {
            restTemplate.postForEntity(url, entity, Object.class);
        } catch (Exception e) {
            // Log error dan lempar exception agar transaksi di PackageServiceImpl rollback
            throw new RuntimeException("Gagal membuat Bill: " + e.getMessage());
        }
    }

}