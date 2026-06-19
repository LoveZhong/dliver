package com.express.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.express.dto.LoginResult;
import com.express.entity.Employee;
import com.express.mapper.EmployeeMapper;
import com.express.service.EmployeeService;
import com.express.service.OperationLogService;
import com.express.utils.BcryptUtil;
import com.express.utils.JwtUtil;

@Service
public class EmployeeServiceImpl extends ServiceImpl<EmployeeMapper, Employee> implements EmployeeService {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private OperationLogService operationLogService;

    @Override
    public LoginResult login(String username, String password) {
        Employee employee = getOne(new LambdaQueryWrapper<Employee>()
                .eq(Employee::getUsername, username));
        if (employee == null) {
            throw new RuntimeException("账号不存在");
        }
        if (employee.getStatus() == 0) {
            throw new RuntimeException("账号已被禁用");
        }
        if (!BcryptUtil.matches(password, employee.getPassword())) {
            throw new RuntimeException("密码错误");
        }
        String token = jwtUtil.generateToken(employee.getId(), employee.getUsername(), employee.getRole());
        operationLogService.log(employee.getId(), employee.getRealName(), "登录", "员工登录系统", null);
        return new LoginResult(token, employee.getId(), employee.getUsername(),
                employee.getRealName(), employee.getRole());
    }

    @Override
    public void createEmployee(Employee employee) {
        Employee exist = getOne(new LambdaQueryWrapper<Employee>()
                .eq(Employee::getUsername, employee.getUsername()));
        if (exist != null) {
            throw new RuntimeException("账号已存在");
        }
        employee.setPassword(BcryptUtil.encode(employee.getPassword()));
        save(employee);
    }

    @Override
    public void updateEmployee(Employee employee) {
        if (employee.getPassword() != null && !employee.getPassword().isEmpty()) {
            employee.setPassword(BcryptUtil.encode(employee.getPassword()));
        } else {
            employee.setPassword(null);
        }
        updateById(employee);
    }

    @Override
    public void toggleStatus(Long id) {
        Employee employee = getById(id);
        if (employee == null) {
            throw new RuntimeException("员工不存在");
        }
        employee.setStatus(employee.getStatus() == 1 ? 0 : 1);
        updateById(employee);
    }
}