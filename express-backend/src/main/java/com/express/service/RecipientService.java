package com.express.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.express.dto.LoginResult;
import com.express.entity.Recipient;

/**
 * 取件人 Service 接口
 */
public interface RecipientService extends IService<Recipient> {
    /** 取件人登录 */
    LoginResult login(String username, String password);
    /** 创建取件人（管理员操作） */
    void createRecipient(Recipient recipient);
    /** 更新取件人 */
    void updateRecipient(Recipient recipient);
    /** 切换启用/禁用状态 */
    void toggleStatus(Long id);
    /** 取件人修改自己的密码 */
    void changePassword(Long id, String oldPassword, String newPassword);
}