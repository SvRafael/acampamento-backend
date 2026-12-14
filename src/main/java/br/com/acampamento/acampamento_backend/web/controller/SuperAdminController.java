package br.com.acampamento.acampamento_backend.web.controller;

import br.com.acampamento.acampamento_backend.domain.entity.Campista;
import br.com.acampamento.acampamento_backend.domain.entity.Edicao;
import br.com.acampamento.acampamento_backend.domain.entity.ModalidadeParoquia;
import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import br.com.acampamento.acampamento_backend.domain.entity.UsuarioDirecao;
import br.com.acampamento.acampamento_backend.domain.enums.CicloCobrancaSaas;
import br.com.acampamento.acampamento_backend.domain.enums.PlanoSaas;
import br.com.acampamento.acampamento_backend.domain.enums.StatusAssinaturaSaas;
import br.com.acampamento.acampamento_backend.domain.repository.CampistaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.EdicaoRepository;
import br.com.acampamento.acampamento_backend.domain.repository.ModalidadeParoquiaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.ParoquiaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.PessoaRepository;
import br.com.acampamento.acampamento_backend.domain.repository.UsuarioDirecaoRepository;
import br.com.acampamento.acampamento_backend.security.TenantContext;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/super-admin")
public class SuperAdminController {

    private final ParoquiaRepository paroquiaRepository;
    private final UsuarioDirecaoRepository usuarioRepository;
    private final ModalidadeParoquiaRepository modalidadeRepository;
    private final EdicaoRepository edicaoRepository;
    private final CampistaRepository campistaRepository;
    private final PessoaRepository pessoaRepository;
    private final TenantContext tenantContext;

    public SuperAdminController(
            ParoquiaRepository paroquiaRepository,
            UsuarioDirecaoRepository usuarioRepository,
            ModalidadeParoquiaRepository modalidadeRepository,
            EdicaoRepository edicaoRepository,
            CampistaRepository campistaRepository,
            PessoaRepository pessoaRepository,
            TenantContext tenantContext
    ) {
        this.paroquiaRepository = paroquiaRepository;
        this.usuarioRepository = usuarioRepository;
        this.modalidadeRepository = modalidadeRepository;
        this.edicaoRepository = edicaoRepository;
        this.campistaRepository = campistaRepository;
        this.pessoaRepository = pessoaRepository;
        this.tenantContext = tenantContext;
    }

    public static class UsuarioResumoSuperAdminDto {
        private UUID id;
        private String nome;
        private String email;
        private String modalidadeCodigo;
        private boolean ativo;

        public UsuarioResumoSuperAdminDto() {
        }

        public UsuarioResumoSuperAdminDto(UUID id, String nome, String email, String modalidadeCodigo, boolean ativo) {
            this.id = id;
            this.nome = nome;
            this.email = email;
            this.modalidadeCodigo = modalidadeCodigo;
            this.ativo = ativo;
        }

        public UUID getId() { return id; }
        public void setId(UUID id) { this.id = id; }
        public String getNome() { return nome; }
        public void setNome(String nome) { this.nome = nome; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getModalidadeCodigo() { return modalidadeCodigo; }
        public void setModalidadeCodigo(String modalidadeCodigo) { this.modalidadeCodigo = modalidadeCodigo; }
        public boolean isAtivo() { return ativo; }
        public void setAtivo(boolean ativo) { this.ativo = ativo; }
    }

    public static class ParoquiaSuperAdminDto {
        private UUID id;
        private String nome;
        private String cidade;
        private String diocese;
        private PlanoSaas plano;
        private Integer limiteFrentes;
        private StatusAssinaturaSaas statusAssinatura;
        private CicloCobrancaSaas cicloCobranca;
        private Instant trialInicioEm;
        private Instant trialExpiraEm;
        private long diasRestantesTrial;
        private Instant assinaturaValidaAte;
        private boolean acessoEscritaLiberado;
        private String gateway;
        private boolean gatewayConfigurado;
        private BigDecimal mrrEstimado;
        private int totalFrentes;
        private int totalUsuarios;
        private int totalEdicoes;
        private int totalCampistas;
        private Instant criadoEm;
        private List<String> frentesNomes;
        private List<UsuarioResumoSuperAdminDto> usuarios;

        public ParoquiaSuperAdminDto() {
        }

