package apap.ti._5.tour_package_2306275701_be.security;

import java.util.Collections;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Untuk JWT validation, kita tidak perlu load dari database
        // Informasi user sudah ada di dalam token JWT
        // Kita hanya perlu return user object sederhana untuk Spring Security
        return User.builder()
            .username(username)
            .password("") // Password tidak diperlukan untuk JWT validation
            .authorities(Collections.emptyList())
            .build();
    }
}
