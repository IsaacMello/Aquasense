package com.aquasense.repository;

import com.aquasense.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    Optional<Usuario> findByEmailIgnoreCase(String email);

    List<Usuario> findByRoleOrderByNomeCompletoAsc(String role);

    List<Usuario> findByRoleAndAtivoTrueOrderByNomeCompletoAsc(String role);
}
