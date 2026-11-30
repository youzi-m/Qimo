package com.qimo.service.auth;

/**
 * 令牌服务：JWT 签发与 Redis 会话白名单（《02-架构设计》4.6）。
 * <p>纯 JWT 无法做到「注销即时生效」，白名单补上。
 */
public interface TokenService {

    /** 签发 token 并写入白名单 */
    String issue(Long userId);

    /** 验签并校验白名单，返回 userId；失败返回 null */
    Long verify(String token);

    /** 注销单个 token */
    void revoke(String token);

    /** 吊销某用户的全部会话（改密时使用） */
    void revokeAll(Long userId);
}
