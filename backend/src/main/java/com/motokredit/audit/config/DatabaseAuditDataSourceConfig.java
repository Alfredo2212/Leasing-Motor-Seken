package com.motokredit.audit.config;

import com.motokredit.audit.service.DatabaseAuditService;
import javax.sql.DataSource;
import net.ttddyy.dsproxy.support.ProxyDataSource;
import net.ttddyy.dsproxy.support.ProxyDataSourceBuilder;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;

/**
 * Membungkus {@link DataSource} utama dengan datasource-proxy agar semua SQL JDBC (termasuk SELECT
 * dan bind params) masuk Audit / Log Database.
 *
 * <p>Alasan lib: Hibernate {@code StatementInspector} hanya melihat teks SQL, bukan nilai bind.
 * {@code datasource-proxy} ringan (~200KB), tanpa agent (beda dari p6spy), cocok Spring Boot/JPA.
 */
@Configuration
public class DatabaseAuditDataSourceConfig {

  @Bean
  public static BeanPostProcessor databaseAuditDataSourceWrapper() {
    return new DatabaseAuditDataSourceBeanPostProcessor();
  }

  @Order(Ordered.LOWEST_PRECEDENCE)
  static final class DatabaseAuditDataSourceBeanPostProcessor
      implements BeanPostProcessor, ApplicationContextAware {

    private ApplicationContext applicationContext;
    private volatile DatabaseAuditService auditService;

    @Override
    public void setApplicationContext(@NonNull ApplicationContext applicationContext) {
      this.applicationContext = applicationContext;
    }

    @Override
    public Object postProcessAfterInitialization(@NonNull Object bean, @NonNull String beanName)
        throws BeansException {
      if (!(bean instanceof DataSource dataSource) || bean instanceof ProxyDataSource) {
        return bean;
      }
      // Hanya bungkus DataSource aplikasi (Hikari); lewati jika sudah proxy
      DatabaseAuditService listener = resolveAuditService();
      if (listener == null) {
        return bean;
      }
      return ProxyDataSourceBuilder.create(dataSource)
          .name("motokredit-audit")
          .listener(listener)
          .build();
    }

    private DatabaseAuditService resolveAuditService() {
      DatabaseAuditService local = auditService;
      if (local != null) {
        return local;
      }
      if (applicationContext == null) {
        return null;
      }
      try {
        local = applicationContext.getBean(DatabaseAuditService.class);
        auditService = local;
        return local;
      } catch (BeansException e) {
        return null;
      }
    }
  }
}
