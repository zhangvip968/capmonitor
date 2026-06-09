package com.nari.cap.infrastructure.adapter.repository.base;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.BeanUtils;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public class PageConvertUtil {

    public static <S, T> IPage<T> convert(IPage<S> sourcePage, Class<T> targetClass) {
        List<T> targetList = sourcePage.getRecords().stream()
                .map(source -> {
                    try {
                        T target = targetClass.getDeclaredConstructor().newInstance();
                        BeanUtils.copyProperties(source, target);
                        return target;
                    } catch (Exception e) {
                        throw new RuntimeException("对象转换失败", e);
                    }
                })
                .collect(Collectors.toList());

        IPage<T> targetPage = new Page<>(
                sourcePage.getCurrent(),
                sourcePage.getSize(),
                sourcePage.getTotal()
        );
        targetPage.setRecords(targetList);
        return targetPage;
    }

    public static <S, T> IPage<T> convert(IPage<S> sourcePage, Function<S, T> converter) {
        List<T> targetList = sourcePage.getRecords().stream()
                .map(converter)
                .collect(Collectors.toList());

        IPage<T> targetPage = new Page<>(
                sourcePage.getCurrent(),
                sourcePage.getSize(),
                sourcePage.getTotal()
        );
        targetPage.setRecords(targetList);
        return targetPage;
    }
}