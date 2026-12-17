package com.acme.salary.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds on startup according to {@code app.seed.mode}. The default, {@code if-empty}, means a fresh
 * checkout (or a fresh container) has 10,000 employees with no extra step, while restarts never
 * overwrite data. Use {@code --app.seed.mode=reset} to start over.
 */
@Component
class SeedOnStartup implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(SeedOnStartup.class);

  private final DatabaseSeeder seeder;
  private final SeedProperties props;

  SeedOnStartup(DatabaseSeeder seeder, SeedProperties props) {
    this.seeder = seeder;
    this.props = props;
  }

  @Override
  public void run(ApplicationArguments args) {
    switch (props.mode()) {
      case "never" -> {}
      case "reset" -> seeder.seed(props.count(), props.randomSeed(), true);
      case "if-empty" -> {
        if (seeder.isEmpty()) {
          seeder.seed(props.count(), props.randomSeed(), false);
        } else {
          log.info("Database already has employees; skipping seed");
        }
      }
      default ->
          throw new IllegalArgumentException(
              "app.seed.mode must be if-empty, reset or never, not: " + props.mode());
    }
  }
}
