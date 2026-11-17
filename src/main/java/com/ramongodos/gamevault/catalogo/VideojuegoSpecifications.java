package com.ramongodos.gamevault.catalogo;

import org.springframework.beans.factory.BeanRegistry.Spec;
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


//Esto realiza la misma comprobacion que el operador ? pero en Posgres no se puede garantizar que usará el indice igual 
//jsonb_exists() para invocar funciones SQL -> en Root.get("detallesPlataforma") actuamos y le aplicamos el literal
// el is true lo engloba como un where
//Después le añadimos el Filtro al DTO y lo combinamos (VideojuegofiltroDTO) le añadiremos el campo plataforma

    public static Specification<Videojuego> disponibleEnPlataforma(String plataforma){
        if (plataforma == null || plataforma.isBlank()){
            return Specification.unrestricted();
        }
        return (root, query, criteriaBuilder) -> 
            criteriaBuilder.isTrue(
                criteriaBuilder.function("jsonb_exists", 
                Boolean.class,
                root.get("detallesPlataforma"),
                criteriaBuilder.literal(plataforma.toLowerCase()))
            );
    }
    
    //Aquí estamos entrando dentro de la ruta
    //lo comparamos con equal porque primero le extraemos la ruta
    //cada coso de dentro sería un .literal
    
    public static Specification<Videojuego> conIdAppSwitch(String idApp){
        if (idApp == null || idApp.isBlank()){
            return Specification.unrestricted();
        }
        return (root, query, criteriaBuilder) ->
        criteriaBuilder.equal(
                criteriaBuilder.function("jsonb_extract_path_text",
                    String.class, 
                    root.get("detallesPlataforma"),
                    criteriaBuilder.literal("switch"),
                    criteriaBuilder.literal("idApp")
        ),idApp);
    }
 

}
