--liquibase formatted sql

--changeset admin:1 splitStatements:false endDelimiter:;
--comment: 全量初始化（不含审计功能，polaris_weather 模式）

-- ============================================================
-- 1. 启用必要扩展
-- ============================================================
CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS postgis;

-- ============================================================
-- 2. 创建所有业务表（不含 audit_log）
-- ============================================================

-- 用户表
CREATE TABLE IF NOT EXISTS users (
                                     id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                     uuid VARCHAR(255) UNIQUE NOT NULL,
    username VARCHAR(255) UNIQUE NOT NULL,
    password_hash TEXT NOT NULL,
    phone_number VARCHAR(20),
    role VARCHAR(20) DEFAULT 'user' NOT NULL,
    email VARCHAR(255),
    gender VARCHAR(10) DEFAULT 'UNKNOWN',
    status VARCHAR(20) DEFAULT 'ACTIVE',
    last_login TIMESTAMPTZ NULL,
    profile_json JSONB NULL,
    oauth_provider VARCHAR(50),
    mfa_enabled BOOLEAN DEFAULT FALSE NOT NULL,
    last_password_change TIMESTAMPTZ,
    preferred_locale VARCHAR(10) DEFAULT 'zh_CN',
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN DEFAULT FALSE,
    deleted_at TIMESTAMPTZ NULL,
    CONSTRAINT chk_user_role CHECK (role IN ('admin', 'user'))
    );

-- 区域表（含软删除）
CREATE TABLE IF NOT EXISTS regions (
                                       id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                       name VARCHAR(255) NOT NULL,
    code VARCHAR(20),
    region_type VARCHAR(20) NOT NULL,
    latitude DECIMAL(10,6),
    longitude DECIMAL(10,6),
    elevation DECIMAL(10,2),
    land_type VARCHAR(100),
    creator_id BIGINT,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN DEFAULT FALSE,
    deleted_at TIMESTAMPTZ NULL,
    CONSTRAINT fk_regions_creator FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_region_type CHECK (region_type IN ('administrative', 'monitor_point'))
    );

-- 行政边界表
CREATE TABLE IF NOT EXISTS admin_boundaries (
                                                id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                                region_id BIGINT NOT NULL,
                                                name VARCHAR(255) NOT NULL,
    geojson_file_path VARCHAR(500),
    level VARCHAR(20),
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_admin_boundaries_region FOREIGN KEY (region_id) REFERENCES regions(id) ON DELETE CASCADE
    );

-- 实时天气数据表（含扩展字段）
CREATE TABLE IF NOT EXISTS weather_data (
                                            id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                            region_id BIGINT NOT NULL,
                                            temperature DECIMAL(5,2),
    humidity DECIMAL(5,2),
    wind_speed DECIMAL(5,2),
    wind_direction VARCHAR(20),
    precipitation DECIMAL(10,2),
    observed_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    condition_text VARCHAR(50),
    condition_code VARCHAR(10),
    feels_like DECIMAL(5,2),
    wind_scale INTEGER,
    wind_gust DECIMAL(5,2),
    precip_intensity DECIMAL(8,2),
    precip_type VARCHAR(20),
    pressure DECIMAL(8,2),
    visibility INTEGER,
    dew_point DECIMAL(5,2),
    cloud_cover DECIMAL(3,2),
    uv_index INTEGER,
    CONSTRAINT fk_weather_data_region FOREIGN KEY (region_id) REFERENCES regions(id) ON DELETE CASCADE
    );

-- 天气预报预报表
CREATE TABLE IF NOT EXISTS weather_forecast (
                                                id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                                region_id BIGINT NOT NULL REFERENCES regions(id) ON DELETE CASCADE,
    forecast_date DATE NOT NULL,
    forecast_start_time TIMESTAMPTZ NOT NULL,
    forecast_end_time TIMESTAMPTZ NOT NULL,
    temp_max DECIMAL(5,2),
    temp_min DECIMAL(5,2),
    temp_avg DECIMAL(5,2),
    uv_index_max INTEGER,
    sunrise TIMESTAMPTZ,
    sunset TIMESTAMPTZ,
    moonrise TIMESTAMPTZ,
    moonset TIMESTAMPTZ,
    moon_phase VARCHAR(30),
    daytime_start TIMESTAMPTZ,
    daytime_end TIMESTAMPTZ,
    daytime_condition_text VARCHAR(50),
    daytime_condition_code VARCHAR(10),
    daytime_temp_max DECIMAL(5,2),
    daytime_temp_min DECIMAL(5,2),
    daytime_wind_degree INTEGER,
    daytime_wind_compass VARCHAR(10),
    daytime_wind_speed DECIMAL(5,2),
    daytime_wind_scale INTEGER,
    daytime_wind_gust_max DECIMAL(5,2),
    daytime_precip_amount DECIMAL(8,2),
    daytime_precip_probability DECIMAL(3,2),
    daytime_precip_type VARCHAR(20),
    daytime_cloud_cover DECIMAL(3,2),
    daytime_humidity DECIMAL(3,2),
    nighttime_start TIMESTAMPTZ,
    nighttime_end TIMESTAMPTZ,
    nighttime_condition_text VARCHAR(50),
    nighttime_condition_code VARCHAR(10),
    nighttime_temp_max DECIMAL(5,2),
    nighttime_temp_min DECIMAL(5,2),
    nighttime_wind_degree INTEGER,
    nighttime_wind_compass VARCHAR(10),
    nighttime_wind_speed DECIMAL(5,2),
    nighttime_wind_scale INTEGER,
    nighttime_wind_gust_max DECIMAL(5,2),
    nighttime_precip_amount DECIMAL(8,2),
    nighttime_precip_probability DECIMAL(3,2),
    nighttime_precip_type VARCHAR(20),
    nighttime_cloud_cover DECIMAL(3,2),
    nighttime_humidity DECIMAL(3,2),
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_forecast_region_date UNIQUE (region_id, forecast_date)
    );

-- 栅格数据表
CREATE TABLE IF NOT EXISTS raster_data (
                                           id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                           region_id BIGINT NOT NULL,
                                           data_type VARCHAR(30) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    name VARCHAR(255),
    resolution DECIMAL(10,2),
    file_hash VARCHAR(32),
    uploaded_by BIGINT,
    upload_time TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_raster_data_region FOREIGN KEY (region_id) REFERENCES regions(id) ON DELETE CASCADE,
    CONSTRAINT fk_raster_data_uploader FOREIGN KEY (uploaded_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_raster_data_type CHECK (data_type IN ('dem', 'temperature_grid', 'precipitation_grid'))
    );

-- 用户下载记录表
CREATE TABLE IF NOT EXISTS user_download_record (
                                                    id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                                    username VARCHAR(255),
    download_time TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    download_area VARCHAR(255),
    data_volume BIGINT,
    CONSTRAINT fk_download_user FOREIGN KEY (username) REFERENCES users(username) ON DELETE SET NULL
    );

-- 预警规则表
CREATE TABLE IF NOT EXISTS alert_rules (
                                           id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                           rule_name VARCHAR(100) NOT NULL,
    data_type VARCHAR(30) NOT NULL,
    operator VARCHAR(5) NOT NULL,
    threshold DECIMAL(10,2) NOT NULL,
    alert_level VARCHAR(20) NOT NULL,
    description TEXT,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_alert_data_type CHECK (data_type IN ('precipitation', 'temperature', 'wind_speed')),
    CONSTRAINT chk_alert_operator CHECK (operator IN ('>', '<', '>=', '<=', '=')),
    CONSTRAINT chk_alert_level CHECK (alert_level IN ('红色', '橙色', '黄色'))
    );

-- 预警记录表
CREATE TABLE IF NOT EXISTS alert_records (
                                             id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                             region_id BIGINT NOT NULL,
                                             weather_data_id BIGINT NOT NULL,
                                             alert_rule_id BIGINT NOT NULL,
                                             triggered_value DECIMAL(10,2) NOT NULL,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    is_resolved BOOLEAN DEFAULT FALSE,
    CONSTRAINT fk_alert_region FOREIGN KEY (region_id) REFERENCES regions(id) ON DELETE CASCADE,
    CONSTRAINT fk_alert_weather FOREIGN KEY (weather_data_id) REFERENCES weather_data(id) ON DELETE CASCADE,
    CONSTRAINT fk_alert_rule FOREIGN KEY (alert_rule_id) REFERENCES alert_rules(id) ON DELETE CASCADE
    );

-- API Keys 表
CREATE TABLE IF NOT EXISTS api_keys (
                                        id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                        user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    api_key VARCHAR(64) UNIQUE NOT NULL,
    name VARCHAR(100),
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ,
    last_used_at TIMESTAMPTZ
    );

-- 监测站表（PostGIS 几何列）
CREATE TABLE IF NOT EXISTS stations (
                                        id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                        name VARCHAR(255) NOT NULL,
    location GEOMETRY(POINT, 4326),
    provider VARCHAR(100),
    metadata JSONB,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
    );

-- 文件附件表
CREATE TABLE IF NOT EXISTS file_attachments (
                                                id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                                file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    upload_time TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    checksum VARCHAR(128),
    storage_provider VARCHAR(100)
    );

-- 历史归档分区表（无审计）
CREATE TABLE IF NOT EXISTS weather_data_archive (
                                                    id BIGSERIAL,
                                                    region_id BIGINT NOT NULL,
                                                    temperature DECIMAL(5,2),
    humidity DECIMAL(5,2),
    wind_speed DECIMAL(5,2),
    wind_direction VARCHAR(20),
    precipitation DECIMAL(10,2),
    observed_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id, observed_at)
    ) PARTITION BY RANGE (observed_at);

