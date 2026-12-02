package com.qimo.config;

import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * 手动配置 MyBatis-Plus。
 * MyBatis-Plus 3.5.7 的自动配置引用了 Boot 3 的 DataSourceAutoConfiguration 路径，
 * 在 Boot 4 下会失效，所以这里自己建 SqlSessionFactory。
 */
@Configuration
public class MyBatisConfig {

    @Bean
    public SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        // 使用 MP 的配置类，这样 @TableName / @TableId 等注解才生效
        return factory.getObject();
    }
}