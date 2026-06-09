package com.nari.cap.domain.base;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class PageQueryRequestVO  extends BaseRequestVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    private String keyword;

    private String sortBy;

    private String sortOrder = "desc";

    public void validate() {
        if (pageNum == null || pageNum < 1) {
            this.pageNum = 1;
        }
        if (pageSize == null || pageSize < 1) {
            this.pageSize = 10;
        }
        if (pageSize > 100) {
            this.pageSize = 100;
        }
        if (sortOrder != null && !sortOrder.equalsIgnoreCase("asc")
                && !sortOrder.equalsIgnoreCase("desc")) {
            this.sortOrder = "desc";
        }
    }
}
