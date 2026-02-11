package com.example.user;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testcontainers：使用真实 MySQL 数据库进行测试
 * 特点：最接近生产环境，验证真实 SQL 语法、索引、事务行为
 */
@DataJpaTest
@Testcontainers  // 启用 Testcontainers 支持
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)  // 禁用嵌入式数据库
@ContextConfiguration(initializers = UserJpaRepositoryTestcontainersTest.Initializer.class)
public class UserJpaRepositoryTestcontainersTest {
    // 定义 MySQL 容器（Docker 会自动拉取镜像）
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("testdb")
            .withUsername("testuser")
            .withPassword("testpass")
            .withReuse(true);  // 复用容器，加快后续测试

    static class Initializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        public void initialize(ConfigurableApplicationContext configurableApplicationContext) {
            TestPropertyValues.of(
                    "spring.datasource.url=" + mysql.getJdbcUrl(),
                    "spring.datasource.username=" + mysql.getUsername(),
                    "spring.datasource.password=" + mysql.getPassword(),
                    "spring.jpa.hibernate.ddl-auto=create-drop",  // 关键：自动建表
                    "spring.jpa.defer-datasource-initialization=true"
            ).applyTo(configurableApplicationContext.getEnvironment());
        }
    }

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("Testcontainers-基本 CRUD：验证真实 MySQL 连接")
    void shouldPerformCrudWithRealMysql() {
        // Given
        User user = User.builder()
                .username("RealDB")
                .email("real@mysql.com")
                .password("HASH_password")
                .build();

        // When：保存到真实 MySQL
        User saved = userRepository.save(user);

        // Then：从真实数据库查询
        Optional<User> found = userRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("real@mysql.com");

        System.out.println("✅ 真实 MySQL 连接成功！容器 ID: " + mysql.getContainerId());
    }

}
