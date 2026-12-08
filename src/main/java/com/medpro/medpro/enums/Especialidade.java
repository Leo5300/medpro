package com.medpro.medpro.enums;

import com.fasterxml.jackson.annotation.JsonAlias;

public enum Especialidade {
    CARDIOLOGIA,
    DERMATOLOGIA,
    @JsonAlias("GINECOLOGIA")
    GINICOLOGIA,
    ORTOPEDIA
}
