package com.keisymachado.trayecta.repositorio;

import com.keisymachado.trayecta.dominio.Programa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProgramaRepositorio extends JpaRepository<Programa, String> {

    List<Programa> findAllByOrderByFacultadAscNombreAscSedeAsc();
}
