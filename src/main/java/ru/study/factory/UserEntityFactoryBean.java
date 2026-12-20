package ru.study.factory;

import org.springframework.beans.factory.FactoryBean;
import ru.study.entity.UserEntity;

public class UserEntityFactoryBean implements FactoryBean<UserEntity> {

    @Override
    public UserEntity getObject() {
        return new UserEntity();
    }

    @Override
    public Class<?> getObjectType() {
        return UserEntity.class;
    }

    @Override
    public boolean isSingleton() {
        return false;
    }
}