package com.zigythebird.playeranim;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import org.redlance.common.services.AdvancedService;
import org.redlance.common.services.ServiceUtils;

import java.util.Optional;

@J2ObjCIncompatible
public interface PlayerAnimLibService extends AdvancedService {
    PlayerAnimLibService INSTANCE = ServiceUtils.loadService(PlayerAnimLibService.class);

    boolean isModLoaded(String id);

    /**
     * @return the mod whose jar the mod {@code id} was loaded from (jar-in-jar), or empty if it was not loaded from inside another jar
     */
    Optional<String> getContainingModId(String id);
}
