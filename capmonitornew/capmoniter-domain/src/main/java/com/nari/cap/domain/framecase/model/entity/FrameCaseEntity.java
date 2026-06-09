package com.nari.cap.domain.framecase.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FrameCaseEntity {

    private Long id;

    private String caseName;

    private String caseCode;

    private Date createTime;

    private Date updateTime;

}