package com.ramongodos.gamevault.catalogo;

import org.springframework.data.jpa.domain.Specification;
import java.math.BigDecimal;

public final class VideojuegoSpecifications {

    private VideojuegoSpecifications(){}

    public static Specification<Videojuego> tituloContiene(String titulo){
        if(titulo == null || titulo.isBlank()){
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) ->
            criteriaBuilder.like(
                criteriaBuilder.lower(root.get("titulo")),
                "%" + titulo.toLowerCase()+ "%"
            );
    }

    public static Specification<Videojuego> precioMayorOIgualA(BigDecimal precioMin){
        if(precioMin == null || precioMin.compareTo(BigDecimal.ZERO) == 0){
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) ->
            criteriaBuilder.greaterThanOrEqualTo(root.get("precio"), precioMin);

    }

    public static Specification<Videojuego> precioMenorOIgualA(BigDecimal precioMax){
        if(precioMax == null){
            return Specification.unrestricted();
        }
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.lessThanOrEqualTo(root.get("precio"), precioMax);
    }

   public static Specification<Videojuego> perteneceAlEstudio(Long estudioId){
        if (estudioId == null || estudioId == 0){
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) ->
            criteriaBuilder.equal(root
                .get("estudio")
                .get("id"),estudioId);

    }
 
    

    
}