-- ============================================================
-- 3. 创建所有索引
-- ============================================================
CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_status ON users(status);
CREATE INDEX IF NOT EXISTS idx_users_oauth_provider ON users(oauth_provider);
CREATE INDEX IF NOT EXISTS idx_users_profile_json_gin ON users USING gin (profile_json);

CREATE INDEX IF NOT EXISTS idx_regions_creator ON regions(creator_id);
CREATE INDEX IF NOT EXISTS idx_regions_name ON regions(name);
CREATE INDEX IF NOT EXISTS idx_regions_type ON regions(region_type);
CREATE INDEX IF NOT EXISTS idx_regions_deleted ON regions(is_deleted);

CREATE INDEX IF NOT EXISTS idx_admin_boundaries_region ON admin_boundaries(region_id);

CREATE INDEX IF NOT EXISTS idx_weather_data_observed_at ON weather_data(observed_at DESC);
CREATE INDEX IF NOT EXISTS idx_weather_data_region_time ON weather_data(region_id, observed_at DESC);

CREATE INDEX IF NOT EXISTS idx_forecast_region_id ON weather_forecast(region_id);
CREATE INDEX IF NOT EXISTS idx_forecast_date ON weather_forecast(forecast_date);

CREATE INDEX IF NOT EXISTS idx_raster_region_type ON raster_data(region_id, data_type);
CREATE INDEX IF NOT EXISTS idx_raster_hash ON raster_data(file_hash);

CREATE INDEX IF NOT EXISTS idx_download_username ON user_download_record(username);
CREATE INDEX IF NOT EXISTS idx_download_time ON user_download_record(download_time);

