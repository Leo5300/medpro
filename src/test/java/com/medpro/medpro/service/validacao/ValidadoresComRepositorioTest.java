package com.medpro.medpro.service.validacao;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.dto.DadosAgendamentoConsulta;
import com.medpro.medpro.repository.ConsultaRepository;
import com.medpro.medpro.repository.MedicoRepository;
import com.medpro.medpro.repository.PacienteRepository;

@ExtendWith(MockitoExtension.class)
class ValidadoresComRepositorioTest {

    private static final LocalDateTime DATA = LocalDateTime.of(2027, 3, 1, 10, 0);

    @Mock
    private PacienteRepository pacienteRepository;
    @Mock
    private MedicoRepository medicoRepository;
    @Mock
    private ConsultaRepository consultaRepository;

    @InjectMocks
    private ValidadorPacienteAtivo pacienteAtivo;
    @InjectMocks
    private ValidadorMedicoAtivo medicoAtivo;
    @InjectMocks
    private ValidadorPacienteSemOutraConsultaNoDia pacienteSemOutraConsulta;
    @InjectMocks
    private ValidadorMedicoComOutraConsultaNoMesmoHorario medicoSemConflito;

    @Test
    void pacienteInativoDeveSerRecusado() {
        when(pacienteRepository.existsByIdAndAtivoTrue(1L)).thenReturn(false);
        assertThatThrownBy(() -> pacienteAtivo.validar(new DadosAgendamentoConsulta(2L, 1L, DATA)))
                .isInstanceOf(ValidacaoException.class)
                .hasMessage("Não é permitido agendar consulta com paciente inativo!");
    }

    @Test
    void pacienteAtivoDevePassar() {
        when(pacienteRepository.existsByIdAndAtivoTrue(1L)).thenReturn(true);
        assertThatCode(() -> pacienteAtivo.validar(new DadosAgendamentoConsulta(2L, 1L, DATA)))
                .doesNotThrowAnyException();
    }

    @Test
    void medicoInativoDeveSerRecusado() {
        when(medicoRepository.existsByIdAndAtivoTrue(2L)).thenReturn(false);
        assertThatThrownBy(() -> medicoAtivo.validar(new DadosAgendamentoConsulta(2L, 1L, DATA)))
                .isInstanceOf(ValidacaoException.class)
                .hasMessage("Não é permitido agendar consulta com médico inativo!");
    }

    @Test
    void medicoNaoInformadoNaoValidaAtivo() {
        assertThatCode(() -> medicoAtivo.validar(new DadosAgendamentoConsulta(null, 1L, DATA)))
                .doesNotThrowAnyException();
        verifyNoInteractions(medicoRepository);
    }

    @Test
    void pacienteComOutraConsultaNoDiaDeveSerRecusado() {
        var inicioDia = LocalDateTime.of(2027, 3, 1, 0, 0);
        when(consultaRepository.pacienteTemConsultaNoDia(1L, inicioDia, inicioDia.plusDays(1))).thenReturn(true);
        assertThatThrownBy(() -> pacienteSemOutraConsulta.validar(new DadosAgendamentoConsulta(2L, 1L, DATA)))
                .isInstanceOf(ValidacaoException.class)
                .hasMessage("Paciente já possui uma consulta agendada neste dia!");
    }

    @Test
    void pacienteSemConsultaNoDiaDevePassar() {
        when(consultaRepository.pacienteTemConsultaNoDia(any(), any(), any())).thenReturn(false);
        assertThatCode(() -> pacienteSemOutraConsulta.validar(new DadosAgendamentoConsulta(2L, 1L, DATA)))
                .doesNotThrowAnyException();
    }

    @Test
    void medicoComConsultaSobrepostaDeveSerRecusado() {
        // consulta nova as 10:30 conflita com uma das 10:00 (janela 09:30 - 11:30)
        var data = DATA.plusMinutes(30);
        when(consultaRepository.medicoTemConsultaNoHorario(2L, data.minusHours(1), data.plusHours(1))).thenReturn(true);
        assertThatThrownBy(() -> medicoSemConflito.validar(new DadosAgendamentoConsulta(2L, 1L, data)))
                .isInstanceOf(ValidacaoException.class)
                .hasMessage("Médico já possui outra consulta agendada nesse horário!");
        verify(consultaRepository).medicoTemConsultaNoHorario(2L, LocalDateTime.of(2027, 3, 1, 9, 30),
                LocalDateTime.of(2027, 3, 1, 11, 30));
    }

    @Test
    void medicoLivreDevePassar() {
        when(consultaRepository.medicoTemConsultaNoHorario(any(), any(), any())).thenReturn(false);
        assertThatCode(() -> medicoSemConflito.validar(new DadosAgendamentoConsulta(2L, 1L, DATA)))
                .doesNotThrowAnyException();
    }

    @Test
    void medicoNaoInformadoNaoValidaConflito() {
        assertThatCode(() -> medicoSemConflito.validar(new DadosAgendamentoConsulta(null, 1L, DATA)))
                .doesNotThrowAnyException();
        verifyNoInteractions(consultaRepository);
    }
}
