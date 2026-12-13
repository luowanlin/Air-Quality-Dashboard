package com.example.demo.mapper;

import com.example.demo.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 用户数据访问接口
 * <p>
 * 表名 user 在 MySQL 中不是保留字，但建议始终用反引号包裹，避免与函数 USER() 混淆。
 */
@Mapper
public interface UserMapper {

    /**
     * 按用户名查询
     *
     * @param username 用户名
     * @return 匹配的用户，不存在返回 null
     */
    @Select("SELECT * FROM `user` WHERE username = #{username}")
    User selectByUsername(@Param("username") String username);

    /**
     * 新增用户
     *
     * @param user 用户对象，插入成功后 id 会被回填
     * @return 影响行数
     */
    @Insert("INSERT INTO `user` (username, password) VALUES (#{username}, #{password})")
    int insert(User user);

    /**
     * 更新密码（用于把历史明文密码升级为 BCrypt 哈希）
     *
     * @param id       用户主键
     * @param password 已加密的新密码
     * @return 影响行数
     */
    @Update("UPDATE `user` SET password = #{password} WHERE id = #{id}")
    int updatePassword(@Param("id") Integer id, @Param("password") String password);
}
