package com.bmu.blog.annotation;

import java.lang.annotation.*;

/**
 * 自定义业务操作审计注解
 * 标注于控制器或服务方法上，由 OperationLogAspect 环绕切面自动采集操作人、IP、耗时与执行结果
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface LogOperation {

    /**
     * 所属业务模块名称（如：文章管理、评论互动、用户管理、数据报表）
     */
    String module();

    /**
     * 具体操作动作描述（如：保存或发布文章、导出全站文章CSV报表）
     */
    String action();
}
