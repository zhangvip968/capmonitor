package com.nari.cap.domain.base;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class BaseRequestVO implements Serializable {

    private static final long serialVersionUID = 1L;

    protected Long id;

    protected String createBy;

    protected String updateBy;
}
