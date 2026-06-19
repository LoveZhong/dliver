package com.express.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.express.dto.LoginResult;
import com.express.entity.Recipient;
import com.express.mapper.RecipientMapper;
import com.express.service.RecipientService;
import com.express.utils.BcryptUtil;
import com.express.utils.JwtUtil;

/**
 * 取件人 Service 实现
 */
@Service
public class RecipientServiceImpl extends ServiceImpl<RecipientMapper, Recipient> implements RecipientService {

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public LoginResult login(String username, String password) {
        Recipient recipient = getOne(new LambdaQueryWrapper<Recipient>()
                .eq(Recipient::getUsername, username));
        if (recipient == null) {
            throw new RuntimeException("账号不存在");
        }
        if (recipient.getStatus() == 0) {
            throw new RuntimeException("账号已被禁用");
        }
        if (!BcryptUtil.matches(password, recipient.getPassword())) {
            throw new RuntimeException("密码错误");
        }
        String token = jwtUtil.generateToken(recipient.getId(), recipient.getUsername(), "PICKUP_USER");
        return new LoginResult(token, recipient.getId(), recipient.getUsername(),
                recipient.getRealName(), "PICKUP_USER");
    }

    @Override
    public void createRecipient(Recipient recipient) {
        Recipient exist = getOne(new LambdaQueryWrapper<Recipient>()
                .eq(Recipient::getUsername, recipient.getUsername()));
        if (exist != null) {
            throw new RuntimeException("账号已存在");
        }
        exist = getOne(new LambdaQueryWrapper<Recipient>()
                .eq(Recipient::getPhone, recipient.getPhone()));
        if (exist != null) {
            throw new RuntimeException("手机号已被注册");
        }
        recipient.setPassword(BcryptUtil.encode(recipient.getPassword()));
        save(recipient);
    }

    @Override
    public void updateRecipient(Recipient recipient) {
        if (recipient.getPassword() != null && !recipient.getPassword().isEmpty()) {
            recipient.setPassword(BcryptUtil.encode(recipient.getPassword()));
        } else {
            recipient.setPassword(null);
        }
        updateById(recipient);
    }

    @Override
    public void toggleStatus(Long id) {
        Recipient recipient = getById(id);
        if (recipient == null) {
            throw new RuntimeException("取件人不存在");
        }
        recipient.setStatus(recipient.getStatus() == 1 ? 0 : 1);
        updateById(recipient);
    }

    @Override
    public void changePassword(Long id, String oldPassword, String newPassword) {
        Recipient recipient = getById(id);
        if (recipient == null) {
            throw new RuntimeException("用户不存在");
        }
        if (!BcryptUtil.matches(oldPassword, recipient.getPassword())) {
            throw new RuntimeException("原密码错误");
        }
        recipient.setPassword(BcryptUtil.encode(newPassword));
        updateById(recipient);
    }
}