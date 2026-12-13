package com.keisymachado.trayecta.repositorio;

import com.keisymachado.trayecta.dominio.Perfil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PerfilRepositorio extends JpaRepository<Perfil, String> {

    List<Perfil> findByProgramaIdOrderByIdAsc(String programaId);
}
