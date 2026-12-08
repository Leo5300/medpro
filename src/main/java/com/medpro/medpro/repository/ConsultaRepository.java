package com.medpro.medpro.repository;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.medpro.medpro.model.entity.Consulta;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    // canceladas nao contam (motivoCancelamento is null)
    @Query("""
            select count(c) > 0 from Consulta c
            where c.paciente.id = :idPaciente
            and c.data >= :inicioDia and c.data < :fimDia
            and c.motivoCancelamento is null
            """)
    boolean pacienteTemConsultaNoDia(@Param("idPaciente") Long idPaciente,
            @Param("inicioDia") LocalDateTime inicioDia, @Param("fimDia") LocalDateTime fimDia);

    // como toda consulta dura 1h, conflita qualquer consulta que comece entre data-1h e data+1h
    @Query("""
            select count(c) > 0 from Consulta c
            where c.medico.id = :idMedico
            and c.data > :inicio and c.data < :fim
            and c.motivoCancelamento is null
            """)
    boolean medicoTemConsultaNoHorario(@Param("idMedico") Long idMedico,
            @Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim);

    @Override
    @EntityGraph(attributePaths = { "paciente", "medico" })
    Page<Consulta> findAll(Pageable paginacao);
}
