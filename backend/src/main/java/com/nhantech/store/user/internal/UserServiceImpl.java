package com.nhantech.store.user.internal;

import com.nhantech.store.audit.AuditCommand;
import com.nhantech.store.audit.AuditService;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import com.nhantech.store.common.security.AuthPrincipal;
import com.nhantech.store.common.security.SecurityUtils;
import com.nhantech.store.user.AdminUserService;
import com.nhantech.store.user.CreateAdminUserRequest;
import com.nhantech.store.user.RoleDto;
import com.nhantech.store.user.UserAccessService;
import com.nhantech.store.user.UserAuthView;
import com.nhantech.store.user.UserLockedEvent;
import com.nhantech.store.user.UserProfileDto;
import com.nhantech.store.user.UserProfileService;
import com.nhantech.store.user.UserStatus;
import com.nhantech.store.user.UserSummaryDto;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
class UserServiceImpl implements UserAccessService, UserProfileService, AdminUserService {

    private static final String ROLE_CUSTOMER = "CUSTOMER";
    private static final String ROLE_ADMIN = "ADMIN";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    UserServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService,
            ApplicationEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAuthView> findAuthByEmail(String email) {
        if (!StringUtils.hasText(email)) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(normalizeEmail(email)).map(this::toAuthView);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAuthView> findAuthById(Long userId) {
        return userRepository.findById(userId).map(this::toAuthView);
    }

    @Override
    @Transactional
    public UserAuthView createCustomerUser(String email, String passwordHash, String fullName, String phone) {
        String normalizedEmail = normalizeEmail(email);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new AppException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        RoleEntity customerRole = roleRepository.findByCode(ROLE_CUSTOMER)
                .orElseThrow(() -> new AppException(ErrorCode.INTERNAL_ERROR, "Thiếu vai trò mặc định CUSTOMER"));

        UserEntity user = new UserEntity();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordHash);
        user.setFullName(fullName.trim());
        user.setPhone(StringUtils.hasText(phone) ? phone.trim() : null);
        user.setStatus(UserStatus.PENDING_VERIFICATION);
        user.setEmailVerified(false);
        user.setRoles(Set.of(customerRole));

        UserEntity saved = userRepository.save(user);
        return toAuthView(saved);
    }

    @Override
    @Transactional
    public void markEmailVerified(Long userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy tài khoản"));

        if (!user.isEmailVerified()) {
            user.setEmailVerified(true);
            user.setEmailVerifiedAt(Instant.now());
        }
        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            user.setStatus(UserStatus.ACTIVE);
        }
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void updatePasswordHash(Long userId, String newPasswordHash) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy tài khoản"));
        user.setPasswordHash(newPasswordHash);
        userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileDto getMyProfile(Long userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng"));
        return toProfileDto(user);
    }

