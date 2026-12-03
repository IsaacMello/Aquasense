package com.aquasense.model;

/**
 * Status visual do tanque no mapa, a partir do score de qualidade
 * e da idade da última leitura LoRa.
 */
public enum StatusTanque {
    VERDE("Excelente", "Água em boas condições", "#3ddc97", 81, 100),
    AMARELO("Atenção", "Valores próximos do limite", "#f0b429", 61, 80),
    LARANJA("Alerta", "Qualidade abaixo do ideal", "#f4845f", 41, 60),
    VERMELHO("Crítico", "Requer intervenção", "#ff6b6b", 0, 40),
    OFFLINE("Offline", "LoRa sem envio há mais de 30 minutos", "#64748b", -1, -1),
    CINZA("Sem dados", "Nenhuma leitura no banco", "#8fb6c0", -1, -1);

    /** Tempo máximo sem leitura para considerar o nó online. */
    public static final long TIMEOUT_SEGUNDOS = 30 * 60;

    private final String rotulo;
    private final String descricao;
    private final String cor;
    private final int min;
    private final int max;

    StatusTanque(String rotulo, String descricao, String cor, int min, int max) {
        this.rotulo = rotulo;
        this.descricao = descricao;
        this.cor = cor;
        this.min = min;
        this.max = max;
    }

    public String getRotulo() { return rotulo; }
    public String getDescricao() { return descricao; }
    public String getCor() { return cor; }

    public static StatusTanque fromScore(Integer score) {
        if (score == null) {
            return CINZA;
        }
        int valor = Math.max(0, Math.min(100, score));
        for (StatusTanque s : values()) {
            if (s == CINZA || s == OFFLINE) {
                continue;
            }
            if (valor >= s.min && valor <= s.max) {
                return s;
            }
        }
        return VERMELHO;
    }

    /**
     * Resolve status: sem leitura → cinza; leitura velha → offline; senão → qualidade.
     */
    public static StatusTanque resolver(Integer score, Long tsUnix) {
        if (tsUnix == null || tsUnix <= 0) {
            return CINZA;
        }
        long epochSec = tsUnix > 10_000_000_000L ? tsUnix / 1000 : tsUnix;
        long agora = java.time.Instant.now().getEpochSecond();
        if (agora - epochSec > TIMEOUT_SEGUNDOS) {
            return OFFLINE;
        }
        return fromScore(score);
    }
}
