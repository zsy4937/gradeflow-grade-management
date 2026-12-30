package com.zhiji.gradeflow.mapper;

import com.zhiji.gradeflow.entity.User;
import org.apache.ibatis.annotations.Param;

public interface UserMapper {
    User findById(@Param("id") Long id);

    User findByUsername(@Param("username") String username);

    int insert(User user);

    int updatePassword(@Param("id") Long id, @Param("passwordHash") String passwordHash,
                       @Param("mustChangePassword") Boolean mustChangePassword);

    int updateLastLogin(@Param("id") Long id);

    int updateEnabled(@Param("id") Long id, @Param("enabled") Boolean enabled);

    int updateRealName(@Param("id") Long id, @Param("realName") String realName);
}
