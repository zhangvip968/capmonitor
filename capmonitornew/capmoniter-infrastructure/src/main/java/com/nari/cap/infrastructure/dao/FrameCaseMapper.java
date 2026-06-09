package com.nari.cap.infrastructure.dao;

import com.nari.cap.infrastructure.dao.po.FrameCasePO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FrameCaseMapper {

    int insert(FrameCasePO po);

    int update(FrameCasePO po);
    int delete(Long id);

    FrameCasePO queryById(Long id);
}
