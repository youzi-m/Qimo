package com.qimo.service.user;

import com.qimo.pojo.vo.BindCodeVO;

/**
 * 账号互通（Web 账号与小程序微信账号绑定）业务。
 */
public interface AccountBindService {

    /**
     * 当前 Web 账号生成 6 位绑定码。
     *
     * @return 绑定码与剩余有效秒数
     */
    BindCodeVO createBindCode();
}
