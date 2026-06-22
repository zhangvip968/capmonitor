INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(1, '1', 'ceph_pg_undersized', 'CPU平均利用率', '(avg_over_time((sum(server_cpu_usage) / sum(server_cpu_total))[24h:1m]) or vector(0))', '%', 'gauge', '主机', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-09 15:50:19', '2026-06-16 17:29:35');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(2, 'all', 'computing_power_total', '算力容量（PFLOPS）', 'sum(
  avg_over_time(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}[$range:1m])
  or vector(0)
) by (source_prometheus)

+

sum(
  (avg_over_time(npu_chip_info_name{name=~".*310P3.*", source_prometheus=~"${sourcePrometheus}"}[$range:1m]) * 44)
  or vector(0)
) by (source_prometheus)

+

sum(
  (avg_over_time(npu_chip_info_name{name=~".*910B4.*", source_prometheus=~"${sourcePrometheus}"}[$range:1m]) * 280)
  or vector(0)
) by (source_prometheus)

+

sum(
  avg_over_time(
    max by(ip, source_prometheus)(
      label_replace(
        count by(instance, source_prometheus)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}) * 19.5,
        "ip","$1","instance","(.*):.*"
      )
    )[$range:1m]
  )
  or vector(0)
) by (source_prometheus)

> 0', 'PFLOPS', 'gauge', '算力', 'national', '{"env": "prod"}', 'computing_power_total', NULL, 1, '2026-06-10 09:03:33', '2026-06-22 21:14:46');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(3, 'all', 'computing_power_allocated_total', '已分配算力容量（PFLOPS）', '(
sum by(source_prometheus)(server_computing_power_usage{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) or sum by(source_prometheus)(vector(0))
OR
(
  (sum by(source_prometheus)(npu_chip_info_name{name=~".*310P3.*", source_prometheus=~"${sourcePrometheus}"}) * 44) or sum by(source_prometheus)(vector(0))
)
+
(
  (sum by(source_prometheus)(npu_chip_info_name{name=~".*910B4.*", source_prometheus=~"${sourcePrometheus}"}) * 280) or sum by(source_prometheus)(vector(0))
)
OR
sum by(source_prometheus)(
  max by(ip, source_prometheus)(
    label_replace(
      count by(instance, source_prometheus)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}) * 19.5,
      "ip","$1","instance","(.*):.*"
    )
  )
) or sum by(source_prometheus)(vector(0))
) > 0', 'PFLOPS', 'gauge', '算力', 'national', '{"env": "prod"}', 'computing_power_allocated_total', NULL, 1, '2026-06-10 09:03:33', '2026-06-18 21:29:49');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(4, 'all', 'server_total', '服务器总数', 'count by() (sum by(server_name, source_prometheus)(server_computing_power_total)) or sum by(source_prometheus)(vector(0))
+
sum by(source_prometheus)(
		max by(ip, source_prometheus)(
		label_replace(
		  count by(instance, source_prometheus)(DCGM_FI_DEV_GPU_UTIL) * 19.5,
		  "ip","$1","instance","(.*):.*"
		)
	  )
	) or sum by(source_prometheus)(vector(0))
