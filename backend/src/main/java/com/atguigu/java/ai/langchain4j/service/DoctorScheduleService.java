package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.entity.DoctorSchedule;
import com.baomidou.mybatisplus.extension.service.IService;

public interface DoctorScheduleService extends IService<DoctorSchedule> {
    /**
     * 判断指定科室/日期/时间段是否还有号
     * @param doctorName 医生姓名，为空时表示不指定医生，只要该时间段有任意一名医生有空位即可
     */
    boolean hasAvailability(String department, String date, String time, String doctorName);
    /** 取消预约时把号还回去*/
    boolean tryClaimSlot(String doctorName, String department, String date, String time);
    void releaseSlot(String doctorName, String department, String date, String time);

}
