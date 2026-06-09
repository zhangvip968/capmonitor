package com.nari.cap.domain.framecase.service;

import com.nari.cap.domain.framecase.adapter.repository.IFrameCaseRepository;
import com.nari.cap.domain.framecase.model.entity.FrameCaseEntity;
import com.nari.cap.domain.framecase.model.valobj.FrameCaseVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;


@Service
public class FrameCaseService {

    @Value("${qgy.test:test}")
    private String test;
    @Resource
    private IFrameCaseRepository frameCaseRepository;

    public Long save(FrameCaseVO vo) {
        FrameCaseEntity entity = new FrameCaseEntity();
        BeanUtils.copyProperties(vo, entity);
        frameCaseRepository.save(entity);
        return entity.getId();
    }

    public void update(FrameCaseVO vo) {
        FrameCaseEntity entity = new FrameCaseEntity();
        BeanUtils.copyProperties(vo, entity);
        frameCaseRepository.update(entity);
    }

    public void delete(Long id) {
        frameCaseRepository.delete(id);
    }

    public FrameCaseVO queryById(Long id) {
        FrameCaseEntity entity = frameCaseRepository.queryById(id);
        FrameCaseVO vo = new FrameCaseVO();
        BeanUtils.copyProperties(entity, vo);
        vo.setCaseName( test);
        return vo;
    }

}
