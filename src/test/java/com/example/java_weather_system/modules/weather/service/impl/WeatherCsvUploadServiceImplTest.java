package com.example.java_weather_system.modules.weather.service.impl;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.infrastructure.filehandler.FileMetadata;
import com.example.java_weather_system.infrastructure.filehandler.FileUploadService;
import com.example.java_weather_system.infrastructure.storage.StoredFile;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherCsvUploadCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherCsvUploadResponseDTO;
import com.example.java_weather_system.modules.weather.entity.WeatherData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link WeatherCsvUploadServiceImpl} 单元测试。
 *
 * <p>被测的是 CSV 导入的「编排逻辑」：文件落盘 → 读回 → 流式解析 → 批量入库 → 清理。
 * DB 与文件系统全部 Mock，验证的是业务规则而不是 SQL（SQL 幂等由
 * {@code ON CONFLICT DO NOTHING} 保证，属于集成测试范畴）。
 *
 * <p>覆盖重点：
 * <ol>
 *     <li>行解析：时间 5 种格式、默认区域兜底、数值/整数/字符串空值</li>
 *     <li>表头校验：缺 observed_at 直接拒绝</li>
 *     <li>编码探测：UTF-8 与 GBK 都要能读（中文 Windows 的 Excel 默认导出 GBK）</li>
 *     <li>失败清理：解析抛异常时必须删掉刚落盘的临时文件</li>
 *     <li>大小限制：>50MB 直接拒绝，不进入解析</li>
 * </ol>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WeatherCsvUploadServiceImplTest {

    private static final String STORED_PATH = "csv/import/test.csv";

    @Mock
    private FileUploadService fileUploadService;
    @Mock
    private WeatherDataBatchInserter batchInserter;
    @Mock
    private RegionService regionService;

    @InjectMocks
    private WeatherCsvUploadServiceImpl service;

    @BeforeEach
    void setUp() {
        // upload() 会注册 afterCommit 回调清理临时文件，
        // 单元测试没有真实事务，需要手动开启同步器，否则 registerSynchronization 抛异常
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    // ------------------------------------------------------------------
    // 夹具
    // ------------------------------------------------------------------

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void givenRegions(Long... ids) {
        LambdaQueryChainWrapper<Region> wrapper = mock(LambdaQueryChainWrapper.class);
        when(regionService.lambdaQuery()).thenReturn(wrapper);
        when(wrapper.eq(any(), any())).thenReturn(wrapper);
        List<Region> regions = Arrays.stream(ids)
                .map(id -> Region.builder().id(id).name("区域" + id).regionType("administrative").build())
                .toList();
        when(wrapper.list()).thenReturn(regions);
    }

    private MultipartFile givenFile(byte[] content) {
        MultipartFile file = new MockMultipartFile("file", "test.csv", "text/csv", content);
        when(fileUploadService.upload(any(MultipartFile.class), eq("csv/import")))
                .thenReturn(FileUploadService.UploadResult.builder()
                        .storedFile(StoredFile.builder().path(STORED_PATH).size(content.length).build())
                        .metadata(FileMetadata.builder().type("csv").build())
                        .build());
        when(fileUploadService.load(STORED_PATH)).thenReturn(content);
        return file;
    }

    /** 默认让批量入库「全部成功」，返回入参行数 */
    private void givenAllInserted() {
        when(batchInserter.insertBatch(anyList(), eq("CSV")))
                .thenAnswer(inv -> ((List<?>) inv.getArgument(0)).size());
    }

    private byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    private List<WeatherData> captureInsertedRows() {
        ArgumentCaptor<List<WeatherData>> captor = ArgumentCaptor.forClass(List.class);
        verify(batchInserter).insertBatch(captor.capture(), eq("CSV"));
        return captor.getValue();
    }

    // ------------------------------------------------------------------
    // 1. 正常导入
    // ------------------------------------------------------------------

    @Test
    @DisplayName("三行数据 → totalRows=3 / inserted=3 / skipped=0，字段与时间正确落位")
    void should_parse_valid_rows() {
        givenRegions(1L);
        givenAllInserted();
        MultipartFile file = givenFile(utf8("""
                region_id,observed_at,temperature,humidity,wind_direction
                1,2026-08-01 12:00,25.5,60,东北
                1,2026-08-01T13:00:00+08:00,26.5,61,东
                1,2026-08-01,27,,南
                """));

        WeatherCsvUploadResponseDTO result = service.upload(file, new WeatherCsvUploadCommandDTO());

        assertThat(result.getTotalRows()).isEqualTo(3);
        assertThat(result.getInserted()).isEqualTo(3);
        assertThat(result.getSkipped()).isZero();
        assertThat(result.getDataSource()).isEqualTo("CSV");
        assertThat(result.getErrors()).isEmpty();

        List<WeatherData> rows = captureInsertedRows();
        assertThat(rows).hasSize(3);

        WeatherData first = rows.get(0);
        assertThat(first.getRegionId()).isEqualTo(1L);
        assertThat(first.getObservedAt())
                .isEqualTo(OffsetDateTime.parse("2026-08-01T12:00:00+08:00"));
        assertThat(first.getTemperature()).isEqualByComparingTo(new BigDecimal("25.5"));
        assertThat(first.getHumidity()).isEqualByComparingTo(new BigDecimal("60"));
        assertThat(first.getWindDirection()).isEqualTo("东北");
        assertThat(first.getDataSource()).isEqualTo("CSV");

        // 纯日期（00:00）也要能解析，按 +08:00 补齐时区
        assertThat(rows.get(2).getObservedAt())
                .isEqualTo(OffsetDateTime.parse("2026-08-01T00:00:00+08:00"));
        // 空字符串字段 → null，而不是 0
        assertThat(rows.get(2).getHumidity()).isNull();
    }

    @Test
    @DisplayName("批量入库返回更少行数（撞唯一索引被 ON CONFLICT 忽略）→ skipped 正确反映")
    void should_report_skipped_when_conflict_ignored() {
        givenRegions(1L);
        // 两行都提交，但数据库只插入 1 行（另一行与已有数据重复）
        when(batchInserter.insertBatch(anyList(), eq("CSV"))).thenReturn(1);
        MultipartFile file = givenFile(utf8("""
                region_id,observed_at,temperature
                1,2026-08-01 12:00,25
                1,2026-08-01 12:00,25
                """));

        WeatherCsvUploadResponseDTO result = service.upload(file, new WeatherCsvUploadCommandDTO());

        assertThat(result.getTotalRows()).isEqualTo(2);
        assertThat(result.getInserted()).isEqualTo(1);
        assertThat(result.getSkipped()).isEqualTo(1);
    }

    @Test
    @DisplayName("CSV 无 region_id 列 → 用 defaultRegionId 兜底")
    void should_fallback_to_default_region_id() {
        givenRegions(7L);
        givenAllInserted();
        MultipartFile file = givenFile(utf8("observed_at,temperature\n2026-08-01 12:00,25\n"));
        WeatherCsvUploadCommandDTO cmd = new WeatherCsvUploadCommandDTO();
        cmd.setDefaultRegionId(7L);

        service.upload(file, cmd);

        assertThat(captureInsertedRows()).singleElement()
                .extracting(WeatherData::getRegionId).isEqualTo(7L);
    }

    // ------------------------------------------------------------------
    // 2. 表头 / 行校验失败
    // ------------------------------------------------------------------

    @Test
    @DisplayName("缺 observed_at 列 → CSV_INVALID_HEADER，并清理已落盘的临时文件")
    void should_reject_when_observed_at_missing() {
        givenRegions(1L);
        MultipartFile file = givenFile(utf8("temperature\n25\n"));

        BusinessException ex = catchThrowableOfType(
                () -> service.upload(file, new WeatherCsvUploadCommandDTO()), BusinessException.class);

        assertThat(ex.getCode()).isEqualTo(ResultCode.CSV_INVALID_HEADER.getCode());
        // 关键：解析失败必须删掉刚落盘的垃圾文件
        verify(fileUploadService).delete(STORED_PATH);
        verify(batchInserter, never()).insertBatch(anyList(), anyString());
    }

    @Test
    @DisplayName("region_id 不存在 → REGION_NOT_FOUND")
    void should_reject_unknown_region() {
        givenRegions(1L);
        MultipartFile file = givenFile(utf8("region_id,observed_at,temperature\n99,2026-08-01 12:00,25\n"));

        BusinessException ex = catchThrowableOfType(
                () -> service.upload(file, new WeatherCsvUploadCommandDTO()), BusinessException.class);

        assertThat(ex.getCode()).isEqualTo(ResultCode.REGION_NOT_FOUND.getCode());
        verify(fileUploadService).delete(STORED_PATH);
    }

    @Test
    @DisplayName("既无 region_id 列也无 defaultRegionId → PARAM_ERROR")
    void should_reject_when_region_id_absent() {
        givenRegions(1L);
        MultipartFile file = givenFile(utf8("observed_at,temperature\n2026-08-01 12:00,25\n"));

        BusinessException ex = catchThrowableOfType(
                () -> service.upload(file, new WeatherCsvUploadCommandDTO()), BusinessException.class);

        assertThat(ex.getCode()).isEqualTo(ResultCode.PARAM_ERROR.getCode());
    }

    @Test
    @DisplayName("时间格式无法识别 → PARAM_ERROR，文案指明列名与坏值")
    void should_reject_unparseable_time() {
        givenRegions(1L);
        MultipartFile file = givenFile(utf8("region_id,observed_at\n1,昨天下午\n"));

        BusinessException ex = catchThrowableOfType(
                () -> service.upload(file, new WeatherCsvUploadCommandDTO()), BusinessException.class);

        assertThat(ex.getCode()).isEqualTo(ResultCode.PARAM_ERROR.getCode());
        assertThat(String.valueOf(ex.getData())).contains("时间格式无法识别");
    }

    // ------------------------------------------------------------------
    // 3. 编码探测
    // ------------------------------------------------------------------

    @Test
    @DisplayName("GBK 编码的中文表头 → 自动探测编码并正常解析")
    void should_detect_gbk_encoding() {
        givenRegions(1L);
        givenAllInserted();
        byte[] gbk = "区域,观测时间,温度\n1,2026-08-01 12:00,25\n".getBytes(Charset.forName("GBK"));
        MultipartFile file = givenFile(gbk);

        WeatherCsvUploadResponseDTO result = service.upload(file, new WeatherCsvUploadCommandDTO());

        assertThat(result.getInserted()).isEqualTo(1);
        assertThat(captureInsertedRows()).singleElement()
                .extracting(WeatherData::getTemperature).isEqualTo(new BigDecimal("25"));
    }

    // ------------------------------------------------------------------
    // 4. 前置校验
    // ------------------------------------------------------------------

    @Test
    @DisplayName("空文件 → PARAM_ERROR，且根本不落盘")
    void should_reject_empty_file() {
        MultipartFile file = new MockMultipartFile("file", "empty.csv", "text/csv", new byte[0]);

        BusinessException ex = catchThrowableOfType(
                () -> service.upload(file, new WeatherCsvUploadCommandDTO()), BusinessException.class);

        assertThat(ex.getCode()).isEqualTo(ResultCode.PARAM_ERROR.getCode());
        verify(fileUploadService, never()).upload(any(), anyString());
    }

    @Test
    @DisplayName("超过 50MB → CSV_FILE_TOO_LARGE，且不落盘")
    void should_reject_oversized_file() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(50L * 1024 * 1024 + 1);

        BusinessException ex = catchThrowableOfType(
                () -> service.upload(file, new WeatherCsvUploadCommandDTO()), BusinessException.class);

        assertThat(ex.getCode()).isEqualTo(ResultCode.CSV_FILE_TOO_LARGE.getCode());
        verify(fileUploadService, never()).upload(any(), anyString());
    }

    @Test
    @DisplayName("批量边界：1001 行应分两批提交（1000 + 1）")
    void should_split_into_batches() {
        givenRegions(1L);
        givenAllInserted();

        StringBuilder csv = new StringBuilder("region_id,observed_at,temperature\n");
        LongStream.range(0, 1001).forEach(i ->
                csv.append("1,2026-08-01 12:00,").append(i % 30).append('\n'));
        MultipartFile file = givenFile(utf8(csv.toString()));

        WeatherCsvUploadResponseDTO result = service.upload(file, new WeatherCsvUploadCommandDTO());

        assertThat(result.getTotalRows()).isEqualTo(1001);
        assertThat(result.getInserted()).isEqualTo(1001);
        // BATCH_SIZE = 1000，所以 1001 行必然分两次调用 insertBatch
        verify(batchInserter, org.mockito.Mockito.times(2)).insertBatch(anyList(), eq("CSV"));
    }
}
