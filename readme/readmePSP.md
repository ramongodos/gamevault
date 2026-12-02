# 🌐 Programación de Servicios y Procesos (PSP)

> **Guía completa y consolidada del módulo**: desde los fundamentos de Java hasta el desarrollo de APIs REST documentadas con OpenAPI, pruebas con `MockMvc`, concurrencia, Actuator y seguridad completa con HTTP Basic, BCrypt, JWT y roles.

## 📋 Índice Completo del Temario

1. [Tema 0 — Introducción y Repaso de Java](#tema-0--introducción-y-repaso-de-java)
2. [Tema 1 — Generación de Servicios en Red (RA4)](#tema-1--generación-de-servicios-en-red-ra4)
   * [1.1 Protocolos estándar y servicios REST](#11-protocolos-estándar-y-servicios-rest)
   * [1.2 Escritura en la API y OpenAPI / Swagger](#12-escritura-en-la-api-y-openapi--swagger)
   * [1.3 Probar servicios con `MockMvc`](#13-probar-servicios-con-mockmvc)
   * [1.4 Comunicación simultánea y disponibilidad (Actuator)](#14-comunicación-simultánea-y-disponibilidad-actuator)
3. [Tema 2 — Técnicas de Programación Segura (RA5)](#tema-2--técnicas-de-programación-segura-ra5)
   * [2.1 Principios de programación segura (Validación y `GlobalExceptionHandler`)](#21-principios-de-programación-segura)
   * [2.2 Seguridad básica (HTTP Basic)](#22-seguridad-básica-http-basic)
   * [2.3 Usuarios persistidos y BCrypt](#23-usuarios-persistidos-y-bcrypt)
   * [2.4 Autenticación con JWT (JSON Web Tokens)](#24-autenticación-con-jwt-json-web-tokens)
   * [2.5 Roles y rutas protegidas (`401` vs `403` y orden de reglas)](#25-roles-y-rutas-protegidas-401-vs-403-y-orden-de-reglas)
4. [Chuleta Rápida de Anotaciones y Patrones](#chuleta-rápida-de-anotaciones-y-patrones)

---

## Tema 0 — Introducción y Repaso de Java

> **Estado evaluativo:** Tema de nivelación y repaso sin Resultado de Aprendizaje (RA) directo, indispensable para programar con fluidez en Spring Boot.

### Fundamentos y ejemplo integrado (POO + Colecciones + Streams + Optional)

```java
import java.util.*;

public record Tarea(Long id, String titulo, boolean completada, int prioridad) {}

public class RepasoJava {
    public static void main(String[] args) {
        // 1. Colecciones (List, Set, Map)
        List<Tarea> tareas = List.of(
            new Tarea(1L, "Configurar Spring", true, 1),
            new Tarea(2L, "Añadir Spring Security", false, 1),
            new Tarea(3L, "Documentar Swagger", false, 2)
        );

        // 2. Programación funcional y Streams
        List<String> pendientesUrgentes = tareas.stream()
            .filter(t -> !t.completada())
            .filter(t -> t.prioridad() == 1)
            .map(t -> t.titulo().toUpperCase())
            .toList(); // ["AÑADIR SPRING SECURITY"]

        // 3. Optional para evitar NullPointerException
        Optional<Tarea> primera = tareas.stream()
            .filter(t -> t.id().equals(99L))
            .findFirst();

        String titulo = primera
            .map(Tarea::titulo)
            .orElse("Tarea no encontrada");
    }
}
```

---

## Tema 1 — Generación de Servicios en Red (RA4)

> **RA4:** Desarrollar servicios en red aplicando criterios de eficiencia y disponibilidad.

### 1.1 Protocolos estándar y servicios REST

Una API RESTful utiliza **HTTP/HTTPS** como protocolo de transporte y **JSON** como formato habitual de intercambio de datos, organizando la información en **recursos** identificados por URIs.

| Verbo HTTP | Acción CRUD | Idempotente | Código de éxito habitual | Cabecera / Detalle clave |
| :--- | :--- | :---: | :--- | :--- |
| `GET` | Leer / Consultar | Sí | `200 OK` | Devuelve colección o recurso individual (`404` si no existe). |
| `POST` | Crear nuevo recurso | No | `201 Created` | Incluye cabecera **`Location`** con la URI del nuevo recurso. |
| `PUT` | Reemplazar recurso completo | Sí | `200 OK` o `204 No Content` | Sustituye el recurso identificado por `{id}`. |
| `PATCH` | Actualizar parcialmente | No | `200 OK` | Modifica solo los campos enviados. |
| `DELETE` | Eliminar recurso | Sí | `204 No Content` | Elimina el recurso sin devolver cuerpo. |

#### Códigos de estado HTTP imprescindibles
* **2xx (Éxito):** `200 OK`, `201 Created` (con `Location`), `204 No Content`.
* **4xx (Error del cliente):**
  * `400 Bad Request`: datos inválidos (`@Valid` falla o JSON mal formado).
  * `401 Unauthorized`: **no autenticado** (falta token/credenciales o han caducado).
  * `403 Forbidden`: **autenticado pero sin permisos** (ej. usuario `ROLE_USER` intentando entrar en ruta `ADMIN`).
  * `404 Not Found`: recurso inexistente.
  * `409 Conflict`: conflicto de negocio (ej. email/nombre duplicado).
* **5xx (Error del servidor):** `500 Internal Server Error` (fallo no controlado en servidor).

### 1.2 Escritura en la API y OpenAPI / Swagger

Para construir APIs limpias y desacopladas de las entidades JPA, usamos **DTOs** (`record` en Java) y documentamos los endpoints con **Springdoc OpenAPI** (`springdoc-openapi-starter-webmvc-ui`), accesible en `/swagger-ui.html`.

* **Uso de `@ParameterObject`:** Al recibir un `Pageable` o un DTO de filtros en un `GET`, anotarlo con `@ParameterObject` hace que Swagger UI despliegue `page`, `size`, `sort` y los filtros como parámetros de consulta individuales en lugar de un bloque JSON confuso.

```java
// DTOs de entrada y salida
public record ProductoCreateRequest(
    @NotBlank(message = "El nombre es obligatorio") String nombre,
    @Positive(message = "El precio debe ser mayor que 0") double precio
) {}

public record ProductoResponse(Long id, String nombre, double precio) {}

// Controlador REST documentado con OpenAPI
@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Operaciones CRUD del catálogo de productos")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @Operation(summary = "Listar productos paginados")
    @GetMapping
    public ResponseEntity<Page<ProductoResponse>> listar(
            @ParameterObject @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(productoService.listarPaginado(pageable));
    }

    @Operation(summary = "Obtener producto por ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Producto encontrado"),
        @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ProductoResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(productoService.buscarPorId(id));
    }

    @Operation(summary = "Crear un nuevo producto")
    @PostMapping
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoCreateRequest request) {
        ProductoResponse creado = productoService.crear(request);
        URI location = URI.create("/api/productos/" + creado.id());
        // Devuelve 201 Created + cabecera Location: /api/productos/{id}
        return ResponseEntity.created(location).body(creado);
    }

    @Operation(summary = "Eliminar un producto")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        productoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
```

### 1.3 Probar servicios con `MockMvc`

Un **test automatizado** sigue el patrón **AAA (*Arrange → Act → Assert*)**. Con `@WebMvcTest` y `MockMvc` probamos la capa web sin levantar un servidor real, simulando los servicios con `@MockitoBean`.

| Característica | Test Aislado (`@WebMvcTest`) | Test de Integración (`@SpringBootTest` + Testcontainers) |
| :--- | :--- | :--- |
| **Alcance** | Solo capa web (controladores, validaciones, `ControllerAdvice`). | Toda la aplicación + base de datos real en Docker. |
| **Dependencias** | Simuladas con `@MockitoBean`. | Reales (ejecuta SQL real). |
| **Velocidad** | Muy rápido. | Más lento. |

```java
@WebMvcTest(ProductoController.class)
@AutoConfigureMockMvc(addFilters = false) // Desactiva filtros de seguridad en tests unitarios web
class ProductoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductoService productoService;

    @Test
    void obtenerProducto_cuandoExiste_devuelve200YJson() throws Exception {
        // Arrange
        when(productoService.buscarPorId(1L))
            .thenReturn(new ProductoResponse(1L, "Teclado Mecánico", 89.99));

        // Act & Assert
        mockMvc.perform(get("/api/productos/{id}", 1L)
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.nombre").value("Teclado Mecánico"))
            .andExpect(jsonPath("$.precio").value(89.99));
    }

    @Test
    void obtenerProducto_cuandoNoExiste_devuelve404() throws Exception {
        // Arrange
        when(productoService.buscarPorId(99L))
            .thenThrow(new RecursoNoEncontradoException("Producto 99 no existe"));

        // Act & Assert
        mockMvc.perform(get("/api/productos/{id}", 99L))
            .andExpect(status().isNotFound());
    }

    @Test
    void crearProducto_conDatosInvalidos_devuelve400() throws Exception {
        String jsonInvalido = """
            { "nombre": "", "precio": -10 }
            """;

        mockMvc.perform(post("/api/productos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonInvalido))
            .andExpect(status().isBadRequest());
    }
}
```

### 1.4 Comunicación simultánea y disponibilidad (Actuator)

#### Comunicación simultánea y beans *singleton* sin estado (*stateless*)
* **Concurrencia en el servidor:** Los servidores embebidos (Tomcat) atienden cada petición HTTP en un hilo distinto de su *thread pool*.
* **Regla crítica de diseño:** Los `@RestController` y `@Service` son **singletons** compartidos por todos los hilos simultáneamente. **Nunca** guardes datos de un usuario o petición (como `private Usuario usuarioActual;`) en un atributo de instancia del `@Service` o `@RestController`, ya que provocarías condiciones de carrera y mezcla de datos entre usuarios.
* Para tareas pesadas o llamadas paralelas sin bloquear el hilo HTTP usamos `@EnableAsync`, `@Async` y `CompletableFuture`:

```java
@Configuration
@EnableAsync
public class AsyncConfig {}

@Service
public class NotificacionService {

    @Async
    public CompletableFuture<String> enviarCorreoAsync(String destinatario) {
        // Se ejecuta en un hilo secundario del TaskExecutor sin bloquear la petición HTTP
        return CompletableFuture.completedFuture("Enviado a " + destinatario);
    }
}
```

#### Disponibilidad y observabilidad con Spring Boot Actuator
Añadiendo `spring-boot-starter-actuator`, exponemos endpoints operativos para monitorizar si el servicio está vivo (*liveness*) y listo (*readiness*):

```yaml
# application.yml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: when_authorized # Oculta detalles internos de BD a usuarios anónimos
```

* `GET /actuator/health` → Devuelve `{"status":"UP"}` (muestra detalles de PostgreSQL/disco solo si el usuario está autorizado).
* `GET /actuator/metrics` → Métricas de memoria JVM, CPU y tiempos de respuesta HTTP.

---

## Tema 2 — Técnicas de Programación Segura (RA5)

> **RA5:** Proteger las aplicaciones y los datos definiendo y aplicando criterios de seguridad en el acceso, almacenamiento y transmisión de la información.

### 2.1 Principios de programación segura

1. **Nunca confiar en la entrada del cliente:** Validar siempre con Bean Validation (`@Valid`, `@NotBlank`, `@Email`, `@Size`). Si no hay manejador personalizado, Spring devuelve por defecto `400 Bad Request` ante fallos de `@Valid`.
2. **No filtrar información interna en los errores:** Nunca devolver *stack traces* de Java al cliente; usar un `@RestControllerAdvice` (`GlobalExceptionHandler`) que devuelva respuestas JSON limpias y homogéneas.

```java
public record ErrorResponse(int status, String mensaje, LocalDateTime timestamp, Map<String, String> errores) {}

@RestControllerAdvice
public class GlobalExceptionHandler {

    // 404 - Recurso no encontrado
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> manejarNoEncontrado(RecursoNoEncontradoException ex) {
        ErrorResponse error = new ErrorResponse(404, ex.getMessage(), LocalDateTime.now(), Map.of());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    // 400 - Errores de validación (@Valid)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarValidacion(MethodArgumentNotValidException ex) {
        Map<String, String> detalles = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            detalles.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        ErrorResponse error = new ErrorResponse(400, "Datos de entrada inválidos", LocalDateTime.now(), detalles);
        return ResponseEntity.badRequest().body(error);
    }

    // 500 - Error genérico controlado (oculta detalles internos)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarErrorGeneral(Exception ex) {
        ErrorResponse error = new ErrorResponse(500, "Error interno del servidor", LocalDateTime.now(), Map.of());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
```

### 2.2 Seguridad básica (HTTP Basic)

**HTTP Basic** envía en cada petición la cabecera `Authorization: Basic <base64(usuario:contraseña)>`.
* **Regla crítica:** Base64 **no cifra**, solo codifica (cualquiera que intercepte el paquete puede decodificarlo al instante). Por ello, HTTP Basic **solo es seguro sobre HTTPS (TLS)**.

```java
@Configuration
@EnableWebSecurity
public class BasicSecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf -> csrf.disable()) // APIs REST stateless no usan cookies de sesión
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health").permitAll()
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults())
            .build();
    }
}
```

### 2.3 Usuarios persistidos y BCrypt

* **Cifrar vs. Hashear:** Cifrar es reversible (con clave); **hashear es unidireccional e irreversible** (obligatorio para contraseñas).
* **Sal (*Salt*) + BCrypt:** Cada llamada a `encoder.encode(rawPassword)` genera una **sal aleatoria distinta**, produciendo hashes diferentes incluso para la misma contraseña, y aplica un factor de coste configurable contra fuerza bruta.
* **Prefijo `ROLE_` en `UserDetailsService`:** Al usar `User.builder().roles("ADMIN")`, Spring Security añade automáticamente el prefijo `ROLE_` generando la autoridad `ROLE_ADMIN`.
* **Registro seguro:** Nunca confíes en el rol enviado por el cliente en `/register`; asigna siempre `RolUsuario.USER` desde el servidor.

```java
// 1. Bean PasswordEncoder
@Bean
public PasswordEncoder passwordEncoder() {
    return PasswordEncoderFactories.createDelegatingPasswordEncoder(); // Usa {bcrypt} por defecto
}

// 2. Entidad y Repositorio
public enum RolUsuario { USER, ADMIN }

@Entity
@Table(name = "usuarios")
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RolUsuario rol;
    // Getters y setters...
}

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    boolean existsByEmail(String email);
}

// 3. Carga de usuario para Spring Security
@Service
public class BdUserDetailsService implements UserDetailsService {
    private final UsuarioRepository usuarioRepository;

    public BdUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario u = usuarioRepository.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("No existe: " + email));

        return User.builder()
            .username(u.getEmail())
            .password(u.getPasswordHash())
            .roles(u.getRol().name()) // Genera ROLE_USER o ROLE_ADMIN
            .build();
    }
}

// 4. Seed inicial seguro con ApplicationRunner (sin hardcodear contraseñas)
@Component
public class UsuariosSeed implements ApplicationRunner {
    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;

    @Value("${app.admin.email}") private String adminEmail;
    @Value("${app.admin.password}") private String adminPassword;

    public UsuariosSeed(UsuarioRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!repo.existsByEmail(adminEmail)) {
            Usuario admin = new Usuario();
            admin.setEmail(adminEmail);
            admin.setPasswordHash(encoder.encode(adminPassword));
            admin.setRol(RolUsuario.ADMIN);
            repo.save(admin);
        }
    }
}
```

### 2.4 Autenticación con JWT (JSON Web Tokens)

Con **JWT**, el usuario hace login una vez y recibe un **token firmado** que envía en cada petición en la cabecera `Authorization: Bearer <token>`.

Un JWT consta de 3 partes (`Header.Payload.Signature`):
1. **Header:** Algoritmo de firma (ej. `HS256`) y tipo (`JWT`).
2. **Payload (*Claims*):** Datos del usuario (`sub`: email, `roles`, `iat`: emisión, `exp`: expiración). *Nota: va en Base64, nunca incluir contraseñas ni secretos.*
3. **Signature:** Firma criptográfica generada con la clave secreta del servidor.

#### Puntos clave del filtro `JwtAuthenticationFilter` (`OncePerRequestFilter`)
* Comprobar siempre `SecurityContextHolder.getContext().getAuthentication() == null` antes de autenticar para no sobrescribir una autenticación ya establecida previamente en la petición.
* Si el token está caducado o la firma es inválida, no se rellena el `SecurityContextHolder` y la petición continúa sin autenticar (si la ruta requiere autenticación, Spring Security responderá con `401 Unauthorized`).

```java
@Service
public class JwtService {

    @Value("${app.jwt.secret}")
    private String secretKey;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretKey));
    }

    public String generarToken(UserDetails userDetails) {
        return Jwts.builder()
            .subject(userDetails.getUsername())
            .claim("roles", userDetails.getAuthorities())
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60)) // 1 hora
            .signWith(getSigningKey())
            .compact();
    }

    public String extraerUsername(String token) {
        return Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token)
            .getPayload()
            .getSubject();
    }
}

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }

        try {
            String token = authHeader.substring(7);
            String email = jwtService.extraerUsername(token);

            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(email);
                UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        } catch (JwtException ex) {
            // Token caducado o inválido: dejamos el contexto vacío (acabará en 401 en rutas protegidas)
            SecurityContextHolder.clearContext();
        }

        chain.doFilter(request, response);
    }
}
```

### 2.5 Roles y rutas protegidas (`401` vs `403` y orden de reglas)

* **El orden importa en `authorizeHttpRequests`:** Las reglas se evalúan **de arriba abajo** y gana la primera que coincida. Si pones `.anyRequest().authenticated()` antes de `.requestMatchers("/api/auth/**").permitAll()`, todas las peticiones (incluido `/login`) exigirán autenticación.
* **Diferencia entre `401` y `403`:**
  * Sin token o con token inválido → **`401 Unauthorized`**.
  * Con token válido de `ROLE_USER` intentando acceder a un método `@PreAuthorize("hasRole('ADMIN')")` o ruta `.hasRole("ADMIN")` → **`403 Forbidden`**.

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // Habilita @PreAuthorize en controladores/servicios
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // 1. Primero las rutas públicas específicas
                .requestMatchers("/api/auth/**", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/health").permitAll()
                // 2. Rutas públicas solo de lectura
                .requestMatchers(HttpMethod.GET, "/api/productos/**").permitAll()
                // 3. Rutas exclusivas de administradores
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // 4. SIEMPRE AL FINAL: cualquier otra ruta requiere estar autenticado
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }
}

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @DeleteMapping("/usuarios/{id}")
    @PreAuthorize("hasRole('ADMIN')") // Devuelve 403 Forbidden si el usuario solo tiene ROLE_USER
    public ResponseEntity<Void> borrarUsuario(@PathVariable Long id) {
        return ResponseEntity.noContent().build();
    }
}
```

---

## Chuleta Rápida de Anotaciones y Patrones

| Capa / Ámbito | Anotación / Clase | Propósito principal |
| :--- | :--- | :--- |
| **Web / REST** | `@RestController` / `ResponseEntity<T>` | Expone endpoints REST en JSON (`201` con `ResponseEntity.created(uri)`). |
| **OpenAPI** | `@Tag` / `@Operation` / `@ParameterObject` | Documenta endpoints y desglosa `Pageable`/filtros en Swagger UI. |
| **Validación** | `@Valid` / `@NotBlank` / `@Positive` | Valida DTOs de entrada (`400 Bad Request` si falla). |
| **Errores** | `@RestControllerAdvice` / `@ExceptionHandler` | Centraliza excepciones y devuelve errores JSON limpios sin *stack traces*. |
| **Tests Web** | `@WebMvcTest` / `MockMvc` / `@MockitoBean` | Prueba controladores de forma aislada simulando servicios y peticiones HTTP. |
| **Concurrencia** | Beans *stateless* + `@Async` / `CompletableFuture` | Evita estado mutable en *singletons* y ejecuta tareas en paralelo. |
| **Disponibilidad** | `Spring Boot Actuator` (`/actuator/health`) | Monitoriza salud y métricas (`show-details: when_authorized`). |
| **Seguridad** | `PasswordEncoder` (`BCrypt`) | Genera hashes distintos con sal propia (`encode`) y verifica (`matches`). |
| **Seguridad** | `UserDetailsService` | Carga usuario y añade prefijo `ROLE_` al usar `.roles(...)`. |
| **JWT & Rutas** | `OncePerRequestFilter` / `SecurityFilterChain` | Valida tokens `Bearer` y restringe rutas (`401` sin auth, `403` sin rol). |