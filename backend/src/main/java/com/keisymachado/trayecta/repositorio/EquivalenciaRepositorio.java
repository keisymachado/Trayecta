package com.keisymachado.trayecta.repositorio;

import com.keisymachado.trayecta.dominio.Equivalencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EquivalenciaRepositorio extends JpaRepository<Equivalencia, Long> {

    List<Equivalencia> findAllByOrderByOrigenIdAsc();
}