        public ParoquiaSuperAdminDto(
                UUID id,
                String nome,
                String cidade,
                String diocese,
                PlanoSaas plano,
                Integer limiteFrentes,
                StatusAssinaturaSaas statusAssinatura,
                CicloCobrancaSaas cicloCobranca,
                Instant trialInicioEm,
                Instant trialExpiraEm,
                long diasRestantesTrial,
                Instant assinaturaValidaAte,
                boolean acessoEscritaLiberado,
                String gateway,
                boolean gatewayConfigurado,
                BigDecimal mrrEstimado,
                int totalFrentes,
                int totalUsuarios,
                int totalEdicoes,
                int totalCampistas,
                Instant criadoEm,
                List<String> frentesNomes,
                List<UsuarioResumoSuperAdminDto> usuarios
        ) {
            this.id = id;
            this.nome = nome;
            this.cidade = cidade;
            this.diocese = diocese;
            this.plano = plano;
            this.limiteFrentes = limiteFrentes;
            this.statusAssinatura = statusAssinatura;
            this.cicloCobranca = cicloCobranca;
            this.trialInicioEm = trialInicioEm;
            this.trialExpiraEm = trialExpiraEm;
            this.diasRestantesTrial = diasRestantesTrial;
            this.assinaturaValidaAte = assinaturaValidaAte;
            this.acessoEscritaLiberado = acessoEscritaLiberado;
            this.gateway = gateway;
            this.gatewayConfigurado = gatewayConfigurado;
            this.mrrEstimado = mrrEstimado;
            this.totalFrentes = totalFrentes;
            this.totalUsuarios = totalUsuarios;
            this.totalEdicoes = totalEdicoes;
            this.totalCampistas = totalCampistas;
            this.criadoEm = criadoEm;
            this.frentesNomes = frentesNomes;
            this.usuarios = usuarios;
        }

        public UUID getId() { return id; }
        public void setId(UUID id) { this.id = id; }
        public String getNome() { return nome; }
        public void setNome(String nome) { this.nome = nome; }
        public String getCidade() { return cidade; }
        public void setCidade(String cidade) { this.cidade = cidade; }
        public String getDiocese() { return diocese; }
        public void setDiocese(String diocese) { this.diocese = diocese; }
        public PlanoSaas getPlano() { return plano; }
        public void setPlano(PlanoSaas plano) { this.plano = plano; }
        public Integer getLimiteFrentes() { return limiteFrentes; }
        public void setLimiteFrentes(Integer limiteFrentes) { this.limiteFrentes = limiteFrentes; }
        public StatusAssinaturaSaas getStatusAssinatura() { return statusAssinatura; }
        public void setStatusAssinatura(StatusAssinaturaSaas statusAssinatura) { this.statusAssinatura = statusAssinatura; }
        public CicloCobrancaSaas getCicloCobranca() { return cicloCobranca; }
        public void setCicloCobranca(CicloCobrancaSaas cicloCobranca) { this.cicloCobranca = cicloCobranca; }
        public Instant getTrialInicioEm() { return trialInicioEm; }
        public void setTrialInicioEm(Instant trialInicioEm) { this.trialInicioEm = trialInicioEm; }
        public Instant getTrialExpiraEm() { return trialExpiraEm; }
        public void setTrialExpiraEm(Instant trialExpiraEm) { this.trialExpiraEm = trialExpiraEm; }
        public long getDiasRestantesTrial() { return diasRestantesTrial; }
        public void setDiasRestantesTrial(long diasRestantesTrial) { this.diasRestantesTrial = diasRestantesTrial; }
        public Instant getAssinaturaValidaAte() { return assinaturaValidaAte; }
        public void setAssinaturaValidaAte(Instant assinaturaValidaAte) { this.assinaturaValidaAte = assinaturaValidaAte; }
        public boolean isAcessoEscritaLiberado() { return acessoEscritaLiberado; }
        public void setAcessoEscritaLiberado(boolean acessoEscritaLiberado) { this.acessoEscritaLiberado = acessoEscritaLiberado; }
        public String getGateway() { return gateway; }
        public void setGateway(String gateway) { this.gateway = gateway; }
        public boolean isGatewayConfigurado() { return gatewayConfigurado; }
        public void setGatewayConfigurado(boolean gatewayConfigurado) { this.gatewayConfigurado = gatewayConfigurado; }
        public BigDecimal getMrrEstimado() { return mrrEstimado; }
        public void setMrrEstimado(BigDecimal mrrEstimado) { this.mrrEstimado = mrrEstimado; }
        public int getTotalFrentes() { return totalFrentes; }
        public void setTotalFrentes(int totalFrentes) { this.totalFrentes = totalFrentes; }
        public int getTotalUsuarios() { return totalUsuarios; }
        public void setTotalUsuarios(int totalUsuarios) { this.totalUsuarios = totalUsuarios; }
        public int getTotalEdicoes() { return totalEdicoes; }
        public void setTotalEdicoes(int totalEdicoes) { this.totalEdicoes = totalEdicoes; }
        public int getTotalCampistas() { return totalCampistas; }
        public void setTotalCampistas(int totalCampistas) { this.totalCampistas = totalCampistas; }
        public Instant getCriadoEm() { return criadoEm; }
        public void setCriadoEm(Instant criadoEm) { this.criadoEm = criadoEm; }
        public List<String> getFrentesNomes() { return frentesNomes; }
        public void setFrentesNomes(List<String> frentesNomes) { this.frentesNomes = frentesNomes; }
        public List<UsuarioResumoSuperAdminDto> getUsuarios() { return usuarios; }
        public void setUsuarios(List<UsuarioResumoSuperAdminDto> usuarios) { this.usuarios = usuarios; }
    }

