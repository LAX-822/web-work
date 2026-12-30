package com.bmu.blog.entity;

/**
 * 系统用户角色枚举
 */
public enum Role {
    USER("普通用户"),
    ADMIN("系统管理员");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
