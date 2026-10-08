package com.ramongodos.gamevault.catalogo;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.GetMapping;

import com.ramongodos.gamevault.catalogo.dto.VideojuegoCreateDTO;
import com.ramongodos.gamevault.catalogo.dto.VideojuegoResponseDTO;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;



@RestController 
@RequestMapping("/api/v1/videojuegos")
@RequiredArgsConstructor 
public class VideojuegoController {
    private final VideojuegoService videojuegoService;

    @GetMapping("/{id}")
    public ResponseEntity<VideojuegoResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(videojuegoService.findById(id));
    }

    @GetMapping
    public ResponseEntity<List<VideojuegoResponseDTO>> getAll(){

        return ResponseEntity.ok(videojuegoService.findAll());
    }
    
    @PostMapping
    public ResponseEntity<VideojuegoResponseDTO> create(@Valid @RequestBody VideojuegoCreateDTO dto){
        
        return ResponseEntity.status(HttpStatus.CREATED).body(videojuegoService.create(dto));

    }

    @PutMapping("/{id}")
    public ResponseEntity<VideojuegoResponseDTO> update(@PathVariable Long id, @Valid @RequestBody VideojuegoCreateDTO dto){
        return ResponseEntity.ok(videojuegoService.update(id,dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        videojuegoService.delete(id);
        return ResponseEntity.noContent().build();
    }

    
    

}
