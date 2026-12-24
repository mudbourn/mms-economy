package info.mudbourn.mmseconomy.account;

import net.minecraft.server.level.ServerPlayer;
import java.util.UUID;

@FunctionalInterface
public interface AccountGuard {

    boolean may(
        ServerPlayer player,
        UUID account,
        AccountAccess access
    );
}
