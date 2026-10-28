package com.ramongodos.gamevault.catalogo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface VideojuegoRepository extends 
        JpaRepository<Videojuego,Long>,
        JpaSpecificationExecutor<Videojuego>{

    List<Videojuego> findTop5ByOrderByFechaLanzamientoDesc();
}
