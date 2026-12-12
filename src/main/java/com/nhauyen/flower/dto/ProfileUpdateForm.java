package com.nhauyen.flower.dto;

import jakarta.validation.constraints.NotBlank;

public class ProfileUpdateForm {

    @NotBlank(message = "Họ và tên không được để trống.")
    private String fullName;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
}
