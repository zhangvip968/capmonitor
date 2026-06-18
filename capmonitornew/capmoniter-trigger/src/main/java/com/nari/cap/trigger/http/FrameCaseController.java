package com.nari.cap.trigger.http;

import com.nari.cap.types.common.Response;
import com.nari.cap.domain.framecase.model.valobj.FrameCaseVO;
import com.nari.cap.domain.framecase.service.FrameCaseService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@RestController
@RequestMapping("/cap/api/v1/frame/case")
public class FrameCaseController {

    @Resource
    private FrameCaseService frameCaseService;

    @PostMapping("/save")
    public Response<Long> save(@RequestBody FrameCaseVO  request) {
        return Response.success(frameCaseService.save(request));
    }

    @PostMapping("/update")
    public Response<Void> update(@RequestBody FrameCaseVO request) {
        frameCaseService.update(request);
        return Response.success();
    }

    @DeleteMapping("/delete/{id}")
    public Response<Void> delete(@PathVariable Long id) {
        frameCaseService.delete(id);
        return Response.success();
    }

/*    @BzOperator*/
    @GetMapping("/query/{id}")
    public Response<FrameCaseVO> queryById(@PathVariable Long id) {
        return Response.success(frameCaseService.queryById(id));
    }
}