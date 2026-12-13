package com.keisymachado.trayecta.repositorio;

import com.keisymachado.trayecta.dominio.Oportunidad;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OportunidadRepositorio extends JpaRepository<Oportunidad, String> {
}
