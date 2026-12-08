package com.medpro.medpro.service.validacao;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.dto.DadosAgendamentoConsulta;
import com.medpro.medpro.repository.ConsultaRepository;

@Component
@Order(5)
public class ValidadorPacienteSemOutraConsultaNoDia implements ValidadorAgendamentoDeConsulta {

    @Autowired
    private ConsultaRepository repository;

    @Override
    public void validar(DadosAgendamentoConsulta dados) {
        var inicioDia = dados.data().toLocalDate().atStartOfDay();
        var fimDia = inicioDia.plusDays(1);

        if (repository.pacienteTemConsultaNoDia(dados.idPaciente(), inicioDia, fimDia)) {
            throw new ValidacaoException("Paciente já possui uma consulta agendada neste dia!");
        }
    }
}
