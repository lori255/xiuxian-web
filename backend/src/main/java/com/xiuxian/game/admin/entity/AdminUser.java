package com.xiuxian.game.admin.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("admin_user")
public class AdminUser {
    @TableId
    private Long id;
    private String username;
    private String passwordHash;
    private String role;
    private String nickname;
    private Integer enabled;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
