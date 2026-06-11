package com.nari.cap.domain.prometheus.adapter.repository;


import com.nari.cap.domain.job.model.entity.VmMetric;

import java.util.List;

public interface IVmAgentSender {
    void batchPush(List<VmMetric> metrics);
}
