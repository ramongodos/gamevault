package com.ramongodos.gamevault.seguridad;

import java.nio.charset.StandardCharsets;

import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
//import org.springframework.security.core.userdetails.User;
//import org.springframework.security.core.userdetails.UserDetails;
//import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
//import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import com.nimbusds.jose.jwk.source.ImmutableSecret;



@Configuration
public class SecurityConfig {

    
    private final ErrorResponseAuthenticationEntryPoint errorResponseAuthenticationEntryPoint;

    

    SecurityConfig(ErrorResponseAuthenticationEntryPoint errorResponseAuthenticationEntryPoint) {
        this.errorResponseAuthenticationEntryPoint = errorResponseAuthenticationEntryPoint;
        
    }


    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AuthenticationEntryPoint authenticationEntryPoint,
        AccessDeniedHandler accessDeniedHandler
    ) throws Exception {
        return http
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                    //Registrarse o autenticarse
                    .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/auth/me").authenticated()
                    
                    //añadir o modificar
                    .requestMatchers(HttpMethod.POST, "/api/v1/videojuegos","/api/v1/estudios").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.PUT, "/api/v1/videojuegos/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.PUT,"/api/v1/estudios/**").hasRole("ADMIN")
                    //.requestMatchers(HttpMethod.POST, "/api/v1/estudios/*/ajustar-precio").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.POST, "/api/v1/videojuegos/descuento/*").hasRole("ADMIN")

                    //Eliminado
                    .requestMatchers(HttpMethod.DELETE, "/api/v1/estudios/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.DELETE, "/api/v1/videojuegos/**").hasRole("ADMIN")

                    //Lectura
                    .requestMatchers(HttpMethod.GET, "/api/v1/videojuegos/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/estudios/**").permitAll()

                    //errores y documentacion 
                    .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                    .requestMatchers("/error").permitAll()
                    .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/documentacion").permitAll()

                    .anyRequest().denyAll()
            )
            //excepciones de seguridad
            .exceptionHandling(exceptions -> exceptions
                    .authenticationEntryPoint(authenticationEntryPoint)
                    .accessDeniedHandler(accessDeniedHandler)
            )
            .csrf(AbstractHttpConfigurer::disable)
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
            .httpBasic(AbstractHttpConfigurer::disable)
            .build();
    }

    //Para BCRYPT
    @Bean 
    public PasswordEncoder passwordEncoder(){
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    //Traduce el claim role del token (una lista de strings como ["ADMIN"]) en autoridades de 
    // Spring Security con el prefijo ROLE_ — el mismo formato que ya usaban tus reglas hasRole("ADMIN") 
    // con HTTP Basic, así que no tenemos que tocar esas reglas.
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
        authenticationConverter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return authenticationConverter;
    }


    @Value("${gamevault.jwt.secret}")
    private String jwtSecret;

    //JwtEncoder Para firmar tokens nuevos
    //JwtDecoder para verificar los que le llegan, usan el mismo secreto compartido
    //El AuthenticationManager compruebaa usuario/contraseña de BdUSerDetails Service
    //van los 3 en pack aqui
    
    @Bean
    public JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecret.getBytes(StandardCharsets.UTF_8)));
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        SecretKeySpec secretKey = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(secretKey).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
    return configuration.getAuthenticationManager();
    }
    



}

/*


HTTP BASIC

@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    return http
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers(HttpMethod.GET, "/api/v1/libros/**").permitAll()
                    .anyRequest().authenticated()
            )
            .csrf(AbstractHttpConfigurer::disable)
            .httpBasic(Customizer.withDefaults())
            .build();
}

.requestMatchers(HttpMethod.GET, "/api/v1/libros/**") 	Selecciona los GET del catálogo de libros y sus subrutas.
.permitAll() 	Permite esas peticiones incluso sin autenticación.
.anyRequest() 	Representa cualquier petición que no haya coincidido antes.
.authenticated() 	Exige un usuario válido, sin comprobar todavía un rol concreto.
.csrf(AbstractHttpConfigurer::disable) 	Desactiva CSRF para esta API y este mecanismo de credenciales.
.httpBasic(Customizer.withDefaults()) 	Activa HTTP Basic como mecanismo de autenticación.
*/