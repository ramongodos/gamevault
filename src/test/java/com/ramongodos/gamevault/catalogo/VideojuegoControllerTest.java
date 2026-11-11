package com.ramongodos.gamevault.catalogo;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import com.ramongodos.gamevault.catalogo.dto.VideojuegoCreateDTO;
import com.ramongodos.gamevault.catalogo.dto.VideojuegoResponseDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

@WebMvcTest(VideojuegoController.class)
@AutoConfigureMockMvc(addFilters = false)
class VideojuegoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VideojuegoService videojuegoService;

    private VideojuegoResponseDTO responseDTO;
    private String jsonBodyValido;

    @BeforeEach
    void setUp(){
        responseDTO = new VideojuegoResponseDTO(
                104L, 
                "Elden Ring",
                new BigDecimal("59.99"),
                LocalDate.of(2020,10,8),
                "FromSoftware",
                Map.of()
            );
        
        jsonBodyValido = """
            {
        "titulo": "Elden Ring",
            "precio": 59.99,
            "fechaLanzamiento": "2020-10-08",
            "estudioId": 101
            }
        """;
    }

    @Test
    void getAll_DebeDevolverListaDeVideojuegos() throws Exception {
        var dto = new VideojuegoResponseDTO(1L, "Hades",
         new BigDecimal("24.99"), LocalDate.of(2020, 9, 17), 
         "Supergiant Games", Map.of());
         Page<VideojuegoResponseDTO> pagina = new PageImpl<>(List.of(dto));
        when(videojuegoService.findAllPaginated(any(), any())).thenReturn(pagina);

        mockMvc.perform(get("/api/v1/videojuegos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].titulo").value("Hades"));
    }

    @Test
    void getById_DebeDevolver404_CuandoNoExiste() throws Exception{
        when(videojuegoService.findById(999L))
            .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Videojuego no encontrado "));

        mockMvc.perform(get("/api/v1/videojuegos/999"))
            .andExpect(status().isNotFound());
    }

    @Test 
    void post_DebeDevolver201_CuandoExito() throws Exception{
                
        when (videojuegoService.create(any(VideojuegoCreateDTO.class)))
            .thenReturn(responseDTO);

        mockMvc.perform(post("/api/v1/videojuegos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBodyValido))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.titulo").value("Elden Ring"));
    }

    @Test
    void put_debeDevolver200_cuandoExito() throws Exception{
    
        when(videojuegoService.update(anyLong(), any(VideojuegoCreateDTO.class)))
        .thenReturn(responseDTO);

        mockMvc.perform(put("/api/v1/videojuegos/{id}", 104L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonBodyValido))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.titulo").value("Elden Ring"));
    }

    @Test 
    void delete_debeDevolver204_cuandoExito() throws Exception{

        when(videojuegoService.findById(anyLong()))
        .thenReturn(responseDTO);

        mockMvc.perform(delete("/api/v1/videojuegos/{id}", 104L))
        .andExpect(status().isNoContent());

    }

}
