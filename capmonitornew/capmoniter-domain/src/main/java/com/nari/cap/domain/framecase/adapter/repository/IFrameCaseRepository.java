package com.nari.cap.domain.framecase.adapter.repository;

import com.nari.cap.domain.framecase.model.entity.FrameCaseEntity;

public interface IFrameCaseRepository {
    void save(FrameCaseEntity entity);

    void update(FrameCaseEntity entity);

    void delete(Long id);

    FrameCaseEntity queryById(Long id);
}
