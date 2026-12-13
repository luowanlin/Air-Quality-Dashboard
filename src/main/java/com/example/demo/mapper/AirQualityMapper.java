package com.example.demo.mapper;

import com.example.demo.entity.AirQuality;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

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

    /**
     * 按城市名更新空气质量数据（真实数据同步时调用）
     * <p>
     * update_time 用 NOW() 由数据库生成，保证每次同步后时间都是最新的。
     *
     * @param cityName     城市名，如“北京”，对应 city_name 列
     * @param aqi          空气质量指数
     * @param pm25         PM2.5 浓度（和风天气字段名为 pm2p5，入库时映射到 pm25 列）
     * @param pm10         PM10 浓度
     * @param qualityLevel 质量等级（和风天气的 category 字段）
     * @return 受影响行数；城市不存在时返回 0
     */
    @Update("UPDATE air_quality SET aqi = #{aqi}, pm25 = #{pm25}, pm10 = #{pm10}, "
            + "quality_level = #{qualityLevel}, update_time = NOW() "
            + "WHERE city_name = #{cityName}")
    int updateAirQuality(@Param("cityName") String cityName,
                         @Param("aqi") Integer aqi,
                         @Param("pm25") Integer pm25,
                         @Param("pm10") Integer pm10,
                         @Param("qualityLevel") String qualityLevel);

    /**
     * 新增一条空气质量数据
     * <p>
     * 只在 updateAirQuality 返回 0（库里还没有这个城市，如首次同步“武汉”）时调用，
     * 避免真实数据因为缺少初始行而被丢弃。
     *
     * @return 受影响行数
     */
    @Insert("INSERT INTO air_quality (city_name, aqi, pm25, pm10, quality_level, update_time) "
            + "VALUES (#{cityName}, #{aqi}, #{pm25}, #{pm10}, #{qualityLevel}, NOW())")
    int insertAirQuality(@Param("cityName") String cityName,
                         @Param("aqi") Integer aqi,
                         @Param("pm25") Integer pm25,
                         @Param("pm10") Integer pm10,
                         @Param("qualityLevel") String qualityLevel);
}
