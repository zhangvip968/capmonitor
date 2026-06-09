package com.nari.cap.test.mapper;

import com.nari.cap.infrastructure.dao.FrameCaseMapper;
import com.nari.cap.infrastructure.dao.po.FrameCasePO;
import com.nari.cap.test.config.MybatisTestConfig;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@Slf4j
@RunWith(SpringRunner.class)
@SpringBootTest
@ActiveProfiles("test")
@Import(MybatisTestConfig.class)
@Transactional
public class FrameCaseMapperTest {

    @Autowired
    private FrameCaseMapper frameCaseMapper;

    @Test
    public void testInsert() {
        FrameCasePO po = new FrameCasePO();
        po.setCaseName("测试案例");
        po.setCaseCode("CASE_001");

        int result = frameCaseMapper.insert(po);

        assertEquals(1, result);
        assertNotNull("ID应该自动生成", po.getId());
        log.info("插入成功，ID: {}", po.getId());
    }

    @Test
    public void testQueryById() {
        FrameCasePO po = new FrameCasePO();
        po.setCaseName("查询测试");
        po.setCaseCode("CASE_QUERY_001");
        frameCaseMapper.insert(po);

        FrameCasePO result = frameCaseMapper.queryById(po.getId());

        assertNotNull("查询结果不应为空", result);
        assertEquals("查询测试", result.getCaseName());
        assertEquals("CASE_QUERY_001", result.getCaseCode());
        assertNotNull("创建时间不应为空", result.getCreateTime());
        assertNotNull("更新时间不应为空", result.getUpdateTime());
    }

    @Test
    public void testUpdate() {
        FrameCasePO po = new FrameCasePO();
        po.setCaseName("更新前");
        po.setCaseCode("CASE_UPDATE_001");
        frameCaseMapper.insert(po);

        po.setCaseName("更新后");
        int result = frameCaseMapper.update(po);

        assertEquals(1, result);
        FrameCasePO updated = frameCaseMapper.queryById(po.getId());
        assertEquals("更新后", updated.getCaseName());
        log.info("更新成功，ID: {}, 新名称: {}", po.getId(), updated.getCaseName());
    }

    @Test
    public void testFullProcess() {
        FrameCasePO po = new FrameCasePO();
        po.setCaseName("完整流程测试");
        po.setCaseCode("CASE_FULL_001");

        int insertResult = frameCaseMapper.insert(po);
        assertEquals(1, insertResult);

        FrameCasePO queried = frameCaseMapper.queryById(po.getId());
        assertEquals("完整流程测试", queried.getCaseName());

        queried.setCaseName("修改后的名称");
        int updateResult = frameCaseMapper.update(queried);
        assertEquals(1, updateResult);

        FrameCasePO finalQueried = frameCaseMapper.queryById(po.getId());
        assertEquals("修改后的名称", finalQueried.getCaseName());
    }
}
