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
import com.ramongodos.gamevault.catalogo.dto.EstudioResponseDTO;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController 
@RequestMapping("/api/v1/estudios")
@RequiredArgsConstructor 
public class EstudioController {


    private final EstudioService estudioService;


    @GetMapping("/{id}")
    public ResponseEntity<EstudioResponseDTO> getById(@PathVariable Long id){
        return ResponseEntity.ok(estudioService.findByID(id));
    }

    @GetMapping
    public ResponseEntity<List<EstudioResponseDTO>> findAll(){
        return ResponseEntity.ok(estudioService.findAll());
    }

    @PostMapping
    public ResponseEntity<EstudioResponseDTO> create(@Valid @RequestBody EstudioCreateDTO dto){
        return ResponseEntity.status(HttpStatus.CREATED).body(estudioService.create(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EstudioResponseDTO> update(@PathVariable Long id, @Valid @RequestBody EstudioCreateDTO dto){
        return ResponseEntity.ok(estudioService.update(id,dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete (@PathVariable Long id){
        estudioService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
