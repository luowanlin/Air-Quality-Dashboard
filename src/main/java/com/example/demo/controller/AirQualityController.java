package com.example.demo.controller;

import com.example.demo.entity.AirQuality;
import com.example.demo.mapper.AirQualityMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

/**
 * 空气质量展示接口
 * <p>
 * @RestController = @Controller + @ResponseBody，返回值会直接序列化成 JSON。
 */
@RestController
@RequestMapping("/api/aqi")
public class AirQualityController {

    private final AirQualityMapper airQualityMapper;

    /**
     * 构造器注入（Spring 4.3+ 单构造器可省略 @Autowired）
     */
    public AirQualityController(AirQualityMapper airQualityMapper) {
        this.airQualityMapper = airQualityMapper;
    }

    /**
     * 查询全部空气质量数据
     * 访问地址：http://localhost:8080/api/aqi/list
     *
     * @return 空气质量列表（JSON 数组）
     */
    @GetMapping("/list")
    public List<AirQuality> list() {
        return airQualityMapper.selectAll();
    }

    /**
     * 按城市名模糊搜索
     * 访问地址：http://localhost:8080/api/aqi/search?name=大理
     *
     * @param name 城市名关键词，支持部分匹配（如“大”能搜到“大理”）
     * @return 匹配的空气质量列表，AQI 升序；关键词为空时返回空数组
     */
    @GetMapping("/search")
    public List<AirQuality> search(@RequestParam(value = "name", required = false) String name) {
        if (name == null || name.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return airQualityMapper.searchByCityName(name.trim());
    }
}
