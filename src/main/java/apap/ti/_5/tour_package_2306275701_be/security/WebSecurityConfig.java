package apap.ti._5.tour_package_2306275701_be.security;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtTokenFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    @Autowired @Lazy
    private UserDetailsService userDetailsService;

    // Tambahkan Default Value agar tidak error saat start jika lupa set di properties
    @Value("${CORS_ALLOWED_ORIGINS}")
    private String allowedOrigins;

    @Autowired
    private JwtTokenFilter jwtTokenFilter;

    @Autowired
    private ApiKeyFilter apiKeyFilter;

    // ===================== JWT API SECURITY =====================
    @Bean
    @Order(1)
    public SecurityFilterChain jwtFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .addFilterBefore(apiKeyFilter, UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(requests -> requests
                // 1. PUBLIC ENDPOINTS
                // HANYA Root /api yang permitAll, JANGAN /api/**
                .requestMatchers(HttpMethod.GET, "/api").permitAll() 
                
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/locations/**").permitAll()
                .requestMatchers("/api/user/create").permitAll()
                .requestMatchers("/api/vendor/create").permitAll()
                
                // 2. INTERNAL / SYSTEM SERVICE
                .requestMatchers(HttpMethod.POST, "/api/loyalty/points/add").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/loyalty/coupon/use").permitAll()

                // 3. USER & CUSTOMER
                .requestMatchers("/api/user").hasAuthority("Superadmin") 
                .requestMatchers("/api/user/customer").hasAnyAuthority(
                    "Superadmin", "Accomodation Owner", "Flight Airline", 
                    "Insurance Provider", "Tour Package Vendor", "Rental Vendor"
                )

                // 4. ACTIVITY (Urutan Penting: Detail dulu, baru List)
                // Detail (ID) -> Restricted
                .requestMatchers(HttpMethod.GET, "/api/activity/**").hasAnyAuthority(
                    "Superadmin", "Tour Package Vendor", "Flight Airline", 
                    "Accomodation Owner", "Rental Vendor", "Customer"
                )
                // List (All) -> Public for Authenticated Users
                .requestMatchers(HttpMethod.GET, "/api/activity").hasAnyAuthority(
                    "Superadmin", "Tour Package Vendor", "Flight Airline", 
                    "Accomodation Owner", "Rental Vendor", "Customer"
                )
                // Write -> Restricted
                .requestMatchers(HttpMethod.POST, "/api/activity/create").hasAnyAuthority("Superadmin", "Tour Package Vendor", "Flight Airline", "Accomodation Owner", "Rental Vendor")
                .requestMatchers(HttpMethod.PUT, "/api/activity/*/edit").hasAnyAuthority("Superadmin", "Tour Package Vendor", "Flight Airline", "Accomodation Owner", "Rental Vendor")
                .requestMatchers(HttpMethod.DELETE, "/api/activity/*/delete").hasAnyAuthority("Superadmin", "Tour Package Vendor", "Flight Airline", "Accomodation Owner", "Rental Vendor")

                // 5. PACKAGE
                .requestMatchers(HttpMethod.PUT, "/api/package/*/process").hasAuthority("Customer")
                .requestMatchers(HttpMethod.GET, "/api/package/**").hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")
                .requestMatchers(HttpMethod.POST, "/api/package/create").hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")
                .requestMatchers(HttpMethod.PUT, "/api/package/*/edit").hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")
                .requestMatchers(HttpMethod.DELETE, "/api/package/*/delete").hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor") 

                // 6. PLAN (Public/Shared Logic handled in Service usually, or permitAll for sub-resources)
                .requestMatchers(HttpMethod.GET, "/api/plan/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/package/*/plan").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/package/*/plan/create").permitAll()
                .requestMatchers(HttpMethod.PUT, "/api/plan/*/edit").permitAll()
                .requestMatchers(HttpMethod.DELETE, "/api/plan/*/delete").permitAll()
                
                // 7. LOYALTY
                .requestMatchers(HttpMethod.GET, "/api/loyalty/coupons").hasAnyAuthority("Superadmin", "Customer")
                .requestMatchers(HttpMethod.GET, "/api/loyalty/my-coupons").hasAuthority("Customer")
                .requestMatchers(HttpMethod.GET, "/api/loyalty/points").hasAuthority("Customer")
                .requestMatchers(HttpMethod.POST, "/api/loyalty/coupons/create").hasAuthority("Superadmin")
                .requestMatchers(HttpMethod.PUT, "/api/loyalty/coupons/*/edit").hasAuthority("Superadmin")
                .requestMatchers(HttpMethod.POST, "/api/loyalty/purchase").hasAuthority("Customer")
                .requestMatchers(HttpMethod.POST, "/api/loyalty/points/add").permitAll()

                // 8. STATISTICS & OTHERS
                .requestMatchers("/api/statistics/**").hasAnyAuthority("Superadmin", "Tour Package Vendor")
                .requestMatchers("/api/ordered-activities/**").permitAll()
                .requestMatchers("/api/package/internal/**").permitAll()
                
                // 9. DEFAULT DENY
                .anyRequest().authenticated()
            )
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilterBefore(jwtTokenFilter, UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(e -> e
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                .accessDeniedHandler(new AccessDeniedHandler() {
                    @Override
                    public void handle(HttpServletRequest request, HttpServletResponse response,
                                       AccessDeniedException accessDeniedException)
                            throws IOException, ServletException {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.getWriter().write("Anda Tidak Memiliki Akses ke Endpoint Ini!");
                    }
                })
            );

        return http.build();
    }

    // ===================== WEB SECURITY (Login Form, CSS, JS) =====================
    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {
        http.csrf(Customizer.withDefaults())
            .authorizeHttpRequests(requests -> requests
                .requestMatchers(new AntPathRequestMatcher("/css/**")).permitAll()
                .requestMatchers(new AntPathRequestMatcher("/js/**")).permitAll()
                .requestMatchers(new AntPathRequestMatcher("/login")).permitAll()
                .requestMatchers(
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html"
                ).permitAll()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .permitAll()
                .defaultSuccessUrl("/")
            )
            .logout(logout -> logout
                .logoutRequestMatcher(new AntPathRequestMatcher("/logout"))
                .logoutSuccessUrl("/login")
            )
            .exceptionHandling(handling -> handling
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.sendRedirect("/access-denied");
                })
            );

        return http.build();
    }

    // ===================== AUTH MANAGER & ENCODER =====================
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Autowired
    public void configAuthentication(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(userDetailsService).passwordEncoder(passwordEncoder());
    }
}