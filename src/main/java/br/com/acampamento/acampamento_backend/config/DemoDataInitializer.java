package br.com.acampamento.acampamento_backend.config;

import br.com.acampamento.acampamento_backend.domain.entity.*;
import br.com.acampamento.acampamento_backend.domain.entity.Campista.MedicamentoContinuo;
import br.com.acampamento.acampamento_backend.domain.entity.Pessoa.MedicamentoItem;
import br.com.acampamento.acampamento_backend.domain.enums.*;
import br.com.acampamento.acampamento_backend.domain.repository.*;
import br.com.acampamento.acampamento_backend.service.EquipePadraoSeedHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class DemoDataInitializer implements CommandLineRunner {

    private final ParoquiaRepository paroquiaRepository;
    private final UsuarioDirecaoRepository usuarioRepository;
    private final EdicaoRepository edicaoRepository;
    private final PessoaRepository pessoaRepository;
    private final InscricaoEquipeRepository inscricaoEquipeRepository;
    private final CampistaRepository campistaRepository;
    private final MovimentacaoFinanceiraRepository movimentacaoRepository;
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

        // Garante a conta principal de testes (acampamentofac@gmail.com) caso o banco esteja zerado
        UsuarioDirecao usuarioFac = usuarioRepository.findByEmailIgnoreCase("acampamentofac@gmail.com")
                .orElseGet(this::criarParoquiaEUsuarioFacPadrao);

        Paroquia paroquia = usuarioFac.getParoquia();
        equipeSeedHelper.criarEquipesPadraoSeVazio(paroquia, "FAC");

        // Garante a conta Super Admin Master (rafael@gmail.com / 12345678)
        garantirUsuarioSuperAdminMaster(paroquia);

        boolean jaPopulado = edicaoRepository
                .findByParoquiaIdAndModalidadeCodigoOrderByDataInicioDesc(paroquia.getId(), "FAC")
                .stream()
                .anyMatch(e -> "12º FAC - Edição 2026".equalsIgnoreCase(e.getNome()));

        if (jaPopulado) {
            return;
        }

        log.info("Injetando massa de dados completa para testes na paróquia: {}", paroquia.getNome());
        popularMassaDeDadosTeste(paroquia);
        log.info("Massa de dados de teste concluída com sucesso.");
    }

    private void garantirUsuarioSuperAdminMaster(Paroquia paroquiaBase) {
        String emailMaster = "rafael@gmail.com";
        usuarioRepository.findByEmailIgnoreCase(emailMaster).ifPresentOrElse(
                user -> {
                    boolean alterado = false;
                    if (!passwordEncoder.matches("12345678", user.getSenhaHash())) {
                        user.setSenhaHash(passwordEncoder.encode("12345678"));
                        alterado = true;
                    }
                    if (!Boolean.TRUE.equals(user.getAtivo())) {
                        user.setAtivo(true);
                        alterado = true;
                    }
                    if (alterado) {
                        usuarioRepository.save(user);
                    }
                },
                () -> {
                    UsuarioDirecao master = UsuarioDirecao.builder()
                            .paroquia(paroquiaBase)
                            .modalidadeCodigo("FAC")
                            .nome("Rafael (Super Admin SaaS)")
                            .email(emailMaster)
                            .senhaHash(passwordEncoder.encode("12345678"))
                            .ativo(true)
                            .build();
                    usuarioRepository.save(master);
                }
        );
    }

    private UsuarioDirecao criarParoquiaEUsuarioFacPadrao() {
        Paroquia paroquia = Paroquia.builder()
                .nome("Paróquia São José Operário")
                .cidade("Pompéia - SP")
                .diocese("Diocese de Marília")
                .plano(PlanoSaas.PAROQUIA_COMPLETA)
                .statusAssinatura(StatusAssinaturaSaas.TRIAL)
                .cicloCobranca(CicloCobrancaSaas.ANUAL)
                .trialInicioEm(Instant.now())
                .trialExpiraEm(Instant.now().plus(5, ChronoUnit.DAYS))
                .gateway("PIX_MANUAL")
                .chavePix("acampamentofac@gmail.com")
                .maxParcelasCartao(3)
                .repassarTaxaCartao(false)
                .build();

        paroquia.getFrentes().add(ModalidadeParoquia.builder()
                .paroquia(paroquia)
                .codigo("MIRIM")
                .label("Acampamento Mirim")
                .requisitoCodigo(null)
                .descricao("Frente infantil")
                .build());

        paroquia.getFrentes().add(ModalidadeParoquia.builder()
                .paroquia(paroquia)
                .codigo("FAC")
                .label("FAC (Formação de Adolescentes Cristãos)")
                .requisitoCodigo("FAC")
                .descricao("Frente de adolescentes")
                .build());

        paroquia.getFrentes().add(ModalidadeParoquia.builder()
                .paroquia(paroquia)
                .codigo("JOAM")
                .label("JOAM (Jovens Adolescentes em Missão)")
                .requisitoCodigo("JOAM")
                .descricao("Frente de jovens")
                .build());

        paroquia = paroquiaRepository.save(paroquia);

        UsuarioDirecao usuario = UsuarioDirecao.builder()
                .paroquia(paroquia)
                .modalidadeCodigo("FAC")
                .nome("Direção Geral FAC")
                .email("acampamentofac@gmail.com")
                .senhaHash(passwordEncoder.encode("12345678"))
                .build();

        return usuarioRepository.save(usuario);
    }

    private void popularMassaDeDadosTeste(Paroquia paroquia) {
        List<String> formacoes2025 = List.of(
                "1ª Formação, 10/08/2025 19h30",
                "2ª Formação, 24/08/2025 19h30",
                "3ª Formação, 07/09/2025 19h30"
        );

        Edicao edicao2025 = edicaoRepository.save(Edicao.builder()
                .paroquia(paroquia)
                .modalidadeCodigo("FAC")
                .nome("11º FAC - Edição 2025")
                .localEvento("Chácara Recanto da Paz")
                .dataInicio(LocalDate.of(2025, 9, 19))
                .dataFim(LocalDate.of(2025, 9, 21))
                .taxaCampista(new BigDecimal("140.00"))
                .taxaEquipe(new BigDecimal("80.00"))
                .valorCamisetaTema(new BigDecimal("35.00"))
                .valorCamisetaServir(new BigDecimal("30.00"))
                .limiteFaltas(2)
                .status(StatusEdicao.ENCERRADO)
                .inscricoesPausadas(false)
                .datasFormacoes(formacoes2025)
                .encerradoEm(Instant.now().minus(365, ChronoUnit.DAYS))
                .build());

        List<String> formacoes2026 = List.of(
                "1ª Formação, 15/11/2026 19h30",
                "2ª Formação, 22/11/2026 19h30",
                "3ª Formação, 29/11/2026 19h30",
                "4ª Formação (Envio), 06/12/2026 19h30"
        );

        Edicao edicao2026 = edicaoRepository.save(Edicao.builder()
                .paroquia(paroquia)
                .modalidadeCodigo("FAC")
                .nome("12º FAC - Edição 2026")
                .localEvento("Chácara São José")
                .dataInicio(LocalDate.of(2026, 12, 18))
                .dataFim(LocalDate.of(2026, 12, 20))
                .taxaCampista(new BigDecimal("150.00"))
                .taxaEquipe(new BigDecimal("90.00"))
                .valorCamisetaTema(new BigDecimal("40.00"))
                .valorCamisetaServir(new BigDecimal("35.00"))
                .limiteFaltas(2)
                .status(StatusEdicao.INSCRICOES_ABERTAS)
                .inscricoesPausadas(false)
                .datasFormacoes(formacoes2026)
                .build());

        // ==================== 24 SERVOS NO PASSAPORTE ÚNICO ====================
        List<Pessoa> servos = new ArrayList<>();

        servos.add(criarOuObterPessoa(paroquia, "11144477735", "Lucas Gabriel Almeida", "M",
                LocalDate.of(1998, 4, 12), "(14) 99711-1001", "G", "@lucas.almeida", "Engenheiro Civil",
                "O+", "Alergia a dipirona",
                List.of(new MedicamentoItem("Paracetamol 750mg", "SOS", "Em caso de dor ou febre", "Não usar dipirona")),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida", "Emaús", "Liderança"),
                List.of("FAC", "JOAM"), List.of("Coord. Manutenção (10º FAC)", "Logística (11º FAC)"),
                "Elétrica, montagem de barracas e som"));

        servos.add(criarOuObterPessoa(paroquia, "52998224725", "Mariana Costa Ferreira", "F",
                LocalDate.of(1999, 8, 23), "(14) 99711-1002", "M", "@mari.ferreira", "Enfermeira",
                "A+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida", "Emaús", "João"),
                List.of("FAC", "JOAM"), List.of("Anjos (10º FAC)", "Coord. Anjos (11º FAC)"),
                "Primeiros socorros, acolhimento e dinâmica"));

        servos.add(criarOuObterPessoa(paroquia, "15350946056", "Pedro Henrique Santos", "M",
                LocalDate.of(2001, 2, 5), "(14) 99711-1003", "GG", "@pedro.musica", "Professor de Música",
                "B+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida"),
                List.of("FAC"), List.of("Música (11º FAC)"),
                "Violão, teclado, canto e animação"));

        servos.add(criarOuObterPessoa(paroquia, "71428793860", "Ana Beatriz Oliveira", "F",
                LocalDate.of(2002, 11, 19), "(14) 99711-1004", "P", "@anabia.oli", "Estudante de Pedagogia",
                "O-", "Intolerância à lactose", List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida", "Emaús"),
                List.of("MIRIM", "FAC"), List.of("Recreação (11º FAC)"),
                "Teatro, dança e recreação"));

        servos.add(criarOuObterPessoa(paroquia, "39053344705", "Carlos Eduardo Souza", "M",
                LocalDate.of(1985, 6, 30), "(14) 99711-1005", "G1", "@carlosedu.cozinha", "Chef de Cozinha",
                "A-", "Hipertensão controlada",
                List.of(new MedicamentoItem("Losartana 50mg", "HORARIO_FIXO", "08:00", "Tomar após o café")),
                List.of("Batismo", "1ª Eucaristia", "Crisma", "Matrimônio"), List.of("Nova Vida", "Emaús", "Paulo", "Liderança"),
                List.of("FAC", "JOAM", "ACAMPA_CASAIS"), List.of("Cozinha (9º FAC)", "Coord. Cozinha (11º FAC)"),
                "Cozinha industrial para grandes grupos"));

        servos.add(criarOuObterPessoa(paroquia, "86314957022", "Juliana Martins Rocha", "F",
                LocalDate.of(1987, 9, 14), "(14) 99711-1006", "G", "@ju.rocha", "Nutricionista",
                "O+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma", "Matrimônio"), List.of("Nova Vida", "Emaús"),
                List.of("FAC", "ACAMPA_CASAIS"), List.of("Cozinha (11º FAC)"),
                "Planejamento de cardápios e dietas especiais"));

        servos.add(criarOuObterPessoa(paroquia, "47829103844", "Rafael Augusto Lima", "M",
                LocalDate.of(2000, 1, 28), "(14) 99711-1007", "M", "@rafa.lima", "Designer Gráfico",
                "AB+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida"),
                List.of("FAC", "JOAM"), List.of("Comunicação (11º FAC)"),
                "Fotografia, filmagem, edição de vídeo e arte"));

        servos.add(criarOuObterPessoa(paroquia, "61294837091", "Camila Fernandes Dias", "F",
                LocalDate.of(2003, 5, 10), "(14) 99711-1008", "PP", "@camila.dias", "Administradora",
                "A+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida", "Emaús"),
                List.of("FAC"), List.of("Secretaria (11º FAC)"),
                "Planilhas, organização financeira e recepção"));

        servos.add(criarOuObterPessoa(paroquia, "93481726053", "João Victor Pereira", "M",
                LocalDate.of(1996, 12, 3), "(14) 99711-1009", "G", "@jv.pereira", "Motorista Profissional",
                "B-", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida"),
                List.of("FAC", "JOAM"), List.of("Externa (11º FAC)"),
                "CNH D, transporte de cargas e compras"));

        servos.add(criarOuObterPessoa(paroquia, "28574910366", "Beatriz Helena Gomes", "F",
                LocalDate.of(2004, 7, 17), "(14) 99711-1010", "M", "@bia.gomes", "Estudante",
                "O+", "Asma leve",
                List.of(new MedicamentoItem("Aerolin Spray", "SOS", "Em caso de falta de ar", "2 jatos se necessário")),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of(),
                List.of("FAC"), List.of(),
                "Canto e acolhida"));

        servos.add(criarOuObterPessoa(paroquia, "74185296300", "Gabriel Henrique Nunes", "M",
                LocalDate.of(2005, 3, 22), "(14) 99711-1011", "M", "@gabriel.nunes", "Técnico em TI",
                "A+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of(),
                List.of("FAC"), List.of(),
                "Som, projeção e informática"));

        servos.add(criarOuObterPessoa(paroquia, "36925814702", "Larissa Cristina Melo", "F",
                LocalDate.of(2001, 10, 8), "(14) 99711-1012", "P", "@lari.melo", "Fisioterapeuta",
                "O+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida"),
                List.of("FAC", "JOAM"), List.of("Anjos (11º FAC)"),
                "Acompanhamento de grupos e dinâmica"));

        servos.add(criarOuObterPessoa(paroquia, "85296374115", "Matheus Felipe Cardoso", "M",
                LocalDate.of(1999, 11, 2), "(14) 99711-1013", "GG", "@matheus.cardoso", "Marceneiro",
                "B+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida", "Emaús"),
                List.of("FAC"), List.of("Barracas (11º FAC)"),
                "Montagem de estrutura, lonas e carpintaria"));

        servos.add(criarOuObterPessoa(paroquia, "95175385240", "Fernanda Aparecida Ramos", "F",
                LocalDate.of(1995, 2, 14), "(14) 99711-1014", "G", "@fer.ramos", "Catequista",
                "A-", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida", "Emaús", "João", "Apocalipse"),
                List.of("FAC", "JOAM", "JUVENIL"), List.of("Evangelização (11º FAC)"),
                "Pregação, liturgia e capela"));

        servos.add(criarOuObterPessoa(paroquia, "35715948628", "Rodrigo César Barbosa", "M",
                LocalDate.of(1980, 5, 25), "(14) 99711-1015", "G2", "@rodrigo.barbosa", "Comerciante",
                "O+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma", "Matrimônio"), List.of("Nova Vida", "Emaús"),
                List.of("FAC", "ACAMPA_CASAIS"), List.of("Pai e Mãe (11º FAC)"),
                "Acolhimento paternal e aconselhamento"));

        servos.add(criarOuObterPessoa(paroquia, "65498732109", "Patrícia Regina Barbosa", "F",
                LocalDate.of(1982, 8, 9), "(14) 99711-1016", "G", "@patricia.barbosa", "Professora",
                "A+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma", "Matrimônio"), List.of("Nova Vida", "Emaús"),
                List.of("FAC", "ACAMPA_CASAIS"), List.of("Pai e Mãe (11º FAC)"),
                "Acolhimento maternal e escuta"));

        servos.add(criarOuObterPessoa(paroquia, "14725836970", "Thiago Vinicius Moreira", "M",
                LocalDate.of(2003, 9, 1), "(14) 99711-1017", "G", "@thiago.moreira", "Educador Físico",
                "O-", null, List.of(),
                List.of("Batismo", "1ª Eucaristia"), List.of(),
                List.of("FAC"), List.of(),
                "Gincanas, esportes e recreação"));

        servos.add(criarOuObterPessoa(paroquia, "25836914781", "Isabela Cristina Teixeira", "F",
                LocalDate.of(2004, 12, 20), "(14) 99711-1018", "M", "@isa.teixeira", "Estudante de Direito",
                "B+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of(),
                List.of("FAC"), List.of(),
                "Garçons e organização de refeitório"));

        servos.add(criarOuObterPessoa(paroquia, "32165498704", "Bruno Henrique Batista", "M",
                LocalDate.of(2002, 4, 18), "(14) 99711-1019", "G", "@bruno.batista", "Auxiliar Administrativo",
                "A+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of(),
                List.of("FAC"), List.of(),
                "Logística, estoque e limpeza"));

        servos.add(criarOuObterPessoa(paroquia, "78945612332", "Letícia Souza Castro", "F",
                LocalDate.of(2006, 6, 11), "(14) 99711-1020", "P", "@leticia.castro", "Estudante",
                "O+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia"), List.of(),
                List.of("MIRIM"), List.of(),
                "Apoio geral (Fez apenas Mirim - testa alerta de elegibilidade no FAC)"));

        // 4 Servos extras disponíveis no Banco Geral (ainda não alocados na edição 2026)
        criarOuObterPessoa(paroquia, "45678912340", "Daniela Aparecida Martins", "F",
                LocalDate.of(1997, 3, 15), "(14) 99711-1021", "M", "@dani.martins", "Psicóloga",
                "A+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida", "Emaús"),
                List.of("FAC", "JOAM"), List.of("Anjos (10º FAC)"),
                "Escuta e acompanhamento de jovens");

        criarOuObterPessoa(paroquia, "65432178950", "Gustavo Henrique Prado", "M",
                LocalDate.of(1994, 7, 29), "(14) 99711-1022", "GG", "@gustavo.prado", "Eletricista",
                "O+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida"),
                List.of("FAC", "JOAM"), List.of("Manutenção (10º FAC)"),
                "Instalações elétricas e geradores");

        criarOuObterPessoa(paroquia, "98765432160", "Camila Vitória Lopes", "F",
                LocalDate.of(2001, 1, 7), "(14) 99711-1023", "P", "@camila.lopes", "Fotógrafa",
                "B+", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida"),
                List.of("FAC"), List.of("Comunicação (10º FAC)"),
                "Fotografia e redes sociais");

        criarOuObterPessoa(paroquia, "15935724680", "Henrique César Dias", "M",
                LocalDate.of(1993, 10, 31), "(14) 99711-1024", "G", "@henrique.dias", "Cozinheiro",
                "A-", null, List.of(),
                List.of("Batismo", "1ª Eucaristia", "Crisma"), List.of("Nova Vida", "Emaús"),
                List.of("FAC", "JOAM"), List.of("Cozinha (10º FAC)"),
                "Churrasco e preparo de carnes");

        // ==================== HISTÓRICO NA EDIÇÃO 2025 (ENCERRADA) ====================
        criarInscricaoEquipe(edicao2025, servos.get(0), "MANUTENCAO", FuncaoEquipe.COORDENADOR,
                "G", "G", "NENHUMA", new BigDecimal("145.00"),
                Map.of(formacoes2025.get(0), "P", formacoes2025.get(1), "P", formacoes2025.get(2), "P"));

        criarInscricaoEquipe(edicao2025, servos.get(1), "ANJOS", FuncaoEquipe.COORDENADOR,
                "M", "M", "NENHUMA", new BigDecimal("145.00"),
                Map.of(formacoes2025.get(0), "P", formacoes2025.get(1), "P", formacoes2025.get(2), "P"));

        criarInscricaoEquipe(edicao2025, servos.get(4), "COZINHA", FuncaoEquipe.COORDENADOR,
                "G1", "NAO_COMPRAR", "NENHUMA", new BigDecimal("115.00"),
                Map.of(formacoes2025.get(0), "P", formacoes2025.get(1), "J", formacoes2025.get(2), "P"));

        // ==================== 20 SERVOS ALOCADOS NA EDIÇÃO 2026 ====================
        String f1 = formacoes2026.get(0);
        String f2 = formacoes2026.get(1);
        String f3 = formacoes2026.get(2);

        criarInscricaoEquipe(edicao2026, servos.get(0), "MANUTENCAO", FuncaoEquipe.COORDENADOR,
                "G", "G", "NENHUMA", new BigDecimal("165.00"),
                Map.of(f1, "P", f2, "P", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(1), "ANJOS", FuncaoEquipe.COORDENADOR,
                "M", "M", "NENHUMA", new BigDecimal("165.00"),
                Map.of(f1, "P", f2, "P", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(11), "ANJOS", FuncaoEquipe.SERVO,
                "P", "NAO_COMPRAR", "NENHUMA", new BigDecimal("90.00"),
                Map.of(f1, "P", f2, "J", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(2), "MUSICA", FuncaoEquipe.COORDENADOR,
                "GG", "GG", "NENHUMA", new BigDecimal("165.00"),
                Map.of(f1, "P", f2, "P", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(9), "MUSICA", FuncaoEquipe.SERVO,
                "M", "M", "TAXA", new BigDecimal("75.00"),
                Map.of(f1, "P", f2, "F", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(3), "RECREACAO", FuncaoEquipe.SERVO,
                "P", "P", "NENHUMA", new BigDecimal("100.00"),
                Map.of(f1, "P", f2, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(16), "RECREACAO", FuncaoEquipe.SERVO,
                "G", "NAO_COMPRAR", "NENHUMA", BigDecimal.ZERO,
                Map.of(f1, "F", f2, "F"));

        criarInscricaoEquipe(edicao2026, servos.get(4), "COZINHA", FuncaoEquipe.COORDENADOR,
                "G1", "G1", "NENHUMA", new BigDecimal("165.00"),
                Map.of(f1, "P", f2, "P", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(5), "COZINHA", FuncaoEquipe.SERVO,
                "G", "G", "CAMISETA", new BigDecimal("90.00"),
                Map.of(f1, "P", f2, "P", f3, "J"));

        criarInscricaoEquipe(edicao2026, servos.get(6), "COMUNICACAO", FuncaoEquipe.COORDENADOR,
                "M", "M", "NENHUMA", new BigDecimal("165.00"),
                Map.of(f1, "P", f2, "P", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(7), "SECRETARIA", FuncaoEquipe.COORDENADOR,
                "PP", "PP", "NENHUMA", new BigDecimal("165.00"),
                Map.of(f1, "P", f2, "P", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(8), "EXTERNA", FuncaoEquipe.COORDENADOR,
                "G", "NAO_COMPRAR", "NENHUMA", new BigDecimal("130.00"),
                Map.of(f1, "P", f2, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(10), "LOGISTICA", FuncaoEquipe.SERVO,
                "M", "M", "NENHUMA", new BigDecimal("80.00"),
                Map.of(f1, "P", f2, "P", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(18), "LOGISTICA", FuncaoEquipe.SERVO,
                "G", "NAO_COMPRAR", "NENHUMA", BigDecimal.ZERO,
                Map.of(f1, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(12), "BARRACAS", FuncaoEquipe.COORDENADOR,
                "GG", "GG", "NENHUMA", new BigDecimal("165.00"),
                Map.of(f1, "P", f2, "P", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(13), "EVANGELIZACAO", FuncaoEquipe.COORDENADOR,
                "G", "G", "NENHUMA", new BigDecimal("165.00"),
                Map.of(f1, "P", f2, "P", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(14), "PAI_E_MAE", FuncaoEquipe.COORDENADOR,
                "G2", "G2", "NENHUMA", new BigDecimal("165.00"),
                Map.of(f1, "P", f2, "P", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(15), "PAI_E_MAE", FuncaoEquipe.COORDENADOR,
                "G", "G", "NENHUMA", new BigDecimal("165.00"),
                Map.of(f1, "P", f2, "P", f3, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(17), "GARCONS", FuncaoEquipe.SERVO,
                "M", "M", "AMBOS", BigDecimal.ZERO,
                Map.of(f1, "P", f2, "P"));

        criarInscricaoEquipe(edicao2026, servos.get(19), null, FuncaoEquipe.SERVO,
                "P", "NAO_COMPRAR", "NENHUMA", BigDecimal.ZERO,
                Map.of(f1, "P"));

        // ==================== 18 CAMPISTAS NA EDIÇÃO 2026 ====================
        criarCampista(paroquia, edicao2026, 1, "Enzo Gabriel Silva", "10293847501",
                LocalDate.of(2011, 3, 14), "M", "(14) 99811-2001", "Marcos Silva", "Patrícia Silva",
                "Marcos Silva", "32.456.789-0", "(14) 99811-2001", "E.E. Culto à Ciência",
                List.of("Batismo", "1ª Eucaristia"), true, "14", null,
                true, "Alergia severa a amendoim e corante amarelo",
                List.of(new MedicamentoContinuo("Allegra Pediátrico", "SOS", "Em caso de reação alérgica", "10ml", null, null, null)),
                true, "NENHUMA", new BigDecimal("150.00"));

        criarCampista(paroquia, edicao2026, 2, "Valentina Souza Pereira", "20394857612",
                LocalDate.of(2010, 7, 22), "F", "(14) 99811-2002", "Ricardo Pereira", "Fernanda Pereira",
                "Fernanda Pereira", "41.234.567-8", "(14) 99811-2002", "Colégio Objetivo",
                List.of("Batismo", "1ª Eucaristia"), true, "P", null,
                false, null, List.of(),
                true, "NENHUMA", new BigDecimal("150.00"));

        criarCampista(paroquia, edicao2026, 3, "Arthur Miguel Costa", "30495867123",
                LocalDate.of(2011, 11, 5), "M", "(14) 99811-2003", "André Costa", "Juliana Costa",
                "André Costa", "29.876.543-1", "(14) 99811-2003", "E.E. 1º de Maio",
                List.of("Batismo"), false, "16", null,
                true, "Diabetes Tipo 1 - monitorar glicemia antes das refeições",
                List.of(new MedicamentoContinuo("Insulina Rápida", "HORARIO_FIXO", "07:30 / 12:00 / 19:30", "Aplicação conforme tabela anexa", null, null, null)),
                true, "TAXA", BigDecimal.ZERO);

        criarCampista(paroquia, edicao2026, 4, "Sophia Helena Rodrigues", "40596871234",
                LocalDate.of(2010, 2, 18), "F", "(14) 99811-2004", "Cláudio Rodrigues", "Renata Rodrigues",
                "Renata Rodrigues", "35.111.222-3", "(14) 99811-2004", "SESI Pompéia",
                List.of("Batismo", "1ª Eucaristia"), true, "M", null,
                false, null, List.of(),
                false, "NENHUMA", new BigDecimal("150.00"));

        criarCampista(paroquia, edicao2026, 5, "Davi Lucca Almeida", "50697812345",
                LocalDate.of(2012, 1, 30), "M", null, "Lucas Gabriel Almeida", "Camila Almeida",
                "Camila Almeida", "44.555.666-7", "(14) 99811-2005", "E.M. Prof. Maria",
                List.of("Batismo", "1ª Eucaristia"), true, "12", "Lucas Gabriel Almeida (Pai na Manutenção)",
                false, null, List.of(),
                true, "NENHUMA", new BigDecimal("75.00"));

        criarCampista(paroquia, edicao2026, 6, "Helena Vitória Santos", "60798123456",
                LocalDate.of(2010, 9, 12), "F", "(14) 99811-2006", "Fábio Santos", "Luciana Santos",
                "Luciana Santos", "38.999.888-2", "(14) 99811-2006", "Colégio Anglo",
                List.of("Batismo", "1ª Eucaristia", "Crisma"), true, "PP", null,
                false, null, List.of(),
                true, "NENHUMA", new BigDecimal("150.00"));

        criarCampista(paroquia, edicao2026, 7, "Bernardo Henrique Lima", "70891234567",
                LocalDate.of(2011, 5, 27), "M", "(14) 99811-2007", "Sérgio Lima", "Tatiane Lima",
                "Sérgio Lima", "31.222.333-4", "(14) 99811-2007", "E.E. Culto à Ciência",
                List.of("Batismo"), false, "M", null,
                true, "Rinite alérgica e asma induzida por esforço",
                List.of(new MedicamentoContinuo("Salbutamol Spray", "SOS", "Em crise de tosse/chiado", "2 jatos", null, null, null)),
                true, "NENHUMA", BigDecimal.ZERO);

        criarCampista(paroquia, edicao2026, 8, "Alice Maria Fernandes", "80912345678",
                LocalDate.of(2011, 8, 3), "F", "(14) 99811-2008", "Paulo Fernandes", "Cristina Fernandes",
                "Cristina Fernandes", "40.777.888-9", "(14) 99811-2008", "SESI Pompéia",
                List.of("Batismo", "1ª Eucaristia"), true, "14", null,
                false, null, List.of(),
                true, "AMBOS", BigDecimal.ZERO);

        criarCampista(paroquia, edicao2026, 9, "Gabriel Augusto Oliveira", "90123456789",
                LocalDate.of(2009, 12, 15), "M", "(14) 99811-2009", "Marcelo Oliveira", "Elaine Oliveira",
                "Marcelo Oliveira", "28.444.555-6", "(14) 99811-2009", "ETEC",
                List.of("Batismo", "1ª Eucaristia"), true, "G", null,
                false, null, List.of(),
                true, "NENHUMA", new BigDecimal("150.00"));

        criarCampista(paroquia, edicao2026, 10, "Laura Beatriz Gomes", "11223344556",
                LocalDate.of(2010, 4, 9), "F", "(14) 99811-2010", "Tiago Gomes", "Vanessa Gomes",
                "Vanessa Gomes", "42.666.777-1", "(14) 99811-2010", "Colégio Objetivo",
                List.of("Batismo", "1ª Eucaristia"), true, "P", null,
                false, null, List.of(),
                true, "NENHUMA", new BigDecimal("150.00"));

        criarCampista(paroquia, edicao2026, 11, "Miguel Ângelo Martins", "22334455667",
                LocalDate.of(2011, 6, 21), "M", null, "Roberto Martins", "Silvia Martins",
                "Silvia Martins", "33.888.999-0", "(14) 99811-2011", "E.E. 1º de Maio",
                List.of("Batismo"), false, "16", null,
                false, null, List.of(),
                true, "NENHUMA", new BigDecimal("100.00"));

        criarCampista(paroquia, edicao2026, 12, "Manuela Cristina Souza", "33445566778",
                LocalDate.of(2010, 10, 29), "F", "(14) 99811-2012", "Eduardo Souza", "Monique Souza",
                "Eduardo Souza", "36.123.789-4", "(14) 99811-2012", "SESI Pompéia",
                List.of("Batismo", "1ª Eucaristia"), true, "M", null,
                false, null, List.of(),
                false, "NENHUMA", BigDecimal.ZERO);

        criarCampista(paroquia, edicao2026, 13, "Heitor Vinicius Rocha", "44556677889",
                LocalDate.of(2012, 2, 11), "M", null, "Leandro Rocha", "Débora Rocha",
                "Débora Rocha", "45.321.654-8", "(14) 99811-2013", "E.M. Prof. Maria",
                List.of("Batismo", "1ª Eucaristia"), true, "10", null,
                false, null, List.of(),
                true, "NENHUMA", new BigDecimal("150.00"));

        criarCampista(paroquia, edicao2026, 14, "Isadora Fernanda Dias", "55667788990",
                LocalDate.of(2010, 8, 16), "F", "(14) 99811-2014", "Jorge Dias", "Aline Dias",
                "Aline Dias", "39.456.123-2", "(14) 99811-2014", "Colégio Anglo",
                List.of("Batismo", "1ª Eucaristia"), true, "P", null,
                false, null, List.of(),
                true, "CAMISETA", new BigDecimal("150.00"));

        criarCampista(paroquia, edicao2026, 15, "Samuel Henrique Melo", "66778899001",
                LocalDate.of(2009, 11, 24), "M", "(14) 99811-2015", "César Melo", "Priscila Melo",
                "César Melo", "30.789.456-5", "(14) 99811-2015", "ETEC",
                List.of("Batismo", "1ª Eucaristia", "Crisma"), true, "GG", null,
                false, null, List.of(),
                true, "NENHUMA", new BigDecimal("150.00"));

        criarCampista(paroquia, edicao2026, 16, "Cecília Aparecida Cardoso", "77889900112",
                LocalDate.of(2011, 1, 7), "F", null, "Antônio Cardoso", "Rosa Cardoso",
                "Rosa Cardoso", "27.654.987-3", "(14) 99811-2016", "E.E. Culto à Ciência",
                List.of("Batismo"), false, "14", null,
                true, "Enxaqueca ocasional",
                List.of(new MedicamentoContinuo("Dipirona 500mg", "SOS", "Em caso de dor de cabeça forte", "1 comprimido", null, null, null)),
                true, "NENHUMA", new BigDecimal("150.00"));

        criarCampista(paroquia, edicao2026, 17, "Theo Rafael Batista", "88990011223",
                LocalDate.of(2010, 5, 19), "M", "(14) 99811-2017", "Guilherme Batista", "Amanda Batista",
                "Amanda Batista", "43.987.123-6", "(14) 99811-2017", "SESI Pompéia",
                List.of("Batismo", "1ª Eucaristia"), true, "M", null,
                false, null, List.of(),
                true, "NENHUMA", BigDecimal.ZERO);

        criarCampista(paroquia, edicao2026, 18, "Lívia Maria Castro", "99001122334",
                LocalDate.of(2010, 12, 2), "F", "(14) 99811-2018", "Renato Castro", "Sabrina Castro",
                "Renato Castro", "34.159.753-0", "(14) 99811-2018", "Colégio Objetivo",
                List.of("Batismo", "1ª Eucaristia"), true, "P", null,
                false, null, List.of(),
                true, "NENHUMA", new BigDecimal("150.00"));

        // ==================== MOVIMENTAÇÕES NO LIVRO CAIXA (2026) ====================
        movimentacaoRepository.saveAll(List.of(
                MovimentacaoFinanceira.builder()
                        .edicao(edicao2026)
                        .dataMovimentacao(LocalDate.of(2026, 11, 10))
                        .tipo(TipoMovimentacao.ENTRADA)
                        .categoria("Promoções / Rifas / Eventos")
                        .descricao("Arrecadação Rifa e Pastelada Pró-12º FAC")
                        .formaPagamento("Pix")
                        .valor(new BigDecimal("1450.00"))
                        .build(),
                MovimentacaoFinanceira.builder()
                        .edicao(edicao2026)
                        .dataMovimentacao(LocalDate.of(2026, 11, 20))
                        .tipo(TipoMovimentacao.ENTRADA)
                        .categoria("Doações / Patrocínios")
                        .descricao("Doação Comerciantes Locais para Alimentação")
                        .formaPagamento("Transferência Bancária")
                        .valor(new BigDecimal("800.00"))
                        .build(),
                MovimentacaoFinanceira.builder()
                        .edicao(edicao2026)
                        .dataMovimentacao(LocalDate.of(2026, 11, 28))
                        .tipo(TipoMovimentacao.SAIDA)
                        .categoria("Camisetas / Brindes")
                        .descricao("Sinal 50% Malharia (Camisetas Campistas, Tema e Servir)")
                        .formaPagamento("Pix")
                        .valor(new BigDecimal("1120.00"))
                        .build(),
                MovimentacaoFinanceira.builder()
                        .edicao(edicao2026)
                        .dataMovimentacao(LocalDate.of(2026, 12, 4))
                        .tipo(TipoMovimentacao.SAIDA)
                        .categoria("Alimentação / Cozinha")
                        .descricao("Compra inicial de mantimentos não perecíveis (Atacadão)")
                        .formaPagamento("Cartão de Débito")
                        .valor(new BigDecimal("985.50"))
                        .build(),
                MovimentacaoFinanceira.builder()
                        .edicao(edicao2026)
                        .dataMovimentacao(LocalDate.of(2026, 12, 7))
                        .tipo(TipoMovimentacao.SAIDA)
                        .categoria("Materiais / Papelaria")
                        .descricao("Crachás, pulseiras de identificação e material de dinâmica")
                        .formaPagamento("Dinheiro")
                        .valor(new BigDecimal("215.00"))
                        .build()
        ));
    }

    private Pessoa criarOuObterPessoa(
            Paroquia paroquia,
            String cpf,
            String nome,
            String sexo,
            LocalDate nascimento,
            String whatsapp,
            String camiseta,
            String instagram,
            String profissao,
            String tipoSanguineo,
            String alergias,
            List<MedicamentoItem> medicamentos,
            List<String> sacramentos,
            List<String> cursos,
            List<String> modalidadesConcluidas,
            List<String> historicoEquipesLegado,
            String talentos
    ) {
        Pessoa p = pessoaRepository.findByCpf(cpf).orElseGet(() -> Pessoa.builder()
                .cpf(cpf)
                .nomeCompleto(nome)
                .sexo(sexo)
                .dataNascimento(nascimento)
                .whatsapp(whatsapp)
                .tamanhoCamiseta(camiseta)
                .instagram(instagram)
                .profissao(profissao)
                .tipoSanguineo(tipoSanguineo)
                .alergias(alergias)
                .medicamentos(new ArrayList<>(medicamentos))
                .sacramentos(new ArrayList<>(sacramentos))
                .cursosSantoAndre(new ArrayList<>(cursos))
                .modalidadesConcluidas(new ArrayList<>(modalidadesConcluidas))
                .historicoEquipesLegado(new ArrayList<>(historicoEquipesLegado))
                .talentos(talentos)
                .usoImagemAceito(true)
                .lgpdAceito(true)
                .build());

        p.getParoquiasVinculadas().add(paroquia);
        return pessoaRepository.save(p);
    }

    private void criarInscricaoEquipe(
            Edicao edicao,
            Pessoa pessoa,
            String equipeAlocada,
            FuncaoEquipe funcao,
            String camisetaTema,
            String camisetaServir,
            String tipoIsencao,
            BigDecimal valorPago,
            Map<String, String> presencas
    ) {
        InscricaoEquipe ie = InscricaoEquipe.builder()
                .edicao(edicao)
                .pessoa(pessoa)
                .equipeAlocada(equipeAlocada)
                .funcao(funcao)
                .tamanhoCamisetaTema(camisetaTema)
                .tamanhoCamisetaServir(camisetaServir)
                .tipoIsencao(tipoIsencao)
                .valorPago(valorPago)
                .presencas(new HashMap<>(presencas))
                .build();
        ie.recalcularValorTotalDevido();
        inscricaoEquipeRepository.save(ie);
    }

    private void criarCampista(
            Paroquia paroquia,
            Edicao edicao,
            int numero,
            String nome,
            String cpf,
            LocalDate nascimento,
            String sexo,
            String celular,
            String pai,
            String mae,
            String respNome,
            String respRg,
            String respTel,
            String escola,
            List<String> sacramentos,
            boolean fezMirim,
            String camiseta,
            String familiarTrabalhando,
            boolean alertaMedico,
            String descricaoMedica,
            List<MedicamentoContinuo> medicamentos,
            boolean usoImagem,
            String tipoIsencao,
            BigDecimal valorPago
    ) {
        Campista cmp = Campista.builder()
                .paroquia(paroquia)
                .edicao(edicao)
                .numeroInscricao(numero)
                .nomeCompleto(nome)
                .cpf(cpf)
                .dataNascimento(nascimento)
                .sexo(sexo)
                .celularCampista(celular)
                .nomePai(pai)
                .nomeMae(mae)
                .responsavelNome(respNome)
                .responsavelRg(respRg)
                .telefoneResponsavel(respTel)
                .escola(escola)
                .sacramentos(new ArrayList<>(sacramentos))
                .fezMirim(fezMirim)
                .tamanhoCamiseta(camiseta)
                .familiarTrabalhando(familiarTrabalhando)
                .possuiAlertaMedico(alertaMedico)
                .descricaoMedica(descricaoMedica)
                .medicamentosContinuos(new ArrayList<>(medicamentos))
                .usoImagemAceito(usoImagem)
                .autorizacaoLgpdAceita(true)
                .dataAceiteTermos(Instant.now())
                .tipoIsencao(tipoIsencao)
                .valorPago(valorPago)
                .build();

        campistaRepository.save(cmp);
    }
}