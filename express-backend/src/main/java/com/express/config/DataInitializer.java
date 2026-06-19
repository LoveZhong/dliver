package com.express.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.express.entity.Employee;
import com.express.entity.ExpressCompany;
import com.express.service.EmployeeService;
import com.express.service.ExpressCompanyService;
import com.express.utils.BcryptUtil;

/**
 * 系统数据初始化器
 * 启动时自动检查并初始化必要数据（管理员账号、快递公司）
 */
@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private ExpressCompanyService expressCompanyService;

    @Value("${admin.default-password:123456}")
    private String adminDefaultPassword;

    // 8个常用快递公司
    private static final List<String[]> DEFAULT_COMPANIES = Arrays.asList(
            new String[]{"顺丰速运", "SF"},
            new String[]{"中通快递", "ZTO"},
            new String[]{"圆通速递", "YTO"},
            new String[]{"韵达快递", "YD"},
            new String[]{"申通快递", "STO"},
            new String[]{"极兔速递", "JITU"},
            new String[]{"京东物流", "JD"},
            new String[]{"邮政快递", "EMS"}
    );

    @Override
    public void run(String... args) {
        initAdmin();
        initExpressCompanies();
    }

    /**
     * 初始化管理员账号
     */
    private void initAdmin() {
        Employee admin = employeeService.getOne(
                new LambdaQueryWrapper<Employee>()
                        .eq(Employee::getUsername, "admin"));
        if (admin == null) {
            admin = new Employee();
            admin.setUsername("admin");
            admin.setPassword(BcryptUtil.encode(adminDefaultPassword));
            admin.setRealName("系统管理员");
            admin.setRole("ADMIN");
            admin.setStatus(1);
            employeeService.save(admin);
            System.out.println("[DataInitializer] 管理员账号已创建: admin/" + adminDefaultPassword);
        }
    }

    /**
     * 初始化快递公司数据
     * 删除所有重复数据，确保只有8个公司
     */
    private void initExpressCompanies() {
        // 1. 删除所有百世快递和德邦快递（如果存在）
        expressCompanyService.remove(
                new LambdaQueryWrapper<ExpressCompany>()
                        .eq(ExpressCompany::getName, "百世快递")
                        .or()
                        .eq(ExpressCompany::getName, "德邦快递"));
        expressCompanyService.remove(
                new LambdaQueryWrapper<ExpressCompany>()
                        .eq(ExpressCompany::getCode, "BEST")
                        .or()
                        .eq(ExpressCompany::getCode, "DB"));

        // 2. 删除所有重复数据（保留ID最小的）
        List<ExpressCompany> allCompanies = expressCompanyService.list();
        for (ExpressCompany company : allCompanies) {
            // 检查是否有同名但ID更大的重复记录
            List<ExpressCompany> duplicates = expressCompanyService.list(
                    new LambdaQueryWrapper<ExpressCompany>()
                            .eq(ExpressCompany::getName, company.getName())
                            .gt(ExpressCompany::getId, company.getId()));
            for (ExpressCompany dup : duplicates) {
                expressCompanyService.removeById(dup.getId());
                System.out.println("[DataInitializer] 删除重复快递公司: " + dup.getName() + " (ID=" + dup.getId() + ")");
            }
        }

        // 3. 确保8个默认公司存在
        for (String[] company : DEFAULT_COMPANIES) {
            ExpressCompany existing = expressCompanyService.getOne(
                    new LambdaQueryWrapper<ExpressCompany>()
                            .eq(ExpressCompany::getName, company[0]));
            if (existing == null) {
                ExpressCompany ec = new ExpressCompany();
                ec.setName(company[0]);
                ec.setCode(company[1]);
                ec.setStatus(1);
                expressCompanyService.save(ec);
                System.out.println("[DataInitializer] 创建快递公司: " + company[0]);
            }
        }

        System.out.println("[DataInitializer] 快递公司数据初始化完成，共" + expressCompanyService.count() + "条");
    }
}