    public static class ResumoPlataformaSuperAdminDto {
        private int totalParoquias;
        private int paroquiasAtivas;
        private int paroquiasEmTrial;
        private int paroquiasExpiradasOuInadimplentes;
        private int paroquiasCanceladas;
        private long totalUsuariosAtivos;
        private long totalFrentesCadastradas;
        private long totalEdicoesCriadas;
        private long totalCampistasPlataforma;
        private long totalServosPassaporte;
        private BigDecimal mrrTotalEstimado;
        private BigDecimal arrTotalProjetado;
        private List<ParoquiaSuperAdminDto> paroquias;

        public ResumoPlataformaSuperAdminDto() {
        }

        public ResumoPlataformaSuperAdminDto(
                int totalParoquias,
                int paroquiasAtivas,
                int paroquiasEmTrial,
                int paroquiasExpiradasOuInadimplentes,
                int paroquiasCanceladas,
                long totalUsuariosAtivos,
                long totalFrentesCadastradas,
                long totalEdicoesCriadas,
                long totalCampistasPlataforma,
                long totalServosPassaporte,
                BigDecimal mrrTotalEstimado,
                BigDecimal arrTotalProjetado,
                List<ParoquiaSuperAdminDto> paroquias
        ) {
            this.totalParoquias = totalParoquias;
            this.paroquiasAtivas = paroquiasAtivas;
            this.paroquiasEmTrial = paroquiasEmTrial;
            this.paroquiasExpiradasOuInadimplentes = paroquiasExpiradasOuInadimplentes;
            this.paroquiasCanceladas = paroquiasCanceladas;
            this.totalUsuariosAtivos = totalUsuariosAtivos;
            this.totalFrentesCadastradas = totalFrentesCadastradas;
            this.totalEdicoesCriadas = totalEdicoesCriadas;
            this.totalCampistasPlataforma = totalCampistasPlataforma;
            this.totalServosPassaporte = totalServosPassaporte;
            this.mrrTotalEstimado = mrrTotalEstimado;
            this.arrTotalProjetado = arrTotalProjetado;
            this.paroquias = paroquias;
        }

