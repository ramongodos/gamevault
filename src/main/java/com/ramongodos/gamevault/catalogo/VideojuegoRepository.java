package com.ramongodos.gamevault.catalogo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.transaction.Transactional;

public interface VideojuegoRepository extends 
        JpaRepository<Videojuego,Long>,
        JpaSpecificationExecutor<Videojuego>{

    List<Videojuego> findTop5ByOrderByFechaLanzamientoDesc();


    @Query("""
        SELECT v FROM Videojuego v
        WHERE v.estudio.nombre = :nombreEstudio
    
        """)
    List<Videojuego> buscarPorNombreDeEstudio(@Param("nombreEstudio") String nombreEstudio);
    
    //Recuerda que en JPQL las tablas empiezas por mayuscula
    @Modifying
    @Transactional
    @Query( """
        
        UPDATE Videojuego v SET v.precio  = v.precio*0.9
        WHERE v.estudio.id = :estudioID
        
        """)
    int aplicarDescuento(@Param("estudioID") Long estudioId);


    @Query(value = """
        SELECT * FROM videojuego
        WHERE jsonb_exists(detalles_plataforma, :plataforma)
        """, nativeQuery = true)
    List<Videojuego> buscarPorPlataformaNativo(@Param ("plataforma") String plataforma);


    @Query(value = """
        SELECT * FROM videojuego
        WHERE detalles_plataforma -> 'switch' ->> 'idApp' = :idApp
        """, nativeQuery = true)
    List<Videojuego> buscarPorIdAppSwitchNativo(@Param ("idApp") String idApp);
}
