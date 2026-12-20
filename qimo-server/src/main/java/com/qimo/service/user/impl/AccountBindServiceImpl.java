package com.qimo.service.user.impl;

import com.qimo.common.constant.ChannelConstant;
import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.infra.bind.BindCodeService;
import com.qimo.mapper.user.UserMapper;
import com.qimo.pojo.entity.User;
import com.qimo.pojo.vo.BindCodeVO;
import com.qimo.service.user.AccountBindService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 账号互通业务实现。
 */
@Service
public class AccountBindServiceImpl implements AccountBindService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private BindCodeService bindCodeService;

    /**
     * 生成绑定码：仅 Web 端本人，且当前 Web 账号尚未绑定微信。
     */
    @Override
    public BindCodeVO createBindCode() {
        // 1. 仅 Web 端可调用
        if (!ChannelConstant.WEB.equals(UserContext.getChannel())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 当前用户根表行：必须有 web_id 才说明是 Web 账号
        User user = userMapper.selectById(UserContext.getUserId());
        if (user == null || user.getWebId() == null) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 3. 已绑定微信的 Web 账号不能再生成绑定码
        if (user.getWxId() != null) {
            throw new BaseException(CodeEnum.BIND_ALREADY_BOUND);
        }

        return bindCodeService.createCode(user.getId());
    }
}