        public int getTotalParoquias() { return totalParoquias; }
        public void setTotalParoquias(int totalParoquias) { this.totalParoquias = totalParoquias; }
        public int getParoquiasAtivas() { return paroquiasAtivas; }
        public void setParoquiasAtivas(int paroquiasAtivas) { this.paroquiasAtivas = paroquiasAtivas; }
        public int getParoquiasEmTrial() { return paroquiasEmTrial; }
        public void setParoquiasEmTrial(int paroquiasEmTrial) { this.paroquiasEmTrial = paroquiasEmTrial; }
        public int getParoquiasExpiradasOuInadimplentes() { return paroquiasExpiradasOuInadimplentes; }
        public void setParoquiasExpiradasOuInadimplentes(int paroquiasExpiradasOuInadimplentes) { this.paroquiasExpiradasOuInadimplentes = paroquiasExpiradasOuInadimplentes; }
        public int getParoquiasCanceladas() { return paroquiasCanceladas; }
        public void setParoquiasCanceladas(int paroquiasCanceladas) { this.paroquiasCanceladas = paroquiasCanceladas; }
        public long getTotalUsuariosAtivos() { return totalUsuariosAtivos; }
        public void setTotalUsuariosAtivos(long totalUsuariosAtivos) { this.totalUsuariosAtivos = totalUsuariosAtivos; }
        public long getTotalFrentesCadastradas() { return totalFrentesCadastradas; }
        public void setTotalFrentesCadastradas(long totalFrentesCadastradas) { this.totalFrentesCadastradas = totalFrentesCadastradas; }
        public long getTotalEdicoesCriadas() { return totalEdicoesCriadas; }
        public void setTotalEdicoesCriadas(long totalEdicoesCriadas) { this.totalEdicoesCriadas = totalEdicoesCriadas; }
        public long getTotalCampistasPlataforma() { return totalCampistasPlataforma; }
        public void setTotalCampistasPlataforma(long totalCampistasPlataforma) { this.totalCampistasPlataforma = totalCampistasPlataforma; }
        public long getTotalServosPassaporte() { return totalServosPassaporte; }
        public void setTotalServosPassaporte(long totalServosPassaporte) { this.totalServosPassaporte = totalServosPassaporte; }
        public BigDecimal getMrrTotalEstimado() { return mrrTotalEstimado; }
        public void setMrrTotalEstimado(BigDecimal mrrTotalEstimado) { this.mrrTotalEstimado = mrrTotalEstimado; }
        public BigDecimal getArrTotalProjetado() { return arrTotalProjetado; }
        public void setArrTotalProjetado(BigDecimal arrTotalProjetado) { this.arrTotalProjetado = arrTotalProjetado; }
        public List<ParoquiaSuperAdminDto> getParoquias() { return paroquias; }
        public void setParoquias(List<ParoquiaSuperAdminDto> paroquias) { this.paroquias = paroquias; }
    }

    public static class GerenciarAssinaturaSaasRequest {
        private PlanoSaas plano;
        private StatusAssinaturaSaas statusAssinatura;
        private CicloCobrancaSaas cicloCobranca;
        private Integer adicionarDiasTrial;
        private Integer diasValidadeAssinatura;

        public GerenciarAssinaturaSaasRequest() {
        }

        public PlanoSaas getPlano() { return plano; }
        public void setPlano(PlanoSaas plano) { this.plano = plano; }
        public StatusAssinaturaSaas getStatusAssinatura() { return statusAssinatura; }
        public void setStatusAssinatura(StatusAssinaturaSaas statusAssinatura) { this.statusAssinatura = statusAssinatura; }
        public CicloCobrancaSaas getCicloCobranca() { return cicloCobranca; }
        public void setCicloCobranca(CicloCobrancaSaas cicloCobranca) { this.cicloCobranca = cicloCobranca; }
        public Integer getAdicionarDiasTrial() { return adicionarDiasTrial; }
        public void setAdicionarDiasTrial(Integer adicionarDiasTrial) { this.adicionarDiasTrial = adicionarDiasTrial; }
        public Integer getDiasValidadeAssinatura() { return diasValidadeAssinatura; }
        public void setDiasValidadeAssinatura(Integer diasValidadeAssinatura) { this.diasValidadeAssinatura = diasValidadeAssinatura; }
    }

    public static class AtualizarAssinaturaResponse {
        private boolean ok;
        private UUID paroquiaId;
        private StatusAssinaturaSaas statusAssinatura;
        private PlanoSaas plano;

        public AtualizarAssinaturaResponse() {
        }

        public AtualizarAssinaturaResponse(boolean ok, UUID paroquiaId, StatusAssinaturaSaas statusAssinatura, PlanoSaas plano) {
            this.ok = ok;
            this.paroquiaId = paroquiaId;
            this.statusAssinatura = statusAssinatura;
            this.plano = plano;
        }

        public boolean isOk() { return ok; }
        public void setOk(boolean ok) { this.ok = ok; }
        public UUID getParoquiaId() { return paroquiaId; }
        public void setParoquiaId(UUID paroquiaId) { this.paroquiaId = paroquiaId; }
        public StatusAssinaturaSaas getStatusAssinatura() { return statusAssinatura; }
        public void setStatusAssinatura(StatusAssinaturaSaas statusAssinatura) { this.statusAssinatura = statusAssinatura; }
        public PlanoSaas getPlano() { return plano; }
        public void setPlano(PlanoSaas plano) { this.plano = plano; }
    }

