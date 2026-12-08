package com.medpro.medpro.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medpro.medpro.infra.exception.ValidacaoException;
import com.medpro.medpro.model.dto.DadosAgendamentoConsulta;
import com.medpro.medpro.model.dto.DadosCancelamentoConsulta;
import com.medpro.medpro.model.dto.DadosDetalhamentoConsulta;
import com.medpro.medpro.model.entity.Consulta;
import com.medpro.medpro.model.entity.Medico;
import com.medpro.medpro.repository.ConsultaRepository;
import com.medpro.medpro.repository.MedicoRepository;
import com.medpro.medpro.repository.PacienteRepository;
import com.medpro.medpro.service.validacao.ValidadorAgendamentoDeConsulta;
import com.medpro.medpro.service.validacao.ValidadorCancelamentoDeConsulta;

import jakarta.persistence.EntityNotFoundException;

@Service
@SuppressWarnings("null")
public class ConsultaService {

    @Autowired
    private ConsultaRepository consultaRepository;

    @Autowired
    private MedicoRepository medicoRepository;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private List<ValidadorAgendamentoDeConsulta> validadoresAgendamento;

    @Autowired
    private List<ValidadorCancelamentoDeConsulta> validadoresCancelamento;

    @Transactional
    public DadosDetalhamentoConsulta agendar(DadosAgendamentoConsulta dados) {
        var paciente = pacienteRepository.findById(dados.idPaciente())
                .orElseThrow(() -> new EntityNotFoundException("Paciente não encontrado"));
        if (dados.idMedico() != null && !medicoRepository.existsById(dados.idMedico())) {
            throw new EntityNotFoundException("Médico não encontrado");
        }

        validadoresAgendamento.forEach(v -> v.validar(dados));

        var medico = escolherMedico(dados);
        var consulta = new Consulta(medico, paciente, dados.data());
        consultaRepository.save(consulta);

        return new DadosDetalhamentoConsulta(consulta);
    }

    @Transactional
    public void cancelar(DadosCancelamentoConsulta dados) {
        var consulta = consultaRepository.findById(dados.idConsulta())
                .orElseThrow(() -> new EntityNotFoundException("Consulta não encontrada"));

        validadoresCancelamento.forEach(v -> v.validar(consulta));

        consulta.cancelar(dados.motivo());
    }

    private Medico escolherMedico(DadosAgendamentoConsulta dados) {
        if (dados.idMedico() != null) {
            return medicoRepository.getReferenceById(dados.idMedico());
        }

        LocalDateTime data = dados.data();
        var livres = medicoRepository.medicosLivresNoHorario(
                data.minus(RegrasClinica.DURACAO_CONSULTA), data.plus(RegrasClinica.DURACAO_CONSULTA));
        if (livres.isEmpty()) {
            throw new ValidacaoException("Não há médico disponível nessa data/hora!");
        }
        return livres.get(ThreadLocalRandom.current().nextInt(livres.size()));
    }
}
