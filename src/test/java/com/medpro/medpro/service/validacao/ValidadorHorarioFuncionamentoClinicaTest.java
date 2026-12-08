package com.medpro.medpro.service.validacao;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.dto.DadosAgendamentoConsulta;

class ValidadorHorarioFuncionamentoClinicaTest {

    private final ValidadorHorarioFuncionamentoClinica validador = new ValidadorHorarioFuncionamentoClinica();

    // 2027-03-01 e uma segunda, 2027-03-06 sabado, 2027-03-07 domingo
    @ParameterizedTest
    @ValueSource(strings = { "2027-03-01T07:00", "2027-03-01T10:00", "2027-03-01T18:00", "2027-03-06T07:00",
            "2027-03-06T18:00" })
    void devePermitirHorariosDentroDoFuncionamento(String data) {
        var dados = new DadosAgendamentoConsulta(1L, 1L, LocalDateTime.parse(data));
        assertThatCode(() -> validador.validar(dados)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = { "2027-03-01T06:59", "2027-03-01T18:01", "2027-03-01T18:30", "2027-03-01T19:00",
            "2027-03-01T23:30", "2027-03-07T10:00", "2027-03-07T07:00" })
    void deveRecusarHorariosForaDoFuncionamento(String data) {
        var dados = new DadosAgendamentoConsulta(1L, 1L, LocalDateTime.parse(data));
        assertThatThrownBy(() -> validador.validar(dados))
                .isInstanceOf(ValidacaoException.class)
                .hasMessageContaining("horário de funcionamento");
    }
}