    @GetMapping("/resumo")
    @Transactional(readOnly = true)
    public ResponseEntity<ResumoPlataformaSuperAdminDto> obterResumoPlataforma() {
        tenantContext.exigirSuperAdmin();

        List<Paroquia> todasParoquias = paroquiaRepository.findAll().stream()
                .sorted(Comparator.comparing(
                        Paroquia::getCriadoEm,
                        Comparator.nullsLast(Comparator.reverseOrder())
                ))
                .toList();

        List<UsuarioDirecao> todosUsuarios = usuarioRepository.findAll();
        List<ModalidadeParoquia> todasFrentes = modalidadeRepository.findAll();
        List<Edicao> todasEdicoes = edicaoRepository.findAll();
        List<Campista> todosCampistas = campistaRepository.findAll();

        int ativas = 0;
        int emTrial = 0;
        int expiradasOuInadimplentes = 0;
        int canceladas = 0;
        BigDecimal mrrTotal = BigDecimal.ZERO;

        List<ParoquiaSuperAdminDto> paroquiasDtos = new ArrayList<>();

        for (Paroquia p : todasParoquias) {
            StatusAssinaturaSaas statusEfetivo = resolverStatusEfetivo(p);

            if (statusEfetivo == StatusAssinaturaSaas.ATIVA) {
                ativas++;
                mrrTotal = mrrTotal.add(calcularMrrParoquia(p));
            } else if (statusEfetivo == StatusAssinaturaSaas.TRIAL) {
                emTrial++;
            } else if (statusEfetivo == StatusAssinaturaSaas.CANCELADA) {
                canceladas++;
            } else {
                expiradasOuInadimplentes++;
            }

            List<ModalidadeParoquia> frentesDaParoquia = todasFrentes.stream()
                    .filter(f -> f.getParoquia() != null && p.getId().equals(f.getParoquia().getId()))
                    .toList();

            List<UsuarioDirecao> usuariosDaParoquia = todosUsuarios.stream()
                    .filter(u -> u.getParoquia() != null && p.getId().equals(u.getParoquia().getId()))
                    .toList();

            int qtdEdicoes = (int) todasEdicoes.stream()
                    .filter(e -> e.getParoquia() != null && p.getId().equals(e.getParoquia().getId()))
                    .count();

            int qtdCampistas = (int) todosCampistas.stream()
                    .filter(c -> c.getParoquia() != null && p.getId().equals(c.getParoquia().getId()))
                    .count();

            boolean gatewayOk = (p.getChavePix() != null && !p.getChavePix().isBlank())
                    || (p.getApiToken() != null && !p.getApiToken().isBlank());

            List<String> frentesNomes = frentesDaParoquia.stream()
                    .map(ModalidadeParoquia::getLabel)
                    .toList();

            List<UsuarioResumoSuperAdminDto> usuariosDtos = usuariosDaParoquia.stream()
                    .map(u -> new UsuarioResumoSuperAdminDto(
                            u.getId(),
                            u.getNome(),
                            u.getEmail(),
                            u.getModalidadeCodigo(),
                            Boolean.TRUE.equals(u.getAtivo())
                    ))
                    .toList();

            paroquiasDtos.add(new ParoquiaSuperAdminDto(
                    p.getId(),
                    p.getNome(),
                    p.getCidade(),
                    p.getDiocese(),
                    p.getPlano(),
                    p.getLimiteFrentes(),
                    statusEfetivo,
                    p.getCicloCobranca() != null ? p.getCicloCobranca() : CicloCobrancaSaas.ANUAL,
                    p.getTrialInicioEm(),
                    p.getTrialExpiraEm(),
                    p.getDiasRestantesTrial(),
                    p.getAssinaturaValidaAte(),
                    p.isAcessoEscritaLiberado(),
                    p.getGateway() != null ? p.getGateway() : "PIX_MANUAL",
                    gatewayOk,
                    statusEfetivo == StatusAssinaturaSaas.ATIVA ? calcularMrrParoquia(p) : BigDecimal.ZERO,
                    frentesDaParoquia.size(),
                    usuariosDaParoquia.size(),
                    qtdEdicoes,
                    qtdCampistas,
                    p.getCriadoEm(),
                    frentesNomes,
                    usuariosDtos
            ));
        }

        long usuariosAtivos = todosUsuarios.stream().filter(u -> Boolean.TRUE.equals(u.getAtivo())).count();
        long totalServos = pessoaRepository.count();
        BigDecimal arrTotal = mrrTotal.multiply(BigDecimal.valueOf(12)).setScale(2, RoundingMode.HALF_UP);

        return ResponseEntity.ok(new ResumoPlataformaSuperAdminDto(
                todasParoquias.size(),
                ativas,
                emTrial,
                expiradasOuInadimplentes,
                canceladas,
                usuariosAtivos,
                todasFrentes.size(),
                todasEdicoes.size(),
                todosCampistas.size(),
                totalServos,
                mrrTotal.setScale(2, RoundingMode.HALF_UP),
                arrTotal,
                paroquiasDtos
        ));
    }

