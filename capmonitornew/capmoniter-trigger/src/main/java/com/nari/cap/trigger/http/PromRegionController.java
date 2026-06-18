package com.nari.cap.trigger.http;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nari.cap.domain.metric.model.entity.PromRegion;
import com.nari.cap.domain.metric.service.PromRegionService;
import com.nari.cap.types.common.DashboardConstant;
import com.nari.cap.types.common.Response;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/cap/api/v1/region")
public class PromRegionController {

    @Resource
    private PromRegionService promRegionService;

    // 新增
//    @PostMapping("/add")
//    public boolean add(@RequestBody PromRegion region) {
//        return promRegionService.save(region);
//    }
//
//    // 修改
//    @PostMapping("/update")
//    public boolean update(@RequestBody PromRegion region) {
//        return promRegionService.updateById(region);
//    }
//
//    // 删除
//    @GetMapping("/delete/{id}")
//    public boolean delete(@PathVariable Long id) {
//        return promRegionService.removeById(id);
//    }

    // 单个查询
    @PostMapping("/id")
    public Response<PromRegion> queryById(@RequestBody PromRegion region) {
        PromRegion query = new PromRegion();
        query.setId(region.getId());
        query.setStatus(DashboardConstant.ENABLE);
        return Response.success(promRegionService.getOne(query));
    }

    @PostMapping("/regionCode")
    public Response<PromRegion> queryByRegionCode(@RequestBody PromRegion region) {
        PromRegion query = new PromRegion();
        query.setRegionCode(region.getRegionCode());
        query.setStatus(DashboardConstant.ENABLE);
        return Response.success(promRegionService.getOne(query));
    }

    // 列表查询
    @PostMapping("/parentCode")
    public List<PromRegion> queryByParentCode(@RequestBody PromRegion region) {
        region.setStatus(DashboardConstant.ENABLE);
        return promRegionService.getList(region);
    }

    // 分页查询
    @GetMapping("/page")
    public IPage<PromRegion> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        return promRegionService.page(new Page<>(current, size));
    }
}
