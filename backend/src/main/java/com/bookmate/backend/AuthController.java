package com.bookmate.backend;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final int MAX_ATTEMPTS = 3;
    private static final long ATTEMPT_WINDOW_SEC = 300;
    private static final long LOCK_DURATION_SEC = 900;
    private static final int LOGIN_MAX_ATTEMPTS = 5;
    private static final long LOGIN_LOCK_DURATION_SEC = 1800;

    private record AttemptRecord(int count, Instant firstAttempt, Instant lockedUntil) {}

    private final ConcurrentHashMap<String, AttemptRecord> resetAttempts = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AttemptRecord> loginAttempts = new ConcurrentHashMap<>();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CaptchaService captchaService;
    private final JwtUtil jwtUtil;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder,
                          CaptchaService captchaService, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.captchaService = captchaService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/captcha/slide")
    public ApiResponse<CaptchaChallengeDto> getCaptcha() {
        return ApiResponse.ok(captchaService.generateCaptcha(), "验证码已生成");
    }

    @PostMapping("/login")
    public ApiResponse<UserDto> login(@RequestBody LoginRequest request) {
        if (!captchaService.verifyAndConsume(request.captchaId(), request.captchaToken(), request.captchaCode())) {
            return ApiResponse.fail("验证码错误或已过期，请重试");
        }
        if (isBlank(request.account()) || isBlank(request.password())) {
            return ApiResponse.fail("请输入账号和密码");
        }
        if (request.account().trim().length() < 3) {
            return ApiResponse.fail("账号格式有误，至少需要3个字符");
        }

        // Rate limiting for login attempts
        String accountKey = request.account().trim();
        Instant now = Instant.now();
        var record = loginAttempts.get(accountKey);
        if (record != null && record.lockedUntil() != null && now.isBefore(record.lockedUntil())) {
            long remainSec = record.lockedUntil().getEpochSecond() - now.getEpochSecond();
            return ApiResponse.fail("登录尝试过于频繁，请 " + (remainSec / 60 + 1) + " 分钟后再试");
        }

        var userOpt = userRepository.findByAccount(request.account());
        if (userOpt.isEmpty()) {
            recordLoginAttempt(accountKey, now);
            return ApiResponse.fail("该账号尚未注册");
        }

        var user = userOpt.get();
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            recordLoginAttempt(accountKey, now);
            return ApiResponse.fail("密码不正确，请核对后重试");
        }

        loginAttempts.remove(accountKey);

        String token = jwtUtil.generateToken(user.getId(), user.getRole());
        UserDto dto = new UserDto(user.getId(), user.getUsername(), user.getAccount(),
                user.getAvatarUrl(), user.getBio(), token, user.getTags(), user.getRole());
        return ApiResponse.ok(dto, "登录成功，欢迎回到 BookMate");
    }

    @PostMapping("/register")
    public ApiResponse<UserDto> register(@RequestBody RegisterRequest request) {
        if (!captchaService.verifyAndConsume(request.captchaId(), request.captchaToken(), request.captchaCode())) {
            return ApiResponse.fail("验证码错误或已过期，请重试");
        }
        if (isBlank(request.username()) || isBlank(request.account()) || isBlank(request.password())) {
            return ApiResponse.fail("请填写完整的注册信息");
        }
        if (request.account().trim().length() < 3) {
            return ApiResponse.fail("账号格式有误，至少需要3个字符");
        }
        if (request.password().length() < 6) {
            return ApiResponse.fail("密码长度不能少于 6 位");
        }
        if (userRepository.existsByAccount(request.account())) {
            return ApiResponse.fail("该账号已被注册，请直接登录或更换账号");
        }

        UserEntity entity = new UserEntity();
        entity.setUsername(request.username().trim());
        entity.setAccount(request.account().trim());
        entity.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(entity);

        String token = jwtUtil.generateToken(entity.getId(), entity.getRole());
        UserDto dto = new UserDto(entity.getId(), entity.getUsername(), entity.getAccount(),
                entity.getAvatarUrl(), entity.getBio(), token, entity.getTags(), entity.getRole());
        return ApiResponse.ok(dto, "注册成功，欢迎加入 BookMate");
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        if (!captchaService.verifyAndConsume(request.captchaId(), request.captchaToken(), request.captchaCode())) {
            return ApiResponse.fail("验证码错误或已过期，请重试");
        }
        if (isBlank(request.username()) || isBlank(request.account()) || isBlank(request.newPassword())) {
            return ApiResponse.fail("请填写用户名、账号和新密码");
        }
        if (request.newPassword().length() < 6) {
            return ApiResponse.fail("新密码长度不能少于 6 位");
        }

        String accountKey = request.account().trim();

        var now = Instant.now();
        var record = resetAttempts.get(accountKey);

        if (record != null && record.lockedUntil() != null && now.isBefore(record.lockedUntil())) {
            long remainMin = (record.lockedUntil().getEpochSecond() - now.getEpochSecond()) / 60 + 1;
            return ApiResponse.fail("该账号已被临时锁定，请 " + remainMin + " 分钟后再试");
        }

        var userByAccount = userRepository.findByAccount(accountKey);
        if (userByAccount.isEmpty()) {
            recordAttempt(accountKey, now);
            return ApiResponse.fail("该账号尚未注册");
        }

        var user = userByAccount.get();
        if (!user.getUsername().equalsIgnoreCase(request.username().trim())) {
            recordAttempt(accountKey, now);
            return ApiResponse.fail("用户名与账号不匹配，请核对后重试");
        }

        resetAttempts.remove(accountKey);

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        return ApiResponse.ok(null, "密码已重置，请使用新密码重新登录");
    }

    private void recordAttempt(String key, Instant now) {
        resetAttempts.compute(key, (k, current) -> {
            if (current == null || current.firstAttempt().plusSeconds(ATTEMPT_WINDOW_SEC).isBefore(now)) {
                return new AttemptRecord(1, now, null);
            }
            int newCount = current.count() + 1;
            if (newCount > MAX_ATTEMPTS) {
                return new AttemptRecord(newCount, current.firstAttempt(), now.plusSeconds(LOCK_DURATION_SEC));
            }
            return new AttemptRecord(newCount, current.firstAttempt(), null);
        });
    }

    private void recordLoginAttempt(String key, Instant now) {
        loginAttempts.compute(key, (k, current) -> {
            if (current == null || current.firstAttempt().plusSeconds(ATTEMPT_WINDOW_SEC).isBefore(now)) {
                return new AttemptRecord(1, now, null);
            }
            int newCount = current.count() + 1;
            if (newCount > LOGIN_MAX_ATTEMPTS) {
                return new AttemptRecord(newCount, current.firstAttempt(), now.plusSeconds(LOGIN_LOCK_DURATION_SEC));
            }
            return new AttemptRecord(newCount, current.firstAttempt(), null);
        });
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            jwtUtil.blacklistToken(token);
        }
        return ApiResponse.ok(null, "已安全退出，期待下次再见");
    }

    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(@RequestBody ChangePasswordRequest request,
                                             HttpServletRequest httpRequest) {
        if (isBlank(request.account()) || isBlank(request.oldPassword()) || isBlank(request.newPassword())) {
            return ApiResponse.fail("请填写完整的修改密码信息");
        }
        if (request.newPassword().length() < 6) {
            return ApiResponse.fail("新密码长度不能少于 6 位");
        }

        // Require valid authentication token
        Long authUserId = getAuthenticatedUserId(httpRequest);

        var userOpt = userRepository.findByAccount(request.account());
        if (userOpt.isEmpty()) {
            return ApiResponse.fail("该账号尚未注册");
        }

        UserEntity user = userOpt.get();
        // Verify the authenticated user matches the account in request
        if (!user.getId().equals(authUserId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            return ApiResponse.fail("原密码不正确，请核对后重试");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        return ApiResponse.ok(null, "密码已修改，请妥善保管");
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
