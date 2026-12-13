package com.keisymachado.trayecta.repositorio;

import com.keisymachado.trayecta.dominio.Estudiante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EstudianteRepositorio extends JpaRepository<Estudiante, String> {

    List<Estudiante> findByProgramaIdAndSemestreActualOrderByIdAsc(String programaId, int semestreActual);

    List<Estudiante> findByProgramaId(String programaId);
}
