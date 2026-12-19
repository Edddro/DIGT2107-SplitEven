package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class BalanceSummaryService {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final BalanceService balanceService;

    public BalanceSummaryService(BalanceService balanceService) {
        this.balanceService = Objects.requireNonNull(balanceService);
    }

    public String textFor(GroupModel group, LocalDate date) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(date, "date");
        Map<MemberModel, Long> balances = balanceService.balancesFor(group);
        StringBuilder text = new StringBuilder();
        text.append(group.getName()).append('\n');
        text.append(date.format(DATE)).append('\n');
        text.append('\n');
        for (Map.Entry<MemberModel, Long> entry : balances.entrySet()) {
            if (entry.getKey().isRemoved()) {
                continue;
            }
            text.append(balanceLine(entry.getKey(), entry.getValue())).append('\n');
        }
        text.append('\n');
        List<Debt> debts = DebtCalculator.debtsFor(balances);
        if (debts.isEmpty()) {
            text.append("Everyone is settled.\n");
        } else {
            for (Debt debt : debts) {
                text.append(debt.describe()).append('\n');
            }
        }
        return text.toString();
    }

    public boolean save(GroupModel group, LocalDate date, Path file) throws IOException {
        if (file == null) {
            return false;
        }
        Path target = file.toAbsolutePath();
        Path directory = target.getParent();
        if (directory == null) {
            directory = Path.of(".").toAbsolutePath();
        }
        Path temp = Files.createTempFile(directory, target.getFileName().toString(), ".tmp");
        try {
            Files.write(temp, textFor(group, date).getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException error) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                error.addSuppressed(ignored);
            }
            throw error;
        }
    }

    private static String balanceLine(MemberModel member, long cents) {
        if (cents > 0) {
            return member.getName() + " is owed $" + Money.format(cents);
        }
        if (cents < 0) {
            return member.getName() + " owes $" + Money.format(-cents);
        }
        return member.getName() + " is settled up";
    }
}
