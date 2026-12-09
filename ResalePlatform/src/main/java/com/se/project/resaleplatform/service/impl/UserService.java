package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.form.LoginForm;
import com.se.project.resaleplatform.dto.form.ProfileForm;
import com.se.project.resaleplatform.dto.form.RegisterForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Appeal;
import com.se.project.resaleplatform.entity.InviteCode;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.mapper.AppealMapper;
import com.se.project.resaleplatform.mapper.InviteCodeMapper;
import com.se.project.resaleplatform.mapper.UserMapper;
import com.se.project.resaleplatform.service.IUserService;
import com.se.project.resaleplatform.utils.PasswordUtils;
import com.se.project.resaleplatform.utils.RedisConstants;
import com.se.project.resaleplatform.utils.RegexUtils;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 账号与权限实现。
 */
@Service
public class UserService extends ServiceImpl<UserMapper, User> implements IUserService {

    private final StringRedisTemplate redis;
    private final InviteCodeMapper inviteCodeMapper;
    private final AppealMapper appealMapper;

    public UserService(StringRedisTemplate redis,
                       InviteCodeMapper inviteCodeMapper,
                       AppealMapper appealMapper) {
        this.redis = redis;
        this.inviteCodeMapper = inviteCodeMapper;
        this.appealMapper = appealMapper;
    }

    // ==================== 登录注册 ====================

    @Override
    public Result sendCode(String phone) {
        if (!StringUtils.hasText(phone) || !phone.matches(RegexUtils.PHONE_REGEX)) {
            return Result.fail("手机号格式不正确");
        }
        String limitKey = RedisConstants.CODE_LIMIT_KEY + phone;
        Boolean first = redis.opsForValue().setIfAbsent(limitKey, "1",
                Duration.ofSeconds(RedisConstants.CODE_LIMIT_SECONDS));
        if (!Boolean.TRUE.equals(first)) {
            return Result.fail("验证码发送过于频繁，请稍后再试");
        }

        String code = String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
        redis.opsForValue().set(RedisConstants.CODE_KEY + phone, code,
                Duration.ofMinutes(RedisConstants.CODE_TTL_MINUTES));

        // 演示环境：验证码直接返回给前端展示（REQ-003）
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("code", code);
        data.put("expireSeconds", RedisConstants.CODE_TTL_MINUTES * 60);
        return Result.success(data);
    }

