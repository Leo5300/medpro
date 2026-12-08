package com.medpro.medpro.service.validacao;

import java.time.DayOfWeek;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.dto.DadosAgendamentoConsulta;
import com.medpro.medpro.service.RegrasClinica;

@Component
@Order(1)
public class ValidadorHorarioFuncionamentoClinica implements ValidadorAgendamentoDeConsulta {

    @Override
    public void validar(DadosAgendamentoConsulta dados) {
        var data = dados.data();
        var domingo = data.getDayOfWeek() == DayOfWeek.SUNDAY;
        var inicio = data.toLocalTime();
        var fim = data.plus(RegrasClinica.DURACAO_CONSULTA);

        // a consulta precisa terminar ate as 19h, entao o ultimo horario e 18h
        var antesDaAbertura = inicio.isBefore(RegrasClinica.ABERTURA);
        var depoisDoFechamento = !fim.toLocalDate().equals(data.toLocalDate())
                || fim.toLocalTime().isAfter(RegrasClinica.FECHAMENTO);

        if (domingo || antesDaAbertura || depoisDoFechamento) {
            throw new ValidacaoException(
                    "Consulta fora do horário de funcionamento da clínica (segunda a sábado, das 07:00 às 19:00)!");
        }
    }
}
