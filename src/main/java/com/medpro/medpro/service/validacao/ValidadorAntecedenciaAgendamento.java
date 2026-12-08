package com.medpro.medpro.service.validacao;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.dto.DadosAgendamentoConsulta;
import com.medpro.medpro.service.RegrasClinica;

@Component
@Order(2)
public class ValidadorAntecedenciaAgendamento implements ValidadorAgendamentoDeConsulta {

    @Autowired
    private Clock clock;

    @Override
    public void validar(DadosAgendamentoConsulta dados) {
        var agora = LocalDateTime.now(clock);
        var diferenca = Duration.between(agora, dados.data());

        if (diferenca.compareTo(RegrasClinica.ANTECEDENCIA_AGENDAMENTO) < 0) {
            throw new ValidacaoException("Consulta deve ser agendada com antecedência mínima de 30 minutos!");
        }
    }
}
