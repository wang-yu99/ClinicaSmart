package com.atguigu.java.ai.langchain4j.tools;
import com.atguigu.java.ai.langchain4j.entity.Appointment;
import com.atguigu.java.ai.langchain4j.service.AppointmentService;
import com.atguigu.java.ai.langchain4j.service.DoctorScheduleService;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.dao.DuplicateKeyException;
import java.time.LocalDate;

@Component
    public class AppointmentTools {
        @Autowired
        private AppointmentService appointmentService;
        @Autowired
        private DoctorScheduleService doctorScheduleService;
        @Tool(name="bookAppointment", value = "Book an appointment. Confirm all details with the user before calling this tool. If the user did not specify a doctor, pick one from the embedding store.")
        public String bookAppointment(Appointment appointment){
            try {
                if (LocalDate.parse(appointment.getDate()).isBefore(LocalDate.now())) {
                    return "Cannot book an appointment in the past. Please choose a future date.";
                }
            } catch (Exception e) {
                return "Invalid date format. Please provide the date as YYYY-MM-DD (e.g. 2025-08-01).";
            }
            boolean available = doctorScheduleService.hasAvailability(
                    appointment.getDepartment(), appointment.getDate(),
                    appointment.getTime(), appointment.getDoctorName());
            if (!available) {
                return "No slots available for " + appointment.getDepartment()
                        + " on " + appointment.getDate() + " (" + appointment.getTime() + ")."
                        + " Please try a different date, time slot, or doctor.";
            }
            try {
                return appointmentService.bookWithCapacityCheck(appointment);
            } catch (DuplicateKeyException e) {
                return "You already have a booking for this department and time slot";
            }
        }



        @Tool(name="cancelAppointment", value = "Check whether the appointment exists based on the given parameters; if it exists, delete it and report success, otherwise report failure")
        public String cancelAppointment(Appointment appointment){
            Appointment appointmentDB = appointmentService.getOne(appointment);
            if(appointmentDB != null){
                if(appointmentService.removeById(appointmentDB.getId())){
                    doctorScheduleService.releaseSlot(
                            appointmentDB.getDoctorName(), appointmentDB.getDepartment(), appointmentDB.getDate(), appointmentDB.getTime());
                    return "Cancellation successful";
                }else{
                    return "Cancellation failed";
                }
            }
            return "No matching booking found, please check the department and time slot";
        }

        @Tool(name = "queryDepartment", value="Check slot availability based on department, date, time slot and doctor, and report it back to the user")
        public boolean queryDepartment(
                @P(value = "department name") String name,
                @P(value = "date") String date,
                @P(value = "time slot, allowed values: mattina, pomeriggio") String time,
                @P(value = "doctor name", required = false) String doctorName
        ) {
            return doctorScheduleService.hasAvailability(name, date, time, doctorName);
    }
}