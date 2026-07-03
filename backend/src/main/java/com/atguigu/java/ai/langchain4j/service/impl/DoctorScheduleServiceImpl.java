package com.atguigu.java.ai.langchain4j.service.impl;

import com.atguigu.java.ai.langchain4j.entity.DoctorSchedule;
import com.atguigu.java.ai.langchain4j.mapper.DoctorScheduleMapper;
import com.atguigu.java.ai.langchain4j.service.DoctorScheduleService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class DoctorScheduleServiceImpl extends ServiceImpl<DoctorScheduleMapper, DoctorSchedule> implements DoctorScheduleService {

    @Override
    public boolean hasAvailability(String department, String date, String time, String doctorName) {
        LambdaQueryWrapper<DoctorSchedule> scheduleQuery = new LambdaQueryWrapper<>();
        scheduleQuery.eq(DoctorSchedule::getDepartment, department);
        scheduleQuery.eq(DoctorSchedule::getDate, date);
        scheduleQuery.eq(DoctorSchedule::getTime, time);
        scheduleQuery.apply("booked_count < capacity");
        if (StringUtils.hasText(doctorName)) {
            scheduleQuery.eq(DoctorSchedule::getDoctorName, doctorName);
        }
        return baseMapper.selectCount(scheduleQuery) > 0;
    }

    @Override
    public boolean tryClaimSlot(String doctorName, String department, String date, String time) {
        LambdaUpdateWrapper<DoctorSchedule> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(DoctorSchedule::getDoctorName, doctorName)
                .eq(DoctorSchedule::getDepartment, department)
                .eq(DoctorSchedule::getDate, date)
                .eq(DoctorSchedule::getTime, time)
                .apply("booked_count < capacity")
                .setSql("booked_count = booked_count + 1");
        return baseMapper.update(null, updateWrapper) > 0;
    }

    @Override
    public void releaseSlot(String doctorName, String department, String date, String time) {
        LambdaUpdateWrapper<DoctorSchedule> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(DoctorSchedule::getDoctorName, doctorName)
                .eq(DoctorSchedule::getDepartment, department)
                .eq(DoctorSchedule::getDate, date)
                .eq(DoctorSchedule::getTime, time)
                .gt(DoctorSchedule::getBookedCount, 0)
                .setSql("booked_count = booked_count - 1");
        baseMapper.update(null, updateWrapper);
    }
}
