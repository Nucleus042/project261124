package com.example.booktalk.modules.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UserRoleDTO {

    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "^(user|admin|user,admin|admin,user)$", message = "角色取值不合法")
    private String role;
}