    @Override
    public Result register(RegisterForm form) {
        if (form == null || !StringUtils.hasText(form.getPhone())
                || !form.getPhone().matches(RegexUtils.PHONE_REGEX)) {
            return Result.fail("手机号格式不正确");
        }
        if (!StringUtils.hasText(form.getPassword()) || form.getPassword().length() < 6) {
            return Result.fail("密码不能少于 6 位");
        }
        if (!verifyCode(form.getPhone(), form.getCode())) {
            return Result.fail("验证码错误或已过期");
        }
        if (lambdaQuery().eq(User::getPhone, form.getPhone()).count() > 0) {
            return Result.fail("该手机号已注册");
        }

        String role = "USER";
        InviteCode invite = null;
        if (StringUtils.hasText(form.getInviteCode())) {
            invite = inviteCodeMapper.selectOne(new LambdaQueryWrapper<InviteCode>()
                    .eq(InviteCode::getCode, form.getInviteCode()));
            if (invite == null || Boolean.TRUE.equals(invite.getUsed())
                    || invite.getExpireTime().isBefore(LocalDateTime.now())) {
                return Result.fail("邀请码无效或已使用");
            }
            role = invite.getRole();
        }

        User user = new User();
        user.setPhone(form.getPhone());
        user.setPasswordHash(PasswordUtils.encrypt(form.getPassword()));
        user.setNickname("用户" + form.getPhone().substring(7));
        user.setRole(role);
        user.setAccountStatus("NORMAL");
        save(user);

        if (invite != null) {
            invite.setUsed(true);
            invite.setUsedBy(user.getId());
            inviteCodeMapper.updateById(invite);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", user.getId());
        data.put("role", role);
        return Result.success(data);
    }

    @Override
    public Result login(LoginForm form) {
        if (form == null || !StringUtils.hasText(form.getPhone())) {
            return Result.fail("手机号不能为空");
        }
        User user = lambdaQuery().eq(User::getPhone, form.getPhone()).one();
        if (user == null) {
            return Result.fail("手机号未注册");
        }
        if ("BANNED".equals(user.getAccountStatus())) {
            return Result.fail("账号已被封禁，如有疑问请提交申诉");
        }

        if (StringUtils.hasText(form.getPassword())) {
            if (!PasswordUtils.matches(form.getPassword(), user.getPasswordHash())) {
                return Result.fail("密码错误");
            }
        } else {
            if (!verifyCode(form.getPhone(), form.getCode())) {
                return Result.fail("验证码错误或已过期");
            }
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        redis.opsForValue().set(RedisConstants.TOKEN_KEY + token,
                user.getId() + ":" + user.getRole(),
                Duration.ofMinutes(RedisConstants.TOKEN_TTL_MINUTES));
        user.setLastLoginAt(LocalDateTime.now());
        updateById(user);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("role", user.getRole());
        data.put("nickname", user.getNickname());
        data.put("redirect", redirectOf(user.getRole()));
        return Result.success(data);
    }

    @Override
    public Result logout() {
        String token = UserHolder.getToken();
        if (StringUtils.hasText(token)) {
            redis.delete(RedisConstants.TOKEN_KEY + token);
        }
        return Result.success();
    }

    @Override
    public Result getProfile() {
        User user = getById(UserHolder.requireUserId());
        if (user == null) {
            return Result.fail("用户不存在");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", user.getId());
        data.put("phone", user.getPhone());
        data.put("nickname", user.getNickname());
        data.put("avatarUrl", user.getAvatarUrl());
        data.put("role", user.getRole());
        data.put("accountStatus", user.getAccountStatus());
        return Result.success(data);
    }

    @Override
    public Result updateProfile(ProfileForm form) {
        Long userId = UserHolder.getUserId();
        User user = getById(userId);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        user.setNickname(form.getNickname());
        user.setAvatarUrl(form.getAvatarUrl());
        updateById(user);
        return Result.success();
    }

    // ==================== 管理员：用户 ====================

    @Override
    public Result listUsers(String keyword, String role) {
        List<User> users = lambdaQuery()
                .and(StringUtils.hasText(keyword), w -> w.like(User::getPhone, keyword)
                        .or().like(User::getNickname, keyword))
                .eq(StringUtils.hasText(role), User::getRole, role)
                .orderByDesc(User::getCreateTime)
                .list();
        List<Map<String, Object>> list = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", u.getId());
            m.put("phone", u.getPhone());
            m.put("nickname", u.getNickname());
            m.put("role", u.getRole());
            m.put("accountStatus", u.getAccountStatus());
            list.add(m);
        }
        return Result.success(list);
    }

    @Override
    public Result banUser(Long id, String reason) {
        User user = getById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        if (!StringUtils.hasText(reason)) {
            return Result.fail("封禁必须填写原因");
        }
        user.setAccountStatus("BANNED");
        user.setBanReason(reason);
        user.setBannedAt(LocalDateTime.now());
        updateById(user);
        return Result.success();
    }

    @Override
    public Result unbanUser(Long id) {
        User user = getById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        user.setAccountStatus("NORMAL");
        user.setBanReason(null);
        user.setBannedAt(null);
        updateById(user);
        return Result.success();
    }

    // ==================== 申诉 ====================

    @Override
    public Result submitAppeal(String reason) {
        Long userId = UserHolder.requireUserId();
        if (!StringUtils.hasText(reason) || reason.length() < 10) {
            return Result.fail("申诉理由不能少于 10 个字");
        }
        long pending = appealMapper.selectCount(new LambdaQueryWrapper<Appeal>()
                .eq(Appeal::getUserId, userId)
                .eq(Appeal::getStatus, "PENDING"));
        if (pending > 0) {
            return Result.fail("已有申诉正在处理中，请勿重复提交");
        }

        Appeal appeal = new Appeal();
        appeal.setUserId(userId);
        appeal.setReason(reason);
        appeal.setStatus("PENDING");
        appealMapper.insert(appeal);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("appealId", appeal.getId());
        return Result.success(data);
    }

    @Override
    public Result listAppeals(String status) {
        List<Appeal> appeals = appealMapper.selectList(new LambdaQueryWrapper<Appeal>()
                .eq(StringUtils.hasText(status), Appeal::getStatus, status)
                .orderByAsc(Appeal::getCreateTime));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Appeal a : appeals) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("appealId", a.getId());
            m.put("userId", a.getUserId());
            m.put("reason", a.getReason());
            m.put("status", a.getStatus());
            m.put("createTime", a.getCreateTime());
            list.add(m);
        }
        return Result.success(list);
    }

