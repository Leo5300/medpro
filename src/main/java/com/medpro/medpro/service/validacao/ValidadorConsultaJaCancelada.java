package com.medpro.medpro.service.validacao;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.entity.Consulta;

@Component
@Order(1)
public class ValidadorConsultaJaCancelada implements ValidadorCancelamentoDeConsulta {

    @Override
    public void validar(Consulta consulta) {
        if (consulta.isCancelada()) {
            throw new ValidacaoException("Consulta já foi cancelada!");
        }
    }
}
