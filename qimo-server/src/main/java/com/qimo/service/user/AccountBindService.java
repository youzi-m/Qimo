package com.qimo.service.user;

import com.qimo.pojo.dto.BindDTO;
import com.qimo.pojo.vo.BindCodeVO;
import com.qimo.pojo.vo.BindStatusVO;
import com.qimo.pojo.vo.BindVO;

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

    /**
     * 小程序提交绑定码：把当前微信账号绑定到 Web 主账号并合并数据。
     *
     * @param dto 6 位绑定码
     * @return 新的 MINI token、合并后的用户根 id 与合并统计
     */
    BindVO bind(BindDTO dto);

    /**
     * 查询当前账号的绑定状态；Web、小程序都可调用（Web 弹窗轮询、两端进页面纠正本地状态）。
     *
     * @return 是否已绑定；小程序端已绑定时附带 Web 账号名
     */
    BindStatusVO bindStatus();
}
