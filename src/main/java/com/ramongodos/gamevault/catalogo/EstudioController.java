package com.ramongodos.gamevault.catalogo;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ramongodos.gamevault.catalogo.dto.EstudioCreateDTO;
import com.ramongodos.gamevault.catalogo.dto.EstudioRankingConPosicionDTO;
import com.ramongodos.gamevault.catalogo.dto.EstudioRankingDTO;
import com.ramongodos.gamevault.catalogo.dto.EstudioResponseDTO;

import io.micrometer.core.ipc.http.HttpSender.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestParam;


@RestController 
@RequestMapping("/api/v1/estudios")
@RequiredArgsConstructor 
public class EstudioController {


    private final EstudioService estudioService;

    @Operation (summary = "Obtener un estudio por su id")
    @ApiResponses ({
        @ApiResponse (responseCode = "200", description =  "Estudio encontrado"),
        @ApiResponse (responseCode = "404", description = "Estudio no encontrado")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EstudioResponseDTO> getById(@PathVariable Long id){
        return ResponseEntity.ok(estudioService.findById(id));
    }

    @Operation (summary = "Listar todos los estudios")
    @ApiResponses ({
        @ApiResponse (responseCode = "200", description = "Lista de estudios (puede estar vacía)")
    })
    @GetMapping
    public ResponseEntity<List<EstudioResponseDTO>> findAll(){
        return ResponseEntity.ok(estudioService.findAll());
    }

    @Operation (summary = "Introducir un nuevo estudio")
    @ApiResponses ({
        @ApiResponse (responseCode = "201", description= "Estudio creado correctamente"),
        @ApiResponse (responseCode = "400", description = "El cuerpo del estudio no es válido"),
    })
    @PostMapping
    public ResponseEntity<EstudioResponseDTO> create(@Valid @RequestBody EstudioCreateDTO dto){
        return ResponseEntity.status(HttpStatus.CREATED).body(estudioService.create(dto));
    }

    @Operation (summary = "Actualizar los datos de un estudio")
    @ApiResponses ({
        @ApiResponse (responseCode = "200", description = "Estudio actualizado correctamente"),
        @ApiResponse (responseCode ="400", description = "El cuerpo del estudio no cumple las validaciones")
    })
    @PutMapping("/{id}")
    public ResponseEntity<EstudioResponseDTO> update(@PathVariable Long id, @Valid @RequestBody EstudioCreateDTO dto){
        return ResponseEntity.ok(estudioService.update(id,dto));
    }


    @Operation(summary = "Eliminar un estudio (se borrarán todos los juegos asociados al mismo")
    @ApiResponses ({
        @ApiResponse (responseCode = "204", description = "Estudio borrado correctamente"),
        @ApiResponse (responseCode = "404", description =  "Estudio no encontrado")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete (@PathVariable Long id){
        estudioService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Ranking de estudios por número de videojuegos publicados")
    @ApiResponses ({
        @ApiResponse (responseCode = "200", description = "Ranking completo, ordenado de más a menos videojuegos" )
    })
    @GetMapping("/ranking")
    public ResponseEntity<List<EstudioRankingDTO>> getRanking() {
        return ResponseEntity.ok(estudioService.obtenerRanking());
    }

    @Operation(summary = "Ranking de estudios por número de videojuegos publicados y su posición")
    @ApiResponses ({
        @ApiResponse (responseCode = "200", description = "Ranking completo, ordenado de más a menos videojuegos, con la posición que ocupa incluida" )
    })
    @GetMapping("/rankingNumerado")
    public ResponseEntity<List<EstudioRankingConPosicionDTO>> getRankingConPosicion(){
        return ResponseEntity.ok(estudioService.obtenerRankingConPosicion());
    }
    
}
