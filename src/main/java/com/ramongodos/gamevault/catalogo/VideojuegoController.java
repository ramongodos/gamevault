package com.ramongodos.gamevault.catalogo;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.ramongodos.gamevault.catalogo.dto.VideojuegoCreateDTO;
import com.ramongodos.gamevault.catalogo.dto.VideojuegoFiltroDTO;
import com.ramongodos.gamevault.catalogo.dto.VideojuegoResponseDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;




@RestController 
@RequestMapping("/api/v1/videojuegos")
@RequiredArgsConstructor 
public class VideojuegoController {
    private final VideojuegoService videojuegoService;


    @Operation (summary = "Obtener un videojuego por su id")
    @ApiResponses ( {
        @ApiResponse (responseCode = "200", description = "Videojuego encontrado"),
        @ApiResponse (responseCode = "404", description = "No existe ningún videojuego con ese id")
    })
    @GetMapping("/{id}")
    public ResponseEntity<VideojuegoResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(videojuegoService.findById(id));
    }


    @Operation (summary = "Listar todos los videojuegos con filtros opcionales y paginación")
    @ApiResponses ({
        @ApiResponse (responseCode = "200", description = "Lista de videojuegos que cumplen los filtros indicados (puede estar vacía")
    })
    @GetMapping
    public ResponseEntity<Page<VideojuegoResponseDTO>> getAll
            (@ParameterObject @ModelAttribute VideojuegoFiltroDTO filtro,
             @ParameterObject @PageableDefault(size = 5) Pageable pageable) {

        return ResponseEntity.ok(videojuegoService.findAllPaginated(filtro, pageable));
    }
    
/*  @GetMapping
    public ResponseEntity<List<VideojuegoResponseDTO>> getAll(){

        return ResponseEntity.ok(videojuegoService.findAll());
    }
*/
    @Operation (summary = "Crear un videojuego nuevo")
    @ApiResponses ({
        @ApiResponse (responseCode = "201", description = "Videojuego creado correctamente"),
        @ApiResponse (responseCode =  "400", description = "El cuerpo de la petición no supera las validaciones"),
        @ApiResponse (responseCode = "404", description = "El estudio indicado no existe")
    })    
    @PostMapping
    public ResponseEntity<VideojuegoResponseDTO> create(@Valid @RequestBody VideojuegoCreateDTO dto){
        
        return ResponseEntity.status(HttpStatus.CREATED).body(videojuegoService.create(dto));

    }


    @Operation (summary = "Actualizar un videojuego existente")
    @ApiResponses ({
        @ApiResponse (responseCode = "200", description = "Videojuego actualizado correctamente"),
        @ApiResponse (responseCode = "400", description = "El cuerpo de la petición no supera las validaciones"),
        @ApiResponse (responseCode = "404", description = "No existe ningún videojuego con ese id, o el estudio no existe")
    })
    @PutMapping("/{id}")
    public ResponseEntity<VideojuegoResponseDTO> update(@PathVariable Long id, @Valid @RequestBody VideojuegoCreateDTO dto){
        return ResponseEntity.ok(videojuegoService.update(id,dto));
    }

    @Operation (summary = "Borrar un videojuego")
    @ApiResponses ({
        @ApiResponse (responseCode = "204", description = "Videojuego borrado correctamente"),
        @ApiResponse (responseCode = "404", description = "No existe ningún videojeugo con ese id")
    })

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        videojuegoService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Listar los 5 videojuegos más recientes")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente")
        })
    @GetMapping("/top")
    public ResponseEntity<List<VideojuegoResponseDTO>> getTopNovedades() {
        return ResponseEntity.ok(videojuegoService.getTopNovedades());
    }

    


    
    

}
