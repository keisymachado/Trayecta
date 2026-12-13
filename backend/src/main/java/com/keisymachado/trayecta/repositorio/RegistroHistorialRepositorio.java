package com.keisymachado.trayecta.repositorio;

import com.keisymachado.trayecta.dominio.RegistroHistorial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegistroHistorialRepositorio extends JpaRepository<RegistroHistorial, Long> {

    List<RegistroHistorial> findByEstudianteId(String estudianteId);
}
