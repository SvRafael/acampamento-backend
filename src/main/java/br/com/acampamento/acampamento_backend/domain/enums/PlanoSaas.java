package br.com.acampamento.acampamento_backend.domain.enums;

public enum PlanoSaas {
    FRENTE_UNICA(1),
    PAROQUIA_COMPLETA(null),
    REDE_FORANIA(null);

    private final Integer limiteFrentes;

    PlanoSaas(Integer limiteFrentes) {
        this.limiteFrentes = limiteFrentes;
    }

    public Integer getLimiteFrentes() {
        return limiteFrentes;
    }
}