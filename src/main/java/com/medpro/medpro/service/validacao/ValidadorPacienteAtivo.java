package com.medpro.medpro.service.validacao;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.dto.DadosAgendamentoConsulta;
import com.medpro.medpro.repository.PacienteRepository;

@Component
@Order(3)
public class ValidadorPacienteAtivo implements ValidadorAgendamentoDeConsulta {

    @Autowired
    private PacienteRepository repository;

    @Override
    public void validar(DadosAgendamentoConsulta dados) {
        if (!repository.existsByIdAndAtivoTrue(dados.idPaciente())) {
            throw new ValidacaoException("Não é permitido agendar consulta com paciente inativo!");
        }
    }
}
