package com.medpro.medpro.infra;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.medpro.medpro.service.RegrasClinica;

// o Render roda em UTC, entao o "agora" das regras sempre usa o fuso de Sao Paulo
@Configuration
public class RelogioConfiguration {

    @Bean
    public Clock clock() {
        return Clock.system(RegrasClinica.FUSO);
    }
}
