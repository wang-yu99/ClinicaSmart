package com.atguigu.java.ai.langchain4j.tools;

import com.atguigu.java.ai.langchain4j.entity.Appointment;
import com.atguigu.java.ai.langchain4j.service.AppointmentService;
import com.atguigu.java.ai.langchain4j.service.DoctorScheduleService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentToolsTest {

    @Mock
    private AppointmentService appointmentService;

    @Mock
    private DoctorScheduleService doctorScheduleService;

    @InjectMocks
    private AppointmentTools appointmentTools;

    // ── bookAppointment ──────────────────────────────────────────────────────

    @Test
    void bookAppointment_returns_friendly_message_when_already_booked() {
        when(appointmentService.bookWithCapacityCheck(any()))
                .thenThrow(new DuplicateKeyException("duplicate key"));

        String result = appointmentTools.bookAppointment(new Appointment());

        assertThat(result).contains("already have a booking");
    }

    @Test
    void bookAppointment_passes_through_service_message_on_success() {
        when(appointmentService.bookWithCapacityCheck(any()))
                .thenReturn("Booking successful, returning appointment details");

        String result = appointmentTools.bookAppointment(new Appointment());

        assertThat(result).contains("successful");
    }

    // ── cancelAppointment ────────────────────────────────────────────────────

    @Test
    void cancelAppointment_returns_not_found_when_appointment_does_not_exist() {
        when(appointmentService.getOne(any(Appointment.class))).thenReturn(null);

        String result = appointmentTools.cancelAppointment(new Appointment());

        assertThat(result).contains("No matching booking found");
        verify(appointmentService, never()).removeById(any(Long.class));
        verify(doctorScheduleService, never()).releaseSlot(any(), any(), any(), any());
    }

    @Test
    void cancelAppointment_releases_slot_when_deletion_succeeds() {
        Appointment existing = new Appointment(
                1L, "Mario Rossi", "RSSMRA85T10H501Z",
                "Cardiologia", "2026-07-10", "mattina", "Dr. Rossi");
        when(appointmentService.getOne(any(Appointment.class))).thenReturn(existing);
        when(appointmentService.removeById(1L)).thenReturn(true);

        String result = appointmentTools.cancelAppointment(new Appointment());

        assertThat(result).isEqualTo("Cancellation successful");
        verify(doctorScheduleService)
                .releaseSlot("Dr. Rossi", "Cardiologia", "2026-07-10", "mattina");
    }

    @Test
    void cancelAppointment_does_not_release_slot_when_deletion_fails() {
        Appointment existing = new Appointment(
                1L, "Mario Rossi", "RSSMRA85T10H501Z",
                "Cardiologia", "2026-07-10", "mattina", "Dr. Rossi");
        when(appointmentService.getOne(any(Appointment.class))).thenReturn(existing);
        when(appointmentService.removeById(1L)).thenReturn(false);

        String result = appointmentTools.cancelAppointment(new Appointment());

        assertThat(result).isEqualTo("Cancellation failed");
        verify(doctorScheduleService, never()).releaseSlot(any(), any(), any(), any());
    }
}
