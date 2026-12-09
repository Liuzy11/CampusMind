package com.campusmind.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

/**
 * 认证与权限拦截器:
 * 1. 校验 Authorization: Bearer token (HMAC 签名 + 7 天有效期);
 * 2. 解析出 userId/role 放入 UserContext;
 * 3. 按 @RequireRole 校验角色, 权限不足返回 code=403。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final TokenUtil tokenUtil;

    public AuthInterceptor(TokenUtil tokenUtil) {
        this.tokenUtil = tokenUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        String uri = request.getRequestURI();
        if ("/api/auth/login".equals(uri) || "/api/auth/register".equals(uri)) {
            return true;
        }
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new BizException(401, "未登录，请先登录");
        }
        LoginUser user = tokenUtil.verify(auth.substring(7).trim());

        RequireRole rr = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (rr == null) {
            rr = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (rr != null && Arrays.stream(rr.value()).noneMatch(r -> r.equals(user.role()))) {
            throw new BizException(403, "无权限执行此操作");
        }
        UserContext.set(user);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}
