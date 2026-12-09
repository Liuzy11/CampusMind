package com.campusmind.common;

/**
 * 登录态用户信息(从 token 解析)。
 */
public record LoginUser(int id, String role) {
}
