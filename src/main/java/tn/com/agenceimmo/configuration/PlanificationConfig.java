package tn.com.agenceimmo.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Active les tâches planifiées (@Scheduled), dont le passage des loyers en retard (TacheRetardsLoyers)
@Configuration
@EnableScheduling
public class PlanificationConfig {
}
