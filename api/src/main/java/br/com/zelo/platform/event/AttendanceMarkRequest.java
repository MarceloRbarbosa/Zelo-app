package br.com.zelo.platform.event;

import jakarta.validation.constraints.NotNull;

record AttendanceMarkRequest(@NotNull Boolean attended) {
}
