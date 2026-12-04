-- Tabela de persistência LoRa (escrita pelo gateway; lida pelo AquaSense)
-- Colunas alinhadas ao JSON: {"id","ts","at","ah","wt","ph","tds","tu","rn"}

CREATE TABLE IF NOT EXISTS leitura (
    seq BIGINT AUTO_INCREMENT PRIMARY KEY,
    id  VARCHAR(32) NOT NULL,
    ts  BIGINT NOT NULL,
    at  DOUBLE,
    ah  DOUBLE,
    wt  DOUBLE,
    ph  DOUBLE,
    tds DOUBLE,
    tu  DOUBLE,
    rn  DOUBLE,
    INDEX idx_leitura_ts (ts),
    INDEX idx_leitura_node (id)
);

-- Exemplo de insert (gateway LoRa):
-- INSERT INTO leitura (id, ts, at, ah, wt, ph, tds, tu, rn)
-- VALUES ('N1', 1785331440, NULL, NULL, 28.1, 7.42, 412, 24.8, 378);
