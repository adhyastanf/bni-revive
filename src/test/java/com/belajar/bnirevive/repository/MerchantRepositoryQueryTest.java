package com.belajar.bnirevive.repository;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MerchantRepositoryQueryTest {

    @Test
    void br03DormancyQueryReadsStoredMerchantTimestampWithoutTransactionAggregation() throws Exception {
        Method method = MerchantRepository.class.getMethod("findAllWithLastSuccess");
        Query query = method.getAnnotation(Query.class);

        assertNotNull(query);
        String jpql = query.value();
        assertTrue(jpql.contains("m.lastSuccessTransactionAt"));
        assertFalse(jpql.contains("QrisTransaction"));
        assertFalse(jpql.contains("MAX("));
        assertFalse(jpql.contains("GROUP BY"));
    }
}
