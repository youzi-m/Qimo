package com.qimo.infra.wechat;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.exception.BaseException;
import com.qimo.common.properties.WechatProperties;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

/**
 * 微信小程序服务端接口客户端。
 * 只封装 code2Session：code 换 openid。session_key 不落库、不下发。
 * 微信接口超时 3 秒；超时或失败不重试同一个 code，直接抛 A0101，由前端重新 wx.login()。
 */
@Slf4j
@Component
public class WechatClient {

    private static final String CODE2SESSION_URL =
            "https://api.weixin.qq.com/sns/jscode2session?appid={appid}&secret={secret}&js_code={code}&grant_type=authorization_code";

    /**
     * 微信返回里还有 session_key / unionid 等字段，本类不接收，忽略未知字段。
     * Spring Boot 4 编译期是 Jackson 3（tools.jackson）；Jackson 2 只经 jjwt 以 runtime 传入，不能用。
     */
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private final RestClient restClient;
    private final WechatProperties wechatProperties;

    public WechatClient(WechatProperties wechatProperties) {
        this.wechatProperties = wechatProperties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(3));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    /**
     * 用 wx.login() 的 code 换 openid。
     *
     * @param code 前端传来的登录凭证，5 分钟有效、一次性
     * @return openid
     */
    public String code2Session(String code) {
        if (wechatProperties.getAppid() == null || wechatProperties.getAppid().isBlank()
                || wechatProperties.getSecret() == null || wechatProperties.getSecret().isBlank()) {
            log.error("微信登录配置缺失：请设置 qimo.wechat.appid / qimo.wechat.secret");
            throw new BaseException(CodeEnum.WECHAT_LOGIN_FAILED);
        }

        Jscode2SessionResult result;
        try {
            // 微信 jscode2session 返回 Content-Type: text/plain，不能直接 body(Xxx.class)，
            // 否则 Jackson 转换器不匹配会抛 "no suitable HttpMessageConverter"；先取字符串再手动解析
            String body = restClient.get()
                    .uri(CODE2SESSION_URL, wechatProperties.getAppid(), wechatProperties.getSecret(), code)
                    .retrieve()
                    .body(String.class);
            result = body == null ? null : MAPPER.readValue(body, Jscode2SessionResult.class);
        } catch (RestClientException | JacksonException ex) {
            // 只记原因，不记 code 本身
            log.warn("微信 code2Session 调用失败: {}", ex.getMessage());
            throw new BaseException(CodeEnum.WECHAT_LOGIN_FAILED);
        }

        // 成功时返回 openid，无 errcode；失败时只有 errcode / errmsg
        if (result == null || result.getOpenid() == null || result.getOpenid().isBlank()) {
            log.warn("微信 code2Session 返回失败: errcode={}, errmsg={}",
                    result == null ? "null" : result.getErrcode(),
                    result == null ? "null" : result.getErrmsg());
            throw new BaseException(CodeEnum.WECHAT_LOGIN_FAILED);
        }
        return result.getOpenid();
    }

    /**
     * 微信 jscode2session 响应，仅本类使用。
     * 成功时返回 openid；失败时只有 errcode / errmsg。session_key 不接收。
     */
    @Data
    static class Jscode2SessionResult {

        /** 用户唯一标识 */
        private String openid;

        /** 错误码，成功时无此字段 */
        private Integer errcode;

        /** 错误信息 */
        private String errmsg;
    }
}
