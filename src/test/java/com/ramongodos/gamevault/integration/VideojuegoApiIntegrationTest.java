package com.ramongodos.gamevault.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;




// Al crear la clase integration esto va automaticamente para que funcione
//Acuerdate que esto va dentro de /test, luego para el active profile "test" 
// se declara en resources que va en src/test/{aqui}

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
public class VideojuegoApiIntegrationTest {

  //el service conection conecta el PostgreSQLContainer con la aplicación test sin tener que tocar nada,
  // ya lo hace todo sping
    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    private MockMvc mockMvc;

    private String loginComoAdmin() throws Exception {
        String respuesta = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "admin",
                                  "password": "admintest123"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(respuesta, "$.accessToken");
    }

    private Long crearEstudio(String adminToken, String nombre) throws Exception {
        String respuesta = mockMvc.perform(post("/api/v1/estudios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "%s",
                                  "pais": "Australia"
                                }
                                """.formatted(nombre)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return Long.parseLong(JsonPath.read(respuesta, "$.id").toString());
    }

    private Long crearVideojuego(String adminToken, Long estudioId) throws Exception {
        String respuesta = mockMvc.perform(post("/api/v1/videojuegos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "titulo": "Hades prueba Steam",
                              "precio": 24.99,
                              "fechaLanzamiento": "2020-09-17",
                              "estudioId": %d,
                              "detallesPlataforma": {"steam": {"idApp": 123}}
                            }
                            """.formatted(estudioId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return Long.parseLong(JsonPath.read(respuesta, "$.id").toString());
    }

    // los tests van aquí

    @Test 
    void filtrarPorPlataforma_DebeDevolverElvideojuego_CuandoLaTiene() throws Exception{
      String adminToken = loginComoAdmin();
      Long estudioId = crearEstudio(adminToken, "Estudio filtro Steam");

      mockMvc.perform(post("/api/v1/videojuegos")
      .header("Authorization", "Bearer " + adminToken)
      .contentType(MediaType.APPLICATION_JSON)
      .content("""
                            {
                              "titulo": "Hades prueba Steam",
                              "precio": 24.99,
                              "fechaLanzamiento": "2020-09-17",
                              "estudioId": %d,
                              "detallesPlataforma": {"steam": {"idApp": 123}}
                            }
                            """.formatted(estudioId)))
                            .andExpect(status().isCreated());

      mockMvc.perform(get("/api/v1/videojuegos")
                    .param("plataforma", "steam")
                    .param("titulo", "Hades prueba steam"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].titulo").value("Hades prueba Steam"))
                .andExpect(jsonPath("$.content[0].detallesPlataforma.steam.idApp").value(123));

    }

    @Test
    void filtrarPorPlataforma_NoDebeDevolverElVideojuego_CuandoNoLaTiene() throws Exception {
       
        String adminToken = loginComoAdmin();
        Long estudioId = crearEstudio(adminToken, "Estudio filtro Xbox");

        mockMvc.perform(post("/api/v1/videojuegos")
                    .header("Authorization", "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                              "titulo": "Hades prueba Xbox",
                              "precio": 24.99,
                              "fechaLanzamiento": "2020-09-17",
                              "estudioId": %d,
                              "detallesPlataforma": {"steam": {"idApp": 123}}
                            }
                            """.formatted(estudioId)))
                            .andExpect(status().isCreated());


        mockMvc.perform(get("/api/v1/videojuegos")
                    .param("plataforma", "xbox")
                    .param("titulo", "Hades prueba Xbox"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void crearVideojuego_DebeDevolver404_CuandoElEstudioNoExiste() throws Exception {
        String adminToken = loginComoAdmin();

        mockMvc.perform(post("/api/v1/videojuegos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "Juego fantasma",
                                  "precio": 9.99,
                                  "fechaLanzamiento": "2024-01-01",
                                  "estudioId": 999999,
                                  "detallesPlataforma": {"steam": {"idApp": 1}}
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void actualizarVideojuego_DebeDevolver400_CuandoElPrecioEsNegativo() throws Exception {
        String adminToken = loginComoAdmin();
        Long estudioId = crearEstudio(adminToken, "Estudio filtro Ramon");
        // tu turno: crea un estudio con un nombre propio del test y después un videojuego válido.
        //           Sigue el patrón del Paso 2 y guarda el id del videojuego para el PUT.
        Long videojuegoId = crearVideojuego(adminToken, estudioId);
    

        mockMvc.perform(put("/api/v1/videojuegos/" + /* el id que acabas de crear */ videojuegoId.toString())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                 {
                                  "titulo": "Juego fantasma",
                                  "precio": -9.99,
                                  "fechaLanzamiento": "2024-01-01",
                                  "estudioId": %d,
                                  "detallesPlataforma": {"steam": {"idApp": 1}}
                                }
                                """.formatted(estudioId)))
                                //el estado esperado es BadRequest
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.status").value(400));
                // tu turno: ¿qué código de estado esperas? ¿qué comprueba jsonPath del cuerpo del error?
                
    }

    @Test
    void actualizarVideojuego_DebeDevolver404_CuandoElVideojuegoNoExiste() throws Exception {
        // tu turno: mismo patrón del Paso 4, pero sobre PUT y con un id de videojuego
        //           (no de estudio) que no existe
      String adminToken = loginComoAdmin();
      Long estudioId = crearEstudio(adminToken, "Estudio filtro Ramon");
  

      mockMvc.perform(put("/api/v1/videojuegos/99999")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                 {
                                  "titulo": "Juego fantasma",
                                  "precio": 9.99,
                                  "fechaLanzamiento": "2024-01-01",
                                  "estudioId": %d,
                                  "detallesPlataforma": {"steam": {"idApp": 1}}
                                }
                                """.formatted(estudioId)))
                               
                        .andExpect(status().isNotFound())
                        .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void actualizarVideojuego_DebeDevolver403_CuandoElUsuarioNoEsAdmin() throws Exception {
        // tu turno: tu base de datos de test solo tiene sembrado el admin (el ApplicationRunner) —
        //           no hay ningún usuario sin rol ADMIN todavía. Regístralo tú primero con un
        //           POST a /api/v1/auth/register (es permitAll(), no necesita token), y luego
        //           haz login con esas mismas credenciales para conseguir un token sin ADMIN.
        //           Compáralo con el test de 403 que ya has visto en la teoría de este apartado
        //           ("Comprobar también los casos de error")
      mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "user",
                                  "password": "user123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
      
      String loginRespuesta = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "user",
                                  "password": "user123"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

      String userToken = JsonPath.read(loginRespuesta, "$.accessToken");
      
      String adminToken = loginComoAdmin();
      Long estudioId = crearEstudio(adminToken, "Estudio filtro Ramon");
      Long videojuegoId = crearVideojuego(adminToken, estudioId);

      mockMvc.perform(put("/api/v1/videojuegos/" + videojuegoId.toString())
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                 {
                                  "titulo": "Juego fantasma",
                                  "precio": 10.99,
                                  "fechaLanzamiento": "2024-01-01",
                                  "estudioId": %d,
                                  "detallesPlataforma": {"steam": {"idApp": 1}}
                                }
                                """.formatted(estudioId)))
                        
                        .andExpect(status().isForbidden());
                        // .andExpect(jsonPath("$.status").value(403))
                        // no lo pongo porque no tengo el handler hecho aún
    }






}
