# 🔐 Ciclo Completo de Autenticación con BCrypt (Sin JWT) en Spring Security

> **Guía rápida y práctica**: cómo funciona el flujo completo de registro, almacenamiento seguro de contraseñas con **BCrypt** y validación de credenciales en Spring Boot cuando **no** utilizamos tokens JWT (usando sesión o *HTTP Basic* sobre HTTPS).

---

## 📋 Visión General del Flujo

```text
[ Cliente ] ──(usuario + password en claro)──► [ Spring Security ]
                                                        │
                                        1. UserDetailsService busca
                                           al usuario en PostgreSQL
                                                        │
                                                        ▼
                                             [ BD: passwordHash ]
                                               ($2a$10$sal+hash)
                                                        │
                                        2. DaoAuthenticationProvider
                                           ejecuta passwordEncoder.matches()
                                                        │
                                        ┌───────────────┴───────────────┐
                                        ▼                               ▼
                                [ Coincide (true) ]             [ No coincide (false) ]
                                Crea Authentication             Lanza BadCredentialsException
                                con sus ROLE_*                  (401 Unauthorized)
```

### Puntos clave de examen
* **Hash unidireccional + Salt:** `BCryptPasswordEncoder.encode(...)` nunca cifra (no es reversible); genera un hash con una **sal aleatoria** distinta en cada llamada.
* **Verificación:** Para comprobar una contraseña nunca se descifra el hash guardado; se llama a `passwordEncoder.matches(rawPassword, encodedPassword)`, que aplica la misma sal y coste al texto plano y compara el resultado.
* **HTTP Basic + HTTPS:** Si no usas cookies de sesión ni JWT en una API REST, *HTTP Basic* envía `usuario:contraseña` en Base64 en cada petición, por lo que **siempre debe ir sobre HTTPS (TLS)**.

---

## 1. Entidad `Usuario` y Bean `PasswordEncoder`

En base de datos se almacena únicamente el hash generado por BCrypt, nunca la contraseña en texto plano.

```java
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String passwordHash; // Ej: "$2a$10$N9qo8uLOickgx2ZMRZoMye..."

    @Column(nullable = false)
    private String rol; // Ej: "USER" o "ADMIN"

    // Constructores, getters y setters...
}

@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

---

## 2. Registro de Usuario: Hashear con BCrypt antes de guardar

Al dar de alta un usuario:
1. Comprobamos que no exista el email.
2. Hasheamos la contraseña con `passwordEncoder.encode(...)`.
3. Asignamos el rol desde el servidor (nunca confiamos en el rol enviado por el cliente).

```java
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Usuario registrar(String email, String passwordPlano) {
        if (usuarioRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("El email ya está registrado");
        }

        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setPasswordHash(passwordEncoder.encode(passwordPlano));
        usuario.setRol("USER");

        return usuarioRepository.save(usuario);
    }
}
```

---

## 3. `UserDetailsService`: Cargar usuario y hash desde BD

Spring Security invoca `loadUserByUsername(...)` durante la autenticación para recuperar el hash almacenado y los roles del usuario.

> **Nota de examen:** Al usar `.roles("ADMIN")`, Spring Security añade automáticamente el prefijo `ROLE_`, creando la autoridad `ROLE_ADMIN`.

```java
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + email));

        return User.builder()
                .username(usuario.getEmail())
                .password(usuario.getPasswordHash()) // Hash BCrypt guardado en BD
                .roles(usuario.getRol())            // Genera ROLE_USER o ROLE_ADMIN
                .build();
    }
}
```

---

## 4. Verificación explícita con `AuthenticationManager`

Si necesitas un endpoint para validar credenciales sin emitir un JWT, delegas en `AuthenticationManager`. Internamente delega en `DaoAuthenticationProvider`, que usa `UserDetailsService` y `PasswordEncoder.matches(...)`.

```java
public record LoginRequest(
        @NotBlank String email,
        @NotBlank String password
) {}

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;

    @PostMapping("/verificar")
    public ResponseEntity<String> verificarCredenciales(@Valid @RequestBody LoginRequest req) {
        // Si la contraseña no coincide con el hash BCrypt, lanza BadCredentialsException (401)
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email(), req.password())
        );

        return ResponseEntity.ok("Credenciales válidas para: " + auth.getName());
    }
}
```

---

## 5. `SecurityFilterChain` sin JWT (*HTTP Basic* + `DaoAuthenticationProvider`)

Configuración completa de seguridad sin tokens JWT:
* Se enlazan `UserDetailsService` y `PasswordEncoder` en `DaoAuthenticationProvider`.
* Se desactiva `csrf` para APIs REST *stateless*.
* Se activa `.httpBasic(Customizer.withDefaults())` para que Spring Security extraiga `usuario:contraseña` de la cabecera `Authorization: Basic ...` y la valide contra BCrypt.

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // Habilita @PreAuthorize en controladores y servicios
public class SecurityConfig {

    @Bean
    public AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/verificar").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/libros/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/libros/**").permitAll()
                        .anyRequest().authenticated()
                )
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
```

---

## 6. Chuleta Rápida: Métodos y Estados HTTP

| Pieza / Código | Qué hace |
| :--- | :--- |
| `passwordEncoder.encode(raw)` | Genera un hash BCrypt nuevo con sal aleatoria para guardar en BD. |
| `passwordEncoder.matches(raw, hash)` | Comprueba si la contraseña en claro coincide con el hash BCrypt almacenado. |
| `.roles("ADMIN")` | Crea la autoridad `ROLE_ADMIN` (con prefijo `ROLE_`). |
| `401 Unauthorized` | Credenciales ausentes o contraseña incorrecta (`BadCredentialsException`). |
| `403 Forbidden` | Usuario autenticado correctamente, pero sin el rol/permiso necesario (`hasRole` / `@PreAuthorize`). |