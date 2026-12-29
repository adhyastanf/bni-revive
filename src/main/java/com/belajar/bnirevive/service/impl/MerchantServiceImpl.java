package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.projection.MerchantDetailResponse;
import com.belajar.bnirevive.dto.projection.MerchantListProjection;
import com.belajar.bnirevive.entity.DormancyHistory;
import com.belajar.bnirevive.entity.Merchant;
import com.belajar.bnirevive.entity.MerchantStatus;
import com.belajar.bnirevive.entity.QrisTransaction;
import com.belajar.bnirevive.entity.Reactivation;
import com.belajar.bnirevive.repository.DormancyHistoryRepository;
import com.belajar.bnirevive.repository.MerchantRepository;
import com.belajar.bnirevive.repository.QrisTransactionRepository;
import com.belajar.bnirevive.repository.ReactivationRepository;
import com.belajar.bnirevive.service.interfaces.MerchantService;
import com.belajar.bnirevive.security.AuthorizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Log4j2
public class MerchantServiceImpl implements MerchantService {

    private final MerchantRepository merchantRepository;
    private final QrisTransactionRepository qrisTransactionRepository;
    private final DormancyHistoryRepository dormancyHistoryRepository;
    private final ReactivationRepository reactivationRepository;
    private final AuthorizationService authorizationService;

    @Override
    @Transactional(readOnly = true)
    public Page<MerchantListProjection> getMerchants(MerchantStatus status, Long branchId, Long categoryId, String search, Pageable pageable) {
        // status enum → String untuk native query
        String statusParam = status != null ? status.name() : null;

        // search: trim, null kalau kosong
        String searchParam = (search != null && !search.isBlank()) ? search.trim() : null;

        Long scopedBranchId = authorizationService.resolveBranchId(branchId);
        return merchantRepository.findListMerchant(
                statusParam,
                scopedBranchId,
                categoryId,
                searchParam,
                pageable
        );
    }

    @Override
    @Transactional(readOnly = true)
    public MerchantDetailResponse getMerchantDetail(Long merchantId) {

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Merchant tidak ditemukan"));
        authorizationService.assertCanAccessMerchant(merchant);

        // info merchant + inactive_days
        MerchantListProjection info = merchantRepository.findMerchantInfo(merchantId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Merchant tidak ditemukan"));

        // histori transaksi terakhir (mis. 10)
        List<QrisTransaction> transactions = qrisTransactionRepository
                .findTop10ByMerchantMerchantIdOrderByTransactionAtDesc(merchantId);

        // riwayat dormancy
        List<DormancyHistory> dormancyHistories = dormancyHistoryRepository
                .findByMerchantIdOrderByEvaluatedAtDesc(merchantId);

        // follow-up terakhir
        Reactivation lastReactivation = reactivationRepository
                .findTopByMerchantMerchantIdOrderByCreatedAtDesc(merchantId)
                .orElse(null);

        return MerchantDetailResponse.toDto(
                merchant, info, transactions, dormancyHistories, lastReactivation
        );
    }
}
