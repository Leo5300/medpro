package com.medpro.medpro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.medpro.medpro.enums.MotivoCancelamento;
import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.dto.DadosAgendamentoConsulta;
import com.medpro.medpro.model.dto.DadosCancelamentoConsulta;
import com.medpro.medpro.model.entity.Consulta;
import com.medpro.medpro.model.entity.Medico;
import com.medpro.medpro.model.entity.Paciente;
import com.medpro.medpro.repository.ConsultaRepository;
import com.medpro.medpro.repository.MedicoRepository;
import com.medpro.medpro.repository.PacienteRepository;
import com.medpro.medpro.service.validacao.ValidadorAgendamentoDeConsulta;
import com.medpro.medpro.service.validacao.ValidadorCancelamentoDeConsulta;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class ConsultaServiceTest {

    private static final LocalDateTime DATA = LocalDateTime.of(2027, 3, 1, 10, 0);

    @Mock
    private ConsultaRepository consultaRepository;
    @Mock
    private MedicoRepository medicoRepository;
    @Mock
    private PacienteRepository pacienteRepository;
    @Mock
    private ValidadorAgendamentoDeConsulta validadorAgendamento;
    @Mock
    private ValidadorCancelamentoDeConsulta validadorCancelamento;

    private ConsultaService service;
    private Paciente paciente;

    @BeforeEach
    void setUp() {
        service = new ConsultaService();
        ReflectionTestUtils.setField(service, "consultaRepository", consultaRepository);
        ReflectionTestUtils.setField(service, "medicoRepository", medicoRepository);
        ReflectionTestUtils.setField(service, "pacienteRepository", pacienteRepository);
        ReflectionTestUtils.setField(service, "validadoresAgendamento", List.of(validadorAgendamento));
        ReflectionTestUtils.setField(service, "validadoresCancelamento", List.of(validadorCancelamento));
        paciente = new Paciente(1L, "Carla Mendes", "carla@email.com", "16999998888", "12345678901", null, true);
    }

    private Medico medico(long id, String nome) {
        return new Medico(id, nome, nome + "@medpro.com", "16999990001", "123456", null, null, true);
    }

    @Test
    void deveAgendarComMedicoInformado() {
        var dados = new DadosAgendamentoConsulta(2L, 1L, DATA);
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(medicoRepository.existsById(2L)).thenReturn(true);
        when(medicoRepository.getReferenceById(2L)).thenReturn(medico(2L, "Ana Souza"));

        var resultado = service.agendar(dados);

        verify(validadorAgendamento).validar(dados);
        verify(consultaRepository).save(any(Consulta.class));
        assertThat(resultado.idMedico()).isEqualTo(2L);
        assertThat(resultado.cancelada()).isFalse();
    }

    @Test
    void deveSortearMedicoLivreQuandoNaoInformado() {
        var dados = new DadosAgendamentoConsulta(null, 1L, DATA);
        var livres = List.of(medico(3L, "Bruno Lima"), medico(4L, "Leonardo Malheiros"));
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(medicoRepository.medicosLivresNoHorario(DATA.minusHours(1), DATA.plusHours(1))).thenReturn(livres);

        var resultado = service.agendar(dados);

        assertThat(resultado.idMedico()).isIn(3L, 4L);
    }

    @Test
    void deveRecusarQuandoNaoHaMedicoDisponivel() {
        var dados = new DadosAgendamentoConsulta(null, 1L, DATA);
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(medicoRepository.medicosLivresNoHorario(any(), any())).thenReturn(List.of());

        assertThatThrownBy(() -> service.agendar(dados)).isInstanceOf(ValidacaoException.class)
                .hasMessage("Não há médico disponível nessa data/hora!");
        verify(consultaRepository, never()).save(any());
    }

    @Test
    void pacienteInexistenteDeveDar404() {
        when(pacienteRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.agendar(new DadosAgendamentoConsulta(null, 99L, DATA)))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void erroDeValidacaoNaoSalvaConsulta() {
        var dados = new DadosAgendamentoConsulta(null, 1L, DATA);
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        org.mockito.Mockito.doThrow(new ValidacaoException("erro")).when(validadorAgendamento).validar(dados);

        assertThatThrownBy(() -> service.agendar(dados)).isInstanceOf(ValidacaoException.class);
        verify(consultaRepository, never()).save(any());
    }

    @Test
    void deveCancelarConsulta() {
        var consulta = new Consulta(medico(2L, "Ana Souza"), paciente, DATA);
        when(consultaRepository.findById(5L)).thenReturn(Optional.of(consulta));

        service.cancelar(new DadosCancelamentoConsulta(5L, MotivoCancelamento.MEDICO_CANCELOU));

        verify(validadorCancelamento).validar(consulta);
        assertThat(consulta.isCancelada()).isTrue();
        assertThat(consulta.getMotivoCancelamento()).isEqualTo(MotivoCancelamento.MEDICO_CANCELOU);
    }

    @Test
    void cancelarConsultaInexistenteDeveDar404() {
        when(consultaRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.cancelar(new DadosCancelamentoConsulta(99L, MotivoCancelamento.OUTROS)))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
