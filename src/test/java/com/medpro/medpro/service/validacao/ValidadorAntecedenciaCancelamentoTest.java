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
import com.medpro.medpro.model.entity.Consulta;

class ValidadorAntecedenciaCancelamentoTest {

    private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2027, 3, 1, 10, 0);

    private final ValidadorAntecedenciaCancelamento validador = new ValidadorAntecedenciaCancelamento();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(validador, "clock", Clock.fixed(AGORA.atZone(SP).toInstant(), SP));
    }

    @Test
    void devePermitirComExatamente24Horas() {
        var consulta = new Consulta(null, null, AGORA.plusHours(24));
        assertThatCode(() -> validador.validar(consulta)).doesNotThrowAnyException();
    }

    @Test
    void deveRecusarCom23h59() {
        var consulta = new Consulta(null, null, AGORA.plusHours(23).plusMinutes(59));
        assertThatThrownBy(() -> validador.validar(consulta)).isInstanceOf(ValidacaoException.class)
                .hasMessage("Consulta somente pode ser cancelada com antecedência mínima de 24 horas!");
    }
}
