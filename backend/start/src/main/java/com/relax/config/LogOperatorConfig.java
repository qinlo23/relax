package com.relax.config;

import com.relax.common.security.CurrentUserContext;
import com.relax.common.log.service.OperatorProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LogOperatorConfig {
    @Bean
    public OperatorProvider operatorProvider() {
        return CurrentUserContext::getUserId;
    }
}
