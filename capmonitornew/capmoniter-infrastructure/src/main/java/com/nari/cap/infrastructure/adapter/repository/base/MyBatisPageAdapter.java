package com.nari.cap.infrastructure.adapter.repository.base;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nari.cap.domain.base.PageResult;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public class MyBatisPageAdapter {


    public static <T> PageResult<T> toPageResult(IPage<T> mybatisPage) {
        return PageResult.of(
                mybatisPage.getRecords(),
                mybatisPage.getTotal(),
                (int) mybatisPage.getCurrent(),
                (int) mybatisPage.getSize()
        );
    }

    public static <S, T> PageResult<T> toPageResult(IPage<S> mybatisPage, Function<S, T> converter) {
        List<T> convertedRecords = mybatisPage.getRecords().stream()
                .map(converter)
                .collect(Collectors.toList());

        return PageResult.of(
                convertedRecords,
                mybatisPage.getTotal(),
                (int) mybatisPage.getCurrent(),
                (int) mybatisPage.getSize()
        );
    }
}
