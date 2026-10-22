package com.ramongodos.gamevault.catalogo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VideojuegoRepository 
extends JpaRepository<Videojuego,Long>{

    List<Videojuego> findTop5ByOrderByFechaLanzamientoDesc();
}
