package com.keisymachado.trayecta.repositorio;

import com.keisymachado.trayecta.dominio.RequisitoPerfil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RequisitoPerfilRepositorio extends JpaRepository<RequisitoPerfil, Long> {

    List<RequisitoPerfil> findByPerfilId(String perfilId);
}
