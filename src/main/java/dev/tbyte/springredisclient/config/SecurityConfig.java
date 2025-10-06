package dev.tbyte.springredisclient.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/login").permitAll()
                        .anyRequest().authenticated()
                )
                .formLogin(formLogin -> formLogin
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true)
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                );
        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        // For demonstration purposes, a single in-memory user is created.
        // The username is 'user' and the password is 'password'.
        UserDetails user = User.builder()
                .username("user")
                // {bcrypt} is a prefix that tells Spring Security to use the BCryptPasswordEncoder.
                // The hash is for the raw password "password".
                .password("{bcrypt}$2a$10$GRLdNijSQe8WqGsxNq/yge205pT5A8ix24vCAF/SsCaOk4hL1w55e")
                .roles("USER")
                .build();

        return new InMemoryUserDetailsManager(user);
    }
}