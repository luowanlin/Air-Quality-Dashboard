package com.example.demo.controller;

import com.example.demo.mapper.AirQualityMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * 真实空气质量数据同步接口
 * <p>
 * 调用链路：浏览器 -> 本接口 -> 和风天气 API -> 解析 JSON -> 更新 MySQL 的 air_quality 表。
 * <p>
 * 接口地址：GET http://localhost:8081/api/fetch-real-data
 * <p>
 * 说明：主路径使用新版 /airquality/v1/current（按经纬度查询，中国标准 cn-mee 的 AQI 与 category）；
 * 旧版 /v7/air/now（按 LocationID 查询，字段为 aqi/pm2p5/pm10/category）已被官方停用，
 * 调用会返回 403 Deprecated，因此仅作为兜底保留，两种来源最终都统一成同样的四个字段入库。
 */
@RestController
@RequestMapping("/api")
public class RealDataController {

    private static final Logger log = LoggerFactory.getLogger(RealDataController.class);

    /**
     * 要同步的城市：LocationID -> 城市信息
     * <p>
     * 城市名必须和数据库 air_quality.city_name 保持一致，否则更新条件匹配不到；
     * 经纬度只在 v7 接口不可用时给新版接口兜底使用。
     */
    private static final Map<String, CityTarget> CITIES = new LinkedHashMap<>();

    static {
        CITIES.put("101010100", new CityTarget("北京", "39.92", "116.41"));
        CITIES.put("101020100", new CityTarget("上海", "31.23", "121.47"));
        CITIES.put("101280101", new CityTarget("广州", "23.13", "113.26"));
        CITIES.put("101200101", new CityTarget("武汉", "30.59", "114.31"));
    }

    private final AirQualityMapper airQualityMapper;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /** API Host，配置在 application.yml 的 qweather.host，可用环境变量 QWEATHER_HOST 覆盖 */
    @Value("${qweather.host:https://pe3wt5nvrg.re.qweatherapi.com}")
    private String apiHost;

    /** API Key，配置在 application.yml 的 qweather.key，可用环境变量 QWEATHER_KEY 覆盖 */
    @Value("${qweather.key:}")
    private String apiKey;

