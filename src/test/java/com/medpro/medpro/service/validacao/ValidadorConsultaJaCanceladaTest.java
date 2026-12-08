package com.medpro.medpro.service.validacao;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.medpro.medpro.enums.MotivoCancelamento;
import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.entity.Consulta;

class ValidadorConsultaJaCanceladaTest {

    private final ValidadorConsultaJaCancelada validador = new ValidadorConsultaJaCancelada();

    @Test
    void devePermitirConsultaAtiva() {
        var consulta = new Consulta(null, null, LocalDateTime.now().plusDays(5));
        assertThatCode(() -> validador.validar(consulta)).doesNotThrowAnyException();
    }

    @Test
    void deveRecusarConsultaJaCancelada() {
        var consulta = new Consulta(null, null, LocalDateTime.now().plusDays(5));
        consulta.cancelar(MotivoCancelamento.OUTROS);
        assertThatThrownBy(() -> validador.validar(consulta)).isInstanceOf(ValidacaoException.class)
                .hasMessage("Consulta já foi cancelada!");
    }
}
