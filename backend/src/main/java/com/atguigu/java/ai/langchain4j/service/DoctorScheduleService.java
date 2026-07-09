package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.entity.DoctorSchedule;
import com.baomidou.mybatisplus.extension.service.IService;

public interface DoctorScheduleService extends IService<DoctorSchedule> {
    /** Returns true if there is at least one open slot for the given department/date/time.
     *  If doctorName is null or blank, any available doctor in that slot counts. */
    boolean hasAvailability(String department, String date, String time, String doctorName);

    /** Atomically increments booked_count by 1. Returns true if a slot was successfully claimed. */
    boolean tryClaimSlot(String doctorName, String department, String date, String time);

    /** Decrements booked_count by 1 when an appointment is cancelled. */
    void releaseSlot(String doctorName, String department, String date, String time);

}
