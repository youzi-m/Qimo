package com.qimo.service.user.impl;

import com.qimo.common.constant.ChannelConstant;
import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.infra.auth.UserTokenService;
import com.qimo.infra.bind.BindCodeService;
import com.qimo.mapper.user.AccountBindMapper;
import com.qimo.mapper.user.UserMapper;
import com.qimo.pojo.dto.BindDTO;
import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.UserMergeLog;
import com.qimo.pojo.entity.WebUser;
import com.qimo.pojo.vo.BindCodeVO;
import com.qimo.pojo.vo.BindStatusVO;
import com.qimo.pojo.vo.BindVO;
import com.qimo.service.user.AccountBindService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 账号互通业务实现。
 */
@Service
public class AccountBindServiceImpl implements AccountBindService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AccountBindMapper accountBindMapper;

    @Autowired
    private BindCodeService bindCodeService;

    @Autowired
    private UserTokenService userTokenService;

    @Autowired
    private PlatformTransactionManager transactionManager;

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

    /**
     * 提交绑定码：小程序当前账号绑定到 Web 账号，并合并数据。
     * 本方法本身不加 @Transactional；只把数据库合并包在 TransactionTemplate 里，
     * Redis 的取码（前）和注销旧会话、签发新 token（后）都在事务外。
     */
    @Override
    public BindVO bind(BindDTO dto) {
        // 1. 仅小程序端可以提交绑定码
        if (!ChannelConstant.MINI.equals(UserContext.getChannel())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 原子取走绑定码：不存在、过期、已使用都抛 A0115（在事务之前消费，不回退）
        Long webUserId = bindCodeService.consume(dto.getBindCode());
        Long wxUserId = UserContext.getUserId();

        // 3. 数据库合并；execute 返回时事务已提交
        MergeOutcome outcome = new TransactionTemplate(transactionManager)
                .execute(status -> merge(webUserId, wxUserId));
        if (outcome == null) {
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }

        // 4. 提交成功后，注销旧小程序根的全部会话，再给 Web 根签发新的 MINI token
        userTokenService.revokeAllSessions(wxUserId);
        String token = userTokenService.createToken(webUserId, ChannelConstant.MINI);

        return BindVO.builder()
                .token(token)
                .userId(webUserId)
                .merged(outcome.libraryCount() > 0)
                .mergedLibraryCount(outcome.libraryCount())
                .boundUsername(outcome.boundUsername())
                .build();
    }

    /**
     * 查询绑定状态：只读，按主键查一行根表；不接 IP 限流（Web 弹窗每 3 秒轮询一次）。
     * bound 两端口径相同（web_id、wx_id 均非空）；boundUsername 只在小程序端已绑定时返回。
     */
    @Override
    public BindStatusVO bindStatus() {
        User user = userMapper.selectById(UserContext.getUserId());
        if (user == null) {
            // 根行不存在：多见于合并后仍拿着旧小程序 token（正常情况下旧会话已注销）
            throw new BaseException(CodeEnum.FORBIDDEN);
        }
        boolean bound = user.getWebId() != null && user.getWxId() != null;
        String boundUsername = null;
        if (bound && ChannelConstant.MINI.equals(UserContext.getChannel())) {
            boundUsername = webUsername(user.getWebId());
        }
        return BindStatusVO.builder().bound(bound).boundUsername(boundUsername).build();
    }

    /** 按 webuser.id 取账号名；查不到返回 null（不因展示字段让主流程失败）。 */
    private String webUsername(Long webId) {
        WebUser webUser = userMapper.selectWebUserById(webId);
        return webUser == null ? null : webUser.getUsername();
    }

    /**
     * 在一个事务里完成合并：锁两个根 → 校验 → 统计 → 迁六表 → 只留一局进行中 → 残留校验 → 删根 → 写 wx_id → 日志。
     * 任何一步抛异常，TransactionTemplate 都会回滚整个事务。
     */
    private MergeOutcome merge(Long webUserId, Long wxUserId) {
        if (webUserId.equals(wxUserId)) {
            throw new BaseException(CodeEnum.WECHAT_ALREADY_BOUND);
        }

        // 1. 按 id 升序锁两行，避免死锁；状态必须在拿到锁之后判断
        List<User> roots = accountBindMapper.lockUsers(List.of(webUserId, wxUserId));
        User webRoot = null;
        User wxRoot = null;
        for (User u : roots) {
            if (u.getId().equals(webUserId)) {
                webRoot = u;
            }
            if (u.getId().equals(wxUserId)) {
                wxRoot = u;
            }
        }

        // 2. 两个根的状态校验
        if (webRoot == null || webRoot.getWebId() == null) {
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }
        if (webRoot.getWxId() != null) {
            throw new BaseException(CodeEnum.BIND_TARGET_ALREADY_BOUND);
        }
        if (wxRoot == null || wxRoot.getWxId() == null) {
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }
        if (wxRoot.getWebId() != null) {
            throw new BaseException(CodeEnum.WECHAT_ALREADY_BOUND);
        }

        // 3. 迁移前统计（迁移后 library.user_id 已变，就查不到了）
        int libraryCount = accountBindMapper.countLibraries(wxUserId);
        int questionCount = accountBindMapper.countQuestions(wxUserId);

        // 4. 六张表改归属。import_task 必须在 library 之前：
        //    Worker 的入库事务会锁住 import_task 行；若先迁 library，会拿到 library 的间隙锁，
        //    与 Worker 的 INSERT 互等（死锁）。先迁 import_task 时，合并会先停在 Worker 的行锁上等它提交。
        accountBindMapper.moveImportTasks(wxUserId, webUserId);
        accountBindMapper.moveLibraries(wxUserId, webUserId);
        accountBindMapper.moveQuizSessions(wxUserId, webUserId);
        accountBindMapper.moveAnswerRecords(wxUserId, webUserId);
        accountBindMapper.moveWrongQuestions(wxUserId, webUserId);
        accountBindMapper.moveAnswerLogs(wxUserId, webUserId);

        //    两端可能各有一局进行中，合并后只保留最新的一局（BR-SESSION-01），其余置为已结束；答题记录与错题不动
        Long keepSessionId = accountBindMapper.lockLatestOngoingSessionId(webUserId);
        if (keepSessionId != null) {
            accountBindMapper.finishOtherOngoingSessions(webUserId, keepSessionId, LocalDateTime.now());
        }

        // 5. 残留校验：漏迁任何一张表就整体回滚
        if (accountBindMapper.countResidual(wxUserId) > 0) {
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }

        // 6. 必须先删 wxRoot 再写 webRoot.wx_id：
        //    否则同一个 wx_id 同时出现在两行，撞 user.uk_wx_id 唯一索引
        if (accountBindMapper.deleteUser(wxUserId) != 1) {
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }
        LocalDateTime now = LocalDateTime.now();
        if (accountBindMapper.updateRootWxId(webUserId, wxRoot.getWxId(), now) != 1) {
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }

        // 7. 合并留痕
        accountBindMapper.insertMergeLog(UserMergeLog.builder()
                .fromUserId(wxUserId)
                .toUserId(webUserId)
                .libraryCount(libraryCount)
                .questionCount(questionCount)
                .createTime(now)
                .build());

        // 8. 顺带取 Web 账号名，返回给小程序展示「已绑定：xxx」（事务内读，避免再开一次连接）
        return new MergeOutcome(libraryCount, questionCount, webUsername(webRoot.getWebId()));
    }

    /** 合并事务的返回值。 */
    private record MergeOutcome(int libraryCount, int questionCount, String boundUsername) {
    }
}
