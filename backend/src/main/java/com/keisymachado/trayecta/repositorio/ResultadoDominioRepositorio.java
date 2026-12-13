package com.keisymachado.trayecta.repositorio;

import com.keisymachado.trayecta.dominio.ResultadoDominio;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResultadoDominioRepositorio extends JpaRepository<ResultadoDominio, Long> {
}
