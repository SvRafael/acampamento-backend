package br.com.acampamento.acampamento_backend.config;

import br.com.acampamento.acampamento_backend.domain.repository.UsuarioDirecaoRepository;
import br.com.acampamento.acampamento_backend.service.EquipePadraoSeedHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DemoDataInitializer implements CommandLineRunner {

    private final UsuarioDirecaoRepository usuarioRepository;
    private final EquipePadraoSeedHelper equipeSeedHelper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        List<String> emailsDemo = List.of(
                "acampamentofac@gmail.com",
                "acampamentojoam@gmail.com",
                "fac.saobento@gmail.com"
        );

        for (String email : emailsDemo) {
            usuarioRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
                if (!passwordEncoder.matches("12345678", user.getSenhaHash())) {
                    user.setSenhaHash(passwordEncoder.encode("12345678"));
                    usuarioRepository.save(user);
                }
                equipeSeedHelper.criarEquipesPadraoSeVazio(user.getParoquia(), user.getModalidadeCodigo());
            });
        }
    }
}