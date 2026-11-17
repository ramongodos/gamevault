package com.ramongodos.gamevault.catalogo;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ramongodos.gamevault.catalogo.dto.VideojuegoCreateDTO;
import com.ramongodos.gamevault.catalogo.dto.VideojuegoFiltroDTO;
import com.ramongodos.gamevault.catalogo.dto.VideojuegoResponseDTO;


@Service 
@RequiredArgsConstructor 
public class VideojuegoService {
    private final VideojuegoRepository videojuegoRepository;
    private final EstudioRepository estudioRepository;

    @Transactional(readOnly = true)
    public VideojuegoResponseDTO findById(Long id){
        
        return videojuegoRepository.findById(id)
        .map(this::mapToDTO)
        .orElseThrow(() -> new ResponseStatusException
            (HttpStatus.NOT_FOUND,"Videojuego no encontrado"));
    }

    private VideojuegoResponseDTO mapToDTO(Videojuego v){
        return new VideojuegoResponseDTO
        (v.getId(), v.getTitulo(), v.getPrecio(), 
        v.getFechaLanzamiento(),v.getEstudio().getNombre(),v.getDetallesPlataforma());
    }
/* 
    @Transactional(readOnly = true)
    public List<VideojuegoResponseDTO> findAll(){

        return videojuegoRepository.findAll()
        .stream()
        .map(this::mapToDTO)
        .toList();       
    }
*/
    @Transactional
    public VideojuegoResponseDTO create(VideojuegoCreateDTO dto){
       Estudio estudio = estudioRepository.findById(dto.estudioId())
       .orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estudio no encontrado con ID: " + dto.estudioId()));
        
        Videojuego v = new Videojuego();
        v.setTitulo(dto.titulo()) ;
        v.setPrecio(dto.precio()) ;
        v.setFechaLanzamiento(dto.fechaLanzamiento()) ;
        v.setEstudio(estudio);
        v.setDetallesPlataforma(dto.detallesPlataforma());

        Videojuego videojuegoGuardado = videojuegoRepository.save(v);

        return mapToDTO(videojuegoGuardado);

    }

    @Transactional 
    public VideojuegoResponseDTO update (Long id, VideojuegoCreateDTO dto){

        Videojuego juegoViejo = videojuegoRepository.findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"No se ha encontrado el ID " + id + " en la base de datos"));

        Estudio estudio = estudioRepository.findById(dto.estudioId())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se ha encontrado el estudio con ID: " + dto.estudioId()));

        juegoViejo.setPrecio(dto.precio());
        juegoViejo.setTitulo(dto.titulo());
        juegoViejo.setFechaLanzamiento(dto.fechaLanzamiento());
        juegoViejo.setEstudio(estudio);
        juegoViejo.setDetallesPlataforma(dto.detallesPlataforma());

        return mapToDTO(videojuegoRepository.save(juegoViejo));

    }

    @Transactional 
    public void delete(Long id){

        Videojuego videojuego = videojuegoRepository.findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El videojuego con id " + id + " no ha sido encontrado"));

        
        videojuegoRepository.delete(videojuego);

    }

    @Transactional(readOnly = true)
    public List<VideojuegoResponseDTO> getTopNovedades() {
        
        return videojuegoRepository.findTop5ByOrderByFechaLanzamientoDesc()
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<VideojuegoResponseDTO> findAllPaginated(VideojuegoFiltroDTO filtro,Pageable pageable){
            
            Specification<Videojuego> spec = Specification
                .where(VideojuegoSpecifications.tituloContiene(filtro.titulo()))
                .and(VideojuegoSpecifications.precioMayorOIgualA(filtro.precioMin()))
                .and(VideojuegoSpecifications.precioMenorOIgualA(filtro.precioMax()))
                .and(VideojuegoSpecifications.perteneceAlEstudio(filtro.estudioId()))
                .and(VideojuegoSpecifications.disponibleEnPlataforma(filtro.plataforma()))
                .and(VideojuegoSpecifications.conIdAppSwitch(filtro.idAppSwitch()));

            return videojuegoRepository
                .findAll(spec, pageable)
                .map(this::mapToDTO);
        }

        @Transactional(readOnly = true)
        public List<VideojuegoResponseDTO> buscarPorEstudio(String nombreEstudio){
            return videojuegoRepository.buscarPorNombreDeEstudio(nombreEstudio).stream()
            .map(this::mapToDTO)
            .toList();
        }

        @Transactional 
        public int aplicarDescuento(Long estudioId){
            return videojuegoRepository.aplicarDescuento(estudioId);
        }

        @Transactional(readOnly = true) 
        public List<VideojuegoResponseDTO> buscarPorPlataformaNativo(String plataforma){
            return videojuegoRepository.buscarPorPlataformaNativo(plataforma).stream()
                .map(this::mapToDTO)
                .toList();
        }

        @Transactional (readOnly = true)
        public List<VideojuegoResponseDTO> buscarPorIdAppSwitchNativo(String idApp) {
            return videojuegoRepository.buscarPorIdAppSwitchNativo(idApp).stream()
            .map(this::mapToDTO)
            .toList();
        }

}
