package com.atguigu.java.ai.langchain4j.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DoctorSchedule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String doctorName;
    private String department;
    private String date;
    private String time;
    private Integer capacity;
    private Integer bookedCount;
}
