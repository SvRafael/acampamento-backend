package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.*;
import br.com.acampamento.acampamento_backend.domain.enums.FuncaoEquipe;
import br.com.acampamento.acampamento_backend.domain.repository.*;
import br.com.acampamento.acampamento_backend.security.TenantContext;
import br.com.acampamento.acampamento_backend.util.CpfUtils;
import br.com.acampamento.acampamento_backend.web.dto.AcampamentoDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PassaporteService {

    private final PessoaRepository pessoaRepository;
    private final ParoquiaRepository paroquiaRepository;
    private final CampistaRepository campistaRepository;
    private final InscricaoEquipeRepository inscricaoEquipeRepository;
    private final EquipeConfigRepository equipeConfigRepository;
    private final TenantContext tenantContext;
    private final LinkEdicaoTokenService linkEdicaoTokenService;

    @Transactional(readOnly = true)
    public List<PessoaResponse> listarPessoasDaParoquiaAtiva() {
        UUID paroquiaId = tenantContext.getParoquiaId();
        return pessoaRepository.findAllByParoquiaId(paroquiaId).stream()
                .map(p -> toResponse(p, paroquiaId))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<PessoaResponse> buscarPorCpfPublico(String cpf) {
        String cpfLimpo = CpfUtils.limparDigitos(cpf);
        if (cpfLimpo.length() != 11) return Optional.empty();
        return pessoaRepository.findByCpf(cpfLimpo)
                .map(p -> toResponse(p, null));
    }

    @Transactional
    public Pessoa salvarOuAtualizarPassaporte(PessoaRequest req, UUID paroquiaIdVincular) {
        String cpfLimpo = CpfUtils.limparDigitos(req.cpf());
        if (cpfLimpo.length() != 11) {
            throw new IllegalArgumentException("CPF inválido. Informe os 11 dígitos.");
        }

        Pessoa pessoa = pessoaRepository.findByCpf(cpfLimpo)
                .orElseGet(() -> Pessoa.builder().cpf(cpfLimpo).build());

        pessoa.setNomeCompleto(req.nomeCompleto().trim());
        pessoa.setSexo(req.sexo().trim().toUpperCase());
        pessoa.setDataNascimento(req.dataNascimento());
        pessoa.setWhatsapp(req.whatsapp());
        pessoa.setTamanhoCamiseta(req.tamanhoCamiseta());
        pessoa.setInstagram(req.instagram());
        pessoa.setProfissao(req.profissao());
        pessoa.setTipoSanguineo(req.tipoSanguineo());
        pessoa.setAlergias(req.alergias());
        if (req.medicamentos() != null) {
            pessoa.setMedicamentos(new ArrayList<>(req.medicamentos()));
        }
        if (req.sacramentos() != null) pessoa.setSacramentos(new ArrayList<>(req.sacramentos()));
        if (req.cursosSantoAndre() != null) pessoa.setCursosSantoAndre(new ArrayList<>(req.cursosSantoAndre()));

        if (req.id() != null) {
            pessoa.definirModalidadesConcluidas(req.modalidadesConcluidas());
        } else if (req.modalidadesConcluidas() != null) {
            req.modalidadesConcluidas().forEach(pessoa::adicionarModalidadeConcluida);
        }

        if (req.historicoEquipes() != null) pessoa.setHistoricoEquipesLegado(new ArrayList<>(req.historicoEquipes()));
        pessoa.setTalentos(req.talentos());

        if (req.usoImagemAceito() != null) {
            pessoa.setUsoImagemAceito(req.usoImagemAceito());
        }
        pessoa.setLgpdAceito(req.lgpdAceito() == null || req.lgpdAceito());
        pessoa.setDataAceiteTermos(Instant.now());

        if (paroquiaIdVincular != null) {
            paroquiaRepository.findById(paroquiaIdVincular)
                    .ifPresent(par -> pessoa.getParoquiasVinculadas().add(par));
        }

        return pessoaRepository.save(pessoa);
    }

    @Transactional(readOnly = true)
    public PessoaResponse toResponse(Pessoa pessoa, UUID paroquiaReferenciaId) {
        HistoricoCompletoDto historico = montarHistoricoCompleto(pessoa, paroquiaReferenciaId);

        List<String> modalidadesConcluidas = pessoa.getModalidadesConcluidas() != null
                ? List.copyOf(pessoa.getModalidadesConcluidas())
                : List.of();
                
        List<Pessoa.MedicamentoItem> medicamentos = pessoa.getMedicamentos() != null
                ? List.copyOf(pessoa.getMedicamentos())
                : List.of();

        return new PessoaResponse(
                pessoa.getId(),
                CpfUtils.formatarCpf(pessoa.getCpf()),
                pessoa.getNomeCompleto(),
                pessoa.getSexo(),
                pessoa.getDataNascimento(),
                pessoa.getWhatsapp(),
                pessoa.getTamanhoCamiseta(),
                pessoa.getInstagram(),
                pessoa.getProfissao(),
                pessoa.getTipoSanguineo(),
                pessoa.getAlergias(),
                medicamentos,
                pessoa.getSacramentos(),
                pessoa.getCursosSantoAndre(),
                modalidadesConcluidas,
                pessoa.getHistoricoEquipesLegado(),
                pessoa.getTalentos(),
                pessoa.getUsoImagemAceito(),
                pessoa.getLgpdAceito(),
                historico
        );
    }

    private HistoricoCompletoDto montarHistoricoCompleto(Pessoa pessoa, UUID paroquiaReferenciaId) {
        List<HistoricoCampistaItemDto> comoCampista = campistaRepository.findByCpf(pessoa.getCpf()).stream()
                .map(c -> {
                    Edicao ed = c.getEdicao();
                    Paroquia par = ed.getParoquia();
                    boolean outra = paroquiaReferenciaId != null && !par.getId().equals(paroquiaReferenciaId);
                    return new HistoricoCampistaItemDto(
                            c.getId(),
                            ed.getId(),
                            ed.getNome(),
                            ed.getModalidadeCodigo(),
                            par.getId(),
                            par.getNome() + " (" + par.getCidade() + ")",
                            outra,
                            ed.getDataInicio(),
                            ed.getStatus(),
                            c.getNumeroInscricao()
                    );
                })
                .sorted(Comparator.comparing(HistoricoCampistaItemDto::dataInicio,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        List<HistoricoServoItemDto> comoServo = inscricaoEquipeRepository.findByPessoaId(pessoa.getId()).stream()
                .map(ie -> {
                    Edicao ed = ie.getEdicao();
                    Paroquia par = ed.getParoquia();
                    boolean outra = paroquiaReferenciaId != null && !par.getId().equals(paroquiaReferenciaId);

                    String nomeEquipe = "Aguardando divisão";
                    if (ie.getEquipeAlocada() != null && !ie.getEquipeAlocada().isBlank()) {
                        nomeEquipe = equipeConfigRepository
                                .findByParoquiaIdAndModalidadeCodigoAndCodigo(
                                        par.getId(), ed.getModalidadeCodigo(), ie.getEquipeAlocada())
                                .map(EquipeConfig::getNome)
                                .orElse(ie.getEquipeAlocada());
                    }

                    long faltas = ie.getPresencas() == null ? 0L
                            : ie.getPresencas().values().stream().filter("F"::equalsIgnoreCase).count();

                    return new HistoricoServoItemDto(
                            ie.getId(),
                            ed.getId(),
                            ed.getNome(),
                            ed.getModalidadeCodigo(),
                            par.getId(),
                            par.getNome() + " (" + par.getCidade() + ")",
                            outra,
                            ed.getDataInicio(),
                            ed.getStatus(),
                            ie.getEquipeAlocada(),
                            nomeEquipe,
                            ie.getFuncao(),
                            faltas
                    );
                })
                .sorted(Comparator.comparing(HistoricoServoItemDto::dataInicio,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        List<String> legado = pessoa.getHistoricoEquipesLegado() != null
                ? pessoa.getHistoricoEquipesLegado()
                : List.of();

        long totalCoordenacoes = comoServo.stream()
                .filter(s -> s.funcao() == FuncaoEquipe.COORDENADOR)
                .count();

        return new HistoricoCompletoDto(
                comoCampista,
                comoServo,
                legado,
                comoCampista.size(),
                comoServo.size() + legado.size(),
                totalCoordenacoes
        );
    }

    @Transactional(readOnly = true)
    public br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.ConsultaPassaportePublicoResponse
    consultarPorCpfPublicoMascarado(String cpf, String token) {
        String cpfLimpo = CpfUtils.limparDigitos(cpf);
        if (cpfLimpo.length() != 11) {
            return new br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.ConsultaPassaportePublicoResponse(
                    false, false, null, null, null
            );
        }

        return pessoaRepository.findByCpf(cpfLimpo)
                .map(p -> {
                    boolean podeEditar = linkEdicaoTokenService.validarTokenCpf(cpfLimpo, token);
                    return new br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.ConsultaPassaportePublicoResponse(
                            true,
                            podeEditar,
                            linkEdicaoTokenService.mascararNome(p.getNomeCompleto()),
                            linkEdicaoTokenService.mascararCpf(cpfLimpo),
                            podeEditar ? toResponse(p, null) : null
                    );
                })
                .orElseGet(() -> new br.com.acampamento.acampamento_backend.web.dto.OperacaoFinalDtos.ConsultaPassaportePublicoResponse(
                        false, false, null, null, null
                ));
    }

    @Transactional(readOnly = true)
    public String gerarTokenAtualizacaoParaPessoa(UUID pessoaId) {
        Pessoa pessoa = pessoaRepository.findById(pessoaId)
                .orElseThrow(() -> new IllegalArgumentException("Pessoa não encontrada no Passaporte Único."));
        return linkEdicaoTokenService.gerarTokenCpf(pessoa.getCpf());
    }

    @Transactional
    public Pessoa salvarOuVincularPassaportePublico(
            PessoaRequest req,
            UUID paroquiaIdVincular,
            String tokenEdicao,
            boolean bloquearSeJaNaParoquia
    ) {
        String cpfLimpo = CpfUtils.limparDigitos(req.cpf());
        if (cpfLimpo.length() != 11) {
            throw new IllegalArgumentException("CPF inválido. Informe os 11 dígitos.");
        }

        Optional<Pessoa> existenteOpt = pessoaRepository.findByCpf(cpfLimpo);
        if (existenteOpt.isPresent()) {
            Pessoa existente = existenteOpt.get();
            boolean tokenValido = linkEdicaoTokenService.validarTokenCpf(cpfLimpo, tokenEdicao);

            if (!tokenValido) {
                boolean jaNaParoquia = paroquiaIdVincular != null
                        && existente.getParoquiasVinculadas().stream()
                                .anyMatch(p -> p.getId().equals(paroquiaIdVincular));

                if (bloquearSeJaNaParoquia && jaNaParoquia) {
                    throw new IllegalStateException(
                            "Este CPF já está cadastrado no Banco Geral de Servos desta paróquia. " +
                            "Para atualizar seus dados, solicite o link de edição à coordenação."
                    );
                }

                // Não sobrescreve os dados cadastrais já salvos sem o link assinado da direção;
                // apenas vincula a paróquia se ainda não estiver vinculada.
                if (paroquiaIdVincular != null && !jaNaParoquia) {
                    paroquiaRepository.findById(paroquiaIdVincular)
                            .ifPresent(par -> existente.getParoquiasVinculadas().add(par));
                    return pessoaRepository.save(existente);
                }
                return existente;
            }
        }

        return salvarOuAtualizarPassaporte(req, paroquiaIdVincular);
    }
}