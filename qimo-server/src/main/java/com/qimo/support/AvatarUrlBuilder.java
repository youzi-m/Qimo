package com.qimo.support;

import com.qimo.common.properties.StorageProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 头像地址转换。
 */
@Component
public class AvatarUrlBuilder {

    @Autowired
    private StorageProperties storageProperties;

    /**
     * 把库里存的头像转成完整地址。
     * 存的是完整地址就原样返回，是两位编号就拼预设路径，其余按相对路径拼域名。
     *
     * @param avatar 库里的头像值
     * @return 完整地址，入参为空时返回 null
     */
    public String toUrl(String avatar) {
        if (avatar == null || avatar.isBlank()) {
            return null;
        }

        // 已经是完整地址，小程序上传后存的就是这种
        if (avatar.startsWith("http://") || avatar.startsWith("https://")) {
            return avatar;
        }

        String base = storageProperties.getPublicBaseUrl();
        if (base == null || base.isBlank()) {
            return avatar;
        }
        String baseUrl = base.endsWith("/") ? base : base + "/";

        // 两位数字是预设编号
        if (avatar.matches("\\d{2}")) {
            return baseUrl + storageProperties.getPresetAvatarPrefix() + avatar + ".png";
        }

        // 其他相对路径直接拼域名
        return baseUrl + (avatar.startsWith("/") ? avatar.substring(1) : avatar);
    }
}
