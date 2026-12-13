package com.keisymachado.trayecta.repositorio;

import com.keisymachado.trayecta.dominio.Aporte;
import org.springframework.data.jpa.repository.JpaRepository;

import com.keisymachado.trayecta.dominio.TipoItem;

import java.util.List;

public interface AporteRepositorio extends JpaRepository<Aporte, Long> {

    List<Aporte> findByTipoItem(TipoItem tipoItem);
}
