package com.nari.cap.domain.base;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    protected Long id;

    protected Date createdAt;

    protected Date updatedAt;

    protected String createBy;

    protected String updateBy;

    protected Integer isDeleted;
}