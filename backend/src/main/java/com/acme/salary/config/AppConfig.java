package com.acme.salary.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AppConfig {
  /** Injected so "today" (default effective dates) is controllable in tests. */
  @Bean
  Clock clock() {
    return Clock.systemDefaultZone();
  }
}
