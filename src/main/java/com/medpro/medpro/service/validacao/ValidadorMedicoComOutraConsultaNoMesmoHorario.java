package com.medpro.medpro.service.validacao;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.dto.DadosAgendamentoConsulta;
import com.medpro.medpro.repository.ConsultaRepository;
import com.medpro.medpro.service.RegrasClinica;

@Component
@Order(6)
public class ValidadorMedicoComOutraConsultaNoMesmoHorario implements ValidadorAgendamentoDeConsulta {

    @Autowired
    private ConsultaRepository repository;

    @Override
    public void validar(DadosAgendamentoConsulta dados) {
        if (dados.idMedico() == null) {
            return;
        }
        var inicio = dados.data().minus(RegrasClinica.DURACAO_CONSULTA);
        var fim = dados.data().plus(RegrasClinica.DURACAO_CONSULTA);

        if (repository.medicoTemConsultaNoHorario(dados.idMedico(), inicio, fim)) {
            throw new ValidacaoException("Médico já possui outra consulta agendada nesse horário!");
        }
    }
}
