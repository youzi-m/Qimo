package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 提交绑定码的返回结果。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BindVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 新签发的 MINI token */
    private String token;

    /** 绑定后的用户根 id（Web 主账号的 user.id） */
    private Long userId;

    /** 是否合并到了数据：mergedLibraryCount > 0 */
    private Boolean merged;

    /** 迁移的题库数 */
    private Integer mergedLibraryCount;

    /** 绑定到的 Web 账号名（webuser.username），小程序直接显示「已绑定：xxx」 */
    private String boundUsername;
}
