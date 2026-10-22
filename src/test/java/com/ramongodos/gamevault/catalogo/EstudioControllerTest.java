package com.ramongodos.gamevault.catalogo;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import com.ramongodos.gamevault.catalogo.dto.EstudioCreateDTO;
import com.ramongodos.gamevault.catalogo.dto.EstudioResponseDTO;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

@WebMvcTest(EstudioController.class)
@AutoConfigureMockMvc(addFilters = false)
class EstudioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EstudioService estudioService;

    private EstudioResponseDTO responseDTO;
    private String jsonBodyValido;


    @BeforeEach 
    void setUp(){

        responseDTO = new EstudioResponseDTO(
            110L,
            "FromSoftware",
            "Japon"
        );

        jsonBodyValido = """
        {
            "id" : "110L",
            "nombre" : "FromSoftware",
            "pais" : "Japon"
        }
            """;

    }

    @Test 
    void getAll_DebeDevolverListaDeEstudios() throws Exception {
        when(estudioService.findAll()).thenReturn(List.of(responseDTO));

        mockMvc.perform(get("/api/v1/estudios"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].nombre")
            .value("FromSoftware"));
    }

    @Test
    void getById_DebeDevolver404_CuandoNoExiste() throws Exception {
        when(estudioService.findById(110L))
            .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Videojuego no encontrado"));
            
        mockMvc.perform(get("/api/v1/estudios/110"))
            .andExpect(status().isNotFound());
    }

     @Test 
    void post_DebeDevolver201_CuandoExito() throws Exception{
                
        when (estudioService.create(any(EstudioCreateDTO.class)))
            .thenReturn(responseDTO);

        mockMvc.perform(post("/api/v1/estudios")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBodyValido))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nombre").value("FromSoftware"));
    }

    @Test
    void put_debeDevolver200_cuandoExito() throws Exception{
    
        when(estudioService.update(anyLong(), any(EstudioCreateDTO.class)))
        .thenReturn(responseDTO);

        mockMvc.perform(put("/api/v1/estudios/{id}", 104L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonBodyValido))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nombre").value("From Software"));
    }

    @Test 
    void delete_debeDevolver204_cuandoExito() throws Exception{

        when(estudioService.findById(anyLong()))
        .thenReturn(responseDTO);

        mockMvc.perform(delete("/api/v1/estudios/{id}", 104L))
        .andExpect(status().isNoContent());

    }

}
