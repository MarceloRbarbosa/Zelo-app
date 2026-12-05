package br.com.zelo.platform.program;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

record ActivityFinishRequest(@NotNull LocalDate endDate) {
}
