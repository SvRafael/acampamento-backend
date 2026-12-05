package br.com.acampamento.acampamento_backend.service;

import br.com.acampamento.acampamento_backend.domain.entity.EquipeConfig;
import br.com.acampamento.acampamento_backend.domain.entity.Paroquia;
import br.com.acampamento.acampamento_backend.domain.repository.EquipeConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class EquipePadraoSeedHelper {

    private final EquipeConfigRepository equipeConfigRepository;

    private record DefinicaoEquipe(String codigo, String nome, String icone) {}

    private static final List<DefinicaoEquipe> EQUIPES_14 = List.of(
            new DefinicaoEquipe("ANJOS", "Anjos", "mdi-account-heart"),
            new DefinicaoEquipe("COMUNICACAO", "Comunicação", "mdi-camera"),
            new DefinicaoEquipe("COZINHA", "Cozinha", "mdi-silverware-fork-knife"),
            new DefinicaoEquipe("EVANGELIZACAO", "Evangelização", "mdi-book-cross"),
            new DefinicaoEquipe("EXTERNA", "Externa", "mdi-car-multiple"),
            new DefinicaoEquipe("BEM_ESTAR", "Bem Estar", "mdi-broom"),
            new DefinicaoEquipe("LOGISTICA", "Logística", "mdi-truck-delivery"),
            new DefinicaoEquipe("MANUTENCAO", "Manutenção", "mdi-tools"),
            new DefinicaoEquipe("MUSICA", "Música", "mdi-music"),
            new DefinicaoEquipe("PAI_E_MAE", "Pai e Mãe", "mdi-human-male-female-child"),
            new DefinicaoEquipe("RECREACAO", "Recreação", "mdi-controller"),
            new DefinicaoEquipe("SECRETARIA", "Secretaria", "mdi-file-document-edit")
    );

    public void criarEquipesPadraoSeVazio(Paroquia paroquia, String modalidadeCodigo) {
        var existentes = equipeConfigRepository.findByParoquiaIdAndModalidadeCodigoOrderByOrdemAsc(
                paroquia.getId(), modalidadeCodigo
        );
        if (!existentes.isEmpty()) return;

        for (int i = 0; i < EQUIPES_14.size(); i++) {
            DefinicaoEquipe def = EQUIPES_14.get(i);
            equipeConfigRepository.save(EquipeConfig.builder()
                    .paroquia(paroquia)
                    .modalidadeCodigo(modalidadeCodigo)
                    .codigo(def.codigo())
                    .nome(def.nome())
                    .icone(def.icone())
                    .ordem(i + 1)
                    .build());
        }
    }
}