package com.medpro.medpro.service.validacao;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.dto.DadosAgendamentoConsulta;

class ValidadorAntecedenciaAgendamentoTest {

    private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2027, 3, 1, 10, 0);

    private final ValidadorAntecedenciaAgendamento validador = new ValidadorAntecedenciaAgendamento();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(validador, "clock", Clock.fixed(AGORA.atZone(SP).toInstant(), SP));
    }

    @Test
    void devePermitirComExatamente30Minutos() {
        var dados = new DadosAgendamentoConsulta(null, 1L, AGORA.plusMinutes(30));
        assertThatCode(() -> validador.validar(dados)).doesNotThrowAnyException();
    }

    @Test
    void deveRecusarCom29Minutos() {
        var dados = new DadosAgendamentoConsulta(null, 1L, AGORA.plusMinutes(29));
        assertThatThrownBy(() -> validador.validar(dados)).isInstanceOf(ValidacaoException.class)
                .hasMessage("Consulta deve ser agendada com antecedência mínima de 30 minutos!");
    }

    @Test
    void deveRecusarDataNoPassado() {
        var dados = new DadosAgendamentoConsulta(null, 1L, AGORA.minusDays(1));
        assertThatThrownBy(() -> validador.validar(dados)).isInstanceOf(ValidacaoException.class);
    }
}
