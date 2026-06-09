package com.nari.cap.domain.base;

import java.util.stream.Collectors;

public abstract class BaseDomainService<E, V, ID> {

    protected abstract IBaseRepository<E, ID> getRepository();

    protected abstract E convertVoToEntity(V vo);

    protected abstract V convertEntityToVo(E entity);

    public ID save(V vo) {
        E entity = convertVoToEntity(vo);
        getRepository().save(entity);
        return getIdFromEntity(entity);
    }

    public void update(V vo) {
        E entity = convertVoToEntity(vo);
        getRepository().update(entity);
    }

    public void delete(ID id) {
        getRepository().delete(id);
    }

    public V queryById(ID id) {
        E entity = getRepository().queryById(id);
        return entity != null ? convertEntityToVo(entity) : null;
    }

    public PageResult<V> queryPage(Integer pageNum, Integer pageSize) {
        PageResult<E> entityPageResult = getRepository().queryPageList(pageNum, pageSize);

        java.util.List<V> voList = entityPageResult.getRecords().stream()
                .map(this::convertEntityToVo)
                .collect(Collectors.toList());

        return PageResult.of(
                voList,
                entityPageResult.getTotal(),
                entityPageResult.getPageNum(),
                entityPageResult.getPageSize()
        );
    }

    protected abstract ID getIdFromEntity(E entity);
}
