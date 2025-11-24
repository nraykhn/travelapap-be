package apap.ti._5.tour_package_2306275701_be.security;
import apap.ti._5.tour_package_2306275701_be.security.jwt.JwtTokenFilter;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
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
// import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

import java.io.IOException;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(c -> c.disable())
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());

        return http.build();
    }
    
    // @Autowired @Lazy
    // private UserDetailsService userDetailsService;

    // @Autowired
    // private JwtTokenFilter jwtTokenFilter;

    // // ===================== JWT API SECURITY =====================
    // @Bean
    // @Order(1)
    // public SecurityFilterChain jwtFilterChain(HttpSecurity http) throws Exception {
    //     http.securityMatcher("/api/**")
    //         .cors(Customizer.withDefaults())
    //         .csrf(csrf -> csrf.disable())
    //         // .authorizeHttpRequests(requests -> requests
    //         //     .requestMatchers("/api/auth/**").permitAll()
    //         //     .requestMatchers("/api/profile/create").permitAll()

    //         //     .requestMatchers("/api/profile").hasAuthority("Admin") 
    //         //     .requestMatchers("/api/profile/delete/**").hasAuthority("Admin") 
    //         //     .requestMatchers("/api/profile/**").hasAnyAuthority("Admin", "User")
    //         //     .requestMatchers("/api/posts/**").hasAnyAuthority("Admin", "User")
    //         //     .anyRequest().authenticated()
    //         .authorizeHttpRequests(requests -> requests
    //             .requestMatchers("/api/auth/**").permitAll()
    //             .requestMatchers("/api/user/create").permitAll()
    //             .requestMatchers("/api/vendor/create").permitAll()
    //             .requestMatchers("/api/user").hasAuthority("Superadmin") 
    //             .requestMatchers("/api/user/customer").hasAnyAuthority(
    //                 "Superadmin",
    //                 "Accomodation Owner",
    //                 "Flight Airline",
    //                 "Insurance Provider",
    //                 "Tour Package Vendor",
    //                 "Rental Vendor"
    //             ) 

    //             // // ========= PACKAGE =========
    //             // .requestMatchers(HttpMethod.GET, "/api/package/**")
    //             // .hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")

    //             // .requestMatchers(HttpMethod.POST, "/api/package/create")
    //             //     .hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")

    //             // .requestMatchers(HttpMethod.PUT, "/api/package/*/edit")
    //             //     .hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")

    //             // .requestMatchers(HttpMethod.DELETE, "/api/package/*/delete")
    //             //     .hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")

    //             // .requestMatchers(HttpMethod.PUT, "/api/package/*/process")
    //             //     .hasAuthority("Customer")

    //             // // ========= PLAN =========
    //             // .requestMatchers(HttpMethod.GET, "/api/plan/**")
    //             //     .hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")

    //             // .requestMatchers(HttpMethod.POST, "/api/package/*/plan/create")
    //             //     .hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")

    //             // .requestMatchers(HttpMethod.PUT, "/api/plan/*/edit")
    //             //     .hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")

    //             // .requestMatchers(HttpMethod.DELETE, "/api/plan/*/delete")
    //             //     .hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")

    //             // // ========= ORDERED ACTIVITIES =========
    //             // .requestMatchers(HttpMethod.POST, "/api/ordered-activities/create")
    //             //     .hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")

    //             // .requestMatchers(HttpMethod.PUT, "/api/ordered-activities/*/edit")
    //             //     .hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")

    //             // .requestMatchers(HttpMethod.DELETE, "/api/ordered-activities/*/delete")
    //             //     .hasAnyAuthority("Superadmin", "Customer", "Tour Package Vendor")

    //             // // ========= STATISTICS =========
    //             // .requestMatchers(HttpMethod.GET, "/api/statistics/**")
    //             //     .hasAnyAuthority("Superadmin", "Tour Package Vendor")

    //             // .requestMatchers("/api/user/delete/**").hasAuthority("Admin") 
    //             // .requestMatchers("/api/user/**").hasAnyAuthority("Admin", "User")
    //             // .requestMatchers("/api/posts/**").hasAnyAuthority("Admin", "User")
    //             .anyRequest().authenticated()
    //         )
    //         .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
    //         .addFilterBefore(jwtTokenFilter, UsernamePasswordAuthenticationFilter.class)
    //         .exceptionHandling(e -> e
    //             .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
    //             .accessDeniedHandler(new AccessDeniedHandler() {
    //                 @Override
    //                 public void handle(HttpServletRequest request, HttpServletResponse response,
    //                                    AccessDeniedException accessDeniedException)
    //                         throws IOException, ServletException {
    //                     response.setStatus(HttpServletResponse.SC_FORBIDDEN);
    //                     response.getWriter().write("Anda Tidak Memiliki Akses ke Endpoint Ini!");
    //                 }
    //             })
    //         );

    //     return http.build();
    // }

    // // ===================== WEB SECURITY (untuk /login, /css, dll) =====================
    // @Bean
    // @Order(2)
    // public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {
    //     http.csrf(Customizer.withDefaults())
    //         .authorizeHttpRequests(requests -> requests
    //             .requestMatchers(new AntPathRequestMatcher("/css/**")).permitAll()
    //             .requestMatchers(new AntPathRequestMatcher("/js/**")).permitAll()
    //             .requestMatchers(new AntPathRequestMatcher("/login")).permitAll()
    //             .anyRequest().authenticated()
    //         )
    //         .formLogin(form -> form
    //             .loginPage("/login")
    //             .permitAll()
    //             .defaultSuccessUrl("/")
    //         )
    //         .logout(logout -> logout
    //             .logoutRequestMatcher(new AntPathRequestMatcher("/logout"))
    //             .logoutSuccessUrl("/login")
    //         )
    //         .exceptionHandling(handling -> handling
    //             .accessDeniedHandler((request, response, accessDeniedException) -> {
    //                 response.sendRedirect("/access-denied");
    //             })
    //         );

    //     return http.build();
    // }

    // // ===================== AUTH MANAGER & PASSWORD ENCODER =====================
    // @Bean
    // public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
    //     return authConfig.getAuthenticationManager();
    // }

    // @Bean
    // public BCryptPasswordEncoder passwordEncoder() {
    //     return new BCryptPasswordEncoder();
    // }

    // // @Autowired
    // // public void configAuthentication(AuthenticationManagerBuilder auth) throws Exception {
    // //     auth.userDetailsService(userDetailsService).passwordEncoder(passwordEncoder());
    // // }
}