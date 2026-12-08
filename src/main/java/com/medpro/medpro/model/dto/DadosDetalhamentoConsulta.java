package com.medpro.medpro.model.dto;

import java.time.LocalDateTime;

import com.medpro.medpro.enums.MotivoCancelamento;
import com.medpro.medpro.model.entity.Consulta;

public record DadosDetalhamentoConsulta(Long id, Long idMedico, String nomeMedico, Long idPaciente,
        String nomePaciente, LocalDateTime data, boolean cancelada, MotivoCancelamento motivoCancelamento) {

    public DadosDetalhamentoConsulta(Consulta consulta) {
        this(consulta.getId(), consulta.getMedico().getId(), consulta.getMedico().getNome(),
                consulta.getPaciente().getId(), consulta.getPaciente().getNome(), consulta.getData(),
                consulta.isCancelada(), consulta.getMotivoCancelamento());
    }
}
