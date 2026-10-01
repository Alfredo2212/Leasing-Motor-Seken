package com.motokredit.eod.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class EodWebConfig implements WebMvcConfigurer {

  private final BusinessDayGateInterceptor businessDayGateInterceptor;

  public EodWebConfig(BusinessDayGateInterceptor businessDayGateInterceptor) {
    this.businessDayGateInterceptor = businessDayGateInterceptor;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(businessDayGateInterceptor).addPathPatterns("/api/**");
  }
}
