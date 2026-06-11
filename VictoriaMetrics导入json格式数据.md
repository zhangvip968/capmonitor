### 如何导入 JSON 行格式的数据[#](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#how-to-import-data-in-json-line-format)

VictoriaMetrics在端点接受JSON行格式的度量数据。有关此格式的详细信息，请参见[这些文档](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#json-line-format)。`/api/v1/import`

通过 [/api/v1/export](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#how-to-export-data-in-json-line-format) 导入数据的示例：

```
# Export the data from <source-victoriametrics>:
curl http://source-victoriametrics:8428/api/v1/export -d 'match={__name__!=""}' > exported_data.jsonl

# Import the data to <destination-victoriametrics>:
curl -X POST http://destination-victoriametrics:8428/api/v1/import -T exported_data.jsonl
```

将HTTP请求头传递给 以导入gzip化数据：`Content-Encoding: gzip``/api/v1/import`

```
# Export gzipped data from <source-victoriametrics>:
curl -H 'Accept-Encoding: gzip' http://source-victoriametrics:8428/api/v1/export -d 'match={__name__!=""}' > exported_data.jsonl.gz

# Import gzipped data to <destination-victoriametrics>:
curl -X POST -H 'Content-Encoding: gzip' http://destination-victoriametrics:8428/api/v1/import -T exported_data.jsonl.gz
```

通过传递查询 arg，可以为所有导入的时间序列添加额外标签。 例如，会为所有导入的时间序列添加标签。`extra_label=name=value``/api/v1/import?extra_label=foo=bar``"foo":"bar"`

请注意，导入历史数据后可能需要刷新响应缓存。详情请参见[这些文档](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#backfilling)。

VictoriaMetrics 会逐行解析输入的 JSON 行。它会将整行 JSON 加载到内存中，然后解析出来，再将解析后的样本保存到持久存储中。 这意味着VictoriaMetrics在导入过长的JSON行时可能会占用大量内存。 解决办法是把过长的JSON行拆分成更短的行。如果单个时间序列的样本被拆分到多行JSON中，也没关系。 通过 [/api/v1/export](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#how-to-export-data-in-json-line-format) 导出时，可以通过查询 arg 限制 JSON 行长。`max_rows_per_line`

VictoriaMetrics 可解析的最大 JSON 行长度受命令行标志值限制。`-import.maxLineLen`



## JSON 行格式[#](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#json-line-format)

VictoriaMetrics 接受 JSON 行格式的数据，地址为 [/api/v1/import](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#how-to-import-data-in-json-line-format)，并以该格式导出数据，地址为 [/api/v1/export](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#how-to-export-data-in-json-line-format) 。

该格式遵循 [JSON 流式的概念](https://jsonlines.org/)，例如每行包含带有以下格式的度量数据的 JSON 对象：

```
{
  // metric contains metric name plus labels for a particular time series
  "metric":{
    "__name__": "metric_name",  // <- this is metric name

    // Other labels for the time series

    "label1": "value1",
    "label2": "value2",
    ...
    "labelN": "valueN"
  },

  // values contains raw sample values for the given time series
  "values": [1, 2.345, -678],

  // timestamps contains raw sample UNIX timestamps in milliseconds for the given time series
  // every timestamp is associated with the value at the corresponding position
  "timestamps": [1549891472010,1549891487724,1549891503438]
}
```

注意每个 JSON 对象必须写成一行，例如所有换行字符必须从中移除。[/api/v1/import](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#how-to-import-data-in-json-line-format) handler 不接受超过 JSON 值的行 传递给命令行标志（默认为10MB）。`-import.maxLineLen`

建议每行通过1K-10K采样，以实现/[api/v1/import](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#how-to-import-data-in-json-line-format)中最大的数据摄取性能。 过长的JSON线可能会增加VictoriaMetrics端的内存使用率。

[/api/v1/export](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#how-to-export-data-in-json-line-format) 处理程序接受查询 arg，这允许限制每行导出的采样数。`max_rows_per_line`

将同一[时间序列](https://docs.victoriametrics.com/victoriametrics/keyconcepts/#time-series)的[原始样本](https://docs.victoriametrics.com/victoriametrics/keyconcepts/#raw-samples)拆分到多条线是可以的。

请求 [/api/v1/import](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#how-to-import-data-in-json-line-format) 的行数可以任意——它们是以流式方式导入的。



## 回填[#](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#backfilling)

VictoriaMetrics 接受[任何支持的采集方式](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#how-to-import-time-series-data)的无限制地获取顺序错置的历史数据。只需确保回填数据在配置的[保留期限](https://docs.victoriametrics.com/victoriametrics/#retention)内。

通过[vmalert了解如何回填录制规则](https://docs.victoriametrics.com/victoriametrics/vmalert/#rules-backfilling)。

建议在写入时禁用带有命令行标志[的查询缓存](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#rollup-result-cache) 带有过去时间戳的历史数据，因为缓存假设数据写入为 当前时间戳。回填完成后可以启用查询缓存。`-search.disableCache`

另一种解决方案是在回填完成后查询 [/internal/resetRollupResultCache](https://docs.victoriametrics.com/victoriametrics/url-examples/#internalresetrollupresultcache)。这将重置[查询缓存](https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#rollup-result-cache) ，该缓存可能包含回填过程中缓存的不完整数据。

还有一种解决方案是提高旗标值以禁用缓存 对于时间戳接近当前时间的数据。单节点VictoriaMetrics自动重置响应 当时间戳比之前的样本被导入时，缓存。`-search.cacheTimestampOffset``now - search.cacheTimestampOffset`