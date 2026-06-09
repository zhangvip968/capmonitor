package com.nari.cap.domain.framecase.model.valobj;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FrameCaseVO {

    private Long id;

    private String caseName;

    private String caseCode;

    private Date createTime;

    private Date updateTime;
}
