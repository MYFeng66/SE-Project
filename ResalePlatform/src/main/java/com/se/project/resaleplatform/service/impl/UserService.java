package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.form.LoginForm;
import com.se.project.resaleplatform.dto.form.ProfileForm;
import com.se.project.resaleplatform.dto.form.RegisterForm;
import com.se.project.resaleplatform.entity.Appeal;
import com.se.project.resaleplatform.entity.InviteCode;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.AppealMapper;
import com.se.project.resaleplatform.mapper.InviteCodeMapper;
import com.se.project.resaleplatform.mapper.UserMapper;
import com.se.project.resaleplatform.service.IUserService;
import com.se.project.resaleplatform.utils.AppealStatus;
import com.se.project.resaleplatform.utils.PasswordUtils;
import com.se.project.resaleplatform.utils.RedisConstants;
import com.se.project.resaleplatform.utils.RegexUtils;
import com.se.project.resaleplatform.utils.Role;
import com.se.project.resaleplatform.utils.UserHolder;
import com.se.project.resaleplatform.utils.UserStatus;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int MIN_APPEAL_REASON_LENGTH = 10;
    private static final int DEFAULT_INVITE_EXPIRE_HOURS = 24;
    private static final int MAX_INVITE_EXPIRE_HOURS = 168;
    private static final int INVITE_CODE_LENGTH = 8;
    private static final String INVITE_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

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
    public Map<String, Object> sendCode(String phone) {
        if (!StringUtils.hasText(phone) || !phone.matches(RegexUtils.PHONE_REGEX)) {
            throw new BusinessException("手机号格式不正确");
        }
        String limitKey = RedisConstants.CODE_LIMIT_KEY + phone;
        Boolean first = redis.opsForValue().setIfAbsent(limitKey, "1",
                Duration.ofSeconds(RedisConstants.CODE_LIMIT_SECONDS));
        if (!Boolean.TRUE.equals(first)) {
            throw new BusinessException("验证码发送过于频繁，请稍后再试");
        }

        String code = String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
        redis.opsForValue().set(RedisConstants.CODE_KEY + phone, code,
                Duration.ofMinutes(RedisConstants.CODE_TTL_MINUTES));

        // 演示环境：验证码直接返回给前端展示（REQ-003）
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("code", code);
        data.put("expireSeconds", RedisConstants.CODE_TTL_MINUTES * 60);
        return data;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> register(RegisterForm form) {
        if (form == null || !StringUtils.hasText(form.getPhone())
                || !form.getPhone().matches(RegexUtils.PHONE_REGEX)) {
            throw new BusinessException("手机号格式不正确");
        }
        if (!StringUtils.hasText(form.getPassword()) || form.getPassword().length() < MIN_PASSWORD_LENGTH) {
            throw new BusinessException("密码不能少于 6 位");
        }
        if (!verifyCode(form.getPhone(), form.getCode())) {
            throw new BusinessException("验证码错误或已过期");
        }
        if (lambdaQuery().eq(User::getPhone, form.getPhone()).count() > 0) {
            throw new BusinessException("该手机号已注册");
        }

        String role = Role.USER;
        InviteCode invite = null;
        if (StringUtils.hasText(form.getInviteCode())) {
            invite = inviteCodeMapper.selectOne(new LambdaQueryWrapper<InviteCode>()
                    .eq(InviteCode::getCode, form.getInviteCode()));
            if (invite == null || Boolean.TRUE.equals(invite.getUsed())
                    || invite.getExpireTime().isBefore(LocalDateTime.now())) {
                throw new BusinessException("邀请码无效或已使用");
            }
            role = invite.getRole();
        }

        User user = buildUser(form, role);
        save(user);

        if (invite != null) {
            invite.setUsed(true);
            invite.setUsedBy(user.getId());
            inviteCodeMapper.updateById(invite);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", user.getId());
        data.put("role", role);
        return data;
    }

    @Override
    public Map<String, Object> login(LoginForm form) {
        if (form == null || !StringUtils.hasText(form.getPhone())) {
            throw new BusinessException("手机号不能为空");
        }
        User user = byPhone(form.getPhone());
        if (user == null) {
            throw new BusinessException("手机号未注册");
        }
        if (UserStatus.BANNED.equals(user.getAccountStatus())) {
            throw new BusinessException("账号已被封禁，如有疑问请提交申诉");
        }

        if (StringUtils.hasText(form.getPassword())) {
            if (!PasswordUtils.matches(form.getPassword(), user.getPasswordHash())) {
                throw new BusinessException("密码错误");
            }
        } else {
            if (!verifyCode(form.getPhone(), form.getCode())) {
                throw new BusinessException("验证码错误或已过期");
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
        return data;
    }

    @Override
    public void logout() {
        String token = UserHolder.getToken();
        if (StringUtils.hasText(token)) {
            redis.delete(RedisConstants.TOKEN_KEY + token);
        }
    }

    @Override
    public Map<String, Object> getProfile() {
        User user = requireUser(UserHolder.requireUserId());
        return buildProfileView(user);
    }

    @Override
    public void updateProfile(ProfileForm form) {
        User user = requireUser(UserHolder.requireUserId());
        user.setNickname(form.getNickname());
        user.setAvatarUrl(form.getAvatarUrl());
        updateById(user);
    }

    // ==================== 管理员：用户 ====================

    @Override
    public List<Map<String, Object>> listUsers(String keyword, String role) {
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<>();
        qw.and(StringUtils.hasText(keyword), w -> w.like(User::getPhone, keyword)
                        .or().like(User::getNickname, keyword))
                .eq(StringUtils.hasText(role), User::getRole, role)
                .orderByDesc(User::getCreateTime);

        List<Map<String, Object>> list = new ArrayList<>();
        for (User user : list(qw)) {
            list.add(buildUserView(user));
        }
        return list;
    }

    @Override
    public void banUser(Long id, String reason) {
        User user = requireUser(id);
        if (!StringUtils.hasText(reason)) {
            throw new BusinessException("封禁必须填写原因");
        }
        user.setAccountStatus(UserStatus.BANNED);
        user.setBanReason(reason);
        user.setBannedAt(LocalDateTime.now());
        updateById(user);
    }

    @Override
    public void unbanUser(Long id) {
        User user = requireUser(id);
        user.setAccountStatus(UserStatus.NORMAL);
        user.setBanReason(null);
        user.setBannedAt(null);
        updateById(user);
    }

    // ==================== 申诉 ====================

    @Override
    public Map<String, Object> submitAppeal(String reason) {
        Long userId = UserHolder.requireUserId();
        if (!StringUtils.hasText(reason) || reason.length() < MIN_APPEAL_REASON_LENGTH) {
            throw new BusinessException("申诉理由不能少于 10 个字");
        }
        long pending = appealMapper.selectCount(new LambdaQueryWrapper<Appeal>()
                .eq(Appeal::getUserId, userId)
                .eq(Appeal::getStatus, AppealStatus.PENDING));
        if (pending > 0) {
            throw new BusinessException("已有申诉正在处理中，请勿重复提交");
        }

        Appeal appeal = new Appeal();
        appeal.setUserId(userId);
        appeal.setReason(reason);
        appeal.setStatus(AppealStatus.PENDING);
        appealMapper.insert(appeal);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("appealId", appeal.getId());
        return data;
    }

    @Override
    public List<Map<String, Object>> listAppeals(String status) {
        LambdaQueryWrapper<Appeal> qw = new LambdaQueryWrapper<>();
        qw.eq(StringUtils.hasText(status), Appeal::getStatus, status)
                .orderByAsc(Appeal::getCreateTime);

        List<Map<String, Object>> list = new ArrayList<>();
        for (Appeal appeal : appealMapper.selectList(qw)) {
            list.add(buildAppealView(appeal));
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditAppeal(Long id, Boolean agree, String remark) {
        Appeal appeal = appealMapper.selectById(id);
        if (appeal == null) {
            throw new BusinessException("申诉不存在");
        }
        if (!AppealStatus.PENDING.equals(appeal.getStatus())) {
            throw new BusinessException("该申诉已处理");
        }
        boolean pass = Boolean.TRUE.equals(agree);
        appeal.setStatus(pass ? AppealStatus.AGREED : AppealStatus.REJECTED);
        appeal.setAuditResult(remark);
        appeal.setAuditorId(UserHolder.requireUserId());
        appeal.setAuditTime(LocalDateTime.now());
        appealMapper.updateById(appeal);

        if (pass) {
            User user = getById(appeal.getUserId());
            if (user != null) {
                user.setAccountStatus(UserStatus.NORMAL);
                user.setBanReason(null);
                user.setBannedAt(null);
                updateById(user);
            }
        }
    }

    // ==================== 邀请码 ====================

    @Override
    public Map<String, Object> createInvite(String role, Integer expireHours) {
        if (!Role.CUSTOMER_SERVICE.equals(role) && !Role.ADMIN.equals(role)) {
            throw new BusinessException("只能生成客服或管理员角色的邀请码");
        }
        if (Role.ADMIN.equals(role) && !Role.ADMIN.equals(UserHolder.requireRole())) {
            throw new BusinessException("无权生成该角色的邀请码");
        }
        int hours = expireHours == null
                ? DEFAULT_INVITE_EXPIRE_HOURS
                : Math.max(1, Math.min(expireHours, MAX_INVITE_EXPIRE_HOURS));

        InviteCode invite = buildInvite(role, hours);
        inviteCodeMapper.insert(invite);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("inviteCode", invite.getCode());
        data.put("expireTime", invite.getExpireTime());
        return data;
    }

    @Override
    public List<Map<String, Object>> listInvites() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (InviteCode invite : inviteCodeMapper.selectList(
                new LambdaQueryWrapper<InviteCode>().orderByDesc(InviteCode::getCreateTime))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", invite.getCode());
            m.put("role", invite.getRole());
            m.put("used", invite.getUsed());
            m.put("expireTime", invite.getExpireTime());
            list.add(m);
        }
        return list;
    }

    @Override
    public Map<String, Object> getSellerProfile(Long id) {
        User seller = requireUser(id);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", seller.getId());
        data.put("nickname", seller.getNickname());
        data.put("avatarUrl", seller.getAvatarUrl());
        data.put("role", seller.getRole());
        return data;
    }

    // ==================== 私有方法 ====================

    private User requireUser(Long id) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return user;
    }

    private User byPhone(String phone) {
        return lambdaQuery().eq(User::getPhone, phone).one();
    }

    /** 校验短信验证码；校验通过后删除 Redis 中的验证码，防止重复使用。 */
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

    /** 按角色返回登录后的默认跳转页。 */
    private String redirectOf(String role) {
        if (Role.ADMIN.equals(role)) {
            return "/admin.html";
        }
        if (Role.CUSTOMER_SERVICE.equals(role)) {
            return "/desk.html";
        }
        return "/home.html";
    }

    /** 生成指定长度的随机邀请码（去掉易混淆字符）。 */
    private String randomCode(int len) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            sb.append(INVITE_CODE_CHARS.charAt(ThreadLocalRandom.current().nextInt(INVITE_CODE_CHARS.length())));
        }
        return sb.toString();
    }

    private User buildUser(RegisterForm form, String role) {
        User user = new User();
        user.setPhone(form.getPhone());
        user.setPasswordHash(PasswordUtils.encrypt(form.getPassword()));
        user.setNickname("用户" + form.getPhone().substring(7));
        user.setRole(role);
        user.setAccountStatus(UserStatus.NORMAL);
        return user;
    }

    private InviteCode buildInvite(String role, int hours) {
        InviteCode invite = new InviteCode();
        invite.setCode(randomCode(INVITE_CODE_LENGTH));
        invite.setRole(role);
        invite.setCreatedBy(UserHolder.getUserId());
        invite.setUsed(false);
        invite.setExpireTime(LocalDateTime.now().plusHours(hours));
        return invite;
    }

    private Map<String, Object> buildProfileView(User user) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", user.getId());
        data.put("phone", user.getPhone());
        data.put("nickname", user.getNickname());
        data.put("avatarUrl", user.getAvatarUrl());
        data.put("role", user.getRole());
        data.put("accountStatus", user.getAccountStatus());
        return data;
    }

    private Map<String, Object> buildUserView(User user) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userId", user.getId());
        m.put("phone", user.getPhone());
        m.put("nickname", user.getNickname());
        m.put("role", user.getRole());
        m.put("accountStatus", user.getAccountStatus());
        return m;
    }

    private Map<String, Object> buildAppealView(Appeal appeal) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("appealId", appeal.getId());
        m.put("userId", appeal.getUserId());
        m.put("reason", appeal.getReason());
        m.put("status", appeal.getStatus());
        m.put("createTime", appeal.getCreateTime());
        return m;
    }
}
