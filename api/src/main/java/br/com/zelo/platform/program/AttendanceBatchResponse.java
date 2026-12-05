package br.com.zelo.platform.program;

import java.time.LocalDate;

record AttendanceBatchResponse(
		Long activityId,
		LocalDate attendanceDate,
		int registered,
		int present,
		int absent) {
}
