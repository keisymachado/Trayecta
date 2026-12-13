package com.keisymachado.trayecta.repositorio;

import com.keisymachado.trayecta.dominio.Asignatura;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AsignaturaRepositorio extends JpaRepository<Asignatura, String> {

    List<Asignatura> findByProgramaIdOrderByNivelAscOrdenAsc(String programaId);

    List<Asignatura> findByNombreContainingIgnoreCaseOrderByProgramaIdAscNivelAsc(String texto);
}
