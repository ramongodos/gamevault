package com.ramongodos.gamevault.catalogo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EstudioRepository 
extends JpaRepository<Estudio, Long>{
    @Query ("SELECT e FROM Estudio e JOIN e.videojuegos v GROUP BY e ORDER BY COUNT(v) DESC, e.nombre ASC") 
    List<Estudio> rankingPorNumeroDeVideojuegos();

    //ordenando por numero de videojuegos (funcion ventana)
    @Query (value = 
        """
        SELECT e.nombre, COUNT(v.id) , ROW_NUMBER() OVER (ORDER BY COUNT(v.id) DESC)
        FROM estudio e JOIN videojuego v 
        ON e.id = v.estudio_id
        GROUP BY e.id 
        """, nativeQuery = true)
    List<Object[]> rankingConPosicion();

}
