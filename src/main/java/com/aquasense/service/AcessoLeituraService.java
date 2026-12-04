package com.aquasense.service;

import com.aquasense.model.Tanque;
import com.aquasense.model.Usuario;
import com.aquasense.repository.TanqueRepository;
import com.aquasense.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Garante que o piscicultor só consulta leituras dos próprios viveiros.
 */
@Service
public class AcessoLeituraService {

    private final UsuarioRepository usuarioRepository;
    private final TanqueRepository tanqueRepository;

    public AcessoLeituraService(
            UsuarioRepository usuarioRepository,
            TanqueRepository tanqueRepository) {
        this.usuarioRepository = usuarioRepository;
        this.tanqueRepository = tanqueRepository;
    }

    /**
     * Resolve o código do sensor autorizado.
     * Admin: pode filtrar por tanque/node ou ver geral (null).
     * Piscicultor: só nos dele; sem tanque cadastrado retorna vazio (sem dados).
     */
    public ScopedNode resolver(Authentication auth, Long tanqueId, String nodeId) {
        Usuario user = usuarioRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        String pedido = null;
        if (nodeId != null && !nodeId.isBlank()) {
            pedido = nodeId.trim();
        } else if (tanqueId != null) {
            Tanque t = tanqueRepository.findById(tanqueId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Viveiro não encontrado"));
            if (!"ADMIN".equals(user.getRole())) {
                if (t.getUsuario() == null || !t.getUsuario().getId().equals(user.getId())) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem acesso a este viveiro");
                }
            }
            pedido = t.getCodigoNo();
            if (pedido == null || pedido.isBlank()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Este viveiro ainda não tem sensor");
            }
            pedido = pedido.trim();
        }

        if ("ADMIN".equals(user.getRole())) {
            if (pedido != null) {
                return ScopedNode.comSensor(pedido);
            }
            return ScopedNode.todos();
        }

        List<Tanque> meus = tanqueRepository.findByUsuarioIdOrderByNomeAsc(user.getId()).stream()
                .filter(Tanque::isAtivo)
                .toList();

        Set<String> nos = meus.stream()
                .map(Tanque::getCodigoNo)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());

        if (nos.isEmpty()) {
            return ScopedNode.vazio();
        }

        if (pedido != null) {
            if (!nos.contains(pedido)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem acesso a este viveiro");
            }
            return ScopedNode.comSensor(pedido);
        }

        String primeiro = meus.get(0).getCodigoNo();
        return ScopedNode.comSensor(primeiro != null ? primeiro.trim() : null);
    }

    /**
     * Nós LoRa que o usuário pode ver.
     * {@code null} = admin (todos); conjunto vazio = nenhum tanque.
     */
    public Set<String> nosPermitidos(Authentication auth) {
        Usuario user = usuarioRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        if ("ADMIN".equals(user.getRole())) {
            return null;
        }

        return tanqueRepository.findByUsuarioIdOrderByNomeAsc(user.getId()).stream()
                .filter(Tanque::isAtivo)
                .map(Tanque::getCodigoNo)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    public record ScopedNode(String nodeId, boolean semDados, boolean todosAdmin) {
        public static ScopedNode todos() {
            return new ScopedNode(null, false, true);
        }

        public static ScopedNode vazio() {
            return new ScopedNode(null, true, false);
        }

        public static ScopedNode comSensor(String nodeId) {
            return new ScopedNode(nodeId, false, false);
        }
    }
}
