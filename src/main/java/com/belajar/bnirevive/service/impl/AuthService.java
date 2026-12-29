package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.auth.CurrentUserResponse;
import com.belajar.bnirevive.dto.auth.LoginRequest;
import com.belajar.bnirevive.dto.auth.RefreshTokenRequest;
import com.belajar.bnirevive.entity.Employee;
import com.belajar.bnirevive.entity.Merchant;
import com.belajar.bnirevive.repository.EmployeeRepository;
import com.belajar.bnirevive.repository.MerchantRepository;
import com.belajar.bnirevive.security.AuthTokenResponse;
import com.belajar.bnirevive.security.CurrentPrincipal;
import com.belajar.bnirevive.security.JwtService;
import com.belajar.bnirevive.security.MerchantPrincipal;
import com.belajar.bnirevive.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
@Log4j2
public class AuthService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

    private final EmployeeRepository employeeRepository;
    private final MerchantRepository merchantRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional(readOnly = true)
    public AuthTokenResponse employeeLogin(LoginRequest request) {
        Employee employee = employeeRepository.findByUsername(request.username()).orElse(null);
        if (!validEmployee(employee, request.password())) {
            log.warn("event=LOGIN_FAILED account_type=EMPLOYEE username={}", request.username());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Username atau password salah");
        }

        Long branchId = employee.getBranch() != null ? employee.getBranch().getId() : null;
        UserPrincipal principal = new UserPrincipal(employee.getId(), employee.getUsername(),
                employee.getRole().getRoleName(), branchId);
        JwtService.IssuedToken access = jwtService.issueEmployee(principal);
        JwtService.IssuedToken refresh = jwtService.issueEmployeeRefresh(principal);
        log.info("event=LOGIN_SUCCEEDED account_type=EMPLOYEE username={} employee_id={} role={}",
                principal.username(), principal.employeeId(), principal.role());
        return AuthTokenResponse.employee(access, refresh, expiresAt(access), expiresAt(refresh), principal);
    }

    @Transactional(readOnly = true)
    public AuthTokenResponse merchantLogin(LoginRequest request) {
        Merchant merchant = merchantRepository.findByUsername(request.username()).orElse(null);
        if (!validMerchant(merchant, request.password())) {
            log.warn("event=LOGIN_FAILED account_type=MERCHANT username={}", request.username());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Username atau password salah");
        }

        MerchantPrincipal principal = new MerchantPrincipal(merchant.getMerchantId(),
                merchant.getUsername(), merchant.getMerchantCode());
        JwtService.IssuedToken access = jwtService.issueMerchant(principal);
        JwtService.IssuedToken refresh = jwtService.issueMerchantRefresh(principal);
        log.info("event=LOGIN_SUCCEEDED account_type=MERCHANT username={} merchant_id={}",
                principal.username(), principal.merchantId());
        return AuthTokenResponse.merchant(access, refresh, expiresAt(access), expiresAt(refresh), principal);
    }

    @Transactional(readOnly = true)
    public AuthTokenResponse refresh(RefreshTokenRequest request) {
        JwtService.ParsedToken parsed;
        try {
            parsed = jwtService.parseAndValidateRefresh(request.refreshToken());
        } catch (JwtService.InvalidTokenException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token tidak valid");
        }

        JwtService.IssuedToken retainedRefresh = new JwtService.IssuedToken(
                request.refreshToken(), parsed.expiresAtEpochSecond());
        if ("EMPLOYEE".equals(parsed.type())) {
            Employee employee = employeeRepository.findById(parsed.userPrincipal().employeeId()).orElse(null);
            if (employee == null || !Boolean.TRUE.equals(employee.getIsActive()) || employee.getRole() == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token tidak valid");
            }
            Long branchId = employee.getBranch() == null ? null : employee.getBranch().getId();
            UserPrincipal principal = new UserPrincipal(employee.getId(), employee.getUsername(),
                    employee.getRole().getRoleName(), branchId);
            JwtService.IssuedToken access = jwtService.issueEmployee(principal);
            return AuthTokenResponse.employee(access, retainedRefresh, expiresAt(access),
                    expiresAt(retainedRefresh), principal);
        }

        Merchant merchant = merchantRepository.findById(parsed.merchantPrincipal().merchantId()).orElse(null);
        if (merchant == null || !Boolean.TRUE.equals(merchant.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token tidak valid");
        }
        MerchantPrincipal principal = new MerchantPrincipal(merchant.getMerchantId(),
                merchant.getUsername(), merchant.getMerchantCode());
        JwtService.IssuedToken access = jwtService.issueMerchant(principal);
        return AuthTokenResponse.merchant(access, retainedRefresh, expiresAt(access),
                expiresAt(retainedRefresh), principal);
    }

    public CurrentUserResponse currentUser() {
        try {
            UserPrincipal user = CurrentPrincipal.employee();
            return new CurrentUserResponse("EMPLOYEE", user.employeeId(), null, user.username(),
                    user.role(), user.branchId(), null);
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() == HttpStatus.FORBIDDEN) {
                MerchantPrincipal merchant = CurrentPrincipal.merchant();
                return new CurrentUserResponse("MERCHANT", null, merchant.merchantId(),
                        merchant.username(), "MERCHANT", null, merchant.merchantCode());
            }
            throw exception;
        }
    }

    private boolean validEmployee(Employee employee, String rawPassword) {
        return employee != null && Boolean.TRUE.equals(employee.getIsActive())
                && employee.getPasswordHash() != null
                && passwordEncoder.matches(rawPassword, employee.getPasswordHash())
                && employee.getRole() != null;
    }

    private boolean validMerchant(Merchant merchant, String rawPassword) {
        return merchant != null && Boolean.TRUE.equals(merchant.getIsActive())
                && merchant.getPasswordHash() != null
                && passwordEncoder.matches(rawPassword, merchant.getPasswordHash());
    }

    private LocalDateTime expiresAt(JwtService.IssuedToken token) {
        return LocalDateTime.ofInstant(Instant.ofEpochSecond(token.expiresAtEpochSecond()), ZONE);
    }
}
