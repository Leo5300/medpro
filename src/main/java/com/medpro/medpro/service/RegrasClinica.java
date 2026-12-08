package com.medpro.medpro.service;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;

public final class RegrasClinica {

    public static final LocalTime ABERTURA = LocalTime.of(7, 0);
    public static final LocalTime FECHAMENTO = LocalTime.of(19, 0);
    public static final Duration DURACAO_CONSULTA = Duration.ofHours(1);
    public static final Duration ANTECEDENCIA_AGENDAMENTO = Duration.ofMinutes(30);
    public static final Duration ANTECEDENCIA_CANCELAMENTO = Duration.ofHours(24);
    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private RegrasClinica() {
    }
}
