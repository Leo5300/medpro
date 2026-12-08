package com.medpro.medpro.model.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;

// idMedico e opcional: se vier null o sistema escolhe um medico livre
public record DadosAgendamentoConsulta(
        Long idMedico,
        @NotNull Long idPaciente,
        @NotNull LocalDateTime data) {
}
