package net.k2.config;

import net.k2.ExcludeFromTest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@ExcludeFromTest
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "spring.enable.scheduling")
public class SpringConfig {
}