CREATE INDEX IF NOT EXISTS idx_alert_records_region_time ON alert_records(region_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_alert_records_weather ON alert_records(weather_data_id);
CREATE INDEX IF NOT EXISTS idx_alert_records_rule ON alert_records(alert_rule_id);

CREATE INDEX IF NOT EXISTS idx_api_keys_user ON api_keys(user_id);
CREATE INDEX IF NOT EXISTS idx_api_keys_key ON api_keys(api_key);

CREATE INDEX IF NOT EXISTS idx_stations_metadata_gin ON stations USING gin (metadata);
CREATE INDEX IF NOT EXISTS idx_attachments_checksum ON file_attachments(checksum);

-- ============================================================
-- 4. 天气预报更新时间触发器（无审计）
-- ============================================================
CREATE OR REPLACE FUNCTION update_forecast_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_forecast_updated_at ON weather_forecast;
CREATE TRIGGER trg_forecast_updated_at
    BEFORE UPDATE ON weather_forecast
    FOR EACH ROW EXECUTE FUNCTION update_forecast_updated_at();

-- ============================================================
-- 5. 插入初始数据（无审计，无触发器拦截）
-- ============================================================

-- 管理员
INSERT INTO users (uuid, username, password_hash, role, phone_number, email, gender, status)
VALUES (
           'ADMIN-001',
           'admin',
           'pbkdf2:sha256:260000$xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx',
           'admin',
           '13800000000',
           'admin@weather.com',
           'MALE',
           'ACTIVE'
       ) ON CONFLICT (username) DO NOTHING;

-- 预警规则
INSERT INTO alert_rules (rule_name, data_type, operator, threshold, alert_level, description)
SELECT '暴雨红色预警', 'precipitation', '>', 50.0, '红色', '过去24小时降水量超过50mm，请防范城市内涝'
    WHERE NOT EXISTS (SELECT 1 FROM alert_rules WHERE rule_name = '暴雨红色预警');

INSERT INTO alert_rules (rule_name, data_type, operator, threshold, alert_level, description)
SELECT '暴雨橙色预警', 'precipitation', '>', 25.0, '橙色', '过去24小时降水量超过25mm，请注意出行安全'
    WHERE NOT EXISTS (SELECT 1 FROM alert_rules WHERE rule_name = '暴雨橙色预警');

INSERT INTO alert_rules (rule_name, data_type, operator, threshold, alert_level, description)
SELECT '大风黄色预警', 'wind_speed', '>', 20.0, '黄色', '风速超过20m/s，请注意高空坠物'
    WHERE NOT EXISTS (SELECT 1 FROM alert_rules WHERE rule_name = '大风黄色预警');

-- 区域示例
INSERT INTO regions (name, code, region_type, latitude, longitude, elevation, land_type)
SELECT '北京市', '110000', 'administrative', 39.9042, 116.4074, 43.5, 'urban'
    WHERE NOT EXISTS (SELECT 1 FROM regions WHERE name = '北京市');

INSERT INTO regions (name, code, region_type, latitude, longitude, elevation, land_type)
SELECT '成都市', '510100', 'administrative', 30.5728, 104.0668, 500.0, 'urban'
    WHERE NOT EXISTS (SELECT 1 FROM regions WHERE name = '成都市');

INSERT INTO regions (name, code, region_type, latitude, longitude, elevation, land_type)
SELECT '武汉市', '420100', 'administrative', 30.5928, 114.3055, 23.0, 'urban'
    WHERE NOT EXISTS (SELECT 1 FROM regions WHERE name = '武汉市');

INSERT INTO regions (name, code, region_type, latitude, longitude, elevation, land_type)
SELECT '重庆市', '500000', 'administrative', 29.4316, 106.9123, 237.0, 'urban'
    WHERE NOT EXISTS (SELECT 1 FROM regions WHERE name = '重庆市');

INSERT INTO regions (name, code, region_type, latitude, longitude, elevation, land_type)
SELECT '上海市', '310000', 'administrative', 31.2304, 121.4737, 4.5, 'urban'
    WHERE NOT EXISTS (SELECT 1 FROM regions WHERE name = '上海市');

INSERT INTO regions (name, code, region_type, latitude, longitude, elevation, land_type)
SELECT '绵阳市', '510700', 'administrative', 31.4679, 104.6791, 455.0, 'urban'
    WHERE NOT EXISTS (SELECT 1 FROM regions WHERE name = '绵阳市');

-- 完成标识
SELECT '✅ 数据库全量初始化完成（无审计）' AS status;

--changeset admin:2 splitStatements:false endDelimiter:;
--comment: 为 admin_boundaries 增加 PostGIS 几何列和空间索引

ALTER TABLE admin_boundaries
    ADD COLUMN IF NOT EXISTS geom GEOMETRY(MultiPolygon, 4326);

CREATE INDEX IF NOT EXISTS idx_admin_boundaries_geom
    ON admin_boundaries USING GIST(geom);

--changeset admin:3 splitStatements:false endDelimiter:;
--comment: 为所有表和字段添加中文注释（便于学习和维护）

-- ============================================================
-- 1. users 表
-- ============================================================
COMMENT ON TABLE users IS '用户表：存储系统用户的基本信息、认证信息及扩展属性';
COMMENT ON COLUMN users.id IS '主键ID，自增';
COMMENT ON COLUMN users.uuid IS '用户唯一标识（UUID），对外暴露使用';
COMMENT ON COLUMN users.username IS '用户名，登录账号，唯一';
COMMENT ON COLUMN users.password_hash IS '密码哈希值（BCrypt 加密）';
COMMENT ON COLUMN users.phone_number IS '手机号码';
COMMENT ON COLUMN users.role IS '用户角色：admin（管理员）/ user（普通用户）';
COMMENT ON COLUMN users.email IS '电子邮箱';
COMMENT ON COLUMN users.gender IS '性别：MALE / FEMALE / UNKNOWN';
COMMENT ON COLUMN users.status IS '账号状态：ACTIVE（正常）/ LOCKED（锁定）/ DISABLED（禁用）';
COMMENT ON COLUMN users.last_login IS '最后一次登录时间';
COMMENT ON COLUMN users.profile_json IS '用户扩展信息（JSONB），如头像、偏好设置等';
COMMENT ON COLUMN users.oauth_provider IS '第三方登录提供商（如 github、google）';
COMMENT ON COLUMN users.mfa_enabled IS '是否启用多因素认证';
COMMENT ON COLUMN users.last_password_change IS '最后一次修改密码时间';
COMMENT ON COLUMN users.preferred_locale IS '用户首选语言区域（如 zh_CN、en_US）';
COMMENT ON COLUMN users.created_at IS '创建时间';
COMMENT ON COLUMN users.is_deleted IS '软删除标记：false=未删除，true=已删除';
COMMENT ON COLUMN users.deleted_at IS '删除时间';

-- ============================================================
-- 2. regions 表
-- ============================================================
COMMENT ON TABLE regions IS '区域表：存储行政区域或监测点信息';
COMMENT ON COLUMN regions.id IS '主键ID，自增';
COMMENT ON COLUMN regions.name IS '区域名称（如"北京市"）';
COMMENT ON COLUMN regions.code IS '区域编码（如行政区划代码 110000）';
COMMENT ON COLUMN regions.region_type IS '区域类型：administrative（行政区）/ monitor_point（监测点）';
COMMENT ON COLUMN regions.latitude IS '纬度（WGS84，单位：度）';
COMMENT ON COLUMN regions.longitude IS '经度（WGS84，单位：度）';
COMMENT ON COLUMN regions.elevation IS '海拔高度（单位：米）';
COMMENT ON COLUMN regions.land_type IS '地表类型（如 urban、rural、forest、water）';
COMMENT ON COLUMN regions.creator_id IS '创建者用户ID';
COMMENT ON COLUMN regions.created_at IS '创建时间';
COMMENT ON COLUMN regions.is_deleted IS '软删除标记：false=未删除，true=已删除';
COMMENT ON COLUMN regions.deleted_at IS '删除时间';

-- ============================================================
-- 3. admin_boundaries 表
-- ============================================================
COMMENT ON TABLE admin_boundaries IS '行政边界表：存储区域的 GeoJSON 边界文件及几何数据';
COMMENT ON COLUMN admin_boundaries.id IS '主键ID，自增';
COMMENT ON COLUMN admin_boundaries.region_id IS '关联的区域ID';
COMMENT ON COLUMN admin_boundaries.name IS '边界名称（如"北京市行政区划"）';
COMMENT ON COLUMN admin_boundaries.geojson_file_path IS 'GeoJSON 文件在服务器上的存储路径';
COMMENT ON COLUMN admin_boundaries.level IS '行政层级：province（省级）/ city（市级）/ district（区县级）';
COMMENT ON COLUMN admin_boundaries.created_at IS '创建时间';

-- ============================================================
-- 4. weather_data 表
-- ============================================================
COMMENT ON TABLE weather_data IS '实时气象数据表：存储各区域的历史和实时气象观测数据';
COMMENT ON COLUMN weather_data.id IS '主键ID，自增';
COMMENT ON COLUMN weather_data.region_id IS '关联的区域ID';
COMMENT ON COLUMN weather_data.temperature IS '温度（摄氏度）';
COMMENT ON COLUMN weather_data.humidity IS '相对湿度（百分比，0~100）';
COMMENT ON COLUMN weather_data.wind_speed IS '风速（米/秒）';
COMMENT ON COLUMN weather_data.wind_direction IS '风向（如 N、NE、E 等方位）';
COMMENT ON COLUMN weather_data.precipitation IS '降水量（毫米）';
COMMENT ON COLUMN weather_data.observed_at IS '观测时间（数据采集时间）';
COMMENT ON COLUMN weather_data.created_at IS '入库时间';
COMMENT ON COLUMN weather_data.condition_text IS '天气现象描述（如"晴"、"多云"）';
COMMENT ON COLUMN weather_data.condition_code IS '天气现象代码（和风天气图标代码）';
COMMENT ON COLUMN weather_data.feels_like IS '体感温度（摄氏度）';
COMMENT ON COLUMN weather_data.wind_scale IS '风力等级（0~17级）';
COMMENT ON COLUMN weather_data.wind_gust IS '阵风风速（米/秒）';
COMMENT ON COLUMN weather_data.precip_intensity IS '降水强度（毫米/小时）';
COMMENT ON COLUMN weather_data.precip_type IS '降水类型（如 rain、snow）';
COMMENT ON COLUMN weather_data.pressure IS '海平面气压（百帕 hPa）';
COMMENT ON COLUMN weather_data.visibility IS '能见度（米）';
COMMENT ON COLUMN weather_data.dew_point IS '露点温度（摄氏度）';
COMMENT ON COLUMN weather_data.cloud_cover IS '云量（0~1，1 表示完全被云覆盖）';
COMMENT ON COLUMN weather_data.uv_index IS '紫外线指数（0~15）';

-- ============================================================
-- 5. weather_forecast 表
-- ============================================================
COMMENT ON TABLE weather_forecast IS '天气预报表：存储每日天气预报（含白天/夜间详细预报）';
COMMENT ON COLUMN weather_forecast.id IS '主键ID，自增';
COMMENT ON COLUMN weather_forecast.region_id IS '关联的区域ID';
COMMENT ON COLUMN weather_forecast.forecast_date IS '预报日期';
COMMENT ON COLUMN weather_forecast.forecast_start_time IS '预报有效起始时间';
COMMENT ON COLUMN weather_forecast.forecast_end_time IS '预报有效结束时间';
COMMENT ON COLUMN weather_forecast.temp_max IS '当日最高温度（摄氏度）';
COMMENT ON COLUMN weather_forecast.temp_min IS '当日最低温度（摄氏度）';
COMMENT ON COLUMN weather_forecast.temp_avg IS '当日平均温度（摄氏度）';
COMMENT ON COLUMN weather_forecast.uv_index_max IS '当日最大紫外线指数';
COMMENT ON COLUMN weather_forecast.sunrise IS '日出时间';
COMMENT ON COLUMN weather_forecast.sunset IS '日落时间';
COMMENT ON COLUMN weather_forecast.moonrise IS '月升时间';
COMMENT ON COLUMN weather_forecast.moonset IS '月落时间';
COMMENT ON COLUMN weather_forecast.moon_phase IS '月相（如"满月"、"新月"）';
COMMENT ON COLUMN weather_forecast.daytime_start IS '白天预报起始时间（约 07:00）';
COMMENT ON COLUMN weather_forecast.daytime_end IS '白天预报结束时间（约 19:00）';
COMMENT ON COLUMN weather_forecast.daytime_condition_text IS '白天天气现象描述';
COMMENT ON COLUMN weather_forecast.daytime_condition_code IS '白天天气现象代码';
COMMENT ON COLUMN weather_forecast.daytime_temp_max IS '白天最高温度';
COMMENT ON COLUMN weather_forecast.daytime_temp_min IS '白天最低温度';
COMMENT ON COLUMN weather_forecast.daytime_wind_degree IS '白天风向角度（0~360 度）';
COMMENT ON COLUMN weather_forecast.daytime_wind_compass IS '白天风向方位（如 N、SE）';
COMMENT ON COLUMN weather_forecast.daytime_wind_speed IS '白天风速（米/秒）';
COMMENT ON COLUMN weather_forecast.daytime_wind_scale IS '白天风力等级';
COMMENT ON COLUMN weather_forecast.daytime_wind_gust_max IS '白天最大阵风风速';
COMMENT ON COLUMN weather_forecast.daytime_precip_amount IS '白天降水量（毫米）';
COMMENT ON COLUMN weather_forecast.daytime_precip_probability IS '白天降水概率（0~1）';
COMMENT ON COLUMN weather_forecast.daytime_precip_type IS '白天降水类型';
COMMENT ON COLUMN weather_forecast.daytime_cloud_cover IS '白天云量（0~1）';
COMMENT ON COLUMN weather_forecast.daytime_humidity IS '白天相对湿度（0~1）';
COMMENT ON COLUMN weather_forecast.nighttime_start IS '夜间预报起始时间（约 19:00）';
COMMENT ON COLUMN weather_forecast.nighttime_end IS '夜间预报结束时间（次日 07:00）';
COMMENT ON COLUMN weather_forecast.nighttime_condition_text IS '夜间天气现象描述';
COMMENT ON COLUMN weather_forecast.nighttime_condition_code IS '夜间天气现象代码';
COMMENT ON COLUMN weather_forecast.nighttime_temp_max IS '夜间最高温度';
COMMENT ON COLUMN weather_forecast.nighttime_temp_min IS '夜间最低温度';
COMMENT ON COLUMN weather_forecast.nighttime_wind_degree IS '夜间风向角度';
COMMENT ON COLUMN weather_forecast.nighttime_wind_compass IS '夜间风向方位';
COMMENT ON COLUMN weather_forecast.nighttime_wind_speed IS '夜间风速（米/秒）';
COMMENT ON COLUMN weather_forecast.nighttime_wind_scale IS '夜间风力等级';
COMMENT ON COLUMN weather_forecast.nighttime_wind_gust_max IS '夜间最大阵风风速';
COMMENT ON COLUMN weather_forecast.nighttime_precip_amount IS '夜间降水量（毫米）';
COMMENT ON COLUMN weather_forecast.nighttime_precip_probability IS '夜间降水概率（0~1）';
COMMENT ON COLUMN weather_forecast.nighttime_precip_type IS '夜间降水类型';
COMMENT ON COLUMN weather_forecast.nighttime_cloud_cover IS '夜间云量（0~1）';
COMMENT ON COLUMN weather_forecast.nighttime_humidity IS '夜间相对湿度（0~1）';
COMMENT ON COLUMN weather_forecast.created_at IS '创建时间';
COMMENT ON COLUMN weather_forecast.updated_at IS '最后更新时间（触发器自动维护）';

-- ============================================================
-- 6. raster_data 表
-- ============================================================
COMMENT ON TABLE raster_data IS '栅格数据表：存储 DEM、温度栅格、降水栅格等栅格文件';
COMMENT ON COLUMN raster_data.id IS '主键ID，自增';
COMMENT ON COLUMN raster_data.region_id IS '关联的区域ID';
COMMENT ON COLUMN raster_data.data_type IS '栅格类型：dem（数字高程）/ temperature_grid（温度栅格）/ precipitation_grid（降水栅格）';
COMMENT ON COLUMN raster_data.file_path IS '栅格文件存储路径';
COMMENT ON COLUMN raster_data.name IS '栅格数据名称';
COMMENT ON COLUMN raster_data.resolution IS '空间分辨率（单位：米）';
COMMENT ON COLUMN raster_data.file_hash IS '文件哈希值（用于去重校验，如 MD5）';
COMMENT ON COLUMN raster_data.uploaded_by IS '上传者用户ID';
COMMENT ON COLUMN raster_data.upload_time IS '上传时间';

-- ============================================================
-- 7. user_download_record 表
-- ============================================================
COMMENT ON TABLE user_download_record IS '用户下载记录表：记录用户下载气象数据的操作';
COMMENT ON COLUMN user_download_record.id IS '主键ID，自增';
COMMENT ON COLUMN user_download_record.username IS '下载用户名';
COMMENT ON COLUMN user_download_record.download_time IS '下载时间';
COMMENT ON COLUMN user_download_record.download_area IS '下载数据所属区域名称';
COMMENT ON COLUMN user_download_record.data_volume IS '下载数据量（单位：字节）';

-- ============================================================
-- 8. alert_rules 表
-- ============================================================
COMMENT ON TABLE alert_rules IS '预警规则表：定义气象预警的触发条件';
COMMENT ON COLUMN alert_rules.id IS '主键ID，自增';
COMMENT ON COLUMN alert_rules.rule_name IS '规则名称（如"暴雨红色预警"）';
COMMENT ON COLUMN alert_rules.data_type IS '监测数据类型：precipitation（降水）/ temperature（温度）/ wind_speed（风速）';
COMMENT ON COLUMN alert_rules.operator IS '比较操作符：> / < / >= / <= / =';
COMMENT ON COLUMN alert_rules.threshold IS '触发阈值';
COMMENT ON COLUMN alert_rules.alert_level IS '预警级别：红色 / 橙色 / 黄色';
COMMENT ON COLUMN alert_rules.description IS '规则描述（提示用户如何防范）';
COMMENT ON COLUMN alert_rules.is_active IS '是否启用该规则';
COMMENT ON COLUMN alert_rules.created_at IS '创建时间';

-- ============================================================
-- 9. alert_records 表
-- ============================================================
COMMENT ON TABLE alert_records IS '预警记录表：存储实际触发的预警事件';
COMMENT ON COLUMN alert_records.id IS '主键ID，自增';
COMMENT ON COLUMN alert_records.region_id IS '触发预警的区域ID';
COMMENT ON COLUMN alert_records.weather_data_id IS '触发预警的气象数据ID';
COMMENT ON COLUMN alert_records.alert_rule_id IS '触发的预警规则ID';
COMMENT ON COLUMN alert_records.triggered_value IS '实际触发值（如降水量 60mm）';
COMMENT ON COLUMN alert_records.created_at IS '触发时间';
COMMENT ON COLUMN alert_records.is_resolved IS '是否已处理：false=未处理，true=已处理';

-- ============================================================
-- 10. api_keys 表
-- ============================================================
COMMENT ON TABLE api_keys IS 'API 密钥表：用于第三方系统调用接口的鉴权';
COMMENT ON COLUMN api_keys.id IS '主键ID，自增';
COMMENT ON COLUMN api_keys.user_id IS '密钥所属用户ID';
COMMENT ON COLUMN api_keys.api_key IS 'API 密钥（唯一，64位字符串）';
COMMENT ON COLUMN api_keys.name IS '密钥名称（便于用户识别用途）';
COMMENT ON COLUMN api_keys.created_at IS '创建时间';
COMMENT ON COLUMN api_keys.expires_at IS '过期时间（NULL 表示永不过期）';
COMMENT ON COLUMN api_keys.last_used_at IS '最后一次使用时间';

-- ============================================================
-- 11. stations 表
-- ============================================================
COMMENT ON TABLE stations IS '监测站表：存储气象监测站的地理位置和元数据';
COMMENT ON COLUMN stations.id IS '主键ID，自增';
COMMENT ON COLUMN stations.name IS '监测站名称';
COMMENT ON COLUMN stations.location IS '监测站位置（PostGIS POINT 类型，SRID 4326）';
COMMENT ON COLUMN stations.provider IS '数据提供方（如"中国气象局"）';
COMMENT ON COLUMN stations.metadata IS '监测站扩展信息（JSONB），如设备型号、安装日期等';
COMMENT ON COLUMN stations.created_at IS '创建时间';

-- ============================================================
-- 12. file_attachments 表
-- ============================================================
COMMENT ON TABLE file_attachments IS '文件附件表：存储系统通用文件附件（非栅格/非GeoJSON）';
COMMENT ON COLUMN file_attachments.id IS '主键ID，自增';
COMMENT ON COLUMN file_attachments.file_name IS '原始文件名';
COMMENT ON COLUMN file_attachments.file_path IS '文件存储路径';
COMMENT ON COLUMN file_attachments.upload_time IS '上传时间';
COMMENT ON COLUMN file_attachments.checksum IS '文件校验和（如 MD5、SHA-256）';
COMMENT ON COLUMN file_attachments.storage_provider IS '存储提供商（如 local、minio、oss）';

-- ============================================================
-- 13. weather_data_archive 表
-- ============================================================
COMMENT ON TABLE weather_data_archive IS '气象数据归档表（按时间分区）：存储历史气象数据';
COMMENT ON COLUMN weather_data_archive.id IS '主键ID（与 observed_at 组成联合主键）';
COMMENT ON COLUMN weather_data_archive.region_id IS '关联的区域ID';
COMMENT ON COLUMN weather_data_archive.temperature IS '温度（摄氏度）';
COMMENT ON COLUMN weather_data_archive.humidity IS '相对湿度（百分比）';
COMMENT ON COLUMN weather_data_archive.wind_speed IS '风速（米/秒）';
COMMENT ON COLUMN weather_data_archive.wind_direction IS '风向';
COMMENT ON COLUMN weather_data_archive.precipitation IS '降水量（毫米）';
COMMENT ON COLUMN weather_data_archive.observed_at IS '观测时间（分区键）';
COMMENT ON COLUMN weather_data_archive.created_at IS '入库时间';

--changeset admin:4 splitStatements:false endDelimiter:;
--comment: 为 admin_boundaries 增加 file_hash 列，用于重复文件检测

ALTER TABLE admin_boundaries
    ADD COLUMN IF NOT EXISTS file_hash VARCHAR(32);

COMMENT ON COLUMN admin_boundaries.file_hash IS 'GeoJSON 文件 MD5 哈希，用于重复检测';

--changeset admin:5 splitStatements:false endDelimiter:;
--comment: admin_boundaries 增加 bbox 四列和要素数量

ALTER TABLE admin_boundaries
    ADD COLUMN IF NOT EXISTS min_lon DECIMAL(10,6),
    ADD COLUMN IF NOT EXISTS min_lat DECIMAL(10,6),
    ADD COLUMN IF NOT EXISTS max_lon DECIMAL(10,6),
    ADD COLUMN IF NOT EXISTS max_lat DECIMAL(10,6),
    ADD COLUMN IF NOT EXISTS feature_count INTEGER DEFAULT 0;

COMMENT ON COLUMN admin_boundaries.min_lon IS '边界外接矩形最小经度（WGS84）';
COMMENT ON COLUMN admin_boundaries.min_lat IS '边界外接矩形最小纬度（WGS84）';
COMMENT ON COLUMN admin_boundaries.max_lon IS '边界外接矩形最大经度（WGS84）';
COMMENT ON COLUMN admin_boundaries.max_lat IS '边界外接矩形最大纬度（WGS84）';
COMMENT ON COLUMN admin_boundaries.feature_count IS '要素数量（Polygon 个数）';

--changeset admin:6 splitStatements:false endDelimiter:;
--comment: 创建 layer_metadata 统一图层目录表 + 插入天地图初始数据

-- ============================================================
-- 1. 建表
-- ============================================================
CREATE TABLE IF NOT EXISTS layer_metadata (
                                              id              BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                              layer_key       VARCHAR(128) UNIQUE NOT NULL,
                                              display_name    VARCHAR(255) NOT NULL,
                                              description     TEXT,
                                              category        VARCHAR(50),
                                              layer_type      VARCHAR(20) NOT NULL,
                                              source_type     VARCHAR(20) NOT NULL,
                                              workspace       VARCHAR(50),
                                              layer_name      VARCHAR(128),
                                              wms_url         VARCHAR(500),
                                              geojson_url     VARCHAR(500),
                                              tile_url        VARCHAR(500),
                                              min_lon         DECIMAL(10,6),
                                              min_lat         DECIMAL(10,6),
                                              max_lon         DECIMAL(10,6),
                                              max_lat         DECIMAL(10,6),
                                              min_zoom        INTEGER DEFAULT 0,
                                              max_zoom        INTEGER DEFAULT 22,
                                              display_order   INTEGER DEFAULT 0,
                                              default_opacity DECIMAL(3,2) DEFAULT 1.00,
                                              default_visible BOOLEAN DEFAULT FALSE,
                                              style_config    JSONB,
                                              region_id       BIGINT,
                                              created_by      BIGINT,
                                              created_at      TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
                                              updated_at      TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
                                              is_deleted      BOOLEAN DEFAULT FALSE,
                                              deleted_at      TIMESTAMPTZ,
                                              CONSTRAINT fk_layer_region  FOREIGN KEY (region_id)  REFERENCES regions(id) ON DELETE SET NULL,
                                              CONSTRAINT fk_layer_creator FOREIGN KEY (created_by) REFERENCES users(id)   ON DELETE SET NULL,
                                              CONSTRAINT chk_layer_type   CHECK (layer_type IN ('vector', 'raster', 'tile')),
                                              CONSTRAINT chk_source_type  CHECK (source_type IN ('postgis', 'geoserver', 'tianditu', 'xyz'))
);

-- ============================================================
-- 2. 索引
-- ============================================================
CREATE INDEX IF NOT EXISTS idx_layer_metadata_category ON layer_metadata(category);
CREATE INDEX IF NOT EXISTS idx_layer_metadata_type     ON layer_metadata(layer_type);
CREATE INDEX IF NOT EXISTS idx_layer_metadata_source   ON layer_metadata(source_type);
CREATE INDEX IF NOT EXISTS idx_layer_metadata_region   ON layer_metadata(region_id);
CREATE INDEX IF NOT EXISTS idx_layer_metadata_order    ON layer_metadata(display_order DESC);
CREATE INDEX IF NOT EXISTS idx_layer_metadata_style    ON layer_metadata USING gin (style_config);

-- ============================================================
-- 3. 中文注释
-- ============================================================
COMMENT ON TABLE  layer_metadata IS '统一图层目录：前端通过 GET /layers 拿到所有可加载图层的元数据';
COMMENT ON COLUMN layer_metadata.layer_key       IS '唯一标识，格式 {workspace}:{layerName}';
COMMENT ON COLUMN layer_metadata.display_name    IS '前端显示的图层名';
COMMENT ON COLUMN layer_metadata.category        IS '分类：base / boundary / weather / imagery';
COMMENT ON COLUMN layer_metadata.layer_type      IS '图层类型：vector / raster / tile';
COMMENT ON COLUMN layer_metadata.source_type     IS '数据源：postgis / geoserver / tianditu / xyz';
COMMENT ON COLUMN layer_metadata.wms_url         IS 'WMS 服务地址';
COMMENT ON COLUMN layer_metadata.geojson_url     IS 'GeoJSON 拉取地址';
COMMENT ON COLUMN layer_metadata.tile_url        IS 'XYZ 瓦片模板，含 {z}/{x}/{y}';
COMMENT ON COLUMN layer_metadata.min_zoom        IS '最小可见缩放级别';
COMMENT ON COLUMN layer_metadata.max_zoom        IS '最大可见缩放级别';
COMMENT ON COLUMN layer_metadata.display_order   IS '图层叠加顺序，值越大越上层';
COMMENT ON COLUMN layer_metadata.default_opacity IS '默认透明度 0.00~1.00';
COMMENT ON COLUMN layer_metadata.default_visible IS '是否默认显示';
COMMENT ON COLUMN layer_metadata.style_config    IS '前端样式配置（JSONB）';
COMMENT ON COLUMN layer_metadata.region_id       IS '关联的业务区域';
COMMENT ON COLUMN layer_metadata.is_deleted      IS '软删除标记';

-- ============================================================
-- 4. 初始数据：天地图 3 个底图（key 从 liquibase 参数注入）
-- ============================================================
INSERT INTO layer_metadata (
    layer_key, display_name, description, category,
    layer_type, source_type, tile_url,
    min_zoom, max_zoom, display_order, default_opacity, default_visible
) SELECT
      'tianditu:vec', '天地图矢量底图', '天地图官方矢量底图', 'base',
      'tile', 'tianditu',
      'https://t0.tianditu.gov.cn/vec_w/wmts?SERVICE=WMTS&REQUEST=GetTile&VERSION=1.0.0&LAYER=vec&STYLE=default&TILEMATRIXSET=w&FORMAT=tiles&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}&tk=${TIANDITU_KEY}',
      1, 18, 0, 1.0, TRUE
WHERE NOT EXISTS (SELECT 1 FROM layer_metadata WHERE layer_key = 'tianditu:vec');

INSERT INTO layer_metadata (
    layer_key, display_name, description, category,
    layer_type, source_type, tile_url,
    min_zoom, max_zoom, display_order, default_opacity, default_visible
) SELECT
      'tianditu:img', '天地图影像底图', '天地图官方卫星影像', 'base',
      'tile', 'tianditu',
      'https://t0.tianditu.gov.cn/img_w/wmts?SERVICE=WMTS&REQUEST=GetTile&VERSION=1.0.0&LAYER=img&STYLE=default&TILEMATRIXSET=w&FORMAT=tiles&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}&tk=${TIANDITU_KEY}',
      1, 18, 1, 1.0, FALSE
WHERE NOT EXISTS (SELECT 1 FROM layer_metadata WHERE layer_key = 'tianditu:img');

INSERT INTO layer_metadata (
    layer_key, display_name, description, category,
    layer_type, source_type, tile_url,
    min_zoom, max_zoom, display_order, default_opacity, default_visible
) SELECT
      'tianditu:cia', '天地图注记', '中文注记，叠加在影像上', 'base',
      'tile', 'tianditu',
      'https://t0.tianditu.gov.cn/cia_w/wmts?SERVICE=WMTS&REQUEST=GetTile&VERSION=1.0.0&LAYER=cia&STYLE=default&TILEMATRIXSET=w&FORMAT=tiles&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}&tk=${TIANDITU_KEY}',
      1, 18, 2, 1.0, FALSE
WHERE NOT EXISTS (SELECT 1 FROM layer_metadata WHERE layer_key = 'tianditu:cia');

--changeset admin:7 splitStatements:false endDelimiter:;
--comment: stations 表增加区域关联、采集点管理字段，并登记为图层

-- ============================================================
-- 1. 加字段
-- ============================================================
ALTER TABLE stations
    ADD COLUMN IF NOT EXISTS region_id             BIGINT,
    ADD COLUMN IF NOT EXISTS station_code          VARCHAR(50),
    ADD COLUMN IF NOT EXISTS qweather_location_id  VARCHAR(50),
    ADD COLUMN IF NOT EXISTS is_active             BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS is_deleted            BOOLEAN DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS deleted_at            TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS updated_at            TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP;

-- 外键
DO $$
    BEGIN
        IF NOT EXISTS (
            SELECT 1 FROM pg_constraint WHERE conname = 'fk_stations_region'
        ) THEN
            ALTER TABLE stations
                ADD CONSTRAINT fk_stations_region
                    FOREIGN KEY (region_id) REFERENCES regions(id) ON DELETE CASCADE;
        END IF;
    END $$;

-- ============================================================
-- 2. 索引
-- ============================================================
CREATE INDEX IF NOT EXISTS idx_stations_region
    ON stations(region_id);
CREATE INDEX IF NOT EXISTS idx_stations_active
    ON stations(is_active) WHERE is_deleted = false;
CREATE INDEX IF NOT EXISTS idx_stations_location
    ON stations USING GIST(location);
CREATE UNIQUE INDEX IF NOT EXISTS uk_stations_station_code
    ON stations(station_code) WHERE station_code IS NOT NULL AND is_deleted = false;

-- ============================================================
-- 3. 中文注释
-- ============================================================
COMMENT ON COLUMN stations.region_id            IS '关联的业务区域';
COMMENT ON COLUMN stations.station_code         IS '采集点编码（唯一，可空）';
COMMENT ON COLUMN stations.qweather_location_id IS '和风天气 LocationID';
COMMENT ON COLUMN stations.is_active            IS '是否启用采集';
COMMENT ON COLUMN stations.is_deleted           IS '软删除标记';
COMMENT ON COLUMN stations.deleted_at           IS '删除时间';
COMMENT ON COLUMN stations.updated_at           IS '更新时间';

-- ============================================================
-- 4. 登记为图层（is_deleted=false 但 default_visible=false）
-- ============================================================
INSERT INTO layer_metadata (
    layer_key, display_name, description, category,
    layer_type, source_type, geojson_url,
    min_zoom, max_zoom, display_order, default_opacity, default_visible
) SELECT
      'polaris:weather_stations', '气象监测点', '系统主动采集天气数据的点位',
      'weather', 'vector', 'postgis', '/stations/geojson',
      0, 22, 150, 1.0, FALSE
WHERE NOT EXISTS (SELECT 1 FROM layer_metadata WHERE layer_key = 'polaris:weather_stations');

--changeset admin:8 splitStatements:false endDelimiter:;
--comment: raster_data 表扩展 GeoServer 关联、元数据、状态机字段，并登记栅格图层

-- ============================================================
-- 1. 加字段
-- ============================================================

-- GeoServer 关联
ALTER TABLE raster_data
    ADD COLUMN IF NOT EXISTS workspace       VARCHAR(50),
    ADD COLUMN IF NOT EXISTS coverage_store  VARCHAR(100),
    ADD COLUMN IF NOT EXISTS layer_name      VARCHAR(128),
    ADD COLUMN IF NOT EXISTS wms_url         VARCHAR(500);

-- 栅格元数据（发布后从 GeoServer 查询填充）
ALTER TABLE raster_data
    ADD COLUMN IF NOT EXISTS width           INTEGER,
    ADD COLUMN IF NOT EXISTS height          INTEGER,
    ADD COLUMN IF NOT EXISTS band_count      INTEGER,
    ADD COLUMN IF NOT EXISTS crs             VARCHAR(50),
    ADD COLUMN IF NOT EXISTS min_lon         DECIMAL(10,6),
    ADD COLUMN IF NOT EXISTS min_lat         DECIMAL(10,6),
    ADD COLUMN IF NOT EXISTS max_lon         DECIMAL(10,6),
    ADD COLUMN IF NOT EXISTS max_lat         DECIMAL(10,6);

-- 状态机与审计
ALTER TABLE raster_data
    ADD COLUMN IF NOT EXISTS status          VARCHAR(20) DEFAULT 'PENDING',
    ADD COLUMN IF NOT EXISTS error_message   TEXT,
    ADD COLUMN IF NOT EXISTS is_deleted      BOOLEAN DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS deleted_at      TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS updated_at      TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP;

-- ============================================================
-- 2. 索引
-- ============================================================
CREATE INDEX IF NOT EXISTS idx_raster_status
    ON raster_data(status) WHERE is_deleted = false;
CREATE INDEX IF NOT EXISTS idx_raster_layer_name
    ON raster_data(layer_name) WHERE layer_name IS NOT NULL;

-- 唯一约束：同一区域同一 dataType 只能有一条 PUBLISHED 记录
CREATE UNIQUE INDEX IF NOT EXISTS uk_raster_region_type_published
    ON raster_data(region_id, data_type)
    WHERE is_deleted = false AND status = 'PUBLISHED';

-- ============================================================
-- 3. 中文注释
-- ============================================================
COMMENT ON COLUMN raster_data.workspace      IS 'GeoServer workspace';
COMMENT ON COLUMN raster_data.coverage_store IS 'GeoServer CoverageStore 名称';
COMMENT ON COLUMN raster_data.layer_name     IS 'GeoServer 图层名（workspace:layer 格式）';
COMMENT ON COLUMN raster_data.wms_url        IS 'WMS 服务地址';
COMMENT ON COLUMN raster_data.width          IS '栅格宽度（像素）';
COMMENT ON COLUMN raster_data.height         IS '栅格高度（像素）';
COMMENT ON COLUMN raster_data.band_count     IS '波段数';
COMMENT ON COLUMN raster_data.crs            IS '坐标系（如 EPSG:4326）';
COMMENT ON COLUMN raster_data.min_lon        IS '外接矩形最小经度';
COMMENT ON COLUMN raster_data.min_lat        IS '外接矩形最小纬度';
COMMENT ON COLUMN raster_data.max_lon        IS '外接矩形最大经度';
COMMENT ON COLUMN raster_data.max_lat        IS '外接矩形最大纬度';
COMMENT ON COLUMN raster_data.status         IS '状态：PENDING（待处理）/ PROCESSING（处理中）/ PUBLISHED（已发布）/ FAILED（失败）';
COMMENT ON COLUMN raster_data.error_message  IS '失败原因（status=FAILED 时有值）';
COMMENT ON COLUMN raster_data.is_deleted     IS '软删除标记';
COMMENT ON COLUMN raster_data.deleted_at     IS '删除时间';
COMMENT ON COLUMN raster_data.updated_at     IS '更新时间';

--changeset admin:9 splitStatements:false endDelimiter:;
--comment: weather_data 加唯一索引（CSV 幂等）+ data_source 来源标识

-- ============================================================
-- 1. 清理历史重复数据（保留 id 最小的一条）
-- ============================================================
DELETE FROM weather_data a
USING weather_data b
WHERE a.id > b.id
  AND a.region_id = b.region_id
  AND a.observed_at = b.observed_at;

-- ============================================================
-- 2. 加唯一索引
-- ============================================================
CREATE UNIQUE INDEX IF NOT EXISTS uk_weather_data_region_time
    ON weather_data(region_id, observed_at);

-- ============================================================
-- 3. 加 data_source 字段
-- ============================================================
ALTER TABLE weather_data
    ADD COLUMN IF NOT EXISTS data_source VARCHAR(20) DEFAULT 'API';

CREATE INDEX IF NOT EXISTS idx_weather_data_source
    ON weather_data(data_source);

-- ============================================================
-- 4. 中文注释
-- ============================================================
COMMENT ON INDEX uk_weather_data_region_time
    IS 'CSV 导入幂等：同一区域同一时刻只保留一条记录';
COMMENT ON COLUMN weather_data.data_source
    IS '数据来源：API（和风天气）/ CSV（用户导入）/ MANUAL（手工录入）/ STATION（采集点）';

--changeset admin:10 splitStatements:false endDelimiter:;
--comment: admin_boundaries bbox 四列补 B-tree 索引，让两级过滤的粗筛真的生效

-- ============================================================
-- 背景：searchByBbox 做的是 bbox 粗筛 + GIST 细筛的两级过滤，
--  但 changeset 5 只加了 bbox 列、没建 B-tree，GIST 不认识普通列比较，
--  导致粗筛退化成全表扫描。本次补索引让索引注释承诺真的成立。
-- ============================================================

-- 复合索引直接覆盖框选四条件。最左前缀原则让 1~4 列任意组合都能走。
CREATE INDEX IF NOT EXISTS idx_admin_boundaries_bbox_4col
    ON admin_boundaries(min_lon, min_lat, max_lon, max_lat);

COMMENT ON INDEX idx_admin_boundaries_bbox_4col
    IS 'searchByBbox 两级过滤的 B-tree 粗筛：先用 bbox 列比较筛掉完全不相交的边界，剩下再进 GIST 做几何相交判断';

--changeset admin:11 splitStatements:false endDelimiter:;
--comment: layer_metadata.layer_key 唯一约束改为部分唯一（排除已软删行）

-- ============================================================
-- 背景：changeset 6 的 UNIQUE 约束没带 WHERE is_deleted = false，
--  导致 layer_metadataService.deleteByLayerKey 软删后，用同一个
--  layer_key 重新注册图层会因唯一冲突失败。本次把全表唯一改成
--  "只有 is_deleted = false 的行才唯一"，即已删除的 layer_key 可以复用。
--
-- 踩坑说明：PostgreSQL 列级 UNIQUE 会自动创建同名隐式索引，
--  但这个索引是**被约束依赖**的——不能直接 DROP INDEX，必须先 DROP CONSTRAINT。
--  先 DROP CONSTRAINT，PG 会自动删掉它背后的隐式索引。
-- ============================================================

-- 先删原约束（PG 会自动清理它的隐式索引 layer_metadata_layer_key_key）
DO $$
    BEGIN
        IF EXISTS (
            SELECT 1 FROM pg_constraint
            WHERE conname = 'layer_metadata_layer_key_key'
              AND conrelid = 'layer_metadata'::regclass
        ) THEN
            EXECUTE 'ALTER TABLE layer_metadata DROP CONSTRAINT layer_metadata_layer_key_key';
        END IF;
    END $$;

-- 再建部分唯一索引，WHERE 里只保留未软删的行
CREATE UNIQUE INDEX IF NOT EXISTS uk_layer_metadata_layer_key_active
    ON layer_metadata(layer_key)
    WHERE is_deleted = false;

COMMENT ON INDEX uk_layer_metadata_layer_key_active
    IS 'layer_key 部分唯一：已软删的 layer_metadata 不算入冲突，允许删后用同 key 重建图层';

--changeset admin:12 splitStatements:false endDelimiter:;
--comment: 回填 admin_boundaries 存量几何的 bbox 四列

-- ============================================================
-- 背景：bbox 四列是 changeset 5 才加的，且只有"上传边界"这条链路
--  会由 Service 从 GeoJSON 算好写入。changeset 5 之前入库的边界
--  bbox 为 NULL，而 searchByBbox 的粗筛条件是
--      min_lon <= ? AND max_lon >= ? AND ...
--  对 NULL 恒为 false（SQL 三值逻辑），这些行会被永久过滤掉，
--  表现为"库里有边界数据，但框选和前端都看不到"。
--
-- 处理：直接从 geom 反算 bbox 回填。ST_XMin/YMin/XMax/YMax 对
--  几何取的是外接矩形，与上传链路的计算口径一致。
--  只更新缺失的行，重复执行是幂等的（第二次匹配 0 行）。
--  DECIMAL(10,6) 会自动按 6 位小数四舍五入，与上传链路精度一致。
-- ============================================================

UPDATE admin_boundaries
SET min_lon = ST_XMin(geom),
    min_lat = ST_YMin(geom),
    max_lon = ST_XMax(geom),
    max_lat = ST_YMax(geom)
WHERE geom IS NOT NULL
  AND NOT ST_IsEmpty(geom)
  AND (min_lon IS NULL OR min_lat IS NULL OR max_lon IS NULL OR max_lat IS NULL);

--changeset admin:13 splitStatements:false endDelimiter:;
--comment: 新增温度类预警规则（低温 / 高温）

-- ============================================================
-- 背景：原有 3 条规则只覆盖降水和风速（降水>25/50、风速>20）。
--  和风实时天气的降水通常是个位数 mm、风速多在 20m/s 以下，
--  导致线上长期没有预警记录，看起来像"预警功能没生效"。
--  温度是冬季最常用的监测量，补两条温度规则让预警有实际业务含义。
--
-- 级别只能用 红色/橙色/黄色（chk_alert_level 约束），故低温也用「黄色」。
-- WHERE NOT EXISTS 保证可重复执行，不影响已有规则。
-- ============================================================

INSERT INTO alert_rules (rule_name, data_type, operator, threshold, alert_level, description)
SELECT '低温黄色预警', 'temperature', '<', 5.0, '黄色', '气温低于 5°C，请注意防寒保暖，防范道路结冰'
WHERE NOT EXISTS (SELECT 1 FROM alert_rules WHERE rule_name = '低温黄色预警');

INSERT INTO alert_rules (rule_name, data_type, operator, threshold, alert_level, description)
SELECT '高温黄色预警', 'temperature', '>', 35.0, '黄色', '气温超过 35°C，请防范中暑与高温作业风险'
WHERE NOT EXISTS (SELECT 1 FROM alert_rules WHERE rule_name = '高温黄色预警');

--changeset admin:14 splitStatements:false endDelimiter:;
--comment: 预警记录升级为四态状态机，并新建管理员预警通知表

-- ============================================================
-- 背景：原 alert_records 只有 is_resolved 布尔值，且没有任何置 true
--  的入口，预警产生后永久挂起；同区域同规则的去重又依赖该布尔值，
--  导致一次告警后即使天气恢复、再次恶化也永远不再告警。
--
-- 改造：
--  1. 新增 status 四态状态机：
--       PENDING          待处理
--       MANUAL_RESOLVED  管理员人工处理
--       AUTO_RESOLVED    实测值恢复，系统静默关闭
--       EXPIRED          超过配置时长未处理，系统静默兜底关闭
--  2. resolved_by / resolved_at / resolve_remark 记录处理痕迹，
--     系统静默关闭时 resolved_by 留空，与人工操作可审计区分。
--  3. is_resolved 列保留不删，兼容历史数据与旧前端契约；
--     新代码全部改走 status，ResponseDTO 的 isResolved 由 status 推导。
-- ============================================================

-- 1. 新增四列（ADD COLUMN IF NOT EXISTS 保证 changeset 可重复执行）
ALTER TABLE alert_records ADD COLUMN IF NOT EXISTS status         VARCHAR(20) NOT NULL DEFAULT 'PENDING';
ALTER TABLE alert_records ADD COLUMN IF NOT EXISTS resolved_by    BIGINT;
ALTER TABLE alert_records ADD COLUMN IF NOT EXISTS resolved_at    TIMESTAMPTZ;
ALTER TABLE alert_records ADD COLUMN IF NOT EXISTS resolve_remark VARCHAR(500);

-- 2. 状态值 CHECK 约束（PG 不支持 ADD CONSTRAINT IF NOT EXISTS，用 DO 块判重）
DO $$
    BEGIN
        IF NOT EXISTS (
            SELECT 1 FROM pg_constraint WHERE conname = 'chk_alert_status'
        ) THEN
            ALTER TABLE alert_records
                ADD CONSTRAINT chk_alert_status
                    CHECK (status IN ('PENDING', 'MANUAL_RESOLVED', 'AUTO_RESOLVED', 'EXPIRED'));
        END IF;
    END $$;

-- 3. 处理人外键：用户被删除时置空，保留预警处理痕迹而不是级联删掉预警
DO $$
    BEGIN
        IF NOT EXISTS (
            SELECT 1 FROM pg_constraint WHERE conname = 'fk_alert_resolved_by'
        ) THEN
            ALTER TABLE alert_records
                ADD CONSTRAINT fk_alert_resolved_by
                    FOREIGN KEY (resolved_by) REFERENCES users(id) ON DELETE SET NULL;
        END IF;
    END $$;

-- 4. 存量迁移：历史已解决（is_resolved=true）的记录映射为人工处理；
--    其余行随列默认值自动成为 PENDING。COALESCE 防止 resolved_at 为空。
UPDATE alert_records
SET status      = 'MANUAL_RESOLVED',
    resolved_at = COALESCE(resolved_at, created_at)
WHERE is_resolved = TRUE
  AND status = 'PENDING';

-- 5. 状态索引：静默扫描与待处理列表都按 status 过滤
CREATE INDEX IF NOT EXISTS idx_alert_records_status ON alert_records(status);

-- 6. 列注释
COMMENT ON COLUMN alert_records.status         IS '处理状态：PENDING 待处理 / MANUAL_RESOLVED 人工处理 / AUTO_RESOLVED 恢复静默 / EXPIRED 超时静默';
COMMENT ON COLUMN alert_records.resolved_by    IS '处理人 users.id；系统静默关闭时为空';
COMMENT ON COLUMN alert_records.resolved_at    IS '处理时间；PENDING 状态为空';
COMMENT ON COLUMN alert_records.resolve_remark IS '人工处理备注或系统自动关闭原因';

-- ============================================================
-- 管理员预警通知表
-- 一期采用前端轮询（未读数 + 分页），不引入 WebSocket/SSE 依赖；
-- 持久化通知是离线消息与已读状态的前提，任何推送通道都需要它。
-- 广播粒度：一条预警 × 每个 active 管理员 = 一行，各自独立已读。
-- ============================================================
CREATE TABLE IF NOT EXISTS alert_notifications (
                                                   id              BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
                                                   alert_record_id BIGINT NOT NULL,
                                                   user_id         BIGINT NOT NULL,
                                                   title           VARCHAR(200) NOT NULL,
                                                   content         VARCHAR(1000) NOT NULL,
                                                   alert_level     VARCHAR(20),
                                                   is_read         BOOLEAN NOT NULL DEFAULT FALSE,
                                                   read_at         TIMESTAMPTZ,
                                                   created_at      TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
                                                   CONSTRAINT fk_notification_alert_record
                                                       FOREIGN KEY (alert_record_id) REFERENCES alert_records(id) ON DELETE CASCADE,
                                                   CONSTRAINT fk_notification_user
                                                       FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                                                   CONSTRAINT chk_notification_alert_level
                                                       CHECK (alert_level IN ('红色', '橙色', '黄色'))
);

-- 未读数查询走 (user_id, is_read) 复合索引，避免全表扫描
CREATE INDEX IF NOT EXISTS idx_alert_notifications_user_read
    ON alert_notifications(user_id, is_read);

COMMENT ON TABLE  alert_notifications              IS '预警通知：预警产生时广播给全体 active 管理员，每人一条，独立已读';
COMMENT ON COLUMN alert_notifications.alert_record_id IS '关联的预警记录，预警删除时通知级联删除';
COMMENT ON COLUMN alert_notifications.user_id      IS '接收管理员 users.id';
COMMENT ON COLUMN alert_notifications.title        IS '通知标题，服务端按模板组装，前端直接展示';
COMMENT ON COLUMN alert_notifications.content      IS '通知正文，含区域、实测值、阈值与防范提示';
COMMENT ON COLUMN alert_notifications.alert_level  IS '预警级别冗余（红色/橙色/黄色），前端标色免连表';
COMMENT ON COLUMN alert_notifications.is_read      IS '已读标记';
COMMENT ON COLUMN alert_notifications.read_at      IS '已读时间';