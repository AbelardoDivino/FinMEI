package com.app.financeiro.shared.config;

import com.app.financeiro.auth.model.PasswordResetToken;
import com.app.financeiro.auth.model.RefreshToken;
import com.app.financeiro.categories.model.Category;
import com.app.financeiro.receivables.model.Receivable;
import com.app.financeiro.shared.audit.AuditLog;
import com.app.financeiro.teams.model.Team;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.users.model.User;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

/** Índices explícitos: e-mail único, tokens únicos e consultas frequentes. */
@Configuration
public class MongoIndexConfig {

    @Bean
    public ApplicationRunner ensureIndexes(MongoTemplate mongoTemplate) {
        return (ApplicationArguments args) -> {
            mongoTemplate.indexOps(User.class).ensureIndex(
                new Index().on("email", Sort.Direction.ASC).unique());
            mongoTemplate.indexOps(User.class).ensureIndex(
                new Index().on("googleSub", Sort.Direction.ASC).unique().sparse());
            mongoTemplate.indexOps(RefreshToken.class).ensureIndex(
                new Index().on("tokenHash", Sort.Direction.ASC).unique());
            mongoTemplate.indexOps(RefreshToken.class).ensureIndex(
                new Index().on("userId", Sort.Direction.ASC));
            mongoTemplate.indexOps(PasswordResetToken.class).ensureIndex(
                new Index().on("tokenHash", Sort.Direction.ASC).unique());
            mongoTemplate.indexOps(AuditLog.class).ensureIndex(
                new Index().on("userId", Sort.Direction.ASC).on("createdAt", Sort.Direction.DESC));
            mongoTemplate.indexOps(Transaction.class).ensureIndex(
                new Index().on("userId", Sort.Direction.ASC).on("transactionDate", Sort.Direction.DESC));
            mongoTemplate.indexOps(Transaction.class).ensureIndex(
                new Index().on("userId", Sort.Direction.ASC).on("status", Sort.Direction.ASC));
            mongoTemplate.indexOps(Category.class).ensureIndex(
                new Index().on("userId", Sort.Direction.ASC).on("name", Sort.Direction.ASC));
            mongoTemplate.indexOps(Team.class).ensureIndex(
                new Index().on("memberIds", Sort.Direction.ASC));
            mongoTemplate.indexOps(Receivable.class).ensureIndex(
                new Index().on("userId", Sort.Direction.ASC).on("dueDate", Sort.Direction.ASC));
            mongoTemplate.indexOps(Receivable.class).ensureIndex(
                new Index().on("userId", Sort.Direction.ASC).on("status", Sort.Direction.ASC));
        };
    }
}
