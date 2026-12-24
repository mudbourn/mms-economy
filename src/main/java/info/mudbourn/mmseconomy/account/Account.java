package info.mudbourn.mmseconomy.account;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import info.mudbourn.mmseconomy.history.HistoryEntry;
import net.minecraft.core.UUIDUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class Account {

    static final Codec<Account> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        UUIDUtil.CODEC.fieldOf("id").forGetter(account -> account.id),
        Codec.STRING.fieldOf("name").forGetter(account -> account.name),
        Codec.LONG.fieldOf("balance").forGetter(account -> account.balance),
        HistoryEntry.CODEC.listOf().fieldOf("history").forGetter(account -> account.history)
    ).apply(instance, Account::new));

    private static final int MAX_HISTORY = 200;

    final UUID id;

    final String name;

    final List<HistoryEntry> history;

    long balance;

    Account(
        UUID id,
        String name,
        long balance,
        List<HistoryEntry> history
    ) {
        this.id = id;
        this.name = name;
        this.balance = balance;
        this.history = new ArrayList<>(history);
    }

    void log(HistoryEntry entry) {
        history.addFirst(entry);
        if (history.size() > MAX_HISTORY) {
            history.removeLast();
        }
    }
}
