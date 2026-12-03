# 🛡️ Evolución de la Seguridad en Spring Boot: De 0 a HTTP Basic, BCrypt y JWT

> **Guía paso a paso**: cómo ir evolucionando la seguridad de una API REST desde cero hasta llegar a una arquitectura *stateless* con JWT, entendiendo qué cambia en cada fase y qué pide cada configuración.

---

## 🗺️ Mapa de Evolución

| Fase | Dónde viven los usuarios | Cómo se valida la contraseña | Cómo viaja la credencial | Estado en servidor |
| :--- | :--- | :--- | :--- | :--- |
| **1. HTTP Basic desde 0** | En memoria (`InMemoryUserDetailsManager`) | `{noop}` (texto plano, solo pruebas) | `Authorization: Basic base64(user:pass)` | *Stateless* (la envía en cada petición) |
| **2. HTTP Basic + BCrypt** | En Base de Datos (`JpaRepository`) | `BCryptPasswordEncoder` (`matches`) | `Authorization: Basic base64(user:pass)` | *Stateless* |
| **3. JWT (Stateless)** | En Base de Datos (`JpaRepository`) | `BCrypt` en `/login` + Firma JWT en peticiones | `Authorization: Bearer <token_jwt>` | *Stateless* (token autocontenido) |

---

## Fase 1: HTTP Basic desde 0 (Usuarios en Memoria)

El objetivo de esta fase es cerrar la API para que nadie entre sin credenciales, usando usuarios definidos en memoria para pruebas rápidas.

### 1. Dependencia necesaria (`pom.xml`)
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
```

### 2. Configuración inicial (`SecurityConfig.java`)
* Se desactiva `csrf` (no usamos sesiones ni formularios HTML).
* Se define `SessionCreationPolicy.STATELESS`.
* Se activa `.httpBasic(Customizer.withDefaults())`.

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/api/v1/libros/**").permitAll()
                .requestMatchers(HttpMethod.DELETE, "/api/v1/libros/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults())
            .build();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        UserDetails user = User.withUsername("lector")
            .password("{noop}1234") // {noop} = sin encriptar (solo para esta fase de prueba)
            .roles("USER")
            .build();

        UserDetails admin = User.withUsername("admin")
            .password("{noop}admin123")
            .roles("ADMIN")
            .build();

        return new InMemoryUserDetailsManager(user, admin);
    }
}
```

> **Limitación de la Fase 1:** Los usuarios desaparecen al reiniciar la app y las contraseñas están en claro en el código.

---

## Fase 2: Pasar de HTTP Basic en Memoria a BD + BCrypt

En esta fase **mantenemos HTTP Basic** como mecanismo de transporte, pero cambiamos **de dónde salen los usuarios** (de memoria a PostgreSQL) y **cómo se protegen sus contraseñas** (de `{noop}` a `BCrypt`).

### ¿Qué cambia respecto a la Fase 1?
1. Se elimina `InMemoryUserDetailsManager`.
2. Se crea la entidad `Usuario`, `UsuarioRepository` y un `CustomUserDetailsService` que consulta la BD.
3. Se registra un `@Bean PasswordEncoder` con `BCryptPasswordEncoder`.
4. Al registrar usuarios (`POST /register`), se guarda `passwordEncoder.encode(passwordPlano)`.

### Código de la migración a BD + BCrypt

```java
// 1. Bean PasswordEncoder (sustituye a {noop})
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}

// 2. Servicio que conecta Spring Security con tu tabla de usuarios
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario u = usuarioRepository.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("No existe: " + email));

        return User.builder()
            .username(u.getEmail())
            .password(u.getPasswordHash()) // Hash BCrypt ($2a$10$...) guardado en BD
            .roles(u.getRol())            // Añade prefijo ROLE_ automáticamente
            .build();
    }
}
```

> **Limitación de la Fase 2:** Aunque la BD ya es segura gracias a BCrypt, el cliente sigue teniendo que enviar `usuario:contraseña` en **cada petición HTTP**, exponiendo las credenciales continuamente en la red.

---

## Fase 3: Pasar de HTTP Basic + BCrypt a JWT

En esta fase **mantenemos la BD y BCrypt** para validar el `/login` una sola vez, pero sustituimos el envío continuo de contraseñas por un **token JWT firmado** (`Authorization: Bearer <token>`).

### ¿Qué cambia respecto a la Fase 2?
1. Se añade la dependencia JWT (ej. `jjwt` o `spring-boot-starter-oauth2-resource-server`).
2. Se expone `AuthenticationManager` como `@Bean` para poder autenticar en `POST /api/v1/auth/login`.
3. Se crea un `JwtService` (genera y valida tokens) y un filtro `JwtAuthenticationFilter` (`OncePerRequestFilter`).
4. En `SecurityFilterChain`:
   * Se **desactiva** `.httpBasic(AbstractHttpConfigurer::disable)`.
   * Se **permite** `POST /api/v1/auth/login` y `POST /api/v1/auth/register` con `.permitAll()`.
   * Se **añade** el filtro JWT antes de `UsernamePasswordAuthenticationFilter`.

### Código de la migración a JWT

```java
// 1. Exponer AuthenticationManager para usarlo en el Login
@Bean
public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
    return config.getAuthenticationManager();
}

// 2. Endpoint de Login: valida contra BD + BCrypt y devuelve el JWT
@PostMapping("/api/v1/auth/login")
public ResponseEntity<TokenResponse> login(@RequestBody LoginRequest req) {
    // Valida email y contraseña contra CustomUserDetailsService + BCryptPasswordEncoder
    Authentication auth = authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(req.email(), req.password())
    );

    UserDetails userDetails = (UserDetails) auth.getPrincipal();
    String jwt = jwtService.generarToken(userDetails);

    return ResponseEntity.ok(new TokenResponse(jwt));
}

// 3. Filtro que intercepta cada petición y valida el Bearer Token
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            String email = jwtService.extraerUsername(token);

            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails user = userDetailsService.loadUserByUsername(email);
                UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }
        chain.doFilter(request, response);
    }
}

// 4. SecurityFilterChain final con JWT (sin HTTP Basic)
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                               JwtAuthenticationFilter jwtFilter) throws Exception {
    return http
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
            .requestMatchers(HttpMethod.GET, "/api/v1/libros/**").permitAll()
            .requestMatchers(HttpMethod.DELETE, "/api/v1/libros/**").hasRole("ADMIN")
            .anyRequest().authenticated()
        )
        .httpBasic(AbstractHttpConfigurer::disable)
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
        .build();
}
```

---

## ✅ Checklist Resumen de Migración (Para el Examen)

* **De 0 → HTTP Basic:** añade `spring-boot-starter-security`, `STATELESS`, `.httpBasic(...)` y `InMemoryUserDetailsManager` con `{noop}`.
* **De HTTP Basic → BCrypt + BD:** cambia `{noop}` por `@Bean PasswordEncoder` (`BCryptPasswordEncoder`), sustituye `InMemoryUserDetailsManager` por `UserDetailsService` + `JpaRepository` y guarda siempre `encoder.encode(...)`.
* **De BCrypt → JWT:** expone `AuthenticationManager`, crea `/login` que devuelve el JWT, añade `OncePerRequestFilter` (o `oauth2ResourceServer().jwt()`) antes de `UsernamePasswordAuthenticationFilter` y desactiva `.httpBasic(...)`.