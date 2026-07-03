package com.atguigu.java.ai.langchain4j.service.impl;

import com.atguigu.java.ai.langchain4j.entity.Appointment;
import com.atguigu.java.ai.langchain4j.mapper.AppointmentMapper;
import com.atguigu.java.ai.langchain4j.service.DoctorScheduleService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceImplTest {

    @Mock
    private DoctorScheduleService doctorScheduleService;

    @Mock
    private AppointmentMapper appointmentMapper;

    @Spy
    @InjectMocks
    private AppointmentServiceImpl appointmentServiceImpl;

    // ── bookWithCapacityCheck ────────────────────────────────────────────────

    @Test
    void returns_no_slot_available_and_never_saves_when_claim_fails() {
        when(doctorScheduleService.tryClaimSlot(any(), any(), any(), any())).thenReturn(false);

        Appointment appointment = new Appointment(
                null, "Mario", "RSSMRA85T10H501Z",
                "Cardiologia", "2026-07-10", "mattina", "Dr. Rossi");

        String result = appointmentServiceImpl.bookWithCapacityCheck(appointment);

        assertThat(result).isEqualTo("No slot available");
        verify(appointmentServiceImpl, never()).save(any());
    }

    @Test
    void saves_appointment_with_null_id_when_slot_is_claimed() {
        when(doctorScheduleService.tryClaimSlot(any(), any(), any(), any())).thenReturn(true);
        doReturn(true).when(appointmentServiceImpl).save(any(Appointment.class));

        // id=99L simulates a client-side id that must be cleared before insert
        Appointment appointment = new Appointment(
                99L, "Mario", "RSSMRA85T10H501Z",
                "Cardiologia", "2026-07-10", "mattina", "Dr. Rossi");

        String result = appointmentServiceImpl.bookWithCapacityCheck(appointment);

        assertThat(result).contains("Booking successful");

        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentServiceImpl).save(captor.capture());
        assertThat(captor.getValue().getId()).isNull();
    }
}
