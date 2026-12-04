package com.aquasense.config;

import java.time.ZoneId;

/**
 * Referência única de horário para dados e relatórios exibidos pelo AquaSense.
 */
public final class FusoHorarioConfig {

    public static final ZoneId BRASIL = ZoneId.of("America/Maceio");

    private FusoHorarioConfig() {
    }
}
