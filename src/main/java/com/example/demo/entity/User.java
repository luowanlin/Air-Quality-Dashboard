package com.example.demo.entity;

/**
 * 用户实体，对应表 user
 * <p>
 * 注意：项目里已有一个 com.example.demo.demos.web.User（那是示例代码里的演示类），
 * 与本类同名但不同包，互不影响，别搞混即可。
 */
public class User {

    /** 主键，自增 */
    private Integer id;

    /** 用户名，唯一 */
    private String username;

    /** 密码：BCrypt 哈希（60 位，含随机盐）；兼容历史明文数据，登录成功时自动升级 */
    private String password;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
