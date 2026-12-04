package com.aquasense.repository;

import com.aquasense.model.Tanque;
import com.aquasense.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TanqueRepository extends JpaRepository<Tanque, Long> {

    List<Tanque> findByUsuario(Usuario usuario);

    List<Tanque> findByUsuarioIdOrderByNomeAsc(Long usuarioId);

    List<Tanque> findByAtivoTrueOrderByNomeAsc();

    Optional<Tanque> findByCodigoNo(String codigoNo);

    long countByUsuarioId(Long usuarioId);
}
