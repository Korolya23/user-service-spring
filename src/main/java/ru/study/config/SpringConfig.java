package ru.study.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import ru.study.factory.UserEntityFactoryBean;

@Configuration
public class SpringConfig {

    @Bean
    @Scope("singleton")
    public String applicationName() {
        return "user-service-spring";
    }

    @Bean
    public UserEntityFactoryBean userEntityFactory() {
        return new UserEntityFactoryBean();
    }
}