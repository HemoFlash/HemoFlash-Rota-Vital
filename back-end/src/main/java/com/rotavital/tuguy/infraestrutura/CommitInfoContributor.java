package com.rotavital.tuguy.infraestrutura;

import org.springframework.boot.actuate.info.Info;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.stereotype.Component;

@Component
public class CommitInfoContributor implements InfoContributor {

    @Override
    public void contribute(Info.Builder builder) {
        String commit = System.getenv("RENDER_GIT_COMMIT");
        if (commit != null && !commit.isBlank()) {
            builder.withDetail("commit", commit);
        }
    }
}