    @PatchMapping("/paroquias/{paroquiaId}/assinatura")
    @Transactional
    public ResponseEntity<AtualizarAssinaturaResponse> atualizarAssinaturaParoquia(
            @PathVariable UUID paroquiaId,
            @RequestBody GerenciarAssinaturaSaasRequest req
    ) {
        tenantContext.exigirSuperAdmin();

        Paroquia paroquia = paroquiaRepository.findById(paroquiaId)
                .orElseThrow(() -> new IllegalArgumentException("Paróquia não encontrada."));

        if (req.getPlano() != null) {
            paroquia.setPlano(req.getPlano());
            paroquia.setLimiteFrentes(req.getPlano().getLimiteFrentes());
        }

        if (req.getCicloCobranca() != null) {
            paroquia.setCicloCobranca(req.getCicloCobranca());
        }

        if (req.getAdicionarDiasTrial() != null && req.getAdicionarDiasTrial() > 0) {
            Instant base = (paroquia.getTrialExpiraEm() != null && paroquia.getTrialExpiraEm().isAfter(Instant.now()))
                    ? paroquia.getTrialExpiraEm()
                    : Instant.now();
            if (paroquia.getTrialInicioEm() == null) {
                paroquia.setTrialInicioEm(Instant.now());
            }
            paroquia.setTrialExpiraEm(base.plus(req.getAdicionarDiasTrial(), ChronoUnit.DAYS));
            paroquia.setStatusAssinatura(StatusAssinaturaSaas.TRIAL);
        }

        if (req.getStatusAssinatura() != null) {
            paroquia.setStatusAssinatura(req.getStatusAssinatura());
            if (req.getStatusAssinatura() == StatusAssinaturaSaas.ATIVA) {
                int dias = (req.getDiasValidadeAssinatura() != null && req.getDiasValidadeAssinatura() > 0)
                        ? req.getDiasValidadeAssinatura()
                        : (paroquia.getCicloCobranca() == CicloCobrancaSaas.MENSAL ? 30 : 365);
                paroquia.setAssinaturaValidaAte(Instant.now().plus(dias, ChronoUnit.DAYS));
            } else if (req.getStatusAssinatura() == StatusAssinaturaSaas.TRIAL
                    && (paroquia.getTrialExpiraEm() == null || paroquia.getTrialExpiraEm().isBefore(Instant.now()))) {
                paroquia.iniciarTrialDe5Dias();
            }
        }

        paroquiaRepository.save(paroquia);

        return ResponseEntity.ok(new AtualizarAssinaturaResponse(
                true,
                paroquia.getId(),
                paroquia.getStatusAssinatura(),
                paroquia.getPlano()
        ));
    }

    private StatusAssinaturaSaas resolverStatusEfetivo(Paroquia p) {
        StatusAssinaturaSaas st = p.getStatusAssinatura();
        if (st == null) return StatusAssinaturaSaas.TRIAL;
        if (st == StatusAssinaturaSaas.TRIAL && p.getTrialExpiraEm() != null
                && Instant.now().isAfter(p.getTrialExpiraEm())) {
            return StatusAssinaturaSaas.TRIAL_EXPIRADO;
        }
        return st;
    }

    private BigDecimal calcularMrrParoquia(Paroquia p) {
        PlanoSaas plano = p.getPlano() != null ? p.getPlano() : PlanoSaas.PAROQUIA_COMPLETA;
        CicloCobrancaSaas ciclo = p.getCicloCobranca() != null ? p.getCicloCobranca() : CicloCobrancaSaas.ANUAL;
        boolean anual = ciclo == CicloCobrancaSaas.ANUAL;

        switch (plano) {
            case FRENTE_UNICA:
                return anual ? new BigDecimal("79.00") : new BigDecimal("99.00");
            case REDE_FORANIA:
                return anual ? new BigDecimal("379.00") : new BigDecimal("449.00");
            case PAROQUIA_COMPLETA:
            default:
                return anual ? new BigDecimal("189.00") : new BigDecimal("229.00");
        }
    }
}