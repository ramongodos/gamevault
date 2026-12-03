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