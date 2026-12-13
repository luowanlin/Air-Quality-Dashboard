package com.example.demo.mapper;

import com.example.demo.entity.AirQuality;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 空气质量数据访问接口
 * <p>
 * 加 @Mapper 后 MyBatis 启动时会自动扫描并生成代理实现，
 * 无需在启动类上再写 @MapperScan。
 */
@Mapper
public interface AirQualityMapper {

    /**
     * 查询全部空气质量数据
     *
     * @return 空气质量列表
     */
    @Select("SELECT * FROM air_quality")
    List<AirQuality> selectAll();

    /**
     * 按城市名模糊查询
     * <p>
     * 用 CONCAT 拼通配符，参数仍走预编译占位符，不会被 SQL 注入。
     *
     * @param name 城市名关键词，如“大理”
     * @return 匹配的城市列表，AQI 升序；无匹配返回空集合
     */
    @Select("SELECT * FROM air_quality WHERE city_name LIKE CONCAT('%', #{name}, '%') ORDER BY aqi ASC LIMIT 20")
    List<AirQuality> searchByCityName(@Param("name") String name);
}
