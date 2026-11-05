package com.ramongodos.gamevault.catalogo;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.ramongodos.gamevault.catalogo.dto.EstudioCreateDTO;
import com.ramongodos.gamevault.catalogo.dto.EstudioRankingConPosicionDTO;
import com.ramongodos.gamevault.catalogo.dto.EstudioRankingDTO;
import com.ramongodos.gamevault.catalogo.dto.EstudioResponseDTO;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class EstudioService {

    private final EstudioRepository estudioRepository;

    @Transactional(readOnly = true)
    public EstudioResponseDTO findById(Long id){
       return estudioRepository.findById(id)
       .map(this::mapToDTO)
       .orElseThrow(() -> new ResponseStatusException
       (HttpStatus.NOT_FOUND, "Estudio con id " + id +" no encontrado"));
        
    }

    private EstudioResponseDTO mapToDTO (Estudio e){
        return new EstudioResponseDTO
        (e.getId(),e.getNombre(), e.getPais());

    }

    @Transactional(readOnly = true)
    public List<EstudioResponseDTO> findAll(){
        return estudioRepository.findAll()
        .stream()
        .map(this::mapToDTO)
        .toList();
    }

    @Transactional
    public EstudioResponseDTO create(EstudioCreateDTO estudio){
        Estudio estudioNuevo = new Estudio();
        
        estudioNuevo.setNombre(estudio.nombre());
        estudioNuevo.setPais(estudio.pais());

        return mapToDTO(estudioRepository.save(estudioNuevo));
        
    }

    @Transactional 
    public EstudioResponseDTO update(Long id, EstudioCreateDTO dto){

        Estudio estudioViejo = estudioRepository.findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El estudio con id " + id + "no existe."));

        estudioViejo.setNombre(dto.nombre());
        estudioViejo.setPais(dto.pais());

        return mapToDTO(estudioRepository.save(estudioViejo));

    }

    @Transactional 
    public void delete(Long id){
        Estudio estudio = estudioRepository.findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El estudio con id: " + id + " no existe."));

        estudioRepository.delete(estudio);

    }

    @Transactional(readOnly = true)
    public List<EstudioRankingDTO> obtenerRanking(){
        return estudioRepository.rankingPorNumeroDeVideojuegos()
            .stream()
            .map( e -> new EstudioRankingDTO(e.getNombre(), e.getVideojuegos().size()))
            .toList();
    }

    @Transactional (readOnly = true)
    public List<EstudioRankingConPosicionDTO> obtenerRankingConPosicion(){
        return estudioRepository.rankingConPosicion().stream()
            .map (fila -> new EstudioRankingConPosicionDTO(
                fila[0].toString(), ((Number) fila[1]).intValue(), ((Number) fila[2]).intValue()))
            .toList();
    }


}