+
count by() (
  sum by(instance, source_prometheus) (npu_chip_info_name{name=~".*310P3.*"}) * 44
  or
  sum by(instance, source_prometheus) (npu_chip_info_name{name=~".*910B4.*"}) * 280
) or sum by(source_prometheus)(vector(0))
', '台', 'gauge', '服务器', 'national', '{"env": "prod"}', 'server_total', NULL, 1, '2026-06-10 09:03:33', '2026-06-17 21:23:58');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(5, 'all', 'ai_card_total', '加速卡总数', 'count(sum by(source_prometheus)(server_vram_total)) or sum by(source_prometheus)(vector(0))
+
sum by(source_prometheus)(
  max by (ip, source_prometheus) (
    label_replace(
      count by(instance, source_prometheus) (DCGM_FI_DEV_GPU_UTIL),
      "ip","$1",
      "instance", "(.*):.*"
    )
  )
) or sum by(source_prometheus)(vector(0))
+
count(sum by(source_prometheus)(npu_chip_info_name{instance=~".*"})) or sum by(source_prometheus)(vector(0))', '张', 'gauge', '加速卡', 'national', '{"env": "prod"}', 'ai_card_total', NULL, 1, '2026-06-10 09:03:33', '2026-06-17 21:40:33');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(6, 'all', 'ai_card_power_utilization', '算力利用率,百分数', '(
  (avg(server_computing_power_utilization{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) * sum(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by(ip)( label_replace( sum by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5 / 100), "ip","$1","instance","(.*):.*" ) )) or vector(0))
  +
  (sum(avg(npu_chip_info_utilization{instance=~".*", source_prometheus=~"${sourcePrometheus}"}) by (instance) * on(instance) group_left count(npu_chip_info_name{instance=~".*", source_prometheus=~"${sourcePrometheus}"})) or vector(0))
)
/
(
  (sum(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by(ip)( label_replace( count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}) * 19.5, "ip","$1","instance","(.*):.*" ) )) or vector(0))
  +
  (sum(count(npu_chip_info_name{instance=~".*", source_prometheus=~"${sourcePrometheus}"}) * on(instance) group_left avg(npu_chip_info_max_power{instance=~".*", source_prometheus=~"${sourcePrometheus}"})) or vector(0))
)
* 100', '%', 'gauge', '算力', 'national', '{"env": "prod"}', 'ai_card_power_utilization', NULL, 1, '2026-06-10 09:03:34', '2026-06-18 21:38:06');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(7, 'all', 'ai_card_time_power_utilization', '分时段算力平均利用率,百分数', 'avg_over_time(
  (
    (
      (avg(server_computing_power_utilization{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) * sum(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
      +
      (sum(max by(ip)(label_replace(sum by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5 / 100), "ip","$1","instance","(.*):.*"))) or vector(0))
      +
      (sum(avg(npu_chip_info_utilization{instance=~".*", source_prometheus=~"${sourcePrometheus}"}) by (instance) * on(instance) group_left count(npu_chip_info_name{instance=~".*", source_prometheus=~"${sourcePrometheus}"})) or vector(0))
    )
    /
    (
      (sum(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
      +
      (sum(max by(ip)(label_replace(count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}) * 19.5, "ip","$1","instance","(.*):.*"))) or vector(0))
      +
      (sum(count(npu_chip_info_name{instance=~".*", source_prometheus=~"${sourcePrometheus}"}) * on(instance) group_left avg(npu_chip_info_max_power{instance=~".*", source_prometheus=~"${sourcePrometheus}"})) or vector(0))
      + vector(1e-9)
    )
    * clamp_min(
      (day_of_week() >= 1 and day_of_week() <= 5)
      and
      (
        (hour() >= 8 and hour() < 11)
        or (hour() == 11 and minute() < 30)
        or (hour() >= 14 and hour() < 18)
      ),
      0
    )
  )[7d:1m]
) * 100', '%', 'gauge', '算力', 'national', '{"env": "prod"}', 'ai_card_time_power_utilization', NULL, 1, '2026-06-10 09:03:34', '2026-06-18 21:43:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(8, 'all', 'ai_card_memory_utilization', '显存利用率,百分数', '(
  (sum(server_vram_usage{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by (ip) (label_replace(sum by(instance)(DCGM_FI_DEV_FB_USED{source_prometheus=~"${sourcePrometheus}"}), "ip","$1","instance","(.*):.*") )) or vector(0))
  +
  (sum(npu_chip_info_hbm_used_memory{device!~"rootfs|HarddiskVolume.+",instance=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
)
/
(
  (sum(server_vram_total{server_name=~".*"}) or vector(0))
  +
  (sum(max by (ip) (label_replace(sum by(instance)(DCGM_FI_DEV_FB_FREE{source_prometheus=~"${sourcePrometheus}"} + DCGM_FI_DEV_FB_USED{source_prometheus=~"${sourcePrometheus}"}), "ip","$1","instance","(.*):.*") )) or vector(0))
  +
  (sum(npu_chip_info_hbm_total_memory{device!~"rootfs|HarddiskVolume.+",node=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
)
* 100', '%', 'gauge', '显存', 'national', '{"env": "prod"}', 'ai_card_memory_utilization', NULL, 1, '2026-06-10 09:03:34', '2026-06-18 21:35:16');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(9, 'all', 'cpu_utilization', 'CPU利用率', '(
  (sum(server_cpu_usage{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(
    max by(ip) (label_replace(count by(instance)(node_cpu_seconds_total{mode="idle", cpu=~"[0-9]+", source_prometheus=~"${sourcePrometheus}"}),"ip", "$1", "instance", "(.*):.*"))
    *
    max by(ip) (label_replace(1 - avg by (instance)(rate(node_cpu_seconds_total{mode="idle", source_prometheus=~"${sourcePrometheus}"}[2m])),"ip", "$1", "instance", "(.*):.*"))
  ) or vector(0))
  +
  (sum(
    ceil(count by (instance) (node_cpu_seconds_total{mode="idle", source_prometheus=~"${sourcePrometheus}"}) * (1 - avg by (instance) (irate(node_cpu_seconds_total{mode="idle", source_prometheus=~"${sourcePrometheus}"}[5m]))))
  ) or vector(0))
)
/

(
  (sum(server_cpu_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by(ip) (label_replace(count by(instance)(node_cpu_seconds_total{mode="idle", cpu=~"[0-9]+", source_prometheus=~"${sourcePrometheus}"}),"ip", "$1", "instance", "(.*):.*"))) or vector(0))
  +
  (sum(count by (instance) (node_cpu_seconds_total{mode="idle", source_prometheus=~"${sourcePrometheus}"})) or vector(0))
)
* 100', '%', 'gauge', 'CPU', 'national', '{"env": "prod"}', 'cpu_utilization', NULL, 1, '2026-06-10 09:03:34', '2026-06-21 21:42:57');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(10, 'all', 'memory_utilization', '内存利用率', '(
  (sum(server_memory_usage{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by(ip) (label_replace(sum by(instance)(node_memory_MemTotal_bytes - node_memory_MemAvailable_bytes),"ip", "$1", "instance", "(.*):.*" ))) or vector(0))
  +
  (sum(npu_chip_info_used_memory{device!~"rootfs|HarddiskVolume.+", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
)
/
(
  (sum(server_memory_total) or vector(0))
  +
  (sum(max by (ip) (label_replace(sum by(instance)(node_memory_MemTotal_bytes), "ip","$1","instance","(.*):.*") )) or vector(0))
  +
  (sum(npu_chip_info_total_memory{device!~"rootfs|HarddiskVolume.+", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
)
* 100', '%', 'gauge', '内存', 'national', '{"env": "prod"}', 'memory_utilization', NULL, 1, '2026-06-10 09:03:34', '2026-06-21 22:01:08');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(11, 'all', 'model_total', '模型数量', 'count(sum by(source_prometheus, server_name)(
    server_computing_power_total{source_prometheus=~"^80-rgzn.*"}
)) or sum by(source_prometheus)(vector(0))
+
count(sum by(source_prometheus, gpu_model)(
    gpuinfo_container_gpu_info{source_prometheus=~"^6-xiaozhi.*"}
)) or sum by(source_prometheus)(vector(0))', '个', 'gauge', '模型', 'national', '{"env": "prod"}', 'model_total', NULL, 1, '2026-06-10 09:03:34', '2026-06-17 21:50:35');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(12, 'all', 'model_invocation_total', '模型调用总次数', 'sum by(source_prometheus)(model_call_count) or sum by(source_prometheus)(vector(0))', '次', 'gauge', '模型', 'national', '{"env": "prod"}', 'model_invocation_total', NULL, 1, '2026-06-10 09:03:34', '2026-06-17 21:53:02');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(13, 'all', 'model_invocation_failed_total', '模型调用失败次数', 'sum by(source_prometheus)(model_fail_call_count) or sum by(source_prometheus)(vector(0))', '次', 'gauge', '模型', 'national', '{"env": "prod"}', 'model_invocation_failed_total', NULL, 1, '2026-06-10 09:03:34', '2026-06-17 22:02:54');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(14, 'all', 'model_input_token_total', '模型输入tokens', '1', '亿', 'gauge', 'token', 'national', '{"env": "prod"}', 'model_input_token_total', NULL, 1, '2026-06-10 09:03:34', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(15, 'all', 'model_output_token_total', '模型输出tokens', '1', '亿', 'gauge', 'token', 'national', '{"env": "prod"}', 'model_output_token_total', NULL, 1, '2026-06-10 09:03:34', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(16, 'all', 'model_prefix_cache_token_total', '模型前缀缓存命中tokens', '1', '亿', 'gauge', 'token', 'national', '{"env": "prod"}', 'model_prefix_cache_token_total', NULL, 1, '2026-06-10 09:03:34', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(17, 'all', 'model_business_app', '业务数', '1', '个', 'gauge', '模型', 'national', '{"env": "prod"}', 'model_business_app', NULL, 1, '2026-06-10 09:03:35', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(18, '898989', 'host-group-gpu-isolate-total', '按主机分组查询加速卡算力总量', 'sum by(server_ip) (server_computing_power_utilization)', '个', 'gauge', '算力', 'national', '{"env": "prod"}', 'computing_power_total', '{"host_ip": "hostIp", "container_name": "containerName", "prometheus_from": "prometheusFrom"}', 1, '2026-06-10 09:03:35', '2026-06-16 17:42:25');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(19, 'all', 'province-core-rate-avg', '按网省查询算力平均利用率', '(
  (avg(server_computing_power_utilization{source_prometheus=~"${sourcePrometheus}"}) * sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by(ip)(label_replace(sum by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5 / 100), "ip","$1","instance","(.*):.*"))) or vector(0))
  +
  (sum(avg(npu_chip_info_utilization{source_prometheus=~"${sourcePrometheus}"}) by (instance) * count by(instance)(npu_chip_info_name{source_prometheus=~"${sourcePrometheus}"})) or vector(0))
)
/
(
  (sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by(ip)(label_replace(count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}) * 19.5, "ip","$1","instance","(.*):.*"))) or vector(0))
  +
  (sum(count(npu_chip_info_name{name=~".*310P3.*"}) * 44 + count(npu_chip_info_name{name=~".*910B4.*"}) * 280) or vector(0))
)
* 100', '%', 'gauge', '算力', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-21 22:09:50');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(20, 'all', 'province-core-rate-work-avg', '按网省查询算力工作时段平均利用率', 'avg_over_time(server_computing_power_utilization{source_prometheus=~"${sourcePrometheus}"}[24h:1m])
* on() group_left() vector(1)
* (
    (hour() >= 8 AND hour() < 11)
    OR (hour() == 11 AND minute() <= 30)
    OR (hour() >= 14 AND hour() < 18)
)
or vector(0)
+
avg_over_time(npu_chip_info_utilization{source_prometheus=~"${sourcePrometheus}"}[24h])
* on() group_left() vector(1)
* (
    (hour() >= 8 AND hour() < 11)
    OR (hour() == 11 AND minute() <= 30)
    OR (hour() >= 14 AND hour() < 18)
)
or vector(0)', '%', 'gauge', '算力', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-21 22:12:07');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(21, 'all', 'all_ai_core_rate_not_work_avg', '按网省查询算力非工作时段平均利用率', 'avg_over_time(server_computing_power_utilization{source_prometheus=~"${sourcePrometheus}"}[24h:1m])
* on() group_left() vector(1)
* (
    (
        (hour() >= 8 AND hour() < 11)
        OR (hour() == 11 AND minute() <= 30)
        OR (hour() >= 14 AND hour() < 18)
    ) != 1
)
or vector(0)
+
avg_over_time(npu_chip_info_utilization{source_prometheus=~"${sourcePrometheus}"}[24h])
* on() group_left() vector(1)
* (
    (
        (hour() >= 8 AND hour() < 11)
        OR (hour() == 11 AND minute() <= 30)
        OR (hour() >= 14 AND hour() < 18)
    ) != 1
)
or vector(0)', '%', 'gauge', '算力', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-21 22:13:34');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(22, 'all', 'all_core_rate_max_avg', '全网算力峰值利用率', 'count by ()(
  avg by (cardid, server_name, source_prometheus)(server_computing_power_utilization{source_prometheus=~"${sourcePrometheus}"}) > 95
  or
  avg by (gpu, source_prometheus)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}) > 95
  or
  avg by (id, device, source_prometheus)(npu_chip_info_utilization{source_prometheus=~"${sourcePrometheus}"}) > 95
)', '%', 'gauge', '算力', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-22 21:10:20');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(23, 'CPO', 'province-memory-avg', '按网省查询显存平均利用率', '(max_over_time((server_computing_power_utilization{province=~"$province"})[24h:1m]) or vector(0))
+
(max_over_time(npu_chip_info_utilization[24h]) or vector(0))', '%', 'gauge', '算力', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-16 17:56:22');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(24, '1', 'server_total', '服务器总数', '(count by() (sum by(server_name)(server_computing_power_total)) or vector(0))
+
(count by () (max by(ip)( label_replace( count by(instance)(DCGM_FI_DEV_GPU_UTIL) * 19.5, "ip","$1","instance","(.*):.*" ))) or vector(0))
+
(count by() (
  sum by(instance) (npu_chip_info_name{name=~".*310P3.*"}) * 44
  or
  sum by(instance) (npu_chip_info_name{name=~".*910B4.*"}) * 280
) or vector(0))', '台', 'gauge', '服务器', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-16 16:45:53');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(25, '1', 'computing_power_allocated_total', '已分配算力容量（PFLOPS）', '(sum(server_computing_power_usage{server_name=~".*"}) or vector(0))
+
(sum(max by(ip)( label_replace( sum by(instance)(DCGM_FI_DEV_GPU_UTIL * 19.5 / 100), "ip","$1","instance","(.*):.*" ))) or vector(0))
+
(sum(npu_chip_info_name{name=~".*310P3.*"}) * 44 or vector(0))
+
(sum(npu_chip_info_name{name=~".*910B4.*"}) * 280 or vector(0))', 'PFLOPS', 'gauge', '算力', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-16 17:57:29');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(26, '1', 'computing_power_total', '算力容量（PFLOPS）', '(sum(server_computing_power_total{server_name=~".*"}) or vector(0))
+
(sum(npu_chip_info_name{name=~".*310P3.*"}) * 44 or vector(0))
+
(sum(npu_chip_info_name{name=~".*910B4.*"}) * 280 or vector(0))
+
(sum(max by(ip)( label_replace( count by(instance)(DCGM_FI_DEV_GPU_UTIL) * 19.5, "ip","$1","instance","(.*):.*" ))) or vector(0))', 'PFLOPS', 'gauge', '算力', 'national', '{"env": "prod"}', 'computing_power_total', NULL, 1, '2026-06-10 09:03:33', '2026-06-16 17:03:43');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(27, '1', 'ai_card_total', '加速卡总数', '(count(server_vram_total{}) or vector(0))
+
(sum(max by (ip) (label_replace(count by(instance)(DCGM_FI_DEV_GPU_UTIL), "ip","$1","instance","(.*):.*"))) or vector(0))
+
(count(npu_chip_info_name{instance=~".*"}) or vector(0))', '张', 'gauge', '加速卡', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-16 17:48:00');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(28, 'city', 'server_total', '服务器总数', '(count by() (sum by(server_name)(server_computing_power_total)) or vector(0))
+
(count by () (max by(ip)( label_replace( count by(instance)(DCGM_FI_DEV_GPU_UTIL) * 19.5, "ip","$1","instance","(.*):.*" ))) or vector(0))
+
(count by() (
  sum by(instance) (npu_chip_info_name{name=~".*310P3.*"}) * 44
  or
  sum by(instance) (npu_chip_info_name{name=~".*910B4.*"}) * 280
) or vector(0))', '台', 'gauge', '服务器', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-16 17:43:58');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(29, 'city', 'computing_power_allocated_total', '已分配算力容量（PFLOPS）', '(sum(server_computing_power_usage{server_name=~".*"}) or vector(0))
+
(sum(max by(ip)( label_replace( sum by(instance)(DCGM_FI_DEV_GPU_UTIL * 19.5 / 100), "ip","$1","instance","(.*):.*" ))) or vector(0))
+
(sum(npu_chip_info_name{name=~".*310P3.*"}) * 44 or vector(0))
+
(sum(npu_chip_info_name{name=~".*910B4.*"}) * 280 or vector(0))', 'PFLOPS', 'gauge', '算力', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-16 17:46:46');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(30, 'city', 'computing_power_total', '算力容量（PFLOPS）', '(sum(server_computing_power_total{server_name=~".*"}) or vector(0))
+
(sum(npu_chip_info_name{name=~".*310P3.*"}) * 44 or vector(0))
+
(sum(npu_chip_info_name{name=~".*910B4.*"}) * 280 or vector(0))
+
(sum(max by(ip)( label_replace( count by(instance)(DCGM_FI_DEV_GPU_UTIL) * 19.5, "ip","$1","instance","(.*):.*" ))) or vector(0))', 'PFLOPS', 'gauge', '算力', 'national', '{"env": "prod"}', 'computing_power_total', NULL, 1, '2026-06-10 09:03:33', '2026-06-16 17:09:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(31, 'city', 'ai_card_total', '加速卡总数', '(count(server_vram_total{}) or vector(0))
+
(sum(max by (ip) (label_replace(count by(instance)(DCGM_FI_DEV_GPU_UTIL), "ip","$1","instance","(.*):.*"))) or vector(0))
+
(count(npu_chip_info_name{instance=~".*"}) or vector(0))', '张', 'gauge', '加速卡', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-16 17:48:07');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(32, 'all', 'all_model_token_total', '全网模型token总量', '(sum(model_info_token) or vector(0))', '亿', 'gauge', '模型', 'national', '{"env": "prod"}', 'all_model_token_total', NULL, 1, '2026-06-13 11:06:03', '2026-06-16 14:57:51');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(33, 'all', 'all_computing_power_total', '全网算力容量（PFLOPS)', '(
  (avg_over_time(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}[$range:1m]) or vector(0))
  +
  (avg_over_time(npu_chip_info_name{name=~".*310P3.*", source_prometheus=~"${sourcePrometheus}"}[$range:1m]) * 44 or vector(0))
  +
  (avg_over_time(npu_chip_info_name{name=~".*910B4.*", source_prometheus=~"${sourcePrometheus}"}[$range:1m]) * 280 or vector(0))
  +
  (
    avg_over_time(
      max by(ip)(
        label_replace(
          count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}) * 19.5,
          "ip","$1","instance","(.*):.*"
        )
      )[$range:1m]
    ) or vector(0)
  )
)', 'PFLOPS', 'gauge', '算力', 'national', '{"env": "prod"}', 'all_computing_power_total', NULL, 1, '2026-06-13 11:19:32', '2026-06-22 21:17:57');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(34, 'all', 'all_ai_card_power_utilizaition', '全网算力平均利用率', '(
  (avg(server_computing_power_utilization{source_prometheus=~"${sourcePrometheus}"}) * sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by(ip)(label_replace(sum by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5 / 100), "ip","$1","instance","(.*):.*"))) or vector(0))
  +
  (sum(avg(npu_chip_info_utilization{source_prometheus=~"${sourcePrometheus}"}) by (instance) * count by(instance)(npu_chip_info_name{source_prometheus=~"${sourcePrometheus}"})) or vector(0))
)
/
(
  (sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by(ip)(label_replace(count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}) * 19.5, "ip","$1","instance","(.*):.*"))) or vector(0))
  +
  (sum(count(npu_chip_info_name{name=~".*310P3.*", source_prometheus=~"${sourcePrometheus}"}) * 44 + count(npu_chip_info_name{name=~".*910B4.*", source_prometheus=~"${sourcePrometheus}"}) * 280) or vector(0))
)
* 100', '%', 'gauge', '算力', 'national', '{"env": "prod"}', 'all_ai_card_power_utilizaition', NULL, 1, '2026-06-14 06:38:19', '2026-06-21 22:23:42');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(35, 'all', 'all_ai_card_memory_utilization', '全网显存平均利用率', '(
  (sum(server_vram_usage{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by (ip) (label_replace(sum by(instance)(DCGM_FI_DEV_FB_USED{source_prometheus=~"${sourcePrometheus}"}), "ip","$1","instance","(.*):.*") )) or vector(0))
  +
  (sum(npu_chip_info_hbm_used_memory{device!~"rootfs|HarddiskVolume.+", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
)
/
(
  (sum(server_vram_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by (ip) (label_replace(sum by(instance)(DCGM_FI_DEV_FB_FREE + DCGM_FI_DEV_FB_USED), "ip","$1","instance","(.*):.*") )) or vector(0))
  +
  (sum(npu_chip_info_hbm_total_memory{device!~"rootfs|HarddiskVolume.+", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
)
* 100', '%', 'gauge', '显存', 'national', '{"env": "prod"}', 'all_ai_card_memory_utilization', NULL, 1, '2026-06-14 07:00:56', '2026-06-21 22:26:22');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(36, 'all', 'all_model_invocation_total', '全网模型调用量', '(sum(model_call_count) or vector(0))', '次', 'gauge', '模型', 'national', '{"env": "prod"}', 'all_model_invocation_total', NULL, 1, '2026-06-14 07:38:16', '2026-06-16 14:53:59');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(37, 'all', 'all_model_total', '全网模型总数', '(
	count by (server_name) (
		server_computing_power_total{source_prometheus=~"^80-rgzn.*"}
	)
or vector(0))
+
(
	count by (gpu_model) (
		gpuinfo_container_gpu_info{source_prometheus=~"^6-xiaozhi.*"}
	)
or vector(0))', '个', 'gauge', '模型', 'national', '{"env": "prod"}', 'all_model_total', NULL, 1, '2026-06-14 07:41:23', '2026-06-17 15:20:27');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(38, 'all', 'all_model_input_token_total', '全网模型输入token总量', '1', '亿', 'gauge', 'token', 'national', '{"env": "prod"}', 'all_model_input_token_total', NULL, 1, '2026-06-14 07:53:49', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(39, 'all', 'all_model_output_token_total', '全网模型输出token总量', '1', '亿', 'gauge', 'token', 'national', '{"env": "prod"}', 'all_model_output_token_total', NULL, 1, '2026-06-14 07:56:09', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(40, 'all', 'all_model_prefix_cache_token_total', '全网缓存命中token总量', '1', '亿', 'gauge', 'token', 'national', '{"env": "prod"}', 'all_model_prefix_cache_token_total', NULL, 1, '2026-06-14 08:00:58', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(41, 'all', 'model_token_total', 'token总量', 'sum by(source_prometheus)(model_info_token) or sum by(source_prometheus)(vector(0))', '亿', 'gauge', 'token', 'national', '{"env": "prod"}', 'model_token_total', NULL, 1, '2026-06-14 09:56:26', '2026-06-17 22:04:08');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(42, 'all', 'all_computing_power_not_allocated_total', '全网未分配算力容量', '(
(sum(server_computing_power_total{server_name=~".*"}) or vector(0))
+
(sum(npu_chip_info_name{name=~".*310P3.*"}) * 44 or vector(0))
+
(sum(npu_chip_info_name{name=~".*910B4.*"}) * 280 or vector(0))
+
(sum(max by(ip)( label_replace( count by(instance)(DCGM_FI_DEV_GPU_UTIL) * 19.5, "ip","$1","instance","(.*):.*" ))) or vector(0))
)
-
(
(sum(server_computing_power_usage{server_name=~".*"}) or vector(0))
+
(sum(max by(ip)( label_replace( sum by(instance)(DCGM_FI_DEV_GPU_UTIL * 19.5 / 100), "ip","$1","instance","(.*):.*" ))) or vector(0))
+
(sum(npu_chip_info_name{name=~".*310P3.*"}) * 44 or vector(0))
+
(sum(npu_chip_info_name{name=~".*910B4.*"}) * 280 or vector(0))
)', 'PFLOPS', 'gauge', '算力', 'national', '{"env": "prod"}', 'all_computing_power_not_allocated_total', NULL, 1, '2026-06-14 10:06:30', '2026-06-16 14:10:24');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(43, 'all', 'all_server_total', '全网服务器总数', '(count by() (sum by(server_name)(server_computing_power_total)) or vector(0))
+
(count by () (max by(ip)( label_replace( count by(instance)(DCGM_FI_DEV_GPU_UTIL) * 19.5, "ip","$1","instance","(.*):.*" ))) or vector(0))
+
(count by() (
  sum by(instance) (npu_chip_info_name{name=~".*310P3.*"}) * 44
  or
  sum by(instance) (npu_chip_info_name{name=~".*910B4.*"}) * 280
) or vector(0))', '台', 'gauge', '服务器', 'national', '{"env": "prod"}', 'all_server_total', NULL, 1, '2026-06-14 11:41:01', '2026-06-16 15:38:16');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(44, 'all', 'computing_power_not_allocated_total', '未分配算力容量', '(
sum by(source_prometheus)(server_computing_power_total{server_name=~".*"}) or sum by(source_prometheus)(vector(0))
+
sum by(source_prometheus)(npu_chip_info_name{name=~".*310P3.*"}) * 44 or sum by(source_prometheus)(vector(0))
+
sum by(source_prometheus)(npu_chip_info_name{name=~".*910B4.*"}) * 280 or sum by(source_prometheus)(vector(0))
+
sum by(source_prometheus)(
  max by(ip, source_prometheus)(
    label_replace(
      count by(instance, source_prometheus)(DCGM_FI_DEV_GPU_UTIL) * 19.5,
      "ip","$1","instance","(.*):.*"
    )
  )
) or sum by(source_prometheus)(vector(0))
)
-
(
sum by(source_prometheus)(server_computing_power_usage{server_name=~".*"}) or sum by(source_prometheus)(vector(0))
+
sum by(source_prometheus)(
  max by(ip, source_prometheus)(
    label_replace(
      sum by(instance, source_prometheus)(DCGM_FI_DEV_GPU_UTIL * 19.5 / 100),
      "ip","$1","instance","(.*):.*"
    )
  )
) or sum by(source_prometheus)(vector(0))
+
sum by(source_prometheus)(npu_chip_info_name{name=~".*310P3.*"}) * 44 or sum by(source_prometheus)(vector(0))
+
sum by(source_prometheus)(npu_chip_info_name{name=~".*910B4.*"}) * 280 or sum by(source_prometheus)(vector(0))
)', 'PFLOPS', 'gauge', '算力', 'national', '{"env": "prod"}', 'computing_power_not_allocated_total', NULL, 1, '2026-06-14 11:58:37', '2026-06-17 22:06:24');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(45, 'all', 'all_model_category_total', '全网模型类别数量', '1', '个', 'gauge', '模型', 'national', '{"env": "prod"}', 'all_model_category_total', NULL, 1, '2026-06-15 02:16:25', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(46, 'model_all', 'model_invocation_total', '模型调用总量', '(sum(model_call_count) or vector(0))', '次', 'counter', 'model', 'province', '{"env": "prod"}', 'MDL_INVOKE_TOTAL', '{"province": "省份", "model_type": "模型类型", "model_category": "模型分类"}', 1, '2026-06-15 02:52:31', '2026-06-16 17:20:52');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(47, 'model_all', 'model_token_total', 'Token总量', '(sum(model_info_token) or vector(0))', '亿', 'counter', 'model', 'province', '{"env": "prod"}', 'MDL_TOKEN_TOTAL', '{"province": "省份", "model_type": "模型类型", "model_category": "模型分类"}', 1, '2026-06-15 02:52:31', '2026-06-16 17:18:18');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(48, 'model_all', 'model_input_token_total', '输入Token量', '1', '亿', 'counter', 'model', 'province', '{"env": "prod"}', 'MDL_INPUT_TOKEN', '{"province": "省份", "model_type": "模型类型", "model_category": "模型分类"}', 1, '2026-06-15 02:52:31', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(49, 'model_all', 'model_output_token_total', '输出Token量', '1', '亿', 'counter', 'model', 'province', '{"env": "prod"}', 'MDL_OUTPUT_TOKEN', '{"province": "省份", "model_type": "模型类型", "model_category": "模型分类"}', 1, '2026-06-15 02:52:31', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(50, 'model_all', 'model_success_rate', '调用成功率', '1 - sum(model_fail_call_count) / sum(model_call_count)', '%', 'gauge', 'model', 'province', '{"env": "prod"}', 'MDL_SUCCESS_RATE', '{"province": "省份", "model_type": "模型类型", "model_category": "模型分类"}', 1, '2026-06-15 02:52:31', '2026-06-16 17:15:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(51, 'model_all', 'model_concurrency', '模型并发数', '1', '万 ', 'gauge', 'model', 'province', '{"env": "prod"}', 'MDL_CONCURRENCY', '{"province": "省份", "model_type": "模型类型", "model_category": "模型分类"}', 1, '2026-06-15 02:52:31', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(52, 'model_all', 'model_ttft', '首Token延迟', '(sum(model_info_token_delayed) or vector(0))', 'ms', 'gauge', 'model', 'province', '{"env": "prod"}', 'MDL_TTFT', '{"province": "省份", "model_type": "模型类型", "model_category": "模型分类"}', 1, '2026-06-15 02:52:31', '2026-06-16 16:42:42');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(53, 'model_all', 'model_tpot', '每输出Token耗时', '1', 'ms/token', 'gauge', 'model', 'province', '{"env": "prod"}', 'MDL_TPOT', '{"province": "省份", "model_type": "模型类型", "model_category": "模型分类"}', 1, '2026-06-15 02:52:31', '2026-06-16 09:39:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(54, 'CPO', 'province-memory-avg-line', '按网省查询显存平均利用率', '(avg_over_time((sum(server_vram_usage{province=~"$province"}) / sum(server_vram_total{province=~"$province"}))[24h:1m]) or vector(0))
+
(max by(ip) (label_replace(avg_over_time((sum by(instance)(DCGM_FI_DEV_FB_USED)  /
(sum by(instance)(DCGM_FI_DEV_FB_FREE) + sum by(instance)(DCGM_FI_DEV_FB_USED)) * 100)[1d:]),"ip", "$1", "instance", "(.*):.*")) or vector(0))
+
(avg_over_time(
  (
    npu_chip_info_hbm_used_memory{instance=~".*"}
    /
    npu_chip_info_hbm_total_memory{instance=~".*"}
  )[24h:1m]
) or vector(0))', '%', 'gauge', '算力', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-16 20:03:06');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(55, 'CPO', 'province-core-rate-not-work-avg-lie', '按网省查询算力非工作时段平均利用率', 'avg_over_time(server_computing_power_utilization{province=~"$province"}[24h:1m])
* on() group_left() vector(1)
* (
    (
        (hour() >= 8 AND hour() < 11)
        OR (hour() == 11 AND minute() <= 30)
        OR (hour() >= 14 AND hour() < 18)
    ) != 1
)
or vector(0)
+
avg_over_time(npu_chip_info_utilization{instance=~"$instance"}[24h])
* on() group_left() vector(1)
* (
    (
        (hour() >= 8 AND hour() < 11)
        OR (hour() == 11 AND minute() <= 30)
        OR (hour() >= 14 AND hour() < 18)
    ) != 1
)
or vector(0)', '%', 'gauge', '算力', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-17 14:56:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(56, 'CPO', 'province-core-rate-work-avg-line', '按网省查询算力工作时段平均利用率', 'avg_over_time(server_computing_power_utilization{province=~"$province"}[24h:1m])
* on() group_left() vector(1)
* (
    (hour() >= 8 AND hour() < 11)
    OR (hour() == 11 AND minute() <= 30)
    OR (hour() >= 14 AND hour() < 18)
)
or vector(0)
+
avg_over_time(npu_chip_info_utilization{instance=~"$instance"}[24h])
* on() group_left() vector(1)
* (
    (hour() >= 8 AND hour() < 11)
    OR (hour() == 11 AND minute() <= 30)
    OR (hour() >= 14 AND hour() < 18)
)
or vector(0)', '%', 'gauge', '算力', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-17 14:56:52');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(57, 'CPO', 'province-core-rate-avg-line', '按网省查询算力平均利用率', '(avg_over_time((server_computing_power_utilization{province=~"$province"})[24h:1m]) or vector(0))
+
(avg_over_time( sum by(instance)(DCGM_FI_DEV_GPU_UTIL * 19.5 / 100) [1d:1m]) or vector(0))
+
(avg_over_time(npu_chip_info_utilization{instance=~".*"}[24h]) or vector(0))', '%', 'gauge', '算力', 'national', '{"env": "prod"}', '', NULL, 1, '2026-06-10 09:03:33', '2026-06-16 20:16:36');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(58, 'all', 'all_type_ai_card_total', '全网各类型加速卡总数', '(sum by(ai_card_type) (server_vram_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
+
(max by (ip) (label_replace(count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}), "ip","$1","instance","(.*):.*")) or vector(0))
+
(count(npu_chip_info_name{source_prometheus=~"${sourcePrometheus}"}) or vector(0))', '个', 'gauge', '加速卡', 'national', '{"env": "prod"}', 'all_type_ai_card_total', NULL, 1, '2026-06-15 11:50:33', '2026-06-22 16:37:08');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(59, 'all', 'all_in_the_computing_power_server', '在运算力服务器( 台)', 'count by(source_prometheus) (
  (
    (avg by(server_name, source_prometheus)(server_computing_power_utilization{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) * sum by(server_name, source_prometheus)(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
    +
    (sum by(server_name, source_prometheus, ip)(max by(ip)(label_replace(sum by(instance, source_prometheus)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5 / 100), "ip","$1","instance","(.*):.*"))) or vector(0))
    +
    (sum by(server_name, source_prometheus, instance)(avg(npu_chip_info_utilization{instance=~".*", source_prometheus=~"${sourcePrometheus}"}) by (instance, source_prometheus) * on(instance, source_prometheus) group_left count by(instance, source_prometheus)(npu_chip_info_name{instance=~".*", source_prometheus=~"${sourcePrometheus}"})) or vector(0))
  )
  /
  (
    (sum by(server_name, source_prometheus)(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
    +
    (sum by(server_name, source_prometheus, ip)(max by(ip)(label_replace(count by(instance, source_prometheus)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5), "ip","$1","instance","(.*):.*"))) or vector(0))
    +
    (sum by(server_name, source_prometheus, instance)(count by(instance, source_prometheus)(npu_chip_info_name{instance=~".*", source_prometheus=~"${sourcePrometheus}"}) * on(instance, source_prometheus) group_left avg by(instance, source_prometheus)(npu_chip_info_max_power{instance=~".*", source_prometheus=~"${sourcePrometheus}"})) or vector(0))
    + vector(1e-9)
  )
  * 100
  > bool 0
) or sum by(source_prometheus)(vector(0))', '', 'gauge', '', 'province', NULL, 'all_in_the_computing_power_server', NULL, 1, '2026-06-18 21:24:39', '2026-06-22 17:52:04');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(60, 'all', 'all_monitor_computing_power_servers', '监测算力服务器(台)', 'count by(source_prometheus) (
  (
    (avg by(server_name, source_prometheus)(server_computing_power_utilization{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) * sum by(server_name, source_prometheus)(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
    +
    (sum by(server_name, source_prometheus, ip)(max by(ip)(label_replace(sum by(instance, source_prometheus)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5 / 100), "ip","$1","instance","(.*):.*"))) or vector(0))
    +
    (sum by(server_name, source_prometheus, instance)(avg(npu_chip_info_utilization{instance=~".*", source_prometheus=~"${sourcePrometheus}"}) by (instance, source_prometheus) * on(instance, source_prometheus) group_left count by(instance, source_prometheus)(npu_chip_info_name{instance=~".*", source_prometheus=~"${sourcePrometheus}"})) or vector(0))
  )
  /
  (
    (sum by(server_name, source_prometheus)(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0))
    +
    (sum by(server_name, source_prometheus, ip)(max by(ip)(label_replace(count by(instance, source_prometheus)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5), "ip","$1","instance","(.*):.*"))) or vector(0))
    +
    (sum by(server_name, source_prometheus, instance)(count by(instance, source_prometheus)(npu_chip_info_name{instance=~".*", source_prometheus=~"${sourcePrometheus}"}) * on(instance, source_prometheus) group_left avg by(instance, source_prometheus)(npu_chip_info_max_power{instance=~".*", source_prometheus=~"${sourcePrometheus}"})) or vector(0))
    + vector(1e-9)
  )
  * 100
  > bool 0
) or sum by(source_prometheus)(vector(0))', '', 'gauge', '', 'province', NULL, 'all_monitor_computing_power_servers', NULL, 1, '2026-06-18 21:25:14', '2026-06-22 17:53:13');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(61, 'all', 'all_monitor_computing_power_cards', '监测算力卡(张)', 'count by(source_prometheus) (
  (
    avg by(source_prometheus, server_name)(server_computing_power_utilization{source_prometheus=~"${sourcePrometheus}"})
    * sum by(source_prometheus, server_name)(server_vram_total{source_prometheus=~"${sourcePrometheus}"})
    or vector(0)
  )
  /
  (sum by(source_prometheus, server_name)(server_vram_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0) + vector(1e-9))
  * 100 > bool 0
  OR
  (
    label_replace(
      avg by(source_prometheus, instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}),
      "ip","$1","instance","(.*):.*"
    ) or vector(0)
  ) > bool 0
  OR
  (
    avg by(source_prometheus, instance)(npu_chip_info_utilization{instance=~".*", source_prometheus=~"${sourcePrometheus}"}) or vector(0)
  ) > bool 0
) or sum by(source_prometheus)(vector(0))', '', 'gauge', '', 'province', NULL, 'all_monitor_computing_power_cards', NULL, 1, '2026-06-18 21:25:49', '2026-06-22 18:04:42');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(62, 'all', 'all_domestic_production_rate', '国产化率（例：升腾、英伟达等）', 'label_replace(
  sum by(source_prometheus)(server_vram_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0),
  "ai_card_type", "PPU", "source_prometheus", ".+"
)
+ label_replace(
  max by (ip, source_prometheus) (
    label_replace(
      count by(instance, source_prometheus)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}),
      "ip","$1","instance","(.*):.*"
    )
  ) or vector(0),
  "ai_card_type", "英伟达", "source_prometheus", ".+"
)
+ label_replace(
  count by(source_prometheus)(npu_chip_info_name{source_prometheus=~"${sourcePrometheus}"}) or vector(0),
  "ai_card_type", "昇腾", "source_prometheus", ".+"
)
/ on(source_prometheus) group_left()
(
  (sum by(source_prometheus)(server_vram_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (max by (ip, source_prometheus) (label_replace(count by(instance, source_prometheus)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}), "ip","$1","instance","(.*):.*")) or vector(0))
  +
  (count by(source_prometheus)(npu_chip_info_name{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  + vector(1e-9)
)
* 100 or sum by(source_prometheus, ai_card_type)(vector(0))', '', 'gauge', '', 'province', NULL, 'all_domestic_production_rate', NULL, 1, '2026-06-18 21:26:25', '2026-06-22 18:26:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(63, 'all', 'all_ai_card_memory_utilization_quarter-on-quarter', '算力平均利用率（环比）', '(
  (
    avg(server_computing_power_utilization{source_prometheus=~"${sourcePrometheus}"}) * sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"})
    or vector(0)
  )
  +
  (
    sum(max by(ip)(label_replace(sum by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5 / 100), "ip","$1","instance","(.*):.*")))
    or vector(0)
  )
  +
  (
    sum(avg(npu_chip_info_utilization{source_prometheus=~"${sourcePrometheus}"}) by (instance) * count by(instance)(npu_chip_info_name{source_prometheus=~"${sourcePrometheus}"}))
    or vector(0)
  )
)
/
(
  (sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
  +
  (sum(max by(ip)(label_replace(count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5), "ip","$1","instance","(.*):.*"))) or vector(0))
  +
  (sum(count(npu_chip_info_name{name=~".*310P3.*"}) * 44 + count(npu_chip_info_name{name=~".*910B4.*"}) * 280) or vector(0))
)
* 100
* on() group_left() vector(1)
-
(
  (
    avg(server_computing_power_utilization{source_prometheus=~"${sourcePrometheus}"} offset 1d) * sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"} offset 1d)
    or vector(0)
  )
  +
  (
    sum(max by(ip)(label_replace(sum by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} offset 1d * 19.5 / 100), "ip","$1","instance","(.*):.*")))
    or vector(0)
  )
  +
  (
    sum(avg(npu_chip_info_utilization{source_prometheus=~"${sourcePrometheus}"} offset 1d) by (instance) * count by(instance)(npu_chip_info_name{source_prometheus=~"${sourcePrometheus}"} offset 1d))
    or vector(0)
  )
)
/
(
  (sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"} offset 1d) or vector(0))
  +
  (sum(max by(ip)(label_replace(count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} offset 1d) * 19.5, "ip","$1","instance","(.*):.*"))) or vector(0))
  +
  (sum(count(npu_chip_info_name{name=~".*310P3.*"} offset 1d) * 44 + count(npu_chip_info_name{name=~".*910B4.*"} offset 1d) * 280) or vector(0))
)
* 100
* on() group_left() vector(1)', '', 'gauge', '', 'province', NULL, 'all_ai_card_memory_utilization_quarter-on-quarter', NULL, 1, '2026-06-18 21:28:17', '2026-06-22 16:53:09');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(64, 'all', 'ai_card_total_quarter_on_quarter', '算力使用率峰值卡数（环比）', '1', '', 'gauge', '', 'province', NULL, 'ai_card_total_quarter_on_quarter', NULL, 1, '2026-06-18 21:28:58', '2026-06-21 13:54:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(65, 'all', 'all_ai_card_memory_utilization_working_hours', '显存平均利用率（工作时段）', 'avg_over_time(
  (

    clamp_min(
      (day_of_week() >= 1 and day_of_week() <= 5)
      and
      (
        (hour() >= 8 and hour() < 11)
        or (hour() == 11 and minute() <= 30)
        or (hour() >= 14 and hour() < 18)
      ),
      0
    )
    *

    (
      avg_over_time(server_vram_usage{source_prometheus=~"${sourcePrometheus}"}[$range:1m]) or vector(0)
      +
      sum(max by (ip) (
        label_replace(
          sum by(instance)(avg_over_time(DCGM_FI_DEV_FB_USED{source_prometheus=~"${sourcePrometheus}"}[$range:1m])),
          "ip","$1","instance","(.*):.*"
        )
      )) or vector(0)
      +
      avg_over_time(npu_chip_info_hbm_used_memory{device!~"rootfs|HarddiskVolume.+",source_prometheus=~"${sourcePrometheus}"}[$range:1m]) or vector(0)
    )
    /

    (
      avg_over_time(server_vram_total{source_prometheus=~"${sourcePrometheus}"}[$range:1m]) or vector(0)
      +
      sum(max by (ip) (
        label_replace(
          sum by(instance)(
            avg_over_time(DCGM_FI_DEV_FB_FREE{source_prometheus=~"${sourcePrometheus}"}[$range:1m])
            + avg_over_time(DCGM_FI_DEV_FB_USED{source_prometheus=~"${sourcePrometheus}"}[$range:1m])
          ),
          "ip","$1","instance","(.*):.*"
        )
      )) or vector(0)
      +
      avg_over_time(npu_chip_info_hbm_total_memory{device!~"rootfs|HarddiskVolume.+",source_prometheus=~"${sourcePrometheus}"}[$range:1m]) or vector(0)
      + vector(1e-9)
    )
    * 100
  )[$range:1m]
) or vector(0)', '', 'gauge', '', 'province', NULL, 'all_ai_card_memory_utilization_working_hours', NULL, 1, '2026-06-18 21:30:00', '2026-06-22 17:42:09');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(66, 'all', 'all_ai_card_memory_utilization_working_hours_last_week', '显存平均利用率（较上周）', '(
  sum(avg_over_time(server_vram_usage{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}[$rangeStart] offset $rangeEnd)) or vector(0)
  +
  sum(max by (ip) (
    label_replace(
      sum by(instance)(avg_over_time(DCGM_FI_DEV_FB_USED{source_prometheus=~"${sourcePrometheus}"}[$rangeStart] offset $rangeEnd)),
      "ip","$1","instance","(.*):.*"
    )
  )) or vector(0)
  +
  sum(avg_over_time(npu_chip_info_hbm_used_memory{device!~"rootfs|HarddiskVolume.+",instance=~".*", source_prometheus=~"${sourcePrometheus}"}[$rangeStart] offset $rangeEnd)) or vector(0)
)
/
(
  sum(avg_over_time(server_vram_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}[$rangeStart] offset $rangeEnd)) or vector(0)
  +
  sum(max by (ip) (
    label_replace(
      sum by(instance)(
        avg_over_time(DCGM_FI_DEV_FB_FREE{source_prometheus=~"${sourcePrometheus}"}[$rangeStart] offset $rangeEnd)
        + avg_over_time(DCGM_FI_DEV_FB_USED{source_prometheus=~"${sourcePrometheus}"}[$rangeStart] offset $rangeEnd)
      ),
      "ip","$1","instance","(.*):.*"
    )
  )) or vector(0)
  +
  sum(avg_over_time(npu_chip_info_hbm_total_memory{device!~"rootfs|HarddiskVolume.+",node=~".*", source_prometheus=~"${sourcePrometheus}"}[$rangeStart] offset $rangeEnd)) or vector(0)
)
* 100', '', 'gauge', '', 'province', NULL, 'all_ai_card_memory_utilization_working_hours_last_week', NULL, 1, '2026-06-18 21:30:28', '2026-06-22 16:45:08');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(67, 'all', 'all_ai_card_memory_utilization_not_working_hours', '显存平均利用率（非工作时段）', 'avg_over_time(
  (
    # 非工作时段标记：修复NOT语法，用布尔!=1取反
    clamp_min(
      (day_of_week() == 0 OR day_of_week() == 6)
      OR
      (
        day_of_week() >= 1 AND day_of_week() <= 5
        AND (
          (
            (hour() >= 8 and hour() < 11)
            or (hour() == 11 and minute() <= 30)
            or (hour() >= 14 and hour() < 18)
          ) != 1
        )
      ),
      0
    )
    *
    (
      avg_over_time(server_vram_usage{source_prometheus=~"${sourcePrometheus}"}[$range:1m]) or vector(0)
      +
      sum(max by (ip) (
        label_replace(
          sum by(instance)(avg_over_time(DCGM_FI_DEV_FB_USED{source_prometheus=~"${sourcePrometheus}"}[$range:1m])),
          "ip","$1","instance","(.*):.*"
        )
      )) or vector(0)
      +
      avg_over_time(npu_chip_info_hbm_used_memory{device!~"rootfs|HarddiskVolume.+",source_prometheus=~"${sourcePrometheus}"}[$range:1m]) or vector(0)
    )
    /
    (
      avg_over_time(server_vram_total{source_prometheus=~"${sourcePrometheus}"}[$range:1m]) or vector(0)
      +
      sum(max by (ip) (
        label_replace(
          sum by(instance)(
            avg_over_time(DCGM_FI_DEV_FB_FREE{source_prometheus=~"${sourcePrometheus}"}[$range:1m])
            + avg_over_time(DCGM_FI_DEV_FB_USED{source_prometheus=~"${sourcePrometheus}"}[$range:1m])
          ),
          "ip","$1","instance","(.*):.*"
        )
      )) or vector(0)
      +
      avg_over_time(npu_chip_info_hbm_total_memory{device!~"rootfs|HarddiskVolume.+",source_prometheus=~"${sourcePrometheus}"}[$range:1m]) or vector(0)
      + vector(1e-9)
    )
    * 100
  )[$range:1m]
) or vector(0)', '', 'gauge', '', 'province', NULL, 'all_ai_card_memory_utilization_not_working_hours', NULL, 1, '2026-06-18 21:31:02', '2026-06-22 17:51:20');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(69, 'all', 'all_ai_card_memory_utilization_not_working_hours_last_week', '显存平均利用率（非工作时段较上周）', 'avg_over_time(
  (
    (
      (avg(server_computing_power_utilization{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}) * sum(server_computing_power_total{server_name=~"${sourcePrometheus}"}) or vector(0))
      +
      (sum(max by(ip)(label_replace(sum by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5 / 100), "ip","$1","instance","(.*):.*"))) or vector(0))
      +
      (sum(avg(npu_chip_info_utilization{instance=~".*", source_prometheus=~"${sourcePrometheus}"}) by (instance) * on(instance) group_left count(npu_chip_info_name{instance=~".*", source_prometheus=~"${sourcePrometheus}"})) or vector(0))
    )
    /
    (
      (sum(server_computing_power_total{server_name=~"${sourcePrometheus}"}) or vector(0))
      +
      (sum(max by(ip)(label_replace(count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}) * 19.5, "ip","$1","instance","(.*):.*"))) or vector(0))
      +
      (sum(count(npu_chip_info_name{instance=~".*", source_prometheus=~"${sourcePrometheus}"}) * on(instance) group_left avg(npu_chip_info_max_power{instance=~"${sourcePrometheus}"})) or vector(0))
      + vector(1e-9)
    )
    * clamp_min(
      (day_of_week() == 0 OR day_of_week() == 6)
      OR
      (
        day_of_week() >= 1 AND day_of_week() <= 5
        AND NOT (
          (hour() >= 8 AND hour() < 11)
          OR (hour() == 11 AND minute() < 30)
          OR (hour() >= 14 AND hour() < 18)
        )
      ),
      0
    )
    AND time() >= $rangeStart AND time() <= $rangeEnd
  )[$range:1m]
) * 100', '', 'gauge', '', 'province', NULL, 'all_ai_card_memory_utilization_not_working_hours_last_week', NULL, 1, '2026-06-18 21:32:33', '2026-06-22 17:21:15');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(70, 'all', 'ai_card_time_power_utilization_last_week', '算力平均利用率（工作时段较上周）', 'avg_over_time(
  (
    (
      ((hour() >= 8) < bool 1) * ((hour() < 11) < bool 1)
      + ((hour() == 11) < bool 1) * ((minute() <= 30) < bool 1)
      + ((hour() >= 14) < bool 1) * ((hour() < 18) < bool 1)
    ) > bool 0
    *
    (
      (avg(server_computing_power_utilization{source_prometheus=~"${sourcePrometheus}"}) * sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
      +
      (sum(max by(ip)(label_replace(sum by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5 / 100), "ip","$1","instance","(.*):.*"))) or vector(0))
      +
      (sum(avg(npu_chip_info_utilization{source_prometheus=~"${sourcePrometheus}"}) by (instance) * count by(instance)(npu_chip_info_name{source_prometheus=~"${sourcePrometheus}"})) or vector(0))
    )
    /
    (
      (sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
      +
      (sum(max by(ip)(label_replace(count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5), "ip","$1","instance","(.*):.*"))) or vector(0))
      +
      (sum(count(npu_chip_info_name{name=~".*310P3.*"}) * 44 + count(npu_chip_info_name{name=~".*910B4.*"}) * 280) or vector(0))
      + vector(1e-9)
    )
    * 100
  )[$rangeStart:1m] offset $rangeEnd
) or vector(0)', '', 'gauge', '', 'province', NULL, 'ai_card_time_power_utilization_last_week', NULL, 1, '2026-06-18 21:34:51', '2026-06-22 19:37:45');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(71, 'all', 'all_ai_core_rate_not_work_avg_last_week', '算力平均利用率（非工作时段较上周）', 'avg_over_time(
  (
    (
      (
        ((hour() >= 8) < bool 1) * ((hour() < 11) < bool 1)
        + ((hour() == 11) < bool 1) * ((minute() <= 30) < bool 1)
        + ((hour() >= 14) < bool 1) * ((hour() < 18) < bool 1)
      ) > bool 0
    ) != bool 1
    *
    (
      (avg(server_computing_power_utilization{source_prometheus=~"${sourcePrometheus}"}) * sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
      +
      (sum(max by(ip)(label_replace(sum by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5 / 100), "ip","$1","instance","(.*):.*"))) or vector(0))
      +
      (sum(avg(npu_chip_info_utilization{source_prometheus=~"${sourcePrometheus}"}) by (instance) * count by(instance)(npu_chip_info_name{source_prometheus=~"${sourcePrometheus}"})) or vector(0))
    )
    /
    (
      (sum(server_computing_power_total{source_prometheus=~"${sourcePrometheus}"}) or vector(0))
      +
      (sum(max by(ip)(label_replace(count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"} * 19.5), "ip","$1","instance","(.*):.*"))) or vector(0))
      +
      (sum(count(npu_chip_info_name{name=~".*310P3.*"}) * 44 + count(npu_chip_info_name{name=~".*910B4.*"}) * 280) or vector(0))
      + vector(1e-9)
    )
    * 100
  )[1m:1m] offset 7d
) or vector(0)', '', 'gauge', '', 'province', NULL, 'all_ai_core_rate_not_work_avg_last_week', NULL, 1, '2026-06-18 21:35:31', '2026-06-22 17:21:53');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(72, 'all', 'all_computing_power_usage_trend_card_allocation_rate', '算力使用趋势(%)（卡分配率)', '1', '', 'gauge', '', 'province', NULL, 'all_computing_power_usage_trend_card_allocation_rate', NULL, 1, '2026-06-18 21:39:26', '2026-06-21 13:54:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(73, 'all', 'all_model_invocation_details', '全网模型详情中的模型名称', 'npu_chip_info_hbm_total_memory', '', 'gauge', '', 'province', NULL, 'all_model_invocation_details', NULL, 1, '2026-06-21 13:54:30', '2026-06-22 09:46:44');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(74, 'all', 'all_model_invocation_details_vram_capacity', '模型详情下的显存', 'sum(DCGM_FI_DEV_FB_FREE + DCGM_FI_DEV_FB_USED)', '', 'gauge', '', 'province', NULL, 'all_model_invocation_details_vram_capacity', NULL, 1, '2026-06-21 14:25:13', '2026-06-22 11:28:39');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(75, 'all', 'all_model_invocation_detailes_total_invocation', '模型详情中的总调用量', '1', '', 'gauge', '', 'province', NULL, 'all_model_invocation_detailes_total_invocation', NULL, 1, '2026-06-21 14:27:30', '2026-06-21 14:27:30');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(76, 'all', 'all_model_invocation_detailes_total_token', '模型详情中的token总量', '1', '', 'gauge', '', 'province', NULL, 'all_model_invocation_detailes_total_token', NULL, 1, '2026-06-21 14:28:32', '2026-06-21 14:28:32');
INSERT INTO cap.prom_metric_lib (id, region, metric_name, metric_chn_name, promql, unit, metric_type, business_domain, `level`, labels, hq_metric_code, label_name_map, status, create_time, update_time) VALUES(77, 'all', 'all_computing_power_total_quarter', '算力容量（PFLOPS）环比', '(
  (
    (avg_over_time(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}[$range:1m]) or vector(0))
    +
    (avg_over_time(npu_chip_info_name{name=~".*310P3.*", source_prometheus=~"${sourcePrometheus}"}[$range:1m]) * 44 or vector(0))
    +
    (avg_over_time(npu_chip_info_name{name=~".*910B4.*", source_prometheus=~"${sourcePrometheus}"}[$range:1m]) * 280 or vector(0))
    +
    (
      avg_over_time(
        max by(ip)(
          label_replace(
            count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}) * 19.5,
            "ip","$1","instance","(.*):.*"
          )
        )[$range:1m]
      ) or vector(0)
    )
  )

  /
  (
    (avg_over_time(server_computing_power_total{server_name=~".*", source_prometheus=~"${sourcePrometheus}"}[$rangeStart:1m] offset $rangeEnd) or vector(0))
    +
    (avg_over_time(npu_chip_info_name{name=~".*310P3.*", source_prometheus=~"${sourcePrometheus}"}[$rangeStart:1m] offset $rangeEnd) * 44 or vector(0))
    +
    (avg_over_time(npu_chip_info_name{name=~".*910B4.*", source_prometheus=~"${sourcePrometheus}"}[$rangeStart:1m] offset $rangeEnd) * 280 or vector(0))
    +
    (
      avg_over_time(
        max by(ip)(
          label_replace(
            count by(instance)(DCGM_FI_DEV_GPU_UTIL{source_prometheus=~"${sourcePrometheus}"}) * 19.5,
            "ip","$1","instance","(.*):.*"
          )
        )[$rangeStart:1m] offset $rangeEnd
      ) or vector(0)
    )
  )
)
* 100
or vector(0)', '', 'gauge', '', 'province', NULL, 'all_computing_power_total_quarter', NULL, 1, '2026-06-22 21:16:33', '2026-06-22 21:31:09');