    @Override
    public Result auditAppeal(Long id, Boolean agree, String remark) {
        Appeal appeal = appealMapper.selectById(id);
        if (appeal == null) {
            return Result.fail("申诉不存在");
        }
        if (!"PENDING".equals(appeal.getStatus())) {
            return Result.fail("该申诉已处理");
        }
        boolean pass = Boolean.TRUE.equals(agree);
        appeal.setStatus(pass ? "AGREED" : "REJECTED");
        appeal.setAuditResult(remark);
        appeal.setAuditorId(UserHolder.requireUserId());
        appeal.setAuditTime(LocalDateTime.now());
        appealMapper.updateById(appeal);

        if (pass) {
            User user = getById(appeal.getUserId());
            if (user != null) {
                user.setAccountStatus("NORMAL");
                user.setBanReason(null);
                user.setBannedAt(null);
                updateById(user);
            }
        }
        return Result.success();
    }

    // ==================== 邀请码 ====================

    @Override
    public Result createInvite(String role, Integer expireHours) {
        if (!"CUSTOMER_SERVICE".equals(role) && !"ADMIN".equals(role)) {
            return Result.fail("只能生成客服或管理员角色的邀请码");
        }
        if ("ADMIN".equals(role) && !"ADMIN".equals(UserHolder.requireRole())) {
            return Result.fail("无权生成该角色的邀请码");
        }
        int hours = expireHours == null ? 24 : Math.max(1, Math.min(expireHours, 168));

        InviteCode invite = new InviteCode();
        invite.setCode(randomCode(8));
        invite.setRole(role);
        invite.setCreatedBy(UserHolder.getUserId());
        invite.setUsed(false);
        invite.setExpireTime(LocalDateTime.now().plusHours(hours));
        inviteCodeMapper.insert(invite);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("inviteCode", invite.getCode());
        data.put("expireTime", invite.getExpireTime());
        return Result.success(data);
    }

    @Override
    public Result listInvites() {
        List<InviteCode> invites = inviteCodeMapper.selectList(
                new LambdaQueryWrapper<InviteCode>().orderByDesc(InviteCode::getCreateTime));
        List<Map<String, Object>> list = new ArrayList<>();
        for (InviteCode i : invites) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", i.getCode());
            m.put("role", i.getRole());
            m.put("used", i.getUsed());
            m.put("expireTime", i.getExpireTime());
            list.add(m);
        }
        return Result.success(list);
    }

    @Override
    public Result getSellerProfile(Long id) {
        User seller = getById(id);
        return Result.success(seller);
    }

    // ==================== 私有方法 ====================

    /**
     * 校验短信验证码；校验通过后删除 Redis 中的验证码，防止重复使用。
     *
     * @param phone 手机号
     * @param input 用户输入的验证码
     * @return 验证码正确且未过期返回 true
     */
    private boolean verifyCode(String phone, String input) {
        if (!StringUtils.hasText(input)) {
            return false;
        }
        String key = RedisConstants.CODE_KEY + phone;
        String expected = redis.opsForValue().get(key);
        if (expected == null || !expected.equals(input)) {
            return false;
        }
        redis.delete(key);
        return true;
    }

    /**
     * 按角色返回登录后的默认跳转页。
     *
     * @param role 用户角色
     * @return 管理员 /admin.html、客服 /desk.html、其余 /home.html
     */
    private String redirectOf(String role) {
        if ("ADMIN".equals(role)) {
            return "/admin.html";
        }
        if ("CUSTOMER_SERVICE".equals(role)) {
            return "/desk.html";
        }
        return "/home.html";
    }

    /**
     * 生成指定长度的随机邀请码（去掉易混淆字符）。
     *
     * @param len 邀请码长度
     * @return 随机邀请码
     */
    private String randomCode(int len) {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(ThreadLocalRandom.current().nextInt(chars.length())));
        }
        return sb.toString();
    }
}
