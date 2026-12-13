package com.example.demo.entity;

import java.time.LocalDateTime;

/**
 * 空气质量数据实体，对应表 air_quality
 * <p>
 * 数据库下划线字段与 Java 驼峰字段的映射关系（如 city_name -&gt; cityName）
 * 由 application.yml 中 mybatis.configuration.map-underscore-to-camel-case=true 自动完成。
 */
public class AirQuality {

    /** 主键，自增 */
    private Integer id;

    /** 城市名 */
    private String cityName;

    /** 空气质量指数 */
    private Integer aqi;

    /** PM2.5 浓度 */
    private Integer pm25;

    /** PM10 浓度 */
    private Integer pm10;

    /** 质量等级：优/良/轻度污染/中度污染/重度污染 */
    private String qualityLevel;

    /** 更新时间 */
    private LocalDateTime updateTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getCityName() {
        return cityName;
    }

    public void setCityName(String cityName) {
        this.cityName = cityName;
    }

    public Integer getAqi() {
        return aqi;
    }

    public void setAqi(Integer aqi) {
        this.aqi = aqi;
    }

    public Integer getPm25() {
        return pm25;
    }

    public void setPm25(Integer pm25) {
        this.pm25 = pm25;
    }

    public Integer getPm10() {
        return pm10;
    }

    public void setPm10(Integer pm10) {
        this.pm10 = pm10;
    }

    public String getQualityLevel() {
        return qualityLevel;
    }

    public void setQualityLevel(String qualityLevel) {
        this.qualityLevel = qualityLevel;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
