package com.medpro.medpro.service.validacao;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.entity.Consulta;
import com.medpro.medpro.service.RegrasClinica;

@Component
@Order(2)
public class ValidadorAntecedenciaCancelamento implements ValidadorCancelamentoDeConsulta {

    @Autowired
    private Clock clock;

    @Override
    public void validar(Consulta consulta) {
        var agora = LocalDateTime.now(clock);
        var diferenca = Duration.between(agora, consulta.getData());

        if (diferenca.compareTo(RegrasClinica.ANTECEDENCIA_CANCELAMENTO) < 0) {
            throw new ValidacaoException("Consulta somente pode ser cancelada com antecedência mínima de 24 horas!");
        }
    }
}
