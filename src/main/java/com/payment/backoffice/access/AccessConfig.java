package com.payment.backoffice.access;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({AccessProperties.class, ApplicationNameProperties.class})
class AccessConfig {
}
