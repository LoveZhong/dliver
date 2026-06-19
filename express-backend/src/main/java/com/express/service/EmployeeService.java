package com.express.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.express.dto.LoginResult;
import com.express.entity.Employee;

public interface EmployeeService extends IService<Employee> {
    LoginResult login(String username, String password);
    void createEmployee(Employee employee);
    void updateEmployee(Employee employee);
    void toggleStatus(Long id);
}