    public RealDataController(AirQualityMapper airQualityMapper,
                              RestTemplate restTemplate,
                              ObjectMapper objectMapper) {
        this.airQualityMapper = airQualityMapper;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 拉取四个城市的真实空气质量并写入数据库
     * <p>
     * 返回示例：
     * {"success":true,"message":"本次同步成功 4/4 个城市","data":[{"city":"北京","aqi":78,...}]}
     * <p>
     * 单个城市失败不会影响其它城市，失败原因会写在对应条目的 error 字段里。
     */
    @GetMapping("/fetch-real-data")
    public ResponseEntity<Map<String, Object>> fetchRealData() {
        List<Map<String, Object>> details = new ArrayList<>();
        int successCount = 0;
        for (Map.Entry<String, CityTarget> entry : CITIES.entrySet()) {
            Map<String, Object> result = syncOneCity(entry.getKey(), entry.getValue());
            details.add(result);
            if (Boolean.TRUE.equals(result.get("success"))) {
                successCount++;
            }
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", successCount == CITIES.size());
        body.put("message", "本次同步成功 " + successCount + "/" + CITIES.size() + " 个城市");
        body.put("data", details);
        return ResponseEntity.ok(body);
    }

    /**
     * 同步单个城市：先拿数据，再决定更新还是新增
     */
    private Map<String, Object> syncOneCity(String locationId, CityTarget city) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("city", city.name);
        item.put("locationId", locationId);

        // ---------------------- 1. 请求和风天气，拿到统一结构的数据 ----------------------
        // 新版接口是当前唯一可用的接口；v7 已停用但保留兜底，万一旧账号专属 host 仍开放 v7 还能用
        AirData data;
        try {
            data = requestAirQualityV1(city);
            item.put("source", "airquality/v1/current");
        } catch (Exception v1Error) {
            log.warn("城市 {} 请求 airquality/v1/current 失败：{}，改用旧版接口兜底", city.name, v1Error.getMessage());
            try {
                data = requestLegacyAirNow(locationId);
                item.put("source", "v7/air/now");
            } catch (Exception legacyError) {
                item.put("success", false);
                item.put("error", "airquality/v1：" + v1Error.getMessage()
                        + "；v7/air/now：" + legacyError.getMessage());
                log.error("城市 {} 真实数据同步失败", city.name, legacyError);
                return item;
            }
        }

        // ---------------------- 2. 写入数据库：有则更新，无则新增 ----------------------
        try {
            int updated = airQualityMapper.updateAirQuality(
                    city.name, data.aqi, data.pm25, data.pm10, data.category);
            if (updated > 0) {
                item.put("action", "更新 " + updated + " 行");
            } else {
                // 库里还没有这个城市（例如首次同步“武汉”），补一条，避免真实数据被丢掉
                airQualityMapper.insertAirQuality(
                        city.name, data.aqi, data.pm25, data.pm10, data.category);
                item.put("action", "库中无该城市，已新增");
            }
            item.put("success", true);
            item.put("aqi", data.aqi);
            item.put("pm25", data.pm25);
            item.put("pm10", data.pm10);
            item.put("category", data.category);
        } catch (Exception dbError) {
            item.put("success", false);
            item.put("error", "写入数据库失败：" + dbError.getMessage());
            log.error("城市 {} 数据入库失败", city.name, dbError);
        }
        return item;
    }

    /**
     * 旧版接口：GET {host}/v7/air/now?location=101010100&key=xxx
     * <p>
     * 官方已停用（2026 年实测返回 403 Deprecated），仅作为兜底。
     * 响应中实时数据放在 now 节点里，数值都是字符串，需要转换：
     * now.aqi / now.pm2p5（注意不是 pm25）/ now.pm10 / now.category
     */
    private AirData requestLegacyAirNow(String locationId) throws IOException {
        String url = apiHost + "/v7/air/now?location=" + locationId + "&key=" + apiKey;
        JsonNode root = getJson(url);

        String code = root.path("code").asText();
        if (!"200".equals(code)) {
            throw new IllegalStateException("和风天气返回错误码 " + code + codeHint(code) + errorDetail(root));
        }

        JsonNode now = root.path("now");
        AirData data = new AirData();
        data.aqi = asInteger(now.path("aqi"));
        data.pm25 = asInteger(now.path("pm2p5"));
        data.pm10 = asInteger(now.path("pm10"));
        data.category = now.path("category").asText("");
        if (data.aqi == null && data.pm25 == null && data.pm10 == null) {
            throw new IllegalStateException("v7 接口未返回有效的空气质量数据");
        }
        return data;
    }

    /**
     * 新版接口：GET {host}/airquality/v1/current/{纬度}/{经度}
     * <p>
     * 响应结构与 v7 完全不同：
     * - indexes 数组里放各种标准的 AQI，优先取中国标准 cn-mee 的 aqi 与 category；
     * - pollutants 数组里按 code 找 pm2p5、pm10，取 concentration.value。
     */
    private AirData requestAirQualityV1(CityTarget city) throws IOException {
        String url = apiHost + "/airquality/v1/current/" + city.latitude + "/" + city.longitude;
        JsonNode root = getJson(url);

        AirData data = new AirData();
        JsonNode indexes = root.path("indexes");
        JsonNode cnIndex = null;
        if (indexes.isArray() && indexes.size() > 0) {
            for (JsonNode index : indexes) {
                if ("cn-mee".equals(index.path("code").asText())) {
                    cnIndex = index;
                    break;
                }
            }
            if (cnIndex == null) {
                cnIndex = indexes.get(0);
            }
        }
        if (cnIndex != null) {
            data.aqi = asInteger(cnIndex.path("aqi"));
            data.category = cnIndex.path("category").asText("");
        }

        JsonNode pollutants = root.path("pollutants");
        if (pollutants.isArray()) {
            for (JsonNode pollutant : pollutants) {
                String code = pollutant.path("code").asText();
                Integer value = asInteger(pollutant.path("concentration").path("value"));
                if ("pm2p5".equals(code)) {
                    data.pm25 = value;
                } else if ("pm10".equals(code)) {
                    data.pm10 = value;
                }
            }
        }
        if (data.aqi == null && data.pm25 == null && data.pm10 == null) {
            throw new IllegalStateException("新版接口未返回有效的空气质量数据");
        }
        return data;
    }

    /**
     * 发起 GET 请求并把响应体解析成 JSON 树
     * <p>
     * 乱码原因：和风天气返回的响应体是 gzip 压缩的，直接当字符串用就会得到乱码，
     * 所以请求头声明 Accept-Encoding: gzip，拿到字节后用 decodeBody 解压再按 UTF-8 解码。
     */
    private JsonNode getJson(String url) throws IOException {
        HttpHeaders headers = new HttpHeaders();
        // 声明接受 gzip 压缩（必须带，否则部分网关返回异常内容）；解压工作交给 decodeBody
        headers.set(HttpHeaders.ACCEPT_ENCODING, "gzip");
        // 新版接口用该请求头传递 API Key；旧版接口 key 已放在 URL 上，多带一个也不影响
        headers.set("X-QW-Api-Key", apiKey);

        try {
            ResponseEntity<byte[]> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), byte[].class);
            String json = decodeBody(response.getBody());
            if (json.isEmpty()) {
                throw new IllegalStateException("和风天气返回空响应");
            }
            return objectMapper.readTree(json);
        } catch (HttpStatusCodeException e) {
            String detail = decodeBody(e.getResponseBodyAsByteArray());
            throw new IllegalStateException("HTTP " + e.getRawStatusCode()
                    + "，响应：" + detail + hostHint(detail), e);
        }
    }

    /**
     * 把响应字节转成字符串：是 gzip 就先解压，再按 UTF-8 解码
     */
    private String decodeBody(byte[] raw) {
        if (raw == null || raw.length == 0) {
            return "";
        }
        try {
            byte[] plain = raw;
            // gzip 文件头固定为 1F 8B，据此判断是否需要解压
            if (raw.length > 2 && (raw[0] & 0xFF) == 0x1F && (raw[1] & 0xFF) == 0x8B) {
                plain = ungzip(raw);
            }
            return new String(plain, StandardCharsets.UTF_8);
        } catch (IOException e) {
            // 解压失败时退回原始字节，尽量把内容返回给调用方排查
            return new String(raw, StandardCharsets.UTF_8);
        }
    }

    private byte[] ungzip(byte[] gzip) throws IOException {
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(gzip));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            return out.toByteArray();
        }
    }

    /**
     * 识别“API Host 无效”这类错误，给出可操作的修复提示
     */
    private String hostHint(String body) {
        if (body != null && (body.contains("invalid-host") || body.contains("Invalid Host"))) {
            return "。提示：当前 API Host 无效，请登录和风天气控制台 -> 设置，复制你的专属 API Host，"
                    + "填到 application.yml 的 qweather.host（或环境变量 QWEATHER_HOST）";
        }
        return "";
    }

    /**
     * 把 JSON 节点安全地转成整数：兼容 "78" 这种字符串、78 这种数字、以及空值
     */
    private Integer asInteger(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return (int) Math.round(node.asDouble());
        }
        String text = node.asText("").trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return (int) Math.round(Double.parseDouble(text));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 常见错误码的中文提示，方便直接看出问题（比如 Key 写错、城市 ID 不存在）
     */
    private String codeHint(String code) {
        switch (code) {
            case "204":
                return "（该地区暂无空气质量数据）";
            case "400":
                return "（请求参数错误）";
            case "401":
                return "（认证失败，请检查 API Key 是否正确）";
            case "402":
                return "（访问次数或余额已用尽）";
            case "403":
                return "（无访问权限，请检查 API Host 是否与订阅匹配）";
            case "404":
                return "（查询的地区不存在）";
            case "429":
                return "（请求过于频繁，请稍后重试）";
            case "500":
                return "（和风天气服务器错误）";
            default:
                return "";
        }
    }

    /**
     * 新版接口的错误信息放在 error 节点里（title / detail）
     */
    private String errorDetail(JsonNode root) {
        JsonNode error = root.path("error");
        if (!error.isObject()) {
            return "";
        }
        String title = error.path("title").asText("");
        String detail = error.path("detail").asText("");
        if (title.isEmpty() && detail.isEmpty()) {
            return "";
        }
        return "（" + title + "：" + detail + "）";
    }

    /**
     * 城市信息：数据库中的城市名 + 兜底用的经纬度
     */
    private static final class CityTarget {
        private final String name;
        private final String latitude;
        private final String longitude;

        private CityTarget(String name, String latitude, String longitude) {
            this.name = name;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }

    /**
     * 两种接口解析后统一使用的数据载体
     */
    private static final class AirData {
        private Integer aqi;
        private Integer pm25;
        private Integer pm10;
        private String category;
    }
}
