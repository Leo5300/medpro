package com.medpro.medpro.service.validacao;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.dto.DadosAgendamentoConsulta;
import com.medpro.medpro.repository.MedicoRepository;

@Component
@Order(4)
public class ValidadorMedicoAtivo implements ValidadorAgendamentoDeConsulta {

    @Autowired
    private MedicoRepository repository;

    @Override
    public void validar(DadosAgendamentoConsulta dados) {
        // medico opcional: se nao veio, o sorteio ja so pega ativos
        if (dados.idMedico() == null) {
            return;
        }
        if (!repository.existsByIdAndAtivoTrue(dados.idMedico())) {
            throw new ValidacaoException("Não é permitido agendar consulta com médico inativo!");
        }
    }
}
