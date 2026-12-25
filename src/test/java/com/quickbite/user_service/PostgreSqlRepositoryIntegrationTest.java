package com.quickbite.user_service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import javax.sql.DataSource;
import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.user_service.models.entities.Role;
import com.quickbite.user_service.models.entities.User;
import com.quickbite.user_service.models.entities.UserWallet;
import com.quickbite.user_service.repositories.UserRepository;
import com.quickbite.user_service.repositories.UserWalletRepository;

@SpringBootTest
@ActiveProfiles("ci-test")
@ContextConfiguration(initializers = PostgreSqlReadiness.class)
@Transactional
class PostgreSqlRepositoryIntegrationTest {
    @Autowired UserRepository users;
    @Autowired UserWalletRepository wallets;
    @Autowired EntityManager entityManager;
    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbc;

    private User user(String username, String name) {
        return User.builder().username(username).fullName(name).role(Role.CUSTOMER)
                .hashedPassword("not-an-authentication-credential-test-fixture").build();
    }

    @Test
    void persistsAndRetrievesUserAfterClearingPersistenceContext() {
        User saved = users.saveAndFlush(user("persist-bai03", "Persistence Fixture"));
        Long id = saved.getId();
        entityManager.clear();
        User loaded = users.findById(id).orElseThrow();
        assertThat(loaded.getUsername()).isEqualTo("persist-bai03");
        assertThat(loaded.getFullName()).isEqualTo("Persistence Fixture");
        assertThat(loaded.getRole()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void findsOnlyTheRequestedUsername() {
        User expected = users.saveAndFlush(user("query-target-bai03", "Target"));
        users.saveAndFlush(user("query-other-bai03", "Unrelated"));
        entityManager.clear();
        assertThat(users.findByUsername("query-target-bai03")).get()
                .extracting(User::getId).isEqualTo(expected.getId());
        assertThat(users.findByUsername("query-missing-bai03")).isEmpty();
        assertThat(users.count()).isEqualTo(2);
    }

    @Test
    void enforcesExistingUniqueUsernameConstraint() {
        users.saveAndFlush(user("unique-bai03", "First"));
        entityManager.clear();
        assertThatThrownBy(() -> users.saveAndFlush(user("unique-bai03", "Duplicate")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasRootCauseInstanceOf(java.sql.SQLException.class);
    }

    @Test
    void updatesWalletAndQueriesByActualUserRelationship() {
        User owner = users.saveAndFlush(user("wallet-owner-bai03", "Owner"));
        User other = users.saveAndFlush(user("wallet-other-bai03", "Other"));
        UserWallet wallet = wallets.saveAndFlush(UserWallet.builder().user(owner)
                .balance(new BigDecimal("100.00")).build());
        wallet.setBalance(new BigDecimal("125.50"));
        wallets.saveAndFlush(wallet);
        entityManager.clear();
        assertThat(wallets.findByUserId(owner.getId())).get()
                .extracting(UserWallet::getBalance)
                .satisfies(balance -> assertThat(balance).isEqualByComparingTo("125.50"));
        assertThat(wallets.findByUserId(other.getId())).isEmpty();
    }

    @Test
    void verifiesRealPostgreSql14AndDedicatedDatabase() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
            assertThat(connection.getMetaData().getDatabaseMajorVersion()).isEqualTo(14);
        }
        assertThat(jdbc.queryForObject("SELECT current_database()", String.class))
                .isEqualTo("quickbite_ss09_bai03_test");
        assertThat(jdbc.queryForObject("SELECT current_user", String.class)).isEqualTo("ci_ss09_bai03");
        Integer version = jdbc.queryForObject("SELECT current_setting('server_version_num')::int", Integer.class);
        assertThat(version).isBetween(140000, 149999);
        System.out.printf("POSTGRES_VERIFIED product=PostgreSQL major=14 server_version_num=%d database=quickbite_ss09_bai03_test%n", version);
    }
}