    @Override
    @Transactional
    public UserProfileDto updateMyProfile(Long userId, String fullName, String phone) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng"));
        user.setFullName(fullName.trim());
        user.setPhone(StringUtils.hasText(phone) ? phone.trim() : null);
        return toProfileDto(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserSummaryDto> listUsers(String keyword, UserStatus status, String roleCode,
            Pageable pageable) {
        Specification<UserEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("phone"), "")), pattern)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (StringUtils.hasText(roleCode)) {
                Join<UserEntity, RoleEntity> rolesJoin = root.join("roles");
                predicates.add(cb.equal(cb.upper(rolesJoin.get("code")), roleCode.trim().toUpperCase(Locale.ROOT)));
                if (query != null) {
                    query.distinct(true);
                }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<UserEntity> page = userRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(this::toSummaryDto));
    }

    @Override
    @Transactional(readOnly = true)
    public UserSummaryDto getUser(Long targetUserId) {
        UserEntity target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng"));
        return toSummaryDto(target);
    }

    @Override
    @Transactional
    public UserSummaryDto createUser(CreateAdminUserRequest request, String clientIp) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new AppException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        Set<String> normalizedCodes = request.roles().stream()
                .filter(StringUtils::hasText)
                .map(c -> c.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());
        if (normalizedCodes.size() != 1) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Mỗi tài khoản chỉ được gán đúng 1 vai trò");
        }

        Set<RoleEntity> roles = roleRepository.findByCodeIn(normalizedCodes);
        if (roles.size() != normalizedCodes.size()) {
            throw new AppException(ErrorCode.BAD_REQUEST, "Danh sách vai trò chứa mã không hợp lệ");
        }

        Instant now = Instant.now();
        UserEntity user = new UserEntity();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(StringUtils.hasText(request.phone()) ? request.phone().trim() : null);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
        user.setEmailVerifiedAt(now);
        user.setRoles(new HashSet<>(roles));

        UserEntity saved = userRepository.save(user);
        AuthPrincipal actor = SecurityUtils.requirePrincipal();
        auditService.record(AuditCommand.success(
                actor.userId(),
                actor.email(),
                "USER_CREATED_BY_ADMIN",
                "USER",
                String.valueOf(saved.getId()),
                "email=" + saved.getEmail() + ", roles=" + normalizedCodes,
                clientIp));
        return toSummaryDto(saved);
    }

    @Override
    @Transactional
    public UserSummaryDto updateUserStatus(Long targetUserId, UserStatus newStatus, String reason, String clientIp) {
        UserEntity target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng"));

        if (newStatus == UserStatus.LOCKED && !StringUtils.hasText(reason)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Vui lòng nhập lý do khóa tài khoản");
        }

        if (newStatus != UserStatus.ACTIVE && isActiveAdmin(target)) {
            ensureNotLastActiveAdmin();
        }

        AuthPrincipal actor = SecurityUtils.requirePrincipal();
        if (newStatus == UserStatus.LOCKED && actor.userId().equals(targetUserId)) {
            throw new AppException(ErrorCode.BAD_REQUEST, "Không thể tự khóa tài khoản đang đăng nhập");
        }

        UserStatus previousStatus = target.getStatus();
        target.setStatus(newStatus);
        target.setLockReason(newStatus == UserStatus.LOCKED ? reason.trim() : null);
        UserEntity saved = userRepository.save(target);

        if (newStatus == UserStatus.LOCKED) {
            eventPublisher.publishEvent(new UserLockedEvent(
                    saved.getId(),
                    saved.getEmail(),
                    saved.getLockReason()));
        }

        auditService.record(AuditCommand.success(
                actor.userId(),
                actor.email(),
                "USER_STATUS_UPDATED",
                "USER",
                String.valueOf(saved.getId()),
                "status: " + previousStatus + " -> " + newStatus
                        + (StringUtils.hasText(reason) ? ", reason=" + reason : ""),
                clientIp));

        return toSummaryDto(saved);
    }

    @Override
    @Transactional
    public UserSummaryDto updateUserRoles(Long targetUserId, Set<String> roleCodes, String clientIp) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Người dùng phải có ít nhất một vai trò");
        }

        UserEntity target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng"));

        Set<String> normalizedCodes = roleCodes.stream()
                .filter(StringUtils::hasText)
                .map(c -> c.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());
        if (normalizedCodes.size() != 1) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Mỗi tài khoản chỉ được gán đúng 1 vai trò");
        }

        Set<RoleEntity> newRoles = roleRepository.findByCodeIn(normalizedCodes);
        if (newRoles.size() != normalizedCodes.size()) {
            throw new AppException(ErrorCode.BAD_REQUEST, "Danh sách vai trò chứa mã không hợp lệ");
        }

        if (isActiveAdmin(target) && !normalizedCodes.contains(ROLE_ADMIN)) {
            ensureNotLastActiveAdmin();
        }

        Set<String> oldRoleCodes = target.getRoles().stream().map(RoleEntity::getCode).collect(Collectors.toSet());
        target.getRoles().clear();
        target.getRoles().addAll(newRoles);
        UserEntity saved = userRepository.save(target);

        AuthPrincipal actor = SecurityUtils.requirePrincipal();
        auditService.record(AuditCommand.success(
                actor.userId(),
                actor.email(),
                "USER_ROLES_UPDATED",
                "USER",
                String.valueOf(saved.getId()),
                "roles: " + oldRoleCodes + " -> " + normalizedCodes,
                clientIp));

        return toSummaryDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleDto> listRoles() {
        return roleRepository.findAllByOrderByCodeAsc().stream()
                .map(role -> new RoleDto(
                        role.getId(),
                        role.getCode(),
                        role.getName(),
                        role.getDescription(),
                        role.isSystemRole(),
                        role.getPermissions().stream().map(PermissionEntity::getCode).collect(Collectors.toSet())))
                .toList();
    }

    private void ensureNotLastActiveAdmin() {
        long activeAdmins = userRepository.countByRoleCodeAndStatus(ROLE_ADMIN, UserStatus.ACTIVE);
        if (activeAdmins <= 1) {
            throw new AppException(ErrorCode.LAST_ADMIN_PROTECTED);
        }
    }

    private boolean isActiveAdmin(UserEntity user) {
        return user.getStatus() == UserStatus.ACTIVE
                && user.getRoles().stream().anyMatch(r -> ROLE_ADMIN.equals(r.getCode()));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private UserAuthView toAuthView(UserEntity user) {
        Set<String> roleCodes = user.getRoles().stream()
                .map(RoleEntity::getCode)
                .collect(Collectors.toSet());
        Set<String> permissionCodes = user.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(PermissionEntity::getCode)
                .collect(Collectors.toSet());

        return new UserAuthView(
                user.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getFullName(),
                user.getPhone(),
                user.getStatus(),
                user.isEmailVerified(),
                roleCodes,
                permissionCodes);
    }

    private UserProfileDto toProfileDto(UserEntity user) {
        UserAuthView view = toAuthView(user);
        return new UserProfileDto(
                view.id(),
                view.email(),
                view.fullName(),
                view.phone(),
                view.status(),
                view.emailVerified(),
                view.roles(),
                view.permissions(),
                user.getCreatedAt());
    }

    private UserSummaryDto toSummaryDto(UserEntity user) {
        Set<String> roleCodes = user.getRoles().stream()
                .map(RoleEntity::getCode)
                .collect(Collectors.toSet());
        return new UserSummaryDto(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getStatus(),
                user.isEmailVerified(),
                user.getLockReason(),
                roleCodes,
                user.getCreatedAt());
    }
}
