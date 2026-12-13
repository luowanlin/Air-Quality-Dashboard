package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * RestTemplate 配置
 * <p>
 * 用于调用第三方接口（和风天气）。必须设置超时时间：
 * 第三方接口一旦卡住，没有超时的话会一直占用 Tomcat 的请求线程，
 * 少量并发就能把整个服务拖死。
 */
@Configuration
public class RestTemplateConfig {

    /**
     * 全局唯一的 RestTemplate 实例，由 Spring 管理，可在任意 Bean 中注入使用
     */
    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        // 建立连接超时：5 秒
        factory.setConnectTimeout(5000);
        // 读取响应超时：10 秒
        factory.setReadTimeout(10000);
        return new RestTemplate(factory);
    }
}
