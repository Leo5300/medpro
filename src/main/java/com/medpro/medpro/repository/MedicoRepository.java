package com.medpro.medpro.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.medpro.medpro.model.entity.Medico;

public interface MedicoRepository extends JpaRepository<Medico, Long> {

    Page<Medico> findAllByAtivoTrue(Pageable paginacao);

    boolean existsByIdAndAtivoTrue(Long id);

    @Query("""
            select m from Medico m
            where m.ativo = true
            and not exists (
                select c from Consulta c
                where c.medico = m
                and c.data > :inicio and c.data < :fim
                and c.motivoCancelamento is null
            )
            """)
    List<Medico> medicosLivresNoHorario(@Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim);
}
