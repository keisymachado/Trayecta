package com.keisymachado.trayecta.repositorio;

import com.keisymachado.trayecta.dominio.Competencia;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompetenciaRepositorio extends JpaRepository<Competencia, String> {
}
