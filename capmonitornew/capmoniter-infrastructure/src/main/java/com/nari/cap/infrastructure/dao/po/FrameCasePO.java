package com.nari.cap.infrastructure.dao.po;

import lombok.Data;
import java.util.Date;

@Data
public class FrameCasePO {
    private Long id;
    private Date createTime;
    private Date updateTime;
    private String caseName;
    private String caseCode;
}
