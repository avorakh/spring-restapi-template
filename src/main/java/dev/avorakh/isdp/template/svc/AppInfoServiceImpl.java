package dev.avorakh.isdp.template.svc;

import dev.avorakh.isdp.template.resource.AppInfoMeta;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AppInfoServiceImpl implements AppInfoService {

    @Override
    public @NonNull AppInfoMeta getAppInfo() {

        log.info("Getting App info");
        return new AppInfoMeta(true, "template");
    }
}
