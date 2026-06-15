package com.xiuxian.game.pet.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("pet_template")
public class PetTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String element;
    private String rarity;
    private String statPercentJson;
    private String skillPoolJson;
    private String captureSourceJson;
    private String description;
    private String realmRequired;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
