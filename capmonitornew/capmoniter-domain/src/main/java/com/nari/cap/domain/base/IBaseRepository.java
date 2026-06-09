package com.nari.cap.domain.base;


public interface IBaseRepository<E, ID> {

    void save(E entity);

    void update(E entity);

    void delete(ID id);

    E queryById(ID id);

    PageResult<E> queryPageList(Integer pageNum, Integer pageSize);
}
