package com.nari.cap.infrastructure.adapter.repository;

import com.nari.cap.domain.framecase.adapter.repository.IFrameCaseRepository;
import com.nari.cap.domain.framecase.model.entity.FrameCaseEntity;
import com.nari.cap.infrastructure.dao.FrameCaseMapper;
import com.nari.cap.infrastructure.dao.po.FrameCasePO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;

import javax.annotation.Resource;

@Repository
public class FrameCaseRepository implements IFrameCaseRepository {

    @Resource
    private FrameCaseMapper frameCaseMapper;

    @Override
    public void save(FrameCaseEntity entity) {
        FrameCasePO po = new FrameCasePO();
        BeanUtils.copyProperties(entity, po);
        frameCaseMapper.insert(po);
        entity.setId(po.getId());
    }

    @Override
    public void update(FrameCaseEntity entity) {
        FrameCasePO po = new FrameCasePO();
        BeanUtils.copyProperties(entity, po);
        frameCaseMapper.update(po);
    }

    @Override
    public void delete(Long id) {
        frameCaseMapper.delete(id);
    }

    @Override
    public FrameCaseEntity queryById(Long id) {
        FrameCasePO po = frameCaseMapper.queryById(id);
        if (po == null) {
            return null;
        }
        FrameCaseEntity entity = new FrameCaseEntity();
        BeanUtils.copyProperties(po, entity);
        return entity;
    }

}
