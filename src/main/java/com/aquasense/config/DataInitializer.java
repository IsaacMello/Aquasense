package com.aquasense.config;

import com.aquasense.model.Leitura;
import com.aquasense.model.Tanque;
import com.aquasense.model.Usuario;
import com.aquasense.repository.LeituraRepository;
import com.aquasense.repository.TanqueRepository;
import com.aquasense.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Dados iniciais: usuários, tanques e leituras de exemplo se ainda não existirem.
 */
@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner init(
            UsuarioRepository usuarioRepo,
            TanqueRepository tanqueRepo,
            LeituraRepository leituraRepo,
            PasswordEncoder encoder) {
        return args -> {

            Usuario admin = usuarioRepo.findByUsername("admin").orElseGet(() -> {
                String senha = System.getenv("AQUASENSE_ADMIN_PASSWORD");
                if (senha == null || senha.isBlank()) {
                    return null;
                }
                Usuario u = new Usuario();
                u.setUsername("admin");
                u.setPassword(encoder.encode(senha));
                u.setRole("ADMIN");
                u.setNomeCompleto("Administrador AquaSense");
                u.setEmail("admin@aquasense.local");
                u.setAtivo(true);
                return usuarioRepo.save(u);
            });

            // Não cria mais perfil DIRETOR
            usuarioRepo.findByUsername("diretor").ifPresent(d -> {
                if ("DIRETOR".equals(d.getRole())) {
                    d.setAtivo(false);
                    usuarioRepo.save(d);
                }
            });

            // Piscicultor de exemplo para mapa e cadastros
            Usuario joao = usuarioRepo.findByUsername("joao").orElseGet(() -> {
                String senha = System.getenv("AQUASENSE_PISCICULTOR_PASSWORD");
                if (senha == null || senha.isBlank()) {
                    return null;
                }
                Usuario p = new Usuario();
                p.setUsername("joao");
                p.setPassword(encoder.encode(senha));
                p.setRole("PISCICULTOR");
                p.setNomeCompleto("João da Silva");
                p.setEmail("joao@exemplo.com");
                p.setTelefone("(82) 99999-0000");
                p.setDocumento("000.000.000-00");
                p.setPropriedade("Sítio Águas Claras");
                p.setCidade("Maceió");
                p.setEstado("AL");
                p.setPais("Brasil");
                p.setObservacoes("Produtor de tilápia, piloto do TCC.");
                p.setAtivo(true);
                return usuarioRepo.save(p);
            });

            if (admin != null && admin.getNomeCompleto() == null) {
                admin.setNomeCompleto("Administrador AquaSense");
                usuarioRepo.save(admin);
            }

            if (joao == null) {
                return;
            }

            Tanque n1 = tanqueRepo.findByCodigoNo("N1").orElseGet(() -> {
                Tanque t = new Tanque();
                t.setNome("Tanque Norte 1");
                t.setCodigoNo("N1");
                t.setDescricao("Viveiro principal do piloto IoT");
                t.setEndereco("Zona rural, Sítio Águas Claras");
                t.setCidade("Maceió");
                t.setEstado("AL");
                t.setPais("Brasil");
                // Coordenadas próximas a Maceió
                t.setLatitude(-9.6658);
                t.setLongitude(-35.7350);
                t.setAreaM2(120.0);
                t.setEspecie("Tilápia");
                t.setAtivo(true);
                t.setUsuario(joao);
                return tanqueRepo.save(t);
            });

            // Corrige tanque legado sem dono ou coordenadas
            if (n1.getUsuario() == null || n1.getLatitude() == null) {
                n1.setUsuario(joao);
                n1.setLatitude(-9.6658);
                n1.setLongitude(-35.7350);
                n1.setCidade("Maceió");
                n1.setEstado("AL");
                n1.setPais("Brasil");
                n1.setEspecie(n1.getEspecie() != null ? n1.getEspecie() : "Tilápia");
                tanqueRepo.save(n1);
            }

            if (tanqueRepo.findByCodigoNo("N2").isEmpty()) {
                Tanque t2 = new Tanque();
                t2.setNome("Tanque Sul");
                t2.setCodigoNo("N2");
                t2.setDescricao("Segundo viveiro, comparação de qualidade");
                t2.setCidade("Rio Largo");
                t2.setEstado("AL");
                t2.setPais("Brasil");
                t2.setLatitude(-9.4780);
                t2.setLongitude(-35.8530);
                t2.setEspecie("Tilápia");
                t2.setAtivo(true);
                t2.setUsuario(joao);
                tanqueRepo.save(t2);
            }

            if (leituraRepo.count() == 0) {
                long base = System.currentTimeMillis() / 1000;
                double[] wts = {27.8, 28.0, 28.1, 28.3, 28.1};
                for (int i = 0; i < wts.length; i++) {
                    Leitura l = new Leitura();
                    l.setNodeId(n1.getCodigoNo());
                    l.setTs(base - (wts.length - i) * 60L);
                    l.setAt(29.0 + i * 0.1);
                    l.setAh(70.0 + i);
                    l.setWt(wts[i]);
                    l.setPh(7.40 + i * 0.01);
                    l.setTds(400.0 + i * 3);
                    l.setTu(22.0 + i * 0.5);
                    l.setRn(720.0 - i * 10);
                    leituraRepo.save(l);
                }
                System.out.println(">>> Leituras de demonstração inseridas no nó N1.");
            }

        };
    }
}
