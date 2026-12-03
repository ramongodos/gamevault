/*Ejercicio A — DTO + POST (201 Created)

Crea el record CrearLibroRequest(String titulo, String isbn, 
int copiasDisponibles) con validación 
(@NotBlank en título/ISBN y @PositiveOrZero en copias) 
y un método @PostMapping en LibroController que devuelva 
201 Created con LibroResponse. */

@RestController 
    @RequestMapping("/api/v1/libros")
    @RequiredArgsConstructor 
public class LibroController {
    private final LibroService libroService;

    @Operation (summary = "Crear un videojuego nuevo")
    @ApiResponses ({
        @ApiResponse (responseCode = "201", description = "Libro creado correctamente"),
        @ApiResponse (responseCode =  "400", description = "El cuerpo de la petición no supera las validaciones"),
})
    @PostMapping
    public ResponseEntity<LibroResponseDTO> create(@Valid @RequestBody LibroCreacionDTO dto){
        
        return ResponseEntity.status(HttpStatus.CREATED).body(libroService.create(dto));

    }
}

/*Ejercicio B — JPQL en repositorio

En PrestamoRepository extends JpaRepository<Prestamo, Long>, 
escribe una consulta @Query JPQL que devuelva los préstamos activos 
(devuelto = false) de un usuarioId ordenados por fechaPrestamo descendente
. */
 @Query("""
        SELECT p FROM Prestamo p
        WHERE p.devuelto = false AND p.usuarioId = :usuarioId
        ORDER BY p.fechaPrestamo DESC
        """)
List<Prestamo> buscarPrestamosActivos(@Param("usuarioId") Long usuarioId);

/*Ejercicio C — Test con MockMvc (404)

Escribe un test con @WebMvcTest(LibroController.class)
 y @MockitoBean para comprobar que GET /api/v1/libros/99 
 devuelve 404 Not Found cuando libroService.findById(99L)
  lanza ResponseStatusException(HttpStatus.NOT_FOUND, "No encontrado"). */

@WebMvcTest(LibroController.class)
@AutoConfigureMockMvc(addFilters = false)
class LibroControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LibroService libroService;
     @Test
    void getById_DebeDevolver404_CuandoNoExiste() throws Exception {
        when(libroService.findById(99L))
            .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado"));
            
        mockMvc.perform(get("/api/v1/libros/99"))
            .andExpect(status().isNotFound());
    }
}


 @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AuthenticationEntryPoint authenticationEntryPoint,
        //AccessDeniedHandler accessDeniedHandler
    ) throws Exception {
        return http
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                    //Registrarse o autenticarse
                    .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/auth/me").authenticated()

                    //Eliminado
                    .requestMatchers(HttpMethod.DELETE, "/api/v1/libros/**").hasRole("ADMIN")

                    //Lectura
                    .requestMatchers(HttpMethod.GET, "/api/v1/libros/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/estudios/**").permitAll()

                    //errores y documentacion 
                    .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                    .requestMatchers("/error").permitAll()
                    .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/documentacion").permitAll()

                    .anyRequest().denyAll()
            )
            //excepciones de seguridad
            /* .exceptionHandling(exceptions -> exceptions
                    .authenticationEntryPoint(authenticationEntryPoint)
                    .accessDeniedHandler(accessDeniedHandler)
            )
             */
            .csrf(AbstractHttpConfigurer::disable)
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
            .httpBasic(AbstractHttpConfigurer::disable)
            .build();
    }

@DeleteMapping("/{id}")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<Void> delete(@PathVariable Long id){
    prestamoService.delete(id);
    return ResponseEntity.noContent().build();
}

/*
*
* Ejercicio 1 — SecurityFilterChain con BCrypt (HTTP Basic)

Completa un @Bean SecurityFilterChain sin JWT y con SessionCreationPolicy.STATELESS donde:

    POST /api/v1/usuarios/registro sea permitAll().

    DELETE /api/v1/libros/** exija rol ADMIN.

    Cualquier otra ruta requiera autenticación, usando httpBasic(...) y csrf deshabilitado.*/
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
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}


/*
Ejercicio 2 — Endpoint GET con @RequestParam + paginación

En LibroController, escribe un método @GetMapping que acepte
@RequestParam(required = false) String autor, @RequestParam(defaultValue = "true")
boolean soloDisponibles y Pageable pageable, delegue
en libroService.buscar(autor, soloDisponibles, pageable)
y devuelva 200 OK con Page<LibroResponseDTO>.

*/


@Operation(summary = "Listar todos los libros con filtros opcionales y paginación")
@ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista de libros que cumplen los filtros indicados (puede estar vacía")
})
@GetMapping
public ResponseEntity<Page<LibroResponseDTO>> getAll
        (@ParameterObject @ModelAttribute LibroFiltroDTO filtro,
         @ParameterObject @PageableDefault(size = 5) Pageable pageable) {

    return ResponseEntity.ok(libroService.findAllPaginated(filtro, pageable));
}

/*
* Ejercicio 3 — Consulta JPQL con JOIN FETCH

En PrestamoRepository extends JpaRepository<Prestamo, Long>,
*  escribe una consulta @Query JPQL que devuelva los préstamos (Prestamo)
*  de un usuarioId cargando también el libro asociado (p.libro) en la misma consulta
*  para evitar el problema N+1.
* */


/*

Si pusieras JOIN Libro sin pasar por el atributo de Prestamo, JPQL no sabría a través de qué relación/campo de Prestamo conectar con Libro (podría haber dos relaciones a Libro, como libroPrincipal y libroSuplementario, o ninguna).
Regla rápida

    SQL → une tablas (JOIN libro l ON p.libro_id = l.id).

    JPQL → navega por atributos de entidad (JOIN p.libro l o JOIN FETCH p.libro).
 */
@Query("""
        SELECT p FROM Prestamo p
        JOIN FETCH p.libro
        WHERE p.usuarioId = :usuarioId
    
        """)
List<Prestamo> buscarPorUsuarioId(@Param("usuarioId") Long usuarioId);



