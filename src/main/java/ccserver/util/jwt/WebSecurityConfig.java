package ccserver.util.jwt;

import ccserver.service.ServiceUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import jakarta.servlet.DispatcherType;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {

    private final ServiceUser userDetailsService;

    private final AuthTokenFilter authTokenFilter;

    private final AuthEntryPointJwt unauthorizedHandler;

    @Autowired
    public WebSecurityConfig(ServiceUser userDetailsService,
                             AuthTokenFilter authTokenFilter,
                             AuthEntryPointJwt unauthorizedHandler
    ) {
        this.authTokenFilter = authTokenFilter;
        this.userDetailsService = userDetailsService;
        this.unauthorizedHandler = unauthorizedHandler;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();

        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());

        return authProvider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)

                .authenticationProvider(authenticationProvider())

                .exceptionHandling(eh ->
                        eh.authenticationEntryPoint(unauthorizedHandler)
                )

                .sessionManagement(sm ->
                        sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .addFilterBefore(
                        authTokenFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                .authorizeHttpRequests(requests -> requests

                        // Allow internal error dispatches to be handled without additional authentication.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                        // Swagger
                        .requestMatchers(
                                "/api/v1/api-docs",
                                "/api/v1/api-docs/**",
                                "/api/v1/swagger-ui.html",
                                "/api/v1/swagger-ui/**"
                        ).permitAll()

                        // Public endpoints
                        .requestMatchers(
                                "/api/v1",
                                "/api/v1/",
                                "/api/v1/auth/**",
                                "/api/v1/test/**",
                                "/api/v1/publickrs/**",
                                "/api/v1/public",
                                "/api/v1/public/**"
                        ).permitAll()

                        // Static resources
                        .requestMatchers(
                                "/images/**",
                                "/js/**",
                                "/webjars/**",
                                "/favicon.ico"
                        ).permitAll()

                        // All other endpoints require authentication
                        .anyRequest().authenticated()
                );

        return http.build();
    